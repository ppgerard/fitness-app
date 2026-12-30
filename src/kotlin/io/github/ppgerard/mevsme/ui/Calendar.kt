package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** The days of a month, by week from Monday. Null for those of the months around it. */
fun YearMonth.weeks(): List<List<LocalDate?>> =
    (List(atDay(1).dayOfWeek.value - 1) { null } + (1..lengthOfMonth()).map { atDay(it) }).chunked(7).map { it + List(7 - it.size) { null } }

/** What was done on a day. [names] is read aloud. */
class Done(val gym: Boolean, val run: Boolean, val names: String)

/**
 * A month. A disc is a workout at the gym, a ring is a run, a disc in a ring is both: the shapes tell them apart, not the
 * colours. The number of today is underlined. A tap on a day that has something chooses it; the [chosen] one stands on a tile.
 */
@Composable
fun MonthCalendar(month: YearMonth, done: Map<LocalDate, Done>, chosen: LocalDate?, today: LocalDate, choose: (LocalDate) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, colors.surfaceContainerLow) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(Modifier.clearAndSetSemantics {}) {
                DayOfWeek.entries.forEach {
                    Text(it.getDisplayName(TextStyle.NARROW, Locale.ENGLISH), Modifier.weight(1f), colors.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
            }
            month.weeks().forEach { week -> Row { week.forEach { day -> Box(Modifier.weight(1f).padding(1.dp), Alignment.Center) { if (day != null) DayCell(day, done[day], day == chosen, day == today) { choose(day) } } } } }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, done: Done?, chosen: Boolean, today: Boolean, choose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val told = done?.let { "${day.dayOfMonth} ${day.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}: ${it.names}" }
    Box(
        Modifier.fillMaxWidth().height(44.dp).clip(MaterialTheme.shapes.small).background(if (chosen) colors.surfaceContainerHighest else Color.Transparent)
            .then(if (told == null) Modifier else Modifier.clickable(onClick = choose).clearAndSetSemantics { contentDescription = told; selected = chosen; onClick { choose(); true } }),
        Alignment.Center,
    ) {
        if (done != null) Mark(done.gym, done.run, 38.dp)
        Text(
            "${day.dayOfMonth}", color = if (done?.gym == true) colors.background else if (done != null) colors.onSurface else colors.onSurfaceVariant,
            fontWeight = if (done != null || today) FontWeight.Bold else null, textDecoration = if (today) TextDecoration.Underline else null, style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** A disc for the gym, a ring for a run. */
@Composable
fun Mark(gym: Boolean, run: Boolean, size: Dp) {
    val tints = MaterialTheme.tints
    Canvas(Modifier.size(size)) {
        val ring = this.size.width / 13
        if (run) drawCircle(tints.run, (this.size.width - ring) / 2, style = Stroke(ring))
        if (gym) drawCircle(tints.gym, this.size.width / 2 - if (run) ring * 2 else ring / 2)
    }
}
