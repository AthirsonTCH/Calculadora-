package com.exemplo.calccaixas

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlin.math.abs
import kotlin.math.floor

data class BoxConfig(
    val id: Int,
    val name: String,
    val unitsPerBox: Int,
    val enabled: Boolean,
)

data class BoxResult(
    val box: BoxConfig,
    val boxes: String,
    val units: String,
)

class CalculatorViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("calc_caixas", Context.MODE_PRIVATE)

    /** Expressão interna (ponto como decimal, sem agrupamento). */
    var expression by mutableStateOf("")
        private set

    /** Linha pequena acima do display, ex.: "12 × 5 =". */
    var history by mutableStateOf("")
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var justEvaluated by mutableStateOf(false)
        private set

    /** Valor atual (resultado em tempo real). Usado pelo sistema de caixas. */
    var currentValue by mutableStateOf<Double?>(null)
        private set

    var boxes by mutableStateOf(loadBoxes())
        private set

    // ---------- Valores derivados para a UI ----------

    val displayExpression: String
        get() = if (expression.isEmpty()) "0" else ExpressionEvaluator.formatForDisplay(expression)

    /** Prévia do resultado; vazia se a expressão é só um número. */
    val preview: String
        get() {
            error?.let { return it }
            if (justEvaluated || expression.isEmpty() || PLAIN_NUMBER.matches(expression)) return ""
            return currentValue?.let { "= " + ExpressionEvaluator.formatValue(it) } ?: ""
        }

    val activeBoxResult: BoxResult?
        get() {
            val box = boxes.firstOrNull { it.enabled } ?: return null
            val v = currentValue ?: 0.0
            val a = abs(v)
            val per = box.unitsPerBox.toDouble()
            val full = floor(a / per)
            val rest = a - full * per
            val sign = if (v < 0) "−" else ""
            return BoxResult(
                box = box,
                boxes = sign + ExpressionEvaluator.formatValue(full),
                units = sign + ExpressionEvaluator.formatValue(rest),
            )
        }

    // ---------- Entrada ----------

    fun onDigit(d: Char) {
        startFreshIfEvaluated(keepResult = false)
        val last = expression.lastOrNull()
        if (last != null && last in ")%²") expression += "×"
        val token = currentNumberToken()
        expression = if (token == "0") expression.dropLast(1) + d else expression + d
        update()
    }

    fun onDecimal() {
        startFreshIfEvaluated(keepResult = false)
        val token = currentNumberToken()
        if (token.contains('.') || token.contains('E')) return
        val last = expression.lastOrNull()
        expression += when {
            token.isNotEmpty() -> "."
            last != null && last in ")%²" -> "×0."
            else -> "0."
        }
        update()
    }

    fun onOperator(op: Char) {
        startFreshIfEvaluated(keepResult = true)
        val last = expression.lastOrNull()
        when {
            last == null -> expression = if (op == '−') "−" else "0$op"
            last == '(' || last == '√' -> if (op == '−') expression += op else return
            last in ExpressionEvaluator.OPERATORS -> {
                val prev = expression.getOrNull(expression.length - 2)
                expression = when {
                    // permite número negativo depois de ×, ÷ ou ^ (ex.: 5 × −2)
                    op == '−' && last in "×÷^" -> expression + op
                    // troca "×−" inteiro pelo novo operador
                    last == '−' && prev != null && prev in "×÷^" -> expression.dropLast(2) + op
                    expression.length == 1 -> if (op == '−') "−" else expression
                    else -> expression.dropLast(1) + op
                }
            }
            else -> expression += op
        }
        update()
    }

    fun onPercent() = appendPostfix('%')
    fun onSquare() = appendPostfix('²')

    private fun appendPostfix(c: Char) {
        startFreshIfEvaluated(keepResult = true)
        val last = expression.lastOrNull() ?: return
        if (last.isDigit() || last == '.' || last == ')' || last == '²' || last == '%') {
            if (c == '%' && last == '%') return
            expression += c
            update()
        }
    }

    fun onSqrt() {
        if (justEvaluated) {
            val r = expression
            justEvaluated = false
            history = ""
            expression = "√" + if (r.startsWith("−")) "($r)" else r
            update(); return
        }
        appendWithImplicitTimes("√")
    }

    fun onOpenParen() {
        startFreshIfEvaluated(keepResult = false)
        appendWithImplicitTimes("(")
    }

    fun onCloseParen() {
        startFreshIfEvaluated(keepResult = true)
        val open = expression.count { it == '(' } - expression.count { it == ')' }
        val last = expression.lastOrNull() ?: return
        if (open > 0 && (last.isDigit() || last in ".)%²")) {
            expression += ")"
            update()
        }
    }

    private fun appendWithImplicitTimes(s: String) {
        val last = expression.lastOrNull()
        expression += if (last != null && (last.isDigit() || last in ".)%²")) "×$s" else s
        update()
    }

    fun onBackspace() {
        if (justEvaluated) {
            justEvaluated = false
            history = ""
        }
        if (expression.isNotEmpty()) {
            // apaga o expoente científico inteiro (ex.: "E−10") de uma vez
            val m = Regex("E[−+]?\\d*$").find(expression)
            expression = if (m != null) expression.dropLast(m.value.length) else expression.dropLast(1)
        }
        update()
    }

    fun onClear() {
        expression = ""
        history = ""
        justEvaluated = false
        update()
    }

    fun onEquals() {
        if (expression.isEmpty() || justEvaluated) return
        try {
            val v = ExpressionEvaluator.evaluate(expression)
            history = ExpressionEvaluator.formatForDisplay(ExpressionEvaluator.prepare(expression)) + " ="
            expression = ExpressionEvaluator.toExpr(v)
            currentValue = v
            justEvaluated = true
            error = null
        } catch (e: CalcException) {
            error = e.message ?: "Erro"
        }
    }

    // ---------- Caixas ----------

    /** Liga/desliga uma caixa. Só uma pode ficar ativa por vez. */
    fun toggleBox(id: Int) {
        boxes = boxes.map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it.copy(enabled = false)
        }
        saveBoxes()
    }

    fun updateBox(id: Int, name: String, unitsPerBox: Int) {
        if (unitsPerBox <= 0) return
        boxes = boxes.map {
            if (it.id == id) it.copy(name = name.ifBlank { defaultName(id) }.take(14), unitsPerBox = unitsPerBox)
            else it
        }
        saveBoxes()
    }

    // ---------- Internos ----------

    private fun startFreshIfEvaluated(keepResult: Boolean) {
        if (!justEvaluated) return
        justEvaluated = false
        history = ""
        if (!keepResult) expression = ""
    }

    /** Número sendo digitado no final da expressão. */
    private fun currentNumberToken(): String =
        Regex("[\\d.]*(E[−+]?\\d*)?$").find(expression)?.value ?: ""

    private fun update() {
        error = null
        currentValue = if (expression.isEmpty()) null else try {
            ExpressionEvaluator.evaluate(expression)
        } catch (e: CalcException) {
            currentValue // mantém o último valor válido enquanto o usuário digita
        }
    }

    private fun defaultName(id: Int) = if (id == 0) "Caixa A" else "Caixa B"

    private fun loadBoxes(): List<BoxConfig> = listOf(0, 1).map { id ->
        BoxConfig(
            id = id,
            name = prefs.getString("name_$id", null) ?: defaultName(id),
            unitsPerBox = prefs.getInt("units_$id", if (id == 0) 30 else 12),
            enabled = prefs.getBoolean("enabled_$id", false),
        )
    }

    private fun saveBoxes() {
        prefs.edit().apply {
            boxes.forEach {
                putString("name_${it.id}", it.name)
                putInt("units_${it.id}", it.unitsPerBox)
                putBoolean("enabled_${it.id}", it.enabled)
            }
        }.apply()
    }

    private companion object {
        val PLAIN_NUMBER = Regex("−?[\\d.]+(E[−+]?\\d+)?")
    }
}
