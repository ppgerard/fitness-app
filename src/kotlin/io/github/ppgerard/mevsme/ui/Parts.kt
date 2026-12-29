package io.github.ppgerard.mevsme.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import io.github.ppgerard.mevsme.R
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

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
                name, { name = it }, Modifier.fillMaxWidth().focusRequester(focus), label = { Text("Name") }, placeholder = { Text(example) }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions { ok() },
            )
        },
        confirmButton = { Button(ok, enabled = name.isNotBlank()) { Text("OK") } },
        dismissButton = { TextButton(close) { Text("Cancel") } },
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, action: String, close: () -> Unit, confirm: () -> Unit) = AlertDialog(
    onDismissRequest = close,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = { Button({ confirm(); close() }) { Text(action) } },
    dismissButton = { TextButton(close) { Text("Cancel") } },
)

/** A card with a title, and a note under it. */
@Composable
fun Block(title: String, note: String?, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

/** A short text in a narrow place. Too long, or on a phone set to large text, it gets smaller: no word is lost. */
@Composable
fun OneLine(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, style: TextStyle = LocalTextStyle.current) =
    Text(text, modifier, color, TextAutoSize.StepBased(6.sp, style.fontSize.takeOrElse { 16.sp }, 1.sp), textAlign = TextAlign.Center, maxLines = 1, style = style)

/** One choice among a few, side by side. The chosen one has a check mark. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Segments(options: List<T>, chosen: T, label: (T) -> String, enabled: Boolean = true, choose: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        options.forEachIndexed { i, option ->
            SegmentedButton(option == chosen, { choose(option) }, SegmentedButtonDefaults.itemShape(i, options.size), enabled = enabled, icon = {}) {
                OneLine(if (option == chosen) "✓ " + label(option) else label(option))
            }
        }
    }
}

/** A number, large, and what it counts. Several stand side by side. */
@Composable
fun RowScope.Total(label: String, value: String, weight: Float = 1f) = Column(Modifier.weight(weight).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
    OneLine(value, style = MaterialTheme.typography.headlineSmall)
    OneLine(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private val MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

/** Above the things done in a month, with what they add up to. */
@Composable
fun MonthTitle(month: YearMonth, total: String) = Row(Modifier.fillMaxWidth().padding(4.dp, 12.dp, 4.dp, 4.dp), Arrangement.spacedBy(12.dp), Alignment.Bottom) {
    Text(month.format(MONTH), style = MaterialTheme.typography.titleLarge)
    Box(Modifier.weight(1f), Alignment.CenterEnd) { OneLine(total, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
