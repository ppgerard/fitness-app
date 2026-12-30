package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.count
import io.github.ppgerard.mevsme.dates
import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.GymDao
import io.github.ppgerard.mevsme.gym.PastSession
import io.github.ppgerard.mevsme.gym.Period
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.SetCount
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.gym.days
import io.github.ppgerard.mevsme.gym.formatWeight
import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.many
import io.github.ppgerard.mevsme.swim.swum
import io.github.ppgerard.mevsme.tr
import io.github.ppgerard.mevsme.ui.Block
import io.github.ppgerard.mevsme.ui.LocalToday
import io.github.ppgerard.mevsme.ui.Segments
import io.github.ppgerard.mevsme.ui.Slides
import io.github.ppgerard.mevsme.ui.Steps
import io.github.ppgerard.mevsme.ui.Total
import io.github.ppgerard.mevsme.ui.rememberSlides
import io.github.ppgerard.mevsme.ui.tints
import io.github.ppgerard.mevsme.watch.distance
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val DAY get() = dates("d MMM")
private val DAY_AND_YEAR get() = dates("d MMM yyyy")

/** What was done in a period, from the first session to today. A sport never done has no block. */
@Composable
fun Totals(gym: GymDao, past: List<PastSession>) {
    val counts by remember { gym.observeSetCounts() }.collectAsState(null)
    val read = rememberMuscles(gym)
    val today = LocalToday.current
    var period by rememberSaveable { mutableStateOf(Period.WEEK) }
    val first = remember(past) { past.minOf { it.session.day } }
    val all = counts ?: return
    val muscles = read ?: return
    val slides = rememberSlides(remember(period, first, today) { generateSequence(0) { it + 1 }.first { period.days(it, today).start <= first } + 1 }, period)

    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp, 0.dp, 16.dp, 24.dp), Arrangement.spacedBy(10.dp)) {
        Segments(Period.entries, period, { it.label }) { period = it }
        val days = period.days(slides.ago, today)
        Steps(name(period, slides.ago), "${days.start.format(if (days.start.year == days.endInclusive.year) DAY else DAY_AND_YEAR)} – ${days.endInclusive.format(DAY_AND_YEAR)}", tr("Before", "Avant"), tr("After", "Après"), slides)
        Slides(slides) { ago -> period.days(ago, today).let { shown -> PeriodTotals(past, all.filter { it.day in shown }, muscles, shown, if (period == Period.WEEK) null else maxOf(first, shown.start)) } }
    }
}

/** What the sessions of some [days] add up to. The averages per week start at a day, null for none: the weeks before the first session do not lower them. */
@Composable
private fun PeriodTotals(past: List<PastSession>, done: List<SetCount>, muscles: Map<Long, List<ExerciseMuscle>>, days: ClosedRange<LocalDate>, averageFrom: LocalDate?) {
    val weeks = averageFrom?.let { ((ChronoUnit.DAYS.between(it, days.endInclusive) + 1) / 7.0).coerceAtLeast(1.0) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val sessions = past.filter { it.session.day in days }
        val sports = past.map { it.session.sport }.toSet()
        if (Sport.GYM in sports) {
            val workouts = sessions.filter { it.session.sport == Sport.GYM }
            val time = workouts.fold(Duration.ZERO) { sum, it -> sum + Duration.between(it.session.startedAt, it.session.endedAt!!) }
            Totals(tr("Gym", "Musculation"), R.drawable.ic_workout, MaterialTheme.tints.gym, tr("Workout", "Séance"), workouts.size, time, tr("Sets", "Séries"), workouts.sumOf { it.sets }.toDouble(), { formatWeight(it) }, weeks)
        }
        if (Sport.RUN in sports) {
            val runs = sessions.mapNotNull { it.run }
            Totals(tr("Running", "Course"), R.drawable.ic_run, MaterialTheme.tints.run, tr("Run", "Course"), runs.size, Duration.ofSeconds(runs.sumOf { it.seconds }.toLong()), "Distance", runs.sumOf { it.metres }, ::distance, weeks)
        }
        if (Sport.SWIM in sports) {
            val swims = sessions.mapNotNull { it.swim }
            Totals(tr("Swimming", "Natation"), R.drawable.ic_swim, MaterialTheme.tints.swim, tr("Swim", "Nage"), swims.size, Duration.ofSeconds(swims.sumOf { it.seconds }.toLong()), "Distance", swims.sumOf { it.metres }, ::swum, weeks)
        }
        val sets = done.map { Planned(it.exerciseId, it.sets) }
        if (Sport.GYM in sports && sets.isNotEmpty()) BalanceBlock(sets, muscles, weeks)
        if (Sport.GYM in sports) MuscleBlock(sets, muscles, if (weeks == null) tr("Sets per muscle", "Séries par muscle") else tr("Sets per muscle, per week", "Séries par muscle, par semaine"), weeks = weeks)
    }
}

private fun name(period: Period, ago: Int) = when {
    period == Period.WEEK -> when (ago) { 0 -> tr("This week", "Cette semaine"); 1 -> tr("Last week", "Semaine dernière"); else -> tr("$ago weeks ago", "Il y a $ago semaines") }
    ago == 0 -> if (period.months == 1L) tr("Last month", "Dernier mois") else tr("Last ${period.months} months", "${period.months} derniers mois")
    else -> count((period.months * ago).toInt(), tr("month", "mois")).let { tr("$it before", "$it avant") }
}

/** What a period adds up to in one sport, and what it makes per week. */
@Composable
private fun Totals(sport: String, icon: Int, tint: Color, one: String, count: Int, time: Duration, what: String, sum: Double, text: (Double) -> String, weeks: Double?) = Block(sport, null, icon, tint) {
    Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(12.dp)) { Total(count(count, one).substringAfter(' '), "$count", 0.8f); Total(tr("Time", "Temps"), time.text(), 1.2f); Total(what, text(sum), 1.1f) }
    if (weeks != null) Text(
        tr("Per week: ", "Par semaine : ") + "${String.format(language.locale, "%.1f", count / weeks)} ${many(one.lowercase())}, ${Duration.ofSeconds((time.seconds / weeks).toLong()).text()}, ${text(Math.round(sum / weeks).toDouble())}${if (what == tr("Sets", "Séries")) tr(" sets", " séries") else ""}",
        Modifier.padding(top = 10.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
    )
}
