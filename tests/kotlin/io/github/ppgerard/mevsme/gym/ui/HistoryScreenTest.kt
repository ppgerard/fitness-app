package io.github.ppgerard.mevsme.gym.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.WeightUnit.KG
import io.github.ppgerard.mevsme.data.WeightUnit.LB
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.gym.LoggedSet
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.SetComment
import io.github.ppgerard.mevsme.gym.short
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest : ScreenTest() {
    private val start = Instant.parse("2027-01-04T17:00:00Z")

    /** Two workouts, in December and in January. The last one: a press (2 sets of 3 done, a comment on the third), and a row not done. */
    private fun history(): Long = runBlocking {
        val (press, row) = gym.exercises().map { it.id }
        val upper = gym.addWorkout(gym.addRoutine("Routine"), "Upper").also { gym.setPlan(it, listOf(listOf(Planned(press, 3)), listOf(Planned(row, 1)))) }
        listOf(start - Duration.ofDays(14), start).map { at ->
            val id = gym.startSession(upper, at, ZoneOffset.UTC)
            val first = gym.sessionExercises(id).first().id
            gym.logSet(LoggedSet(first, 1, 60.0, KG, reps = 8, rir = 2, loggedAt = at))
            gym.logSet(LoggedSet(first, 2, 60.0, KG, reps = 7, loggedAt = at))
            gym.save(SetComment(first, 3, "Pain here"))
            gym.finish(id, at + Duration.ofMinutes(68))
            id
        }.last()
    }
    private fun sets(session: Long) = runBlocking { gym.sessionExercises(session).flatMap { gym.sets(it.id) } }.map { it.short(null, Load.WEIGHT) }
    private fun type(field: String, text: String) = screen.onNodeWithContentDescription(field).performTextReplacement(text)
    private fun open() {
        waitFor("Start")
        tap("History")
        waitFor("January 2027")
        tap("Mon 4 Jan · 1 h 8 min · 2 sets")
        waitFor("Edit")
    }

    @Test fun `past workouts are listed by month, and open locked`() {
        waitFor("No routine yet")
        tap("History")
        waitFor("No workout done yet")
        history()
        waitFor("December 2026")
        screen.onNodeWithText("Mon 21 Dec · 1 h 8 min · 2 sets").assertIsDisplayed()
        tapIcon("21 December: Upper") // from the calendar too
        waitFor("Mon 21 Dec · 1 h 8 min · 2 sets")
        waitFor("Edit")
        tapIcon("Back")
        tap("Mon 4 Jan · 1 h 8 min · 2 sets")
        waitFor("60 kg × 8")
        listOf("60 kg × 7", "RIR 2", "Pain here", "Not done").forEach { screen.onNodeWithText(it).assertIsDisplayed() }
        assertEquals("Nothing to change by mistake", 0, screen.onAllNodes(hasSetTextAction() or hasText("Delete", substring = true) or hasText("Add", substring = true) or hasText("Rest") or hasText("Finish")).fetchSemanticsNodes().size)
        assertEquals(0, screen.onAllNodesWithContentDescription("Options for A").fetchSemanticsNodes().size)
    }

    @Test fun `a past workout is corrected, in the unit it was logged in`() {
        val id = history()
        runBlocking { db.settings().edit { it.copy(unit = LB) } }
        open()
        tap("Edit")
        tapIcon("Weight, A set 1")
        type("Weight, A set 1", "62.5")
        tap("Done") // not checked again: the correction is kept
        waitFor("62.5 kg × 8")
        assertEquals(listOf("62.5 kg × 8", "60 kg × 7"), sets(id))

        tap("Edit")
        tapIcon("Reps, A set 2")
        type("Reps, A set 2", "6")
        tapIcon("Back")
        waitFor("January 2027")
        assertEquals("Kept when going back too", listOf("62.5 kg × 8", "60 kg × 6"), sets(id))

        tap("Mon 4 Jan · 1 h 8 min · 2 sets")
        tap("Edit")
        type("Weight, A set 3", "55")
        type("Reps, A set 3", "9")
        tapIcon("Log A set 3")
        waitFor("Mon 4 Jan · 1 h 8 min · 3 sets")
        assertEquals("A forgotten set belongs to that day", start + Duration.ofMinutes(68), runBlocking { gym.sets(gym.sessionExercises(id).first().id) }.last().loggedAt)
        tapIcon("Reps, A set 1")
        type("Reps, A set 1", "")
        tap("Done")
        waitFor("62.5 kg × 8") // a set without reps is not a set: the stored one stays
    }

    @Test fun `a past workout is deleted, and the others stay`() {
        val id = history()
        open()
        tap("Edit")
        screen.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Delete this workout"))
        tap("Delete this workout")
        waitFor("Delete Upper of Mon 4 Jan?")
        tap("Delete")
        waitGone("January 2027")
        waitFor("December 2026")
        assertNull(runBlocking { gym.session(id) })
        assertEquals("The routine stays", listOf("Upper"), runBlocking { gym.workouts(gym.routines().single().id) }.map { it.name })
        assertEquals("Mon 21 Dec · 1 h 8 min · 2 sets", screen.onNode(hasText("Mon 21 Dec", substring = true)).fetchSemanticsNode().config[SemanticsProperties.Text].first { "Dec" in it.text }.text)
    }

    @Test fun `the workouts, their time and the sets per muscle show week by week`() {
        runBlocking {
            val press = gym.exercises().first().id // chest, and triceps as a secondary muscle
            val workout = gym.addWorkout(gym.addRoutine("Routine"), "Upper").also { gym.setPlan(it, listOf(listOf(Planned(press, 3)))) }
            listOf(14L to 3, 0L to 1).forEach { (days, sets) ->
                val at = Instant.now() - Duration.ofDays(days)
                val id = gym.startSession(workout, at, ZoneId.systemDefault())
                (1..sets).forEach { gym.logSet(LoggedSet(gym.sessionExercises(id).single().id, it, 60.0, KG, reps = 8, loggedAt = at)) }
                gym.finish(id, at + Duration.ofMinutes(50))
            }
        }
        fun shown(muscle: String, sets: String) = screen.onNode(hasText(muscle) and hasText(sets)).assertExists()
        waitFor("Start")
        tap("History")
        tap("Weeks")
        waitFor("This week")
        shown("Workout", "1"); shown("Time", "50 min"); shown("Sets", "1")
        shown("Chest", "1"); shown("Triceps", "0.5"); shown("Quads", "0")
        tapIcon("Week before")
        waitFor("Last week")
        shown("Workouts", "0"); shown("Time", "0 min")
        shown("Chest", "0")
        tapIcon("Week before")
        waitFor("2 weeks ago")
        shown("Chest", "3"); shown("Triceps", "1.5")
        screen.onNodeWithContentDescription("Week before").assertIsNotEnabled() // nothing before the first workout
        tap("Workouts")
        waitGone("2 weeks ago")
    }
}
