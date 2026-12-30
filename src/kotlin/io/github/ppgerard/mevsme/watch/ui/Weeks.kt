package io.github.ppgerard.mevsme.watch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.ui.count
import io.github.ppgerard.mevsme.gym.ui.text
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Stat
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.WHOLE
import io.github.ppgerard.mevsme.ui.ticks
import io.github.ppgerard.mevsme.watch.Outing
import io.github.ppgerard.mevsme.watch.weeks
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private const val WEEKS = 12

/** The distance of each day of this week, and their sum. */
@Composable
fun ThisWeek(look: Look, all: List<Outing>, today: LocalDate) {
    val (now, before) = remember(all, today) { weeks(all, today, 2).let { it[1] to it[0] } }
    val days = remember(all, today) { (0L..6).map { day -> all.filter { it.session.day == now.monday.plusDays(day) }.sumOf { it.metres } } }
    val colors = MaterialTheme.colorScheme
    Block("This week", null, R.drawable.ic_calendar) {
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
            Total("Distance", look.distance(now.metres), 1.1f, MaterialTheme.typography.displaySmall)
            Total("Time", Duration.ofSeconds(now.seconds.toLong()).text(), 1.1f, MaterialTheme.typography.displaySmall)
        }
        Text(
            (if (now.count == 0) "No ${look.one} yet" else count(now.count, look.one)) + if (before.count > 0) ". Last week: ${look.distance(before.metres)}, ${count(before.count, look.one)}." else ".",
            Modifier.padding(top = 6.dp), colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Alignment.Bottom) {
            days.forEachIndexed { i, metres ->
                val isToday = now.monday.plusDays(i.toLong()) == today
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (metres > 0) OneLine(look.short(metres), style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.padding(vertical = 3.dp).fillMaxWidth().height(if (metres > 0) maxOf(6.dp, 52.dp * (metres / days.max()).toFloat()) else 4.dp).background(if (metres > 0) colors.primary else colors.surfaceContainerHighest, RoundedCornerShape(6.dp)))
                    Text(DayOfWeek.of(i + 1).getDisplayName(TextStyle.NARROW, Locale.ENGLISH), color = if (isToday) colors.onSurface else colors.onSurfaceVariant, fontWeight = if (isToday) FontWeight.Bold else null, textDecoration = if (isToday) TextDecoration.Underline else null, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/** The distance of each of the last weeks. */
@Composable
fun WeeksBlock(look: Look, all: List<Outing>, today: LocalDate) {
    val weeks = remember(all, today) { weeks(all, today, WEEKS) }
    // The average leaves out the weeks before the first outing, and this one, which is not over.
    val over = weeks.dropWhile { it.count == 0 }.let { if (it.size > 1) it.dropLast(1) else it }
    val average = if (over.isEmpty()) 0.0 else over.sumOf { it.metres } / over.size
    Block("Distance per week", null, R.drawable.ic_bars) {
        LineChart(
            weeks.mapIndexed { i, week -> i.toDouble() to week.metres }, look.distance,
            { weeks[it.toInt()].let { week -> "${count(week.count, look.one)}, ${week.monday.format(DAY)} – ${week.monday.plusDays(6).format(DAY)}" } },
            weeks.mapIndexed { i, week -> i.toDouble() to week.monday.format(DAY) }.filterIndexed { i, _ -> i % 4 == 3 }, Modifier.padding(top = 12.dp),
            listOf(Stat("This week", look.distance(weeks.last().metres)), Stat("Average", look.distance(average), isLine = true), Stat("Most", look.distance(weeks.maxOf { it.metres }))),
            average, axis = { look.short(it).removeSuffix(".0") }, scale = ticks(0.0, weeks.maxOf { it.metres }, WHOLE.filter { it >= look.step }), columns = true,
        )
    }
}
