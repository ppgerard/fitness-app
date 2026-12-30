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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import io.github.ppgerard.mevsme.gym.Sport
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** The days of a month, by week from Monday. Null for those of the months around it. */
fun YearMonth.weeks(): List<List<LocalDate?>> =
    (List(atDay(1).dayOfWeek.value - 1) { null } + (1..lengthOfMonth()).map { atDay(it) }).chunked(7).map { it + List(7 - it.size) { null } }

/** What was done on a day. [names] is read aloud. */
class Done(val sports: Set<Sport>, val names: String)

/**
 * A month. A disc is a workout at the gym, a ring is a run, a wave is a swim, and they go together on one day: the shapes
 * tell them apart, not the colours. The number of today is underlined. A tap on a day that has something chooses it; the [chosen] one stands on a tile.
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
        if (done != null) Mark(done.sports, 38.dp)
        Text(
            "${day.dayOfMonth}", if (done != null && Sport.SWIM in done.sports) Modifier.padding(bottom = 5.dp) else Modifier, color = if (done != null && Sport.GYM in done.sports) colors.background else if (done != null) colors.onSurface else colors.onSurfaceVariant,
            fontWeight = if (done != null || today) FontWeight.Bold else null, textDecoration = if (today) TextDecoration.Underline else null, style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** A disc for the gym, a ring around for a run, a wave for a swim: under the number of the day, or in the middle when there is none. */
@Composable
fun Mark(sports: Set<Sport>, size: Dp, hasNumber: Boolean = true) {
    val tints = MaterialTheme.tints
    val onDisc = MaterialTheme.colorScheme.background
    val run = Sport.RUN in sports
    val gym = Sport.GYM in sports
    Canvas(Modifier.size(size)) {
        val wide = this.size.width
        val ring = wide / 13
        if (run) drawCircle(tints.run, (wide - ring) / 2, style = Stroke(ring))
        if (gym) drawCircle(tints.gym, wide / 2 - if (run) ring * 2 else ring / 2)
        if (Sport.SWIM in sports) {
            val inside = run || gym
            val step = wide * if (!hasNumber) 0.22f else if (inside) 0.085f else 0.12f
            val wave = Path().apply {
                moveTo(wide / 2 - 2 * step, wide * if (!hasNumber) 0.5f else if (inside) 0.75f else 0.86f)
                repeat(4) { i -> relativeQuadraticTo(step / 2, if (i % 2 == 0) -step else step, step, 0f) }
            }
            drawPath(wave, if (gym) onDisc else tints.swim, style = Stroke(if (hasNumber) ring * 0.8f else ring * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
