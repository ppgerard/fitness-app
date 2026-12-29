package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.data.WeightUnit.KG
import io.github.ppgerard.mevsme.data.WeightUnit.LB
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class LoggingTest {
    private val now = Instant.ofEpochMilli(1000)
    private val ref = SetRef(1, 1)

    private fun set(exercise: Long, number: Int, at: Long = 0) = LoggedSet(exercise, number, 60.0, KG, reps = 8, loggedAt = Instant.ofEpochMilli(at))
    private fun exercise(id: Long, block: Int, place: Int, sets: Int) = SessionExercise(id, 1, id, block, place, sets)

    /** Logs what is proposed until nothing is left: exercise and set number, in order. */
    private fun follow(exercises: List<SessionExercise>, start: List<LoggedSet> = emptyList()): String {
        val logged = start.toMutableList()
        val order = mutableListOf<String>()
        while (true) {
            val next = nextSet(exercises, logged) ?: return order.joinToString(" ")
            order += "${next.sessionExerciseId}.${next.number}"
            logged += set(next.sessionExerciseId, next.number, logged.size + 100L)
        }
    }

    @Test fun `a superset alternates, also with unequal numbers of sets, then the next block comes`() {
        val session = listOf(exercise(1, 0, 0, 3), exercise(2, 0, 1, 2), exercise(3, 1, 0, 2))
        assertEquals("1.1 2.1 1.2 2.2 1.3 3.1 3.2", follow(session))
        assertEquals("Started by the second exercise", "1.1 2.2 1.2 1.3 3.1 3.2", follow(session, listOf(set(2, 1))))
        assertEquals("Started by the last block, then back to what was skipped", "3.2 1.1 2.1 1.2 2.2 1.3", follow(session, listOf(set(3, 1))))
        assertEquals("Set 2 was logged first", "1.1 1.3", follow(listOf(exercise(1, 0, 0, 3)), listOf(set(1, 2))))
        assertNull(nextSet(emptyList(), emptyList()))
    }

    private fun log(kind: ExerciseKind, input: SetInput, last: LoggedSet? = null, assisted: Boolean = false) = entry(ref, kind, KG, input, last, assisted, now)

    @Test fun `what is typed becomes a set, with a point or a comma`() {
        assertEquals(LoggedSet(1, 1, 22.5, KG, reps = 8, rir = 2, loggedAt = now), log(ExerciseKind.WEIGHT, SetInput("22,5", "8", "2")).set)
        assertEquals(LoggedSet(1, 1, reps = 12, loggedAt = now), log(ExerciseKind.BODYWEIGHT, SetInput("", "12")).set)
        assertEquals("0 is no added weight", LoggedSet(1, 1, reps = 12, loggedAt = now), log(ExerciseKind.BODYWEIGHT, SetInput("0", "12")).set)
        assertEquals(LoggedSet(1, 1, -20.0, KG, reps = 6, loggedAt = now), log(ExerciseKind.BODYWEIGHT, SetInput("20", "6"), assisted = true).set)
        assertEquals(LoggedSet(1, 1, seconds = 45, loggedAt = now), log(ExerciseKind.TIMED, SetInput("", "45")).set)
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
            if (assisted && kind != ExerciseKind.BODYWEIGHT) continue // the screen only offers a help on bodyweight exercises
            log(kind, input, assisted = assisted).set?.let { assertNull("$kind $input", it.problem(kind)) }
        }
    }

    @Test fun `a set is told in short`() {
        assertEquals(listOf("60 × 8", "60 kg × 8", "22.5 × 8"), listOf(set(1, 1).short(KG), set(1, 1).short(LB), set(1, 1).copy(weight = 22.5).short(KG)))
        assertEquals("-20 × 6", LoggedSet(1, 1, -20.0, KG, reps = 6, loggedAt = now).short(KG))
        assertEquals(listOf("12", "45 s"), listOf(LoggedSet(1, 1, reps = 12, loggedAt = now), LoggedSet(1, 1, seconds = 45, loggedAt = now)).map { it.short(KG) })
        assertEquals(listOf("100", "102.25", "0"), listOf(100.0, 102.25, 0.0).map(::formatWeight))
    }
}
