package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.data.WeightUnit
import java.time.Instant
import java.util.Locale
import kotlin.math.abs

data class SetRef(val sessionExerciseId: Long, val number: Int)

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
    val timed = kind.count == Count.TIME
    val missing = when {
        weight == null && (kind.load == Load.WEIGHT || input.weight.isNotBlank()) -> Field.WEIGHT
        amount == null || amount < 1 -> Field.AMOUNT
        rir == null && input.rir.isNotBlank() -> Field.RIR
        else -> null
    }
    if (missing != null) return Entry(null, missing)
    val noWeight = weight == null || (weight == 0.0 && kind.load == Load.BODYWEIGHT)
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

/** "72.4 kg", for a curve: a weight that was computed is not told to the gram. */
fun roughWeight(weight: Double, unit: WeightUnit): String = String.format(Locale.ROOT, "%.1f", weight).removeSuffix(".0") + " " + unit.name.lowercase()

/** "60 × 8", "45 s"; with bodyweight "12", "+10 × 6", "-20 × 6". The unit is told when it is not [unit]. */
fun LoggedSet.short(unit: WeightUnit?, load: Load): String {
    val weight = weight?.let { signed(load) + if (this.unit != unit) " ${this.unit!!.name.lowercase()}" else "" }
    val amount = reps?.toString() ?: "$seconds s"
    return listOfNotNull(weight, amount).joinToString(" × ")
}

/** "60 kg"; with bodyweight "+10 kg", "-20 kg", "Bodyweight". */
fun LoggedSet.load(load: Load): String = if (weight == null) "Bodyweight" else "${signed(load)} ${unit!!.name.lowercase()}"

private fun LoggedSet.signed(load: Load) = (if (load == Load.BODYWEIGHT && weight!! > 0) "+" else "") + formatWeight(weight!!)
