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
import io.github.ppgerard.mevsme.language
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

/** The days of a month, by week from Monday. Null for those of the months around it. */
fun YearMonth.weeks(): List<List<LocalDate?>> =
    (List(atDay(1).dayOfWeek.value - 1) { null } + (1..lengthOfMonth()).map { atDay(it) }).chunked(7).map { it + List(7 - it.size) { null } }

/** A month, a week on each line. [cell] shows a day, with a [gap] on its sides. */
@Composable
fun MonthCalendar(month: YearMonth, gap: Dp = 1.dp, cell: @Composable (LocalDate) -> Unit) = Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, MaterialTheme.colorScheme.surfaceContainerLow) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
        Row(Modifier.clearAndSetSemantics {}) {
            DayOfWeek.entries.forEach {
                Text(it.getDisplayName(TextStyle.NARROW, language.locale), Modifier.weight(1f), MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
        }
        month.weeks().forEach { week -> Row { week.forEach { day -> Box(Modifier.weight(1f).padding(gap, 1.dp), Alignment.Center) { if (day != null) cell(day) } } } }
    }
}

/**
 * The number of a day over its [mark]. Today is underlined, and the [chosen] one stands on a tile. [told], what is read aloud after the
 * date, is null for a day that cannot be chosen. [raised] leaves room under the number.
 */
@Composable
fun DayCell(day: LocalDate, told: String?, chosen: Boolean, today: Boolean, color: Color, bold: Boolean, choose: () -> Unit, raised: Boolean = false, mark: @Composable () -> Unit) = Box(
    Modifier.fillMaxWidth().height(44.dp).clip(MaterialTheme.shapes.small).background(if (chosen) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
        .then(if (told == null) Modifier else Modifier.clickable(onClick = choose).clearAndSetSemantics {
            contentDescription = "${day.dayOfMonth} ${day.month.getDisplayName(TextStyle.FULL, language.locale)}: $told"; selected = chosen; onClick { choose(); true }
        }),
    Alignment.Center,
) {
    mark()
    Text(
        "${day.dayOfMonth}", Modifier.padding(bottom = if (raised) 5.dp else 0.dp), color,
        fontWeight = if (bold || today) FontWeight.Bold else null, textDecoration = if (today) TextDecoration.Underline else null, style = MaterialTheme.typography.bodyMedium,
    )
}

/**
 * What was done on a day: a disc for the gym, a ring for a run, a wave for a swim, and they go together. The shapes tell them apart, not the colours.
 * The wave is under the number of the day, or in the middle when there is none.
 */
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
