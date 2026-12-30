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
import io.github.ppgerard.mevsme.run.runFile
import io.github.ppgerard.mevsme.run.steady
import io.github.ppgerard.mevsme.watch.importActivity
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h2000dp") // all of a page is there without scrolling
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
    private fun sets(session: Long) = runBlocking { gym.sessionExercises(session).flatMap { gym.sets(it.id) } }.map { it.short(it.unit!!, Load.WEIGHT) }
    private fun type(field: String, text: String) = screen.onNodeWithContentDescription(field).performTextReplacement(text)
    private fun open(first: String = "60 kg × 8") {
        waitFor("Start")
        tap("History")
        waitFor("January 2027")
        tap("Mon 4 Jan · 1 h 8 min · 2 sets")
        waitFor("Edit")
        waitFor(first)
    }

    @Test fun `past workouts are listed by month, and open locked`() {
        waitFor("No routine yet")
        tap("History")
        waitFor("No workout done yet")
        history()
        waitFor("January 2027") // the month of the last one
        tapIcon("Month before")
        waitFor("December 2026")
        waitFor("1 workout")
        waitFor("Mon 21 Dec · 1 h 8 min · 2 sets")
        waitGone("Mon 4 Jan · 1 h 8 min · 2 sets")
        screen.onNodeWithContentDescription("Month before").assertIsNotEnabled()
        slide(hasText("December 2026"), right = false, below = 200)
        waitFor("January 2027")
        slide(hasText("January 2027"), right = true, below = 200)
        waitFor("December 2026")
        tapIcon("Month after")
        tap("Mon 4 Jan · 1 h 8 min · 2 sets")
        waitFor("60 kg × 8")
        listOf("60 kg × 7", "RIR 2", "Pain here", "Not done").forEach { screen.onNodeWithText(it).assertIsDisplayed() }
        assertEquals("Nothing to change by mistake", 0, screen.onAllNodes(hasSetTextAction() or hasText("Delete", substring = true) or hasText("Add", substring = true) or hasText("Rest") or hasText("Finish")).fetchSemanticsNodes().size)
        assertEquals(0, screen.onAllNodesWithContentDescription("Options for A").fetchSemanticsNodes().size)
    }

    @Test fun `a past workout is corrected, in the unit of the app`() {
        val id = history()
        runBlocking { db.settings().edit { it.copy(unit = LB) } }
        open(first = "132.3 lb × 8") // 60 kg
        runBlocking { db.settings().edit { it.copy(unit = KG) } }
        waitFor("60 kg × 8")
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

    @Test fun `a tap on a day shows its workouts under the calendar`() {
        history()
        val run = start.plus(Duration.ofHours(3))
        runBlocking {
            gym.finish(gym.startSession(null, start - Duration.ofDays(1), ZoneOffset.UTC), start - Duration.ofDays(1) + Duration.ofMinutes(30))
            db.importActivity(runFile(run, steady(1800, 3.0), kind = 3), ZoneOffset.UTC)
        }
        tap("History")
        waitFor("2 workouts · 1 run")
        listOf("Workout", "Run").forEach { waitFor(it) } // what the marks mean
        tapIcon("4 January: Upper, Trail run")
        waitFor("Monday 4 January")
        waitFor("Mon 4 Jan · 1 h 8 min · 2 sets")
        waitFor("Mon 4 Jan · 30:00 · 5.40 km")
        waitGone("Free workout")
        tapIcon("3 January: Free workout")
        waitFor("Sunday 3 January")
        waitGone("Upper")
        tapIcon("3 January: Free workout") // again: the whole month
        waitGone("Sunday 3 January")
        waitFor("Upper")
        tapIcon("4 January: Upper, Trail run")
        tap("Mon 4 Jan · 1 h 8 min · 2 sets")
        waitFor("Edit")
        tapIcon("Back")
        waitFor("Monday 4 January") // still chosen
    }

    @Test fun `the workouts, their time and the sets per muscle add up over a period`() {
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
        waitFor("Start")
        tap("History")
        tap("Totals")
        waitFor("This week")
        shown("Workout", "1"); shown("Time", "50 min"); shown("Sets", "1")
        shown("Chest", "1"); shown("Triceps", "0.5"); shown("Quads", "0")
        slide(hasText("This week"), right = true, below = 100)
        waitFor("Last week")
        shown("Workouts", "0"); shown("Time", "0 min")
        shown("Chest", "0")
        tapIcon("Before")
        waitFor("2 weeks ago")
        shown("Chest", "3"); shown("Triceps", "1.5")
        screen.onNodeWithContentDescription("Before").assertIsNotEnabled() // nothing before the first workout
        tap("3 mo")
        waitFor("Last 3 months")
        shown("Workouts", "2"); shown("Time", "1 h 40 min"); shown("Sets", "4")
        // The first workout was 15 days ago, today included: 2.14 weeks. The empty weeks before it do not count.
        waitFor("Per week: 0.9 workouts, 46 min, 2 sets")
        waitFor("Sets per muscle, per week")
        shown("Chest", "1.9"); shown("Triceps", "0.9")
        screen.onNodeWithContentDescription("Before").assertIsNotEnabled()
        tap("Calendar")
        waitGone("Last 3 months")
    }
}
