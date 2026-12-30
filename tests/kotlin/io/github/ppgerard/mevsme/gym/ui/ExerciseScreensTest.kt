package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.gym.Count
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.gym.LoggedSet
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.Routine
import io.github.ppgerard.mevsme.gym.RoutineWorkout
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseScreensTest : ScreenTest() {
    @Before fun openExercises() {
        tap("Exercises")
        waitFor("Bench press")
    }

    /** Waits until the edit screen is closed: its name field also holds the name looked for in the list. */
    private fun saveAndLeave() { tap("Save"); waitGone("Save") }
    /** From the page of the exercise to the list. */
    private fun leave() { tapIcon("Back"); waitFor("Exercises") }
    private fun edit(name: String) { tap(name); tap("Edit"); waitFor("Edit exercise") }
    private fun tapMuscle(name: String) { button(name).performScrollTo().performClick() }

    @Test fun `an exercise is added, then found by its muscle`() {
        tapIcon("New exercise")
        waitFor("New exercise")
        tap("Save")
        waitFor("Give it a name")
        nameField().performTextInput(" bench PRESS ")
        tap("Save")
        waitFor("Another exercise has this name")
        nameField().performTextReplacement("Leg curl")
        tapMuscle("Hamstrings")
        repeat(2) { tapMuscle("Calves") }
        repeat(3) { tapMuscle("Abs") } // the third tap removes it
        saveAndLeave()

        waitFor("Leg curl")
        screen.onNodeWithText("Hamstrings + calves").assertIsDisplayed()
        screen.onNode(hasSetTextAction()).performTextInput("HAMSTR")
        waitGone("Bench press")
        screen.onNodeWithText("Leg curl").assertIsDisplayed()
        tapIcon("Clear")
        waitFor("Bench press")
        tap("Back")
        waitGone("Bench press")
        screen.onNodeWithText("Cable row").assertIsDisplayed()
    }

    @Test fun `an exercise is edited, and a muscle is never primary and secondary`() {
        tap("Bench press")
        waitFor("Bench press")
        listOf("Chest", "Triceps", "Weight", "Reps", "Auto").forEach { screen.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
        assertEquals("Locked", 0, screen.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        button("History").performScrollTo().performClick()
        waitFor("Not done yet")
        tapIcon("Back")
        tap("Edit")
        waitFor("Edit exercise")
        nameField().performTextReplacement("Flat bench press")
        repeat(2) { tapMuscle("Triceps") } // secondary, none, primary
        saveAndLeave()
        waitFor("Chest, Triceps") // its page
        leave()

        waitFor("Flat bench press")
        screen.onNodeWithText("Chest, triceps").assertIsDisplayed()
        assertEquals(2, runBlocking { gym.exercises() }.size)
    }

    @Test fun `the load and the count are two choices, fixed once a set is logged`() {
        fun choose(text: String) { button(text).performScrollTo().performClick(); waitChosen(text) }
        tapIcon("New exercise")
        waitChosen("Weight")
        waitChosen("Reps")
        nameField().performTextInput("Farmer's walk")
        choose("Time")
        waitChosen("Weight") // the other choice stays
        saveAndLeave()
        waitFor("Farmer's walk")
        screen.onNodeWithText("Time").assertIsDisplayed()
        val walk = runBlocking { gym.exerciseNamed("Farmer's walk")!! }
        assertEquals(Load.WEIGHT to Count.TIME, walk.kind.load to walk.kind.count)

        edit("Farmer's walk")
        choose("Bodyweight")
        saveAndLeave()
        leave()
        waitFor("Bodyweight\nTime")

        runBlocking {
            val workout = gym.addWorkout(gym.addRoutine("Routine"), "Upper").also { gym.setPlan(it, listOf(listOf(Planned(walk.id, 1)))) }
            val session = gym.startSession(workout, Instant.now(), ZoneId.systemDefault())
            gym.logSet(LoggedSet(gym.sessionExercises(session).single().id, 1, seconds = 45, loggedAt = Instant.now()))
        }
        edit("Farmer's walk")
        assertEquals("Both choices say so", 2, screen.onAllNodesWithText("Fixed, because sets are logged.").fetchSemanticsNodes().size)
        listOf("Weight", "Reps").forEach { button(it).assertIsNotEnabled() }
    }

    @Test fun `an exercise is deleted, but not when a routine uses it`() {
        runBlocking {
            val routine = gym.insert(Routine(name = "Routine"))
            val workout = gym.insert(RoutineWorkout(routineId = routine, name = "Upper"))
            gym.setPlan(workout, listOf(listOf(Planned(gym.exerciseNamed("Bench press")!!.id, 3))))
        }
        edit("Bench press")
        screen.onNodeWithText("Delete this exercise").performScrollTo().performClick()
        waitFor("Bench press cannot be deleted")
        tap("OK")
        tapIcon("Back")
        waitFor("Edit")
        leave()

        edit("Cable row")
        screen.onNodeWithText("Delete this exercise").performScrollTo().performClick()
        tap("Delete")
        waitFor("Bench press") // back to the list: its page is gone too
        waitGone("Cable row")
    }
}
