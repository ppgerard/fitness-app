package io.github.ppgerard.mevsme.gym.ui

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.Routine
import io.github.ppgerard.mevsme.gym.RoutineWorkout
import io.github.ppgerard.mevsme.ui.Screens
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Goes through the screens as a user does. */
@RunWith(AndroidJUnit4::class)
class ExerciseScreensTest {
    private val screen = createComposeRule()
    private lateinit var db: AppDatabase
    private val database = object : ExternalResource() {
        override fun before() {
            db = Room.inMemoryDatabaseBuilder<AppDatabase>(ApplicationProvider.getApplicationContext<Context>())
                .setDriver(AndroidSQLiteDriver()).build()
        }
        override fun after() = db.close()
    }
    /** The database closes last, once no screen reads it. */
    @get:Rule val rules: RuleChain = RuleChain.outerRule(database).around(screen)
    private val gym get() = db.gym()

    @Before fun open() {
        runBlocking {
            gym.save(Exercise(name = "Bench press"), setOf(Muscle.CHEST), setOf(Muscle.TRICEPS))
            gym.save(Exercise(name = "Cable row"), setOf(Muscle.LATS), emptySet())
        }
        screen.setContent { Screens(db) }
        tap("Exercises")
        waitFor("Bench press")
    }

    private fun waitFor(text: String) = screen.waitUntil(5_000) { screen.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    private fun waitGone(text: String) = screen.waitUntil(5_000) { screen.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
    private fun tap(text: String) { waitFor(text); screen.onNodeWithText(text).performClick() }
    /** Waits until the edit screen is closed: its name field also holds the name looked for in the list. */
    private fun saveAndLeave() { tap("Save"); waitGone("Save") }
    private fun nameField() = screen.onNode(hasSetTextAction() and hasText("Name"))

    @Test fun `an exercise is added, then found by its muscle`() {
        tap("Add")
        waitFor("New exercise")
        tap("Save")
        waitFor("Give it a name")
        nameField().performTextInput(" bench PRESS ")
        tap("Save")
        waitFor("Another exercise has this name")
        nameField().performTextReplacement("Leg curl")
        screen.onAllNodesWithText("Hamstrings")[0].performScrollTo().performClick()
        screen.onAllNodesWithText("Calves")[1].performScrollTo().performClick()
        saveAndLeave()

        waitFor("Leg curl")
        screen.onNodeWithText("Hamstrings + calves").assertIsDisplayed()
        screen.onNode(hasSetTextAction()).performTextInput("HAMSTR")
        waitGone("Bench press")
        screen.onNodeWithText("Leg curl").assertIsDisplayed()
    }

    @Test fun `an exercise is edited, and a muscle is never primary and secondary`() {
        tap("Bench press")
        waitFor("Edit exercise")
        nameField().performTextReplacement("Flat bench press")
        screen.onAllNodesWithText("Triceps")[0].performScrollTo().performClick()
        saveAndLeave()

        waitFor("Flat bench press")
        waitFor("Flat bench press")
        screen.onNodeWithText("Chest, Triceps").assertIsDisplayed()
        assertEquals(2, runBlocking { gym.exercises() }.size)
    }

    @Test fun `an exercise is deleted, but not when a routine uses it`() {
        runBlocking {
            val routine = gym.insert(Routine(name = "Routine"))
            val workout = gym.insert(RoutineWorkout(routineId = routine, name = "Upper"))
            gym.setPlan(workout, listOf(listOf(Planned(gym.exerciseNamed("Bench press")!!.id, 3))))
        }
        tap("Bench press")
        waitFor("Delete this exercise")
        screen.onNodeWithText("Delete this exercise").performScrollTo().performClick()
        waitFor("Bench press cannot be deleted")
        tap("OK")
        screen.onNode(hasContentDescription("Back")).performClick()

        tap("Cable row")
        waitFor("Delete this exercise")
        screen.onNodeWithText("Delete this exercise").performScrollTo().performClick()
        tap("Delete")
        waitFor("Bench press")
        waitGone("Cable row")
    }
}
