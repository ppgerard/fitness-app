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

/**
 * The sets of [done] that no earlier set equals: never as many reps with as much weight. Of these, only the ones no other
 * one equals. The first time of an exercise beats nothing.
 */
fun records(done: List<LoggedSet>, before: List<LoggedSet>): List<LoggedSet> {
    if (before.isEmpty()) return emptyList()
    val new = done.filter { set -> before.none { it.isAsGoodAs(set) } }
    return new.filterIndexed { i, set -> new.withIndex().none { (j, other) -> j != i && other.isAsGoodAs(set) && (j < i || !set.isAsGoodAs(other)) } }
}

/** After this time, a session was probably left open. */
val LONG_SESSION: Duration = Duration.ofHours(3)

fun Session.isLong(now: Instant) = now >= startedAt + LONG_SESSION

/** When a session finished at [now] ended: a session left open ended with its last set. */
fun Session.end(sets: List<LoggedSet>, now: Instant): Instant = if (isLong(now)) sets.maxOfOrNull { it.loggedAt } ?: now else now
