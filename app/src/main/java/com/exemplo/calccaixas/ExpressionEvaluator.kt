package com.exemplo.calccaixas

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

class CalcException(message: String) : Exception(message)

/**
 * Avaliador de expressões da calculadora.
 *
 * Símbolos aceitos: dígitos, '.', '+', '−' (ou '-'), '×', '÷', '^', '√', '%', '²', '(' e ')'.
 * - "a + b%" e "a − b%" calculam b% de a (como nas calculadoras comuns): 200 + 10% = 220.
 * - "a × b%" usa b/100: 200 × 10% = 20.
 * - Multiplicação implícita: 2(3) = 6, 2√9 = 6.
 */
object ExpressionEvaluator {

    const val OPERATORS = "+−×÷^"

    fun evaluate(expression: String): Double {
        val prepared = prepare(expression)
        if (prepared.isEmpty()) throw CalcException("Expressão vazia")
        val parser = Parser(prepared)
        val value = parser.parseExpression().value
        if (!parser.atEnd()) throw CalcException("Expressão inválida")
        if (value.isNaN() || value.isInfinite()) throw CalcException("Erro")
        return value
    }

    /** Remove operadores pendentes no final e fecha parênteses abertos (permite prévia em tempo real). */
    fun prepare(expression: String): String {
        var s = expression.replace('-', '−')
        while (s.isNotEmpty() && s.last() in "+−×÷^√(") s = s.dropLast(1)
        val open = s.count { it == '(' } - s.count { it == ')' }
        return if (open > 0) s + ")".repeat(open) else s
    }

    /** Converte um número para texto usado dentro da expressão (ponto decimal, sem agrupamento). */
    fun toExpr(v: Double): String {
        if (v == 0.0 || v.isNaN()) return "0"
        val a = abs(v)
        val sign = if (v < 0) "−" else ""
        val body = if (a >= 1e15 || a < 1e-9) {
            val s = String.format(Locale.US, "%.9E", a)           // ex.: 1.234500000E+20
            val (mant, exp) = s.split('E')
            val m = mant.trimEnd('0').trimEnd('.')
            val e = exp.toInt()
            "${m}E${if (e < 0) "−" else ""}${abs(e)}"
        } else {
            BigDecimal(a.toString()).setScale(10, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString()
        }
        return sign + body
    }

    /** Formata a expressão para exibição em pt-BR: 1234.5 -> 1.234,5 */
    fun formatForDisplay(expression: String): String =
        NUMBER_REGEX.replace(expression) { groupNumber(it.value) }

    fun formatValue(v: Double): String = formatForDisplay(toExpr(v))

    private val NUMBER_REGEX = Regex("""\d+(?:\.\d*)?|\.\d+""")

    private fun groupNumber(n: String): String {
        val dot = n.indexOf('.')
        val intPart = if (dot >= 0) n.substring(0, dot) else n
        val frac = if (dot >= 0) n.substring(dot + 1) else null
        val grouped = intPart.ifEmpty { "0" }.reversed().chunked(3).joinToString(".").reversed()
        return if (frac != null) "$grouped,$frac" else grouped
    }

    private class Term(val value: Double, val isPercent: Boolean)

    private class Parser(private val s: String) {
        private var pos = 0

        fun atEnd() = pos >= s.length
        private fun peek(): Char? = if (pos < s.length) s[pos] else null

        // expressão := termo (('+' | '−') termo)*
        fun parseExpression(): Term {
            val first = parseTerm()
            var acc = first.value
            var single = true
            while (true) {
                val op = peek()
                if (op != '+' && op != '−') break
                pos++
                val right = parseTerm()
                val r = if (right.isPercent) acc * right.value else right.value
                acc = if (op == '+') acc + r else acc - r
                single = false
            }
            return Term(acc, single && first.isPercent)
        }

        // termo := unario (('×' | '÷') unario | multiplicação implícita)*
        private fun parseTerm(): Term {
            var t = parseUnary()
            while (true) {
                val c = peek() ?: break
                when {
                    c == '×' || c == '÷' -> {
                        pos++
                        val r = parseUnary().value
                        if (c == '÷' && r == 0.0) throw CalcException("Divisão por zero")
                        t = Term(if (c == '×') t.value * r else t.value / r, false)
                    }
                    c == '(' || c == '√' || c.isDigit() || c == '.' -> {
                        t = Term(t.value * parseUnary().value, false)
                    }
                    else -> break
                }
            }
            return t
        }

        private fun parseUnary(): Term {
            return when (peek()) {
                '−' -> { pos++; val t = parseUnary(); Term(-t.value, t.isPercent) }
                '+' -> { pos++; parseUnary() }
                else -> parsePower()
            }
        }

        // potência (associativa à direita)
        private fun parsePower(): Term {
            val base = parsePostfix()
            if (peek() == '^') {
                pos++
                val exp = parseUnary().value
                val v = base.value.pow(exp)
                if (v.isNaN()) throw CalcException("Potência inválida")
                return Term(v, false)
            }
            return base
        }

        private fun parsePostfix(): Term {
            var t = parsePrimary()
            while (true) {
                t = when (peek()) {
                    '%' -> { pos++; Term(t.value / 100.0, true) }
                    '²' -> { pos++; Term(t.value * t.value, false) }
                    else -> return t
                }
            }
        }

        private fun parsePrimary(): Term {
            val c = peek() ?: throw CalcException("Expressão incompleta")
            return when {
                c == '(' -> {
                    pos++
                    val v = parseExpression().value
                    if (peek() != ')') throw CalcException("Parênteses")
                    pos++
                    Term(v, false)
                }
                c == '√' -> {
                    pos++
                    val v = (if (peek() == '−') parseUnary() else parsePostfix()).value
                    if (v < 0) throw CalcException("Raiz de negativo")
                    Term(sqrt(v), false)
                }
                c.isDigit() || c == '.' -> parseNumber()
                else -> throw CalcException("Expressão inválida")
            }
        }

        private fun parseNumber(): Term {
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            var text = s.substring(start, pos)
            if (text.count { it == '.' } > 1 || text == ".") throw CalcException("Número inválido")
            if (peek() == 'E') {
                pos++
                var exp = ""
                if (peek() == '−' || peek() == '+') { if (peek() == '−') exp = "-"; pos++ }
                val es = pos
                while (pos < s.length && s[pos].isDigit()) pos++
                if (pos == es) throw CalcException("Número inválido")
                exp += s.substring(es, pos)
                text = "${text}E$exp"
            }
            return Term(text.toDouble(), false)
        }
    }
}
