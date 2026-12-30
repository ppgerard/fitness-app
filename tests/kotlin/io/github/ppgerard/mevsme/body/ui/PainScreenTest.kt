package io.github.ppgerard.mevsme.body.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.body.BodyPart
import io.github.ppgerard.mevsme.body.Side
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PainScreenTest : ScreenTest() {
    private fun pains() = runBlocking { db.body().observePains().first() }
    private fun answers() = runBlocking { db.body().observeAnswers().first() }.map { it.cameBack }
    private fun shown(text: String) = screen.onAllNodesWithText(text).fetchSemanticsNodes().size
    private fun type(field: String, text: String) = screen.onNodeWithContentDescription(field).performTextReplacement(text)
    private fun finish() {
        type("Weight, A set 1", "60")
        type("Reps, A set 1", "8")
        tapIcon("Log A set 1")
        tap("Finish")
        waitFor("All the sets are logged.")
        button("Finish", 1).performClick()
        waitFor("Edit")
    }

    @Test fun `a pain noted on a set is asked about after the next workouts, until it is healed`() {
        runBlocking { gym.setPlan(gym.addWorkout(gym.addRoutine("Routine"), "Upper"), listOf(listOf(Planned(gym.exerciseNamed("Bench press")!!.id, 1)))) }
        tap("Start")
        waitFor("Finish")
        type("Weight, A set 1", "60") // typed, not logged: it stays while the pain is noted
        tapIcon("Comment on A set 1")
        tap("Note a pain with this set")
        waitFor("Upper · Bench press, set 1")
        screen.onNodeWithText("Save").assertIsNotEnabled()
        tap("Shoulder"); tap("Right"); tap("Left")
        screen.onNode(hasText("Comment")).performScrollTo().performTextReplacement("Sharp")
        tap("Save")
        waitFor("Left shoulder: Sharp")
        val pain = pains().single()
        assertEquals(listOf(BodyPart.SHOULDER, Side.LEFT, LocalDate.now(), "Upper · Bench press, set 1"), listOf(pain.part, pain.side, pain.start, pain.origin))
        assertEquals("60", text("Weight, A set 1"))
        finish()
        assertEquals("Not after the workout it comes from", 0, shown("Left shoulder: how was it with this workout?"))
        tapIcon("Back")

        tap("Start")
        waitFor("Finish")
        finish()
        waitFor("Left shoulder: how was it with this workout?")
        tap("Healed")
        waitChosen("Healed")
        assertEquals(listOf(false) to LocalDate.now(), answers() to pains().single().resolvedOn)
        tap("It hurt")
        waitChosen("It hurt")
        assertEquals("One answer at a time: it is not healed any more", listOf(true) to null, answers() to pains().single().resolvedOn)
        tapIcon("Back")
        tap("Start")
        waitFor("Finish")
        finish()
        waitFor("Left shoulder: how was it with this workout?")
        tapIcon("Back")

        // Not answered there: the question waits in the section Body.
        tap("Body")
        waitFor("It hurt in 1 of 1 session")
        tap("No pain")
        waitFor("It hurt in 1 of 2 sessions")
        waitChosen("No pain") // it stays, to be corrected
        tap("Left shoulder")
        waitFor("No pain")
        assertEquals("Started, then twice after a workout", 3, screen.onAllNodes(hasText("Upper", substring = true)).fetchSemanticsNodes().size)
        tap("It is healed")
        waitFor("It is not healed")
        tapIcon("Back")
        waitFor("✓ Healed")
        assertEquals(LocalDate.now(), pains().single().resolvedOn)
    }

    @Test fun `a pain is noted without a workout, corrected and deleted`() {
        tap("Body")
        tap("Note a pain")
        tap("Knee")
        tap("Save")
        screen.waitUntil(5_000) { shown("Knee") == 2 } // the body part, and the pain
        screen.onAllNodesWithText("Knee")[1].performClick()
        tap("Edit")
        tap("Calf")
        tap("Save")
        waitFor("Calf")
        tap("Edit")
        waitFor("Edit the pain")
        screen.onNode(hasText("Delete this pain")).performScrollTo().performClick()
        waitFor("Delete Calf?")
        tap("Delete")
        waitFor("Pain and injuries")
        assertEquals(emptyList<Any>(), pains())
    }
}
