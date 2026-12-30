package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.data.WeightUnit.KG
import io.github.ppgerard.mevsme.data.WeightUnit.LB
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoggingTest {
    private val now = Instant.ofEpochMilli(1000)
    private val ref = SetRef(1, 1)

    private fun set(exercise: Long, number: Int) = LoggedSet(exercise, number, 60.0, KG, reps = 8, loggedAt = now)
    private fun log(kind: ExerciseKind, input: SetInput, last: LoggedSet? = null, assisted: Boolean = false) = entry(ref, kind, KG, input, last, assisted, now)

    @Test fun `what is typed becomes a set, with a point or a comma`() {
        assertEquals(LoggedSet(1, 1, 22.5, KG, reps = 8, rir = 2, loggedAt = now), log(ExerciseKind.WEIGHT, SetInput("22,5", "8", "2")).set)
        assertEquals(LoggedSet(1, 1, reps = 12, loggedAt = now), log(ExerciseKind.BODYWEIGHT, SetInput("", "12")).set)
        assertEquals("0 is no added weight", LoggedSet(1, 1, reps = 12, loggedAt = now), log(ExerciseKind.BODYWEIGHT, SetInput("0", "12")).set)
        assertEquals(LoggedSet(1, 1, -20.0, KG, reps = 6, loggedAt = now), log(ExerciseKind.BODYWEIGHT, SetInput("20", "6"), assisted = true).set)
        assertEquals(LoggedSet(1, 1, seconds = 45, loggedAt = now), log(ExerciseKind.TIMED, SetInput("", "45")).set)
        assertEquals(LoggedSet(1, 1, 30.0, KG, seconds = 45, loggedAt = now), log(ExerciseKind.WEIGHT_TIMED, SetInput("30", "45")).set)
        assertEquals("A carry needs its weight", Field.WEIGHT, log(ExerciseKind.WEIGHT_TIMED, SetInput("", "45")).missing)
        assertEquals("A helped hold", LoggedSet(1, 1, -20.0, KG, seconds = 45, loggedAt = now), log(ExerciseKind.TIMED, SetInput("20", "45"), assisted = true).set)
        assertEquals("An empty bar", 0.0, log(ExerciseKind.WEIGHT, SetInput("0", "8")).set!!.weight!!, 0.0)
    }

    @Test fun `empty fields take last time's values as shown, but never the RIR`() {
        val last = LoggedSet(9, 1, 60.0, KG, reps = 8, rir = 1, loggedAt = now)
        assertEquals(LoggedSet(1, 1, 60.0, KG, reps = 8, loggedAt = now), log(ExerciseKind.WEIGHT, SetInput(), last).set)
        assertEquals(LoggedSet(1, 1, 62.5, KG, reps = 8, rir = 0, loggedAt = now), log(ExerciseKind.WEIGHT, SetInput("62.5", "", "0"), last).set)
        assertEquals("The weight in the other unit is not taken", Field.WEIGHT, log(ExerciseKind.WEIGHT, SetInput(), last.copy(unit = LB)).missing)
        val helped = last.copy(weight = -20.0)
        assertEquals(-20.0, log(ExerciseKind.BODYWEIGHT, SetInput(), helped, assisted = true).set!!.weight!!, 0.0)
        assertEquals("The sign is the one of the column", 20.0, log(ExerciseKind.BODYWEIGHT, SetInput(), helped, assisted = false).set!!.weight!!, 0.0)
    }

    @Test fun `nothing is logged while a value is missing or unreadable`() {
        val cases = mapOf(
            SetInput() to Field.WEIGHT, SetInput("60") to Field.AMOUNT, SetInput("", "8") to Field.WEIGHT, SetInput("6.0.0", "8") to Field.WEIGHT,
            SetInput("60", "0") to Field.AMOUNT, SetInput("60", "8.5") to Field.AMOUNT, SetInput("60", "8", ",") to Field.RIR,
        )
        cases.forEach { (input, field) ->
            val entry = log(ExerciseKind.WEIGHT, input)
            assertEquals("$input", field, entry.missing)
            assertNull("$input", entry.set)
        }
    }

    @Test fun `every set that can be typed is accepted by the database`() {
        val inputs = listOf("", "0", "20", "x").flatMap { w -> listOf("", "0", "5").flatMap { a -> listOf("", "0", "3").map { r -> SetInput(w, a, r) } } }
        for (kind in ExerciseKind.entries) for (assisted in listOf(false, true)) for (input in inputs) {
            if (assisted && kind.load == Load.WEIGHT) continue // the screen only offers a help on bodyweight exercises
            log(kind, input, assisted = assisted).set?.let { assertNull("$kind $input", it.problem(kind)) }
        }
    }

    @Test fun `a set is told in the other unit, and what was typed is not lost`() {
        val kilos = set(1, 1)
        assertEquals("132.3 lb × 8", kilos.short(LB, Load.WEIGHT))
        assertEquals("132.3 lb", kilos.load(LB, Load.WEIGHT))
        assertEquals("-44.1 lb × 8", kilos.copy(weight = -20.0).short(LB, Load.BODYWEIGHT))
        assertEquals("61.2 kg × 8", kilos.copy(weight = 135.0, unit = LB).short(KG, Load.WEIGHT))
        assertEquals("No weight, no unit", "8", kilos.copy(weight = null, unit = null).short(LB, Load.BODYWEIGHT))

        // Corrected on a screen in lb: 60 kg shows as 132.3.
        fun correct(stored: LoggedSet, input: SetInput, assisted: Boolean = false) = entry(ref, if (stored.weight!! < 0) ExerciseKind.BODYWEIGHT else ExerciseKind.WEIGHT, LB, input, null, assisted, now, stored).set
        assertEquals(SetInput("132.3", "8"), kilos.input(LB))
        assertEquals("The weight was not touched", kilos.copy(reps = 9), correct(kilos, SetInput("132.3", "9")))
        assertEquals(kilos.copy(weight = 135.0, unit = LB), correct(kilos, SetInput("135", "8")))
        val helped = kilos.copy(weight = -20.0)
        assertEquals("A help stays one", helped.copy(reps = 9), correct(helped, SetInput("44.1", "9"), assisted = true))
    }

    @Test fun `a set is told in short`() {
        assertEquals(listOf("60 kg × 8", "60 × 8", "22.5 kg × 8"), listOf(set(1, 1).short(KG, Load.WEIGHT), set(1, 1).short(KG, Load.WEIGHT, named = false), set(1, 1).copy(weight = 22.5).short(KG, Load.WEIGHT)))
        val body = LoggedSet(1, 1, reps = 6, loggedAt = now)
        assertEquals(listOf("6", "+10 kg × 6", "-20 kg × 6"), listOf(null, 10.0, -20.0).map { body.copy(weight = it, unit = it?.let { KG }).short(KG, Load.BODYWEIGHT) })
        val timed = LoggedSet(1, 1, seconds = 45, loggedAt = now)
        assertEquals(listOf("45 s", "+10 kg × 45 s"), listOf(timed, timed.copy(weight = 10.0, unit = KG)).map { it.short(KG, Load.BODYWEIGHT) })
        assertEquals("30 kg × 45 s", timed.copy(weight = 30.0, unit = KG).short(KG, Load.WEIGHT))
        assertEquals(listOf("100", "102.25", "0"), listOf(100.0, 102.25, 0.0).map(::formatWeight))
    }
}
