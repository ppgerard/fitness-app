package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.Routine
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutineScreensTest : ScreenTest() {
    // The dialogs that ask for a name are not tested here: a text field in a dialog never settles in this environment.
    // On a phone they do. Check them there when NameDialog changes.

    @Test fun `a workout is filled, with a superset`() {
        runBlocking { gym.addWorkout(gym.addRoutine("Two days"), "Upper") }
        waitFor("No exercise yet")
        waitFor("Active routine")
        tap("Edit routine")
        tap("Upper")
        waitFor("Edit workout") // empty, so ready to be filled
        tapIcon("Add exercises")
        tap("Cable row")
        tap("Bench press")
        tapIcon("Add 2 exercises")
        waitFor("2 exercises · 6 sets")
        val (press, row) = runBlocking { gym.exercises() }.map { it.id }
        fun plan() = runBlocking { gym.plan(gym.workouts(gym.routines().single().id).single().id) }
        assertEquals("In the order they were tapped", listOf(listOf(Planned(row, 3)), listOf(Planned(press, 3))), plan())

        tapIcon("Options for A")
        tap("Superset with Bench press")
        waitFor("Superset")
        tapIcon("Fewer sets for A2")
        waitFor("2 exercises · 5 sets")
        assertEquals(listOf(listOf(Planned(row, 3), Planned(press, 2))), plan())
        tapIcon("Options for A1")
        tap("Take out of the superset")
        waitGone("Superset")
        tapIcon("Options for B")
        tap("Remove")
        waitFor("1 exercise · 2 sets")
        assertEquals(listOf(listOf(Planned(press, 2))), plan())

        nameField().performTextReplacement("Upper 1")
        tap("Done")
        waitGone("Edit workout")
        waitFor("Upper 1")
        tapIcon("Back")
        waitFor("Two days")
        tapIcon("Back")
        waitFor("Upper 1")
        screen.onNodeWithText("Two days").assertIsDisplayed()
        screen.onNodeWithText("Last done: never").assertIsDisplayed()
    }

    /** Drags a handle up by [distance] dp, step by step as a finger does. */
    private fun dragUp(handle: String, distance: Int) {
        val steps = 20
        screen.onNodeWithContentDescription(handle).performTouchInput { down(center) }
        repeat(steps) {
            screen.onRoot().performTouchInput { moveBy(Offset(0f, -distance.dp.toPx() / steps)) }
            screen.waitForIdle()
        }
        screen.onRoot().performTouchInput { up() }
        screen.waitForIdle()
    }

    @Test fun `what is dragged stays where it is dropped`() {
        val workout = runBlocking {
            val routine = gym.addRoutine("Routine")
            gym.addWorkout(routine, "Upper").also { id -> gym.setPlan(id, gym.exercises().map { listOf(Planned(it.id, 3)) }) }
                .also { gym.addWorkout(routine, "Legs") }
        }
        val before = runBlocking { gym.plan(workout) }
        waitFor("Legs")
        tap("Edit routine")
        waitFor("Done")
        dragUp("Move Legs", 90)
        assertEquals(listOf("Legs", "Upper"), runBlocking { gym.workouts(gym.routines().single().id) }.map { it.name })

        tap("Upper")
        tap("Edit")
        waitFor("Edit workout")
        dragUp("Move B", 100)
        assertEquals(before.reversed(), runBlocking { gym.plan(workout) })
    }

    @Test fun `another routine is used, and deleting it falls back to the first`() {
        runBlocking { listOf("Three days", "Four days").forEach { gym.addWorkout(gym.addRoutine(it), "$it: upper") } }
        waitFor("Three days: upper")
        tap("Switch routine")
        tap("Four days")
        waitFor("1 workout · Active")
        tapIcon("Back")
        waitFor("Four days: upper")
        waitGone("Three days: upper")

        tap("Edit routine")
        waitFor("Done")
        button("Delete this routine").performScrollTo().performClick()
        tap("Delete")
        waitFor("Three days: upper")
        assertEquals(listOf("Three days"), runBlocking { gym.routines() }.map { it.name })
    }

    @Test fun `a routine and a workout open locked`() {
        runBlocking { gym.addWorkout(gym.addRoutine("Routine"), "Upper").also { id -> gym.setPlan(id, listOf(gym.exercises().map { Planned(it.id, 3) })) } }
        fun changes() = screen.onAllNodes(hasSetTextAction() or hasText("Delete", substring = true) or hasContentDescription("Move", substring = true) or hasContentDescription("New", substring = true) or
            hasContentDescription("Add", substring = true) or hasContentDescription("sets for", substring = true) or hasContentDescription("Options", substring = true)).fetchSemanticsNodes().size
        tap("Switch routine")
        tapIcon("Open Routine")
        waitFor("Edit")
        assertEquals(0, changes())
        tap("Edit")
        waitFor("Done")
        assertEquals("Name, order, new, delete", 4, changes())

        tap("Upper")
        waitFor("Edit")
        screen.onAllNodesWithText("3 sets").assertCountEquals(2)
        assertEquals("Locked on its own", 0, changes())
        tap("Edit")
        waitFor("Done")
        assertEquals("Name, order, 2 x 2 for the sets, 2 for the options, new, delete", 10, changes())
        tap("Done")
        waitFor("Edit")
        assertEquals(0, changes())
    }

    @Test fun `an exercise is created while filling a workout`() {
        runBlocking { gym.addWorkout(gym.insert(Routine(name = "Routine")), "Upper") }
        tap("Upper")
        tapIcon("Add exercises")
        tap("Bench press")
        tap("New exercise")
        waitFor("Save")
        nameField().performTextInput("Zottman curl")
        tap("Save")
        waitGone("Save")
        screen.onNode(hasSetTextAction()).performTextInput("zott")
        waitFor("Zottman curl")
        waitGone("Cable row")
        screen.onNode(hasText("Zottman curl") and hasText("No primary muscle")).performClick()
        tapIcon("Add 2 exercises")
        waitFor("2 exercises · 6 sets")
        assertTrue(runBlocking { gym.exerciseNamed("Zottman curl") } != null)
    }

    @Test fun `the last time is told in days, then as a date`() {
        val today = LocalDate.of(2027, 3, 10)
        assertEquals(
            listOf("Today", "Yesterday", "2 days ago", "30 days ago", "7 Feb 2027"),
            listOf(0L, 1L, 2L, 30L, 31L).map { ago(today.minusDays(it), today) },
        )
    }
}
