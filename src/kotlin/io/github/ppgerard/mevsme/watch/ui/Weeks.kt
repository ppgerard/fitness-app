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
import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.dates
import io.github.ppgerard.mevsme.gym.monday
import io.github.ppgerard.mevsme.gym.ui.text
import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.tr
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
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

private val DAY get() = dates("d MMM")
private val DAY_AND_YEAR get() = dates("d MMM yyyy")
private const val WEEKS = 12

/** The weeks since the first outing, this one included. */
private fun since(all: List<Outing>, today: LocalDate) = ChronoUnit.WEEKS.between(all.minOf { it.session.day }.monday, today.monday).toInt().coerceAtLeast(0) + 1

/** The distance of each day of a week, and their sum: this week, and those before with a slide. */
@Composable
fun WeekByWeek(look: Look, all: List<Outing>, today: LocalDate) {
    val weeks = remember(all, today) { weeks(all, today, since(all, today)) }
    val days = remember(all) { all.groupBy { it.session.day }.mapValues { (_, same) -> same.sumOf { it.metres } } }
    val slides = rememberSlides(weeks.size, today.monday)
    val ago = slides.ago
    Block(
        if (ago == 0) tr("This week", "Cette semaine") else if (ago == 1) tr("Last week", "Semaine dernière") else weeks[weeks.lastIndex - ago].monday.week(today), null, R.drawable.ic_calendar,
        end = { Row { Arrow(tr("Week before", "Semaine précédente"), true, slides.before); Arrow(tr("Week after", "Semaine suivante"), false, slides.after) } },
    ) {
        Slides(slides) { back -> WeekOf(look, weeks[weeks.lastIndex - back], weeks.getOrNull(weeks.lastIndex - back - 1), days, today, if (back == 0) tr("Last week", "Semaine dernière") else tr("The week before", "La semaine d'avant")) }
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
        Total(tr("Time", "Temps"), Duration.ofSeconds(week.seconds.toLong()).text(), 1.1f, MaterialTheme.typography.displaySmall)
    }
    Text(
        (if (week.count > 0) count(week.count, look.one) else if (today < week.monday.plusDays(7)) tr("No ${look.one} yet", "Pas encore de ${look.one}") else tr("No ${look.one}", "Aucune ${look.one}")) +
            if (before != null && before.count > 0) "${look.distance(before.metres)}, ${count(before.count, look.one)}.".let { tr(". $beforeName: $it", ". $beforeName : $it") } else ".",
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
                Text(day.dayOfWeek.getDisplayName(TextStyle.NARROW, language.locale), color = if (isToday) colors.onSurface else colors.onSurfaceVariant, fontWeight = if (isToday) FontWeight.Bold else null, textDecoration = if (isToday) TextDecoration.Underline else null, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** The distance of each week, [WEEKS] at a time: the last ones, and those before with a slide. They share one scale, so that they compare. */
@Composable
fun WeeksBlock(look: Look, all: List<Outing>, today: LocalDate) {
    val pages = remember(all, today) { (since(all, today) + WEEKS - 1) / WEEKS }
    val weeks = remember(all, today) { weeks(all, today, pages * WEEKS) }
    val scale = ticks(0.0, weeks.maxOf { it.metres }, WHOLE.filter { it >= look.step })
    val slides = rememberSlides(pages, today.monday)
    fun page(ago: Int) = weeks.subList(weeks.size - (ago + 1) * WEEKS, weeks.size - ago * WEEKS)
    val days = page(slides.ago).let { "${it.first().monday.format(DAY)} – ${it.last().monday.plusDays(6).format(DAY_AND_YEAR)}" }
    Block(
        tr("Distance per week", "Distance par semaine"), if (slides.ago == 0) tr("The last $WEEKS weeks", "Les $WEEKS dernières semaines") else days, R.drawable.ic_bars,
        end = { Row { Arrow(tr("$WEEKS weeks before", "$WEEKS semaines avant"), true, slides.before); Arrow(tr("$WEEKS weeks after", "$WEEKS semaines après"), false, slides.after) } },
    ) { Slides(slides) { ago -> WeekColumns(look, page(ago), (weeks.find { it.count > 0 } ?: weeks.first()).monday, scale, isLast = ago == 0) } }
}

@Composable
private fun WeekColumns(look: Look, weeks: List<Week>, first: LocalDate, scale: List<Double>, isLast: Boolean) {
    // The average leaves out the weeks before the first outing, and this one, which is not over.
    val over = weeks.filter { it.monday >= first }.let { if (isLast && it.size > 1) it.dropLast(1) else it }
    val average = over.sumOf { it.metres } / over.size
    LineChart(
        weeks.mapIndexed { i, week -> i.toDouble() to week.metres }, look.distance,
        { weeks[it.toInt()].let { week -> "${count(week.count, look.one)}, ${week.monday.format(DAY)} – ${week.monday.plusDays(6).format(DAY)}" } },
        weeks.mapIndexed { i, week -> i.toDouble() to week.monday.format(DAY) }.filterIndexed { i, _ -> i % 4 == 3 }, Modifier.padding(top = 12.dp),
        listOf(if (isLast) Stat(tr("This week", "Cette semaine"), look.distance(weeks.last().metres)) else Stat("Total", look.distance(weeks.sumOf { it.metres })), Stat(tr("Average", "Moyenne"), look.distance(average), isLine = true), Stat(tr("Most", "Maximum"), look.distance(weeks.maxOf { it.metres }))),
        average, axis = { look.short(it).removeSuffix(".0").removeSuffix(",0") }, scale = scale, columns = true,
    )
}
