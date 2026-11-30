@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.exemplo.calccaixas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.exemplo.calccaixas.BoxConfig
import com.exemplo.calccaixas.BoxResult
import com.exemplo.calccaixas.CalculatorViewModel
import kotlin.math.floor

@Composable
fun CalculatorScreen(vm: CalculatorViewModel) {
    var editingBox by remember { mutableStateOf<BoxConfig?>(null) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        val landscape = maxWidth > maxHeight
        val gap = if (landscape) 8.dp else 10.dp

        val display = @Composable { mod: Modifier ->
            DisplayPanel(
                history = vm.history,
                expression = vm.displayExpression,
                preview = vm.preview,
                isError = vm.error != null,
                compact = landscape,
                modifier = mod,
            )
        }
        val boxArea = @Composable {
            BoxResultPanel(vm.activeBoxResult, compact = landscape)
            Spacer(Modifier.height(gap))
            BoxToggleRow(
                boxes = vm.boxes,
                onToggle = vm::toggleBox,
                onEdit = { editingBox = it },
            )
        }

        if (landscape) {
            Row(Modifier.fillMaxSize().padding(12.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    display(Modifier.weight(1f).fillMaxWidth())
                    boxArea()
                }
                Spacer(Modifier.width(16.dp))
                Keypad(vm, compact = true, gap = gap, modifier = Modifier.weight(1.15f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                display(Modifier.weight(1f).fillMaxWidth())
                boxArea()
                Spacer(Modifier.height(14.dp))
                Keypad(vm, compact = false, gap = gap, modifier = Modifier.weight(1.9f).fillMaxWidth())
            }
        }
    }

    editingBox?.let { box ->
        BoxEditDialog(
            box = box,
            currentValue = vm.currentValue,
            onDismiss = { editingBox = null },
            onSave = { name, units ->
                vm.updateBox(box.id, name, units)
                editingBox = null
            },
        )
    }
}

// ---------------------------------------------------------------- Display

@Composable
private fun DisplayPanel(
    history: String,
    expression: String,
    preview: String,
    isError: Boolean,
    compact: Boolean,
    modifier: Modifier,
) {
    val len = expression.length
    val base = when {
        len <= 8 -> 64
        len <= 12 -> 48
        len <= 16 -> 38
        else -> 30
    }
    val size = (if (compact) base * 0.72f else base.toFloat()).sp

    Box(modifier, contentAlignment = Alignment.BottomEnd) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState(), reverseScrolling = true),
        horizontalAlignment = Alignment.End,
    ) {
        if (history.isNotEmpty()) {
            Text(
                history,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
        Text(
            text = expression,
            fontSize = size,
            lineHeight = size * 1.1f,
            fontWeight = FontWeight.Light,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = preview.ifEmpty { " " },
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
    }
}

// ---------------------------------------------------------------- Caixas

@Composable
private fun BoxResultPanel(result: BoxResult?, compact: Boolean) {
    // guarda o último resultado para a animação de saída não piscar vazia
    val holder = remember { arrayOfNulls<BoxResult>(1) }
    if (result != null) holder[0] = result

    AnimatedVisibility(
        visible = result != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        val r = result ?: holder[0] ?: return@AnimatedVisibility
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(if (compact) 34.dp else 40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.box.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${r.box.unitsPerBox} un. por caixa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.75f),
                    )
                }
                Stat(r.boxes, "caixas", compact)
                Spacer(Modifier.width(18.dp))
                Stat(r.units, "unidades", compact)
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, compact: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            fontSize = if (compact) 22.sp else 28.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun BoxToggleRow(
    boxes: List<BoxConfig>,
    onToggle: (Int) -> Unit,
    onEdit: (BoxConfig) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        boxes.forEach { box ->
            BoxToggleButton(box, { onToggle(box.id) }, { onEdit(box) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun BoxToggleButton(
    box: BoxConfig,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (box.enabled) cs.primaryContainer else cs.surfaceVariant, label = "bg")
    val fg by animateColorAsState(if (box.enabled) cs.onPrimaryContainer else cs.onSurfaceVariant, label = "fg")

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(20.dp),
        color = bg,
        contentColor = fg,
        border = if (box.enabled) BorderStroke(2.dp, cs.primary) else BorderStroke(1.dp, cs.outline.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (box.enabled) cs.primary else cs.outline)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        box.name,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                // "pílula" de edição rápida do valor
                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    color = cs.surface.copy(alpha = if (box.enabled) 0.55f else 0.8f),
                    contentColor = fg,
                ) {
                    Row(
                        Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${box.unitsPerBox}", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(" un/cx", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Outlined.Edit, contentDescription = "Editar ${box.name}", modifier = Modifier.size(14.dp))
                    }
                }
            }
            Switch(
                checked = box.enabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier.scale(0.8f),
            )
        }
    }
}

@Composable
private fun BoxEditDialog(
    box: BoxConfig,
    currentValue: Double?,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
) {
    val start = box.unitsPerBox.toString()
    var units by remember { mutableStateOf(TextFieldValue(start, TextRange(0, start.length))) }
    var name by remember { mutableStateOf(box.name) }
    val parsed = units.text.toIntOrNull()
    val valid = parsed != null && parsed > 0
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val fromResult = currentValue?.takeIf { it >= 1 && it <= 999_999 && it == floor(it) }?.toInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Inventory2, contentDescription = null) },
        title = { Text("Configurar ${box.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = units,
                    onValueChange = { v ->
                        val clean = v.text.filter(Char::isDigit).take(6)
                        units = v.copy(text = clean, selection = TextRange(clean.length.coerceAtMost(v.selection.end)))
                    },
                    label = { Text("Unidades por caixa") },
                    singleLine = true,
                    isError = !valid,
                    textStyle = MaterialTheme.typography.headlineSmall,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (valid) onSave(name, parsed!!) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(6, 10, 12, 20, 24, 30, 50, 100).forEach { p ->
                        FilterChip(
                            selected = parsed == p,
                            onClick = { units = TextFieldValue(p.toString(), TextRange(p.toString().length)) },
                            label = { Text("$p") },
                        )
                    }
                }
                if (fromResult != null) {
                    TextButton(onClick = {
                        units = TextFieldValue(fromResult.toString(), TextRange(fromResult.toString().length))
                    }) { Text("Usar resultado atual ($fromResult)") }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(14) },
                    label = { Text("Nome do botão") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, parsed!!) }, enabled = valid) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------------------------------------------------------------- Teclado

