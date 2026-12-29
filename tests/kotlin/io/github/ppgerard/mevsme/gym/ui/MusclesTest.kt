package io.github.ppgerard.mevsme.gym.ui

import io.github.ppgerard.mevsme.gym.ExerciseMuscle
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.gym.Muscle.*
import org.junit.Assert.assertEquals
import org.junit.Test

class MusclesTest {
    @Test fun `the main group of an exercise is the one of its primary muscles`() {
        fun group(primary: List<Muscle>, vararg secondary: Muscle) = mainGroup(primary.map { ExerciseMuscle(1, it, true) } + secondary.map { ExerciseMuscle(1, it, false) })?.label
        assertEquals("Legs", group(listOf(CALVES)))
        assertEquals("Chest", group(listOf(TRICEPS, CHEST), FRONT_DELTS))
        assertEquals("The most primary muscles", "Back", group(listOf(BICEPS, LATS, UPPER_BACK)))
        assertEquals("Without a primary muscle, all are shown", null, group(emptyList(), CHEST))
    }
}
