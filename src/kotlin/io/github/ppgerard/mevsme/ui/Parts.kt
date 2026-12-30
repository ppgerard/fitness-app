package io.github.ppgerard.mevsme.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.tr

/** Runs a change of the data to its end, in order, even when the screen that asked for it closes. */
typealias Write = (suspend () -> Unit) -> Unit

/** What a screen shows when it has nothing yet: what will be there, and how to begin. */
@Composable
fun Empty(@DrawableRes icon: Int, title: String, text: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    Column(modifier.fillMaxSize().padding(40.dp), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Icon(painterResource(icon), null, Modifier.size(56.dp), MaterialTheme.colorScheme.outline)
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action()
    }
}

/** The main action of a screen. The button hides its text from screen readers, so the icon carries [description]. */
@Composable
fun BigButton(text: String, description: String = text, @DrawableRes icon: Int = R.drawable.ic_add, action: () -> Unit) = ExtendedFloatingActionButton(
    onClick = action,
    icon = { Icon(painterResource(icon), description) },
    text = { Text(text) },
    containerColor = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
)

/** Asks for a name. An empty one cannot be confirmed. */
@Composable
fun NameDialog(title: String, example: String, close: () -> Unit, initial: String = "", confirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    val ok = { if (name.isNotBlank()) { confirm(name.trim()); close() } }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                name, { name = it }, Modifier.fillMaxWidth().focusRequester(focus), label = { Text(tr("Name", "Nom")) }, placeholder = { Text(example) }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions { ok() },
            )
        },
        confirmButton = { Button(ok, enabled = name.isNotBlank()) { Text("OK") } },
        dismissButton = { TextButton(close) { Text(tr("Cancel", "Annuler")) } },
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, action: String, close: () -> Unit, other: String = tr("Cancel", "Annuler"), otherwise: () -> Unit = {}, confirm: () -> Unit) = AlertDialog(
    onDismissRequest = close,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = { Button({ confirm(); close() }) { Text(action) } },
    dismissButton = { TextButton({ otherwise(); close() }) { Text(other) } },
)

/** A circle that fills up to [part], around what it measures. */
@Composable
fun Ring(part: Float, size: Dp, width: Dp, content: @Composable () -> Unit) {
    val (full, empty) = MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.surfaceContainerHighest
    Box(Modifier.size(size), Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(width / 2)) {
            val line = Stroke(width.toPx(), cap = StrokeCap.Round)
            drawCircle(empty, style = line)
            if (part > 0) drawArc(full, -90f, 360 * part.coerceAtMost(1f), false, style = line)
        }
        content()
    }
}

/** An icon on a soft disc of its [tint]. */
@Composable
fun Badge(@DrawableRes icon: Int, tint: Color, size: Dp = 32.dp) = Box(Modifier.size(size).background(tint.copy(alpha = 0.14f), CircleShape), Alignment.Center) { Icon(painterResource(icon), null, Modifier.size(size * 0.56f), tint) }

/** A card with a title, and a note under it. The [icon] and its [tint] tell what is measured. [end] is on the right of the title. */
@Composable
fun Block(title: String, note: String?, @DrawableRes icon: Int? = null, tint: Color = MaterialTheme.colorScheme.primary, end: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.padding(bottom = if (icon != null && note != null) 8.dp else 0.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                if (icon != null) Badge(icon, tint)
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                end()
            }
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

/** A short text in a narrow place. Too long, or on a phone set to large text, it gets smaller: no word is lost. */
@Composable
fun OneLine(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, style: TextStyle = LocalTextStyle.current, align: TextAlign = TextAlign.Center) =
    Text(text, modifier, color, TextAutoSize.StepBased(6.sp, style.fontSize.takeOrElse { 16.sp }, 1.sp), textAlign = align, maxLines = 1, style = style)

/** One choice among a few, side by side. The chosen one is a dark pill (light in the dark theme), its text bold. */
@Composable
fun <T> Segments(options: List<T>, chosen: T, label: (T) -> String, enabled: Boolean = true, choose: (T) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(top = 12.dp).alpha(if (enabled) 1f else 0.5f).background(colors.surfaceContainerHighest, CircleShape).padding(4.dp).selectableGroup()) {
        options.forEach { option ->
            val here = option == chosen
            Box(
                Modifier.weight(1f).height(40.dp).clip(CircleShape).background(if (here) colors.primary else Color.Transparent)
                    .selectable(here, enabled, Role.RadioButton) { choose(option) }.padding(horizontal = 8.dp),
                Alignment.Center,
            ) { OneLine(label(option), color = if (here) colors.onPrimary else colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge.let { if (here) it.copy(fontWeight = FontWeight.Bold) else it }) }
        }
    }
}

