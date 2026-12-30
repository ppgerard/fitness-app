package io.github.ppgerard.mevsme.gym

import io.github.ppgerard.mevsme.gym.ui.group
import io.github.ppgerard.mevsme.gym.ui.label
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WeeksTest {
    @Test fun `a set counts 1 for a primary muscle and a half for a secondary one`() {
        val muscles = mapOf(
            1L to listOf(ExerciseMuscle(1, Muscle.CHEST, true), ExerciseMuscle(1, Muscle.TRICEPS, false), ExerciseMuscle(1, Muscle.FRONT_DELTS, false)),
            2L to listOf(ExerciseMuscle(2, Muscle.TRICEPS, true)),
        )
        // 5 sets of press in two workouts, 3 of triceps; an exercise without muscles counts for none
        val done = listOf(Planned(1, 3), Planned(1, 2), Planned(2, 3), Planned(3, 4))
        assertEquals(mapOf(Muscle.CHEST to 5.0, Muscle.TRICEPS to 5.5, Muscle.FRONT_DELTS to 2.5), setsPer(done, muscles) { it })
        assertEquals("Once in a group, for its best muscle", mapOf("Chest" to 5.0, "Arms" to 5.5, "Shoulders" to 2.5), setsPer(done, muscles) { it.group.label })
        val pull = mapOf(4L to listOf(ExerciseMuscle(4, Muscle.LATS, true), ExerciseMuscle(4, Muscle.UPPER_BACK, true), ExerciseMuscle(4, Muscle.TRAPS, false)))
        assertEquals(mapOf("Back" to 4.0), setsPer(listOf(Planned(4, 4)), pull) { it.group.label })
    }

    @Test fun `a week goes from Monday to Sunday, over a new year too`() {
        val monday = LocalDate.of(2026, 12, 28)
        (0L..6).forEach { assertEquals(monday, monday.plusDays(it).monday) }
        assertEquals(monday.plusDays(7), monday.plusDays(7).monday)
    }
}
