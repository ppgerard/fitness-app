package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.language
import io.github.ppgerard.mevsme.tr
import java.time.Instant
import kotlin.math.abs

data class SetRef(val sessionExerciseId: Long, val number: Int)

/** What is typed for a set, as text. An empty field takes last time's value, shown in grey in it; the RIR never does. */
data class SetInput(val weight: String = "", val amount: String = "", val rir: String = "")

enum class Field { WEIGHT, AMOUNT, RIR }

/** What the fields of a set hold once it is logged. The sign of a weight is written above the column. */
fun LoggedSet.input(unit: WeightUnit) = SetInput(weight?.let { formatWeight(abs(shownWeight(it, this.unit!!, unit))) }.orEmpty(), (reps ?: seconds).toString(), rir?.toString().orEmpty())

/** The set to log, or the first field to fill. */
class Entry(val set: LoggedSet?, val missing: Field?)

/** Reads the fields. [last] is last time's set, [stored] the one that is corrected. [assisted]: the weight typed is a help, stored as negative. */
fun entry(ref: SetRef, kind: ExerciseKind, unit: WeightUnit, input: SetInput, last: LoggedSet?, assisted: Boolean, now: Instant, stored: LoggedSet? = null): Entry {
    // A weight typed in another unit was rounded to be shown: left as it is, it stays the one that was typed.
    val kept = stored?.takeIf { it.weight != null && it.unit != unit && it.input(unit).weight == input.weight }
    // The field shows a weight without its sign: the sign is the one written above the column. Last time's weight is
    // not proposed from another unit: no plates make 132.3 lb.
    val shown = kept?.weight?.let(::abs) ?: if (input.weight.isBlank()) last?.weight?.takeIf { last.unit == unit }?.let(::abs) else parseWeight(input.weight)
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
            ref.sessionExerciseId, ref.number, weight.takeUnless { noWeight }, (kept?.unit ?: unit).takeUnless { noWeight },
            reps = amount.takeUnless { timed }, seconds = amount.takeIf { timed }, rir = rir, loggedAt = now,
        ),
        null,
    )
}

/** Reads a weight typed with a point or a comma. */
fun parseWeight(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }

/** 60.0 is "60", 22.5 is "22.5". */
fun formatWeight(weight: Double): String = String.format(language.locale, "%.2f", weight).trimEnd('0').trimEnd('.', ',')

/** "72.4 kg", for a curve: a weight that was computed is not told to the gram. */
fun roughWeight(weight: Double, unit: WeightUnit): String = String.format(language.locale, "%.1f", weight).removeSuffix(".0").removeSuffix(",0") + " " + unit.name.lowercase()

/** "60 kg × 8", "45 s"; with bodyweight "12", "+10 kg × 6", "-20 kg × 6". Under a column that tells the unit, it is not [named]. */
fun LoggedSet.short(unit: WeightUnit, load: Load, named: Boolean = true): String {
    val weight = weight?.let { signed(unit, load) + if (named) " ${unit.name.lowercase()}" else "" }
    val amount = reps?.toString() ?: "$seconds s"
    return listOfNotNull(weight, amount).joinToString(" × ")
}

/** "60 kg"; with bodyweight "+10 kg", "-20 kg", "Bodyweight". */
fun LoggedSet.load(unit: WeightUnit, load: Load): String = if (weight == null) tr("Bodyweight", "Poids du corps") else "${signed(unit, load)} ${unit.name.lowercase()}"

private fun LoggedSet.signed(unit: WeightUnit, load: Load) = (if (load == Load.BODYWEIGHT && weight!! > 0) "+" else "") + formatWeight(shownWeight(weight!!, this.unit!!, unit))