/** One choice among many. The chosen one has a check mark. */
@Composable
fun <T> Chips(options: List<T>, chosen: T?, label: (T) -> String, choose: (T) -> Unit) = FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
    options.forEach { FilterChip(it == chosen, { choose(it) }, { Text(label(it)) }, leadingIcon = if (it == chosen) { { Text("✓", fontWeight = FontWeight.Bold) } } else null) }
}

/** A number that stays above a chart. [isLine]: the dashed line of the chart. */
class Stat(val label: String, val value: String, val isLine: Boolean = false)

@Composable
fun Stats(stats: List<Stat>, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { stats.forEach { Total(it.label, it.value, isLine = it.isLine) } }

/** A number, large, its unit smaller, and under them what it counts. Several stand side by side. [isLine] draws a dash before the name. */
@Composable
fun RowScope.Total(label: String, value: String, weight: Float = 1f, style: TextStyle = MaterialTheme.typography.headlineSmall, isLine: Boolean = false) = Column(Modifier.weight(weight).semantics(mergeDescendants = true) {}) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // "1 h 5 min", "5.06 km": the letters are smaller than the digits.
    val text = buildAnnotatedString { append(value); Regex("[^\\d.:–≈ ][^\\d]*").findAll(value).forEach { addStyle(SpanStyle(fontSize = 0.62.em), it.range.first, it.range.last + 1) } }
    Text(text, autoSize = TextAutoSize.StepBased(8.sp, style.fontSize, 1.sp), maxLines = 1, style = style)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isLine) Canvas(Modifier.padding(end = 6.dp).size(16.dp, 2.dp)) { drawDashes(muted, 0f, size.width, size.height / 2, 2.dp, 4.dp, 3.dp) }
        OneLine(label, color = muted, style = MaterialTheme.typography.bodySmall, align = TextAlign.Start)
    }
}

/** A bar, the full one when [part] is 1, between its name and its value. The value follows the bar. */
@Composable
fun Bar(label: String, part: Float, value: String, labelWidth: Dp = 100.dp, valueWidth: Dp = 44.dp) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    val color = if (part > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    Text(label, Modifier.width(labelWidth), color, TextAutoSize.StepBased(8.sp, 14.sp, 1.sp), maxLines = 1)
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        if (part > 0) Box(Modifier.weight(part).height(14.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)))
        // The value has a fixed width: else the bars would not share one scale.
        Text(value, Modifier.width(valueWidth).padding(start = 6.dp), color, TextAutoSize.StepBased(8.sp, 14.sp, 1.sp), fontWeight = if (part > 0) FontWeight.Bold else null, maxLines = 1)
        if (part < 1) Spacer(Modifier.weight(1 - part))
    }
}

/** Something to switch on or off, on a line that is all a button. Its words are the same on and off: nothing moves under the finger. */
@Composable
fun Choice(@DrawableRes icon: Int, text: String, on: Boolean, note: String? = null, enabled: Boolean = true, set: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).toggleable(on, enabled, Role.Switch, onValueChange = set).alpha(if (enabled) 1f else 0.5f).padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    Column(Modifier.weight(1f)) {
        Text(text)
        if (note != null) Text(note, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
    Switch(on, null, enabled = enabled)
}

/** A speed from 0 to the best one, with what it is written on it. The [best] one is full and darker (lighter in the dark theme), its text bold. */
@Composable
fun SpeedBar(text: String, share: Float, best: Boolean) {
    val colors = MaterialTheme.colorScheme
    val part = share.coerceIn(0f, 1f)
    Box(contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth(part).height(26.dp).background(if (best) colors.primary else colors.primaryContainer, RoundedCornerShape(8.dp)))
        Text(text, Modifier.padding(horizontal = 10.dp), if (best) colors.onPrimary else if (part > 0.35f) colors.onPrimaryContainer else colors.onSurface, fontWeight = if (best) FontWeight.Bold else FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The line of an average, on a chart and next to its number. As a path: before Android 9, a line drawn as one ignores its dashes. */
fun DrawScope.drawDashes(color: Color, from: Float, to: Float, y: Float, width: Dp, dash: Dp, gap: Dp) = drawPath(
    Path().apply { moveTo(from, y); lineTo(to, y) }, color,
    style = Stroke(width.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx()))),
)