private enum class KeyKind { Number, Operator, Function, Clear, Equals }

private class Key(
    val label: String,
    val kind: KeyKind,
    val description: String = label,
    val icon: ImageVector? = null,
    val onLongClick: (() -> Unit)? = null,
    val onClick: () -> Unit,
)

@Composable
private fun Keypad(vm: CalculatorViewModel, compact: Boolean, gap: androidx.compose.ui.unit.Dp, modifier: Modifier) {
    val sci = listOf(
        Key("√", KeyKind.Function, "Raiz quadrada") { vm.onSqrt() },
        Key("x²", KeyKind.Function, "Ao quadrado") { vm.onSquare() },
        Key("xʸ", KeyKind.Function, "Potência") { vm.onOperator('^') },
        Key("(", KeyKind.Function, "Abre parêntese") { vm.onOpenParen() },
        Key(")", KeyKind.Function, "Fecha parêntese") { vm.onCloseParen() },
    )
    fun num(c: Char) = Key(c.toString(), KeyKind.Number) { vm.onDigit(c) }
    val rows = listOf(
        listOf(
            Key("C", KeyKind.Clear, "Limpar") { vm.onClear() },
            Key("⌫", KeyKind.Function, "Apagar", Icons.AutoMirrored.Outlined.Backspace, onLongClick = { vm.onClear() }) { vm.onBackspace() },
            Key("%", KeyKind.Operator, "Porcentagem") { vm.onPercent() },
            Key("÷", KeyKind.Operator, "Dividir") { vm.onOperator('÷') },
        ),
        listOf(num('7'), num('8'), num('9'), Key("×", KeyKind.Operator, "Multiplicar") { vm.onOperator('×') }),
        listOf(num('4'), num('5'), num('6'), Key("−", KeyKind.Operator, "Subtrair") { vm.onOperator('−') }),
        listOf(num('1'), num('2'), num('3'), Key("+", KeyKind.Operator, "Somar") { vm.onOperator('+') }),
        listOf(
            Key("00", KeyKind.Number) { vm.onDigit('0'); vm.onDigit('0') },
            num('0'),
            Key(",", KeyKind.Number, "Vírgula") { vm.onDecimal() },
            Key("=", KeyKind.Equals, "Igual") { vm.onEquals() },
        ),
    )

    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(Modifier.weight(0.7f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            sci.forEach { CalcKey(it, if (compact) 15.sp else 19.sp, Modifier.weight(1f).fillMaxHeight()) }
        }
        rows.forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { CalcKey(it, if (compact) 21.sp else 28.sp, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun CalcKey(key: Key, fontSize: TextUnit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.93f else 1f, label = "press")

    val (bg: Color, fg: Color) = when (key.kind) {
        KeyKind.Number -> cs.surfaceContainerHigh to cs.onSurface
        KeyKind.Operator -> cs.secondaryContainer to cs.primary
        KeyKind.Function -> cs.surfaceVariant to cs.onSurfaceVariant
        KeyKind.Clear -> cs.errorContainer to cs.onErrorContainer
        KeyKind.Equals -> cs.primary to cs.onPrimary
    }

    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(),
                onClickLabel = key.description,
                onLongClick = key.onLongClick?.let { lc ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        lc()
                    }
                },
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    key.onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (key.icon != null) {
            Icon(key.icon, contentDescription = key.description, tint = fg, modifier = Modifier.size((fontSize.value * 0.95f).dp))
        } else {
            Text(
                key.label,
                fontSize = fontSize,
                fontWeight = if (key.kind == KeyKind.Number) FontWeight.Normal else FontWeight.Medium,
                color = fg,
            )
        }
    }
}
