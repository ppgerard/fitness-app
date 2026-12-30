package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.data.WeightUnit
import java.time.Duration
import java.time.Instant

private const val KG_PER_LB = 0.45359237

/** To compare: the weight moved beside the body, in kg. A help is negative. */
private val LoggedSet.kilos get() = (weight ?: 0.0) * if (unit == WeightUnit.LB) KG_PER_LB else 1.0
private val LoggedSet.amount get() = reps ?: seconds ?: 0

/** As heavy and as long, or more. A few grams are the rounding of a unit. */
private fun LoggedSet.isAsGoodAs(other: LoggedSet) = kilos >= other.kilos - 0.01 && amount >= other.amount

/** The best sets: for each number of reps, or time, the heaviest one. A set that another one equals is left out. Fewest reps first. */
fun bests(sets: List<LoggedSet>): List<LoggedSet> = sets.filterIndexed { i, set ->
    sets.withIndex().none { (j, other) -> j != i && other.isAsGoodAs(set) && (j < i || !set.isAsGoodAs(other)) }
}.sortedBy { it.amount }

/** The best sets of [done] that no earlier set equals: never as many reps with as much weight. The first time of an exercise beats nothing. */
fun records(done: List<LoggedSet>, before: List<LoggedSet>): List<LoggedSet> =
    if (before.isEmpty()) emptyList() else bests(done.filter { set -> before.none { it.isAsGoodAs(set) } })

/** Above, the estimate is not reliable. */
const val MAX_REPS_TO_ESTIMATE = 10

/**
 * The weight that could be lifted once, in the unit of the set: Epley's formula, on the reps possible, which are those done
 * and those left (RIR). Sources and limits: docs/knowledge/strength-formulas.md. Null when it cannot be told.
 */
fun LoggedSet.oneRepMax(): Double? {
    val possible = (reps ?: return null) + (rir ?: 0)
    val lifted = weight?.takeIf { it > 0 } ?: return null
    return if (possible > MAX_REPS_TO_ESTIMATE) null else if (possible == 1) lifted else lifted * (1 + possible / 30.0)
}

/** A weight as it is shown in a unit: as it was typed in its own, else converted, to the tenth. */
fun shownWeight(weight: Double, from: WeightUnit, to: WeightUnit) = if (from == to) weight else Math.round(convert(weight, from, to) * 10) / 10.0

/** A weight from one unit to another. */
fun convert(weight: Double, from: WeightUnit, to: WeightUnit) = if (from == to) weight else if (to == WeightUnit.KG) weight * KG_PER_LB else weight / KG_PER_LB

/** After this time, a session was probably left open. */
val LONG_SESSION: Duration = Duration.ofHours(3)

fun Session.isLong(now: Instant) = now >= startedAt + LONG_SESSION

/** When a session finished at [now] ended: a session left open ended with its last set. */
fun Session.end(sets: List<LoggedSet>, now: Instant): Instant = if (isLong(now)) sets.maxOfOrNull { it.loggedAt } ?: now else now
