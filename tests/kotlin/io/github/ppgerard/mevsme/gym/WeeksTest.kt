package io.github.ppgerard.mevsme.gym

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WeeksTest {
    @Test fun `a set counts 1 for a primary muscle and a half for a secondary one`() {
        val monday = LocalDate.of(2027, 1, 4)
        val muscles = mapOf(
            1L to listOf(ExerciseMuscle(1, Muscle.CHEST, true), ExerciseMuscle(1, Muscle.TRICEPS, false), ExerciseMuscle(1, Muscle.FRONT_DELTS, false)),
            2L to listOf(ExerciseMuscle(2, Muscle.TRICEPS, true)),
        )
        // 5 sets of press on two days, 3 of triceps; an exercise without muscles counts for none
        val done = listOf(SetCount(monday, 1, 3), SetCount(monday.plusDays(3), 1, 2), SetCount(monday, 2, 3), SetCount(monday, 3, 4))
        assertEquals(mapOf(Muscle.CHEST to 5.0, Muscle.TRICEPS to 5.5, Muscle.FRONT_DELTS to 2.5), setsPerMuscle(done, muscles))
    }

    @Test fun `a week goes from Monday to Sunday, over a new year too`() {
        val monday = LocalDate.of(2026, 12, 28)
        (0L..6).forEach { assertEquals(monday, monday.plusDays(it).monday) }
        assertEquals(monday.plusDays(7), monday.plusDays(7).monday)
    }
}
