package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.data.WeightUnit
import java.time.Instant
import java.util.Locale
import kotlin.math.abs

data class SetRef(val sessionExerciseId: Long, val number: Int)

/**
 * The set to propose after the last one logged. In a superset: the next exercise that still has a set to do, so the
 * exercises alternate, also when their numbers of sets differ. Then the next block, and at the end what was skipped.
 */
fun nextSet(exercises: List<SessionExercise>, logged: Collection<LoggedSet>): SetRef? {
    val done = logged.groupBy({ it.sessionExerciseId }, { it.number })
    fun missing(e: SessionExercise): SetRef? = (1..e.plannedSets).firstOrNull { it !in done[e.id].orEmpty() }?.let { SetRef(e.id, it) }
    val blocks = exercises.groupBy { it.block }.toSortedMap().values.map { block -> block.sortedBy { it.place } }
    val last = logged.maxByOrNull { it.loggedAt }?.sessionExerciseId
    val current = blocks.indexOfFirst { block -> block.any { it.id == last } }
    if (current >= 0) {
        val block = blocks[current]
        val place = block.indexOfFirst { it.id == last }
        (block.drop(place + 1) + block.take(place + 1)).firstNotNullOfOrNull(::missing)?.let { return it }
    }
    return (blocks.drop(current + 1) + blocks.take(current + 1)).firstNotNullOfOrNull { block -> block.mapNotNull(::missing).minByOrNull { it.number } }
}

/** What is typed for a set, as text. An empty field takes last time's value, shown in grey in it; the RIR never does. */
data class SetInput(val weight: String = "", val amount: String = "", val rir: String = "")

enum class Field { WEIGHT, AMOUNT, RIR }

/** The set to log, or the first field to fill. [assisted]: the weight typed is a help, stored as negative. */
class Entry(val set: LoggedSet?, val missing: Field?)

fun entry(ref: SetRef, kind: ExerciseKind, unit: WeightUnit, input: SetInput, last: LoggedSet?, assisted: Boolean, now: Instant): Entry {
    // The field shows a weight without its sign: the sign is the one written above the column.
    val shown = if (input.weight.isBlank()) last?.weight?.takeIf { last.unit == unit }?.let(::abs) else parseWeight(input.weight)
    val weight = shown?.let { if (assisted) -it else it }
    val amount = if (input.amount.isBlank()) last?.let { it.reps ?: it.seconds } else input.amount.trim().toIntOrNull()
    val rir = input.rir.trim().toIntOrNull()
    val timed = kind == ExerciseKind.TIMED
    val missing = when {
        weight == null && (kind == ExerciseKind.WEIGHT || input.weight.isNotBlank()) -> Field.WEIGHT
        amount == null || amount < 1 -> Field.AMOUNT
        rir == null && input.rir.isNotBlank() -> Field.RIR
        else -> null
    }
    if (missing != null) return Entry(null, missing)
    val noWeight = weight == null || (weight == 0.0 && kind != ExerciseKind.WEIGHT)
    return Entry(
        LoggedSet(
            ref.sessionExerciseId, ref.number, weight.takeUnless { noWeight }, unit.takeUnless { noWeight },
            reps = amount.takeUnless { timed }, seconds = amount.takeIf { timed }, rir = rir, loggedAt = now,
        ),
        null,
    )
}

/** Reads a weight typed with a point or a comma. */
fun parseWeight(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }

/** 60.0 is "60", 22.5 is "22.5". */
fun formatWeight(weight: Double): String = String.format(Locale.ROOT, "%.2f", weight).trimEnd('0').trimEnd('.')

/** "60 × 8", "-20 × 6", "12" for bodyweight reps, "45 s". The unit is told when it is not [unit]. */
fun LoggedSet.short(unit: WeightUnit): String {
    val load = weight?.let { formatWeight(it) + if (this.unit != unit) " ${this.unit!!.name.lowercase()}" else "" }
    val amount = reps?.toString() ?: "$seconds s"
    return listOfNotNull(load, amount).joinToString(" × ")
}
