package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.tr
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** The logged sets of an exercise in a finished workout. */
data class SetCount(val day: LocalDate, val exerciseId: Long, val sets: Int)

/** A week starts on Monday, and is named by it. */
val LocalDate.monday: LocalDate get() = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** How long the totals of the history go back. */
enum class Period(val months: Long) {
    WEEK(0), MONTH(1), QUARTER(3), HALF(6), YEAR(12);
    val label get() = if (this == WEEK) tr("Week", "Semaine") else tr("$months mo", "$months mois")
}

/** A week from Monday to Sunday, or the months that end [today]; then the ones [ago] times before. */
fun Period.days(ago: Int, today: LocalDate): ClosedRange<LocalDate> =
    if (this == Period.WEEK) today.monday.minusWeeks(ago.toLong()).let { it..it.plusDays(6) }
    else today.minusMonths(months * (ago + 1)).plusDays(1)..today.minusMonths(months * ago)

/**
 * The sets, done or planned, of each [part] of the body: a muscle, or a group of them. A set counts 1 when a primary muscle of its exercise
 * is there, else 0.5 for a secondary one. It counts once in a group, however many of its muscles work.
 */
fun <T> setsPer(sets: List<Planned>, muscles: Map<Long, List<ExerciseMuscle>>, part: (Muscle) -> T): Map<T, Double> =
    sets.flatMap { planned -> muscles[planned.exerciseId].orEmpty().groupBy { part(it.muscle) }.map { (part, worked) -> part to planned.sets * if (worked.any { it.isPrimary }) 1.0 else 0.5 } }
        .groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
