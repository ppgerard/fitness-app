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
import io.github.ppgerard.mevsme.gym.monday
import io.github.ppgerard.mevsme.gym.ui.count
import io.github.ppgerard.mevsme.gym.ui.text
import io.github.ppgerard.mevsme.ui.Arrow
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LineChart
import io.github.ppgerard.mevsme.ui.OneLine
import io.github.ppgerard.mevsme.ui.Slides
import io.github.ppgerard.mevsme.ui.Stat
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.WHOLE
import io.github.ppgerard.mevsme.ui.rememberSlides
import io.github.ppgerard.mevsme.ui.ticks
import io.github.ppgerard.mevsme.watch.Outing
import io.github.ppgerard.mevsme.watch.Week
import io.github.ppgerard.mevsme.watch.weeks
import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private val DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val DAY_AND_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private const val WEEKS = 12

/** The distance of each day of a week, and their sum: this week, and those before with a slide. */
@Composable
fun WeekByWeek(look: Look, all: List<Outing>, today: LocalDate) {
    val weeks = remember(all, today) { weeks(all, today, ChronoUnit.WEEKS.between(all.minOf { it.session.day }.monday, today.monday).toInt().coerceAtLeast(0) + 1) }
    val days = remember(all) { all.groupBy { it.session.day }.mapValues { (_, same) -> same.sumOf { it.metres } } }
    val slides = rememberSlides(weeks.size, today.monday)
    val ago = slides.ago
    Block(
        if (ago == 0) "This week" else if (ago == 1) "Last week" else weeks[weeks.lastIndex - ago].monday.week(today), null, R.drawable.ic_calendar,
        end = { Row { Arrow("Week before", true, slides.before); Arrow("Week after", false, slides.after) } },
    ) {
        Slides(slides) { back -> WeekOf(look, weeks[weeks.lastIndex - back], weeks.getOrNull(weeks.lastIndex - back - 1), days, today, if (back == 0) "Last week" else "The week before") }
    }
}

/** "7 – 13 Dec", with the year when it is not this one. */
private fun LocalDate.week(today: LocalDate): String {
    val end = plusDays(6)
    return (if (month == end.month) "$dayOfMonth" else format(DAY)) + " – " + end.format(if (end.year == today.year) DAY else DAY_AND_YEAR)
}

@Composable
private fun WeekOf(look: Look, week: Week, before: Week?, metres: Map<LocalDate, Double>, today: LocalDate, beforeName: String) = Column {
    val days = (0L..6).map { week.monday.plusDays(it) }
    val most = days.maxOf { metres[it] ?: 0.0 }
    val colors = MaterialTheme.colorScheme
    Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp)) {
        Total("Distance", look.distance(week.metres), 1.1f, MaterialTheme.typography.displaySmall)
        Total("Time", Duration.ofSeconds(week.seconds.toLong()).text(), 1.1f, MaterialTheme.typography.displaySmall)
    }
    Text(
        (if (week.count > 0) count(week.count, look.one) else if (today < week.monday.plusDays(7)) "No ${look.one} yet" else "No ${look.one}") +
            if (before != null && before.count > 0) ". $beforeName: ${look.distance(before.metres)}, ${count(before.count, look.one)}." else ".",
        Modifier.padding(top = 6.dp), colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
    )
    // As high for each week: what is below does not move with a slide.
    Row(Modifier.fillMaxWidth().padding(top = 12.dp).height(98.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(6.dp), Alignment.Bottom) {
        days.forEach { day ->
            val done = metres[day] ?: 0.0
            val isToday = day == today
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                if (done > 0) OneLine(look.short(done), style = MaterialTheme.typography.labelMedium)
                Box(Modifier.padding(vertical = 3.dp).fillMaxWidth().height(if (done > 0) maxOf(6.dp, 52.dp * (done / most).toFloat()) else 4.dp).background(if (done > 0) colors.primary else colors.surfaceContainerHighest, RoundedCornerShape(6.dp)))
                Text(day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH), color = if (isToday) colors.onSurface else colors.onSurfaceVariant, fontWeight = if (isToday) FontWeight.Bold else null, textDecoration = if (isToday) TextDecoration.Underline else null, style = MaterialTheme.typography.labelMedium)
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
