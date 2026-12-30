package io.github.ppgerard.mevsme.gym.ui

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.WeightUnit.KG
import io.github.ppgerard.mevsme.data.WeightUnit.LB
import io.github.ppgerard.mevsme.gym.Exercise
import io.github.ppgerard.mevsme.gym.ExerciseKind
import io.github.ppgerard.mevsme.gym.Load
import io.github.ppgerard.mevsme.gym.LoggedSet
import io.github.ppgerard.mevsme.gym.Muscle
import io.github.ppgerard.mevsme.gym.Planned
import io.github.ppgerard.mevsme.gym.short
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(AndroidJUnit4::class)
class SessionScreenTest : ScreenTest() {
    /** A superset of a press (2 sets) and a pull up (1 set), then a plank. The press was done before, in kg. */
    private fun startSession(lastTime: String = "60 × 8", routine: () -> Long = { runBlocking { gym.addRoutine("Routine") } }) {
        runBlocking {
            val press = gym.exerciseNamed("Bench press")!!.id
            val pull = gym.insert(Exercise(name = "Pull up", kind = ExerciseKind.BODYWEIGHT))
            val plank = gym.insert(Exercise(name = "Plank", kind = ExerciseKind.TIMED))
            val workout = gym.addWorkout(routine(), "Upper")
            gym.setPlan(workout, listOf(listOf(Planned(press, 2), Planned(pull, 1)), listOf(Planned(plank, 1))))
            val before = gym.startSession(workout, Instant.now().minusSeconds(7 * 86400), ZoneId.systemDefault())
            gym.logSet(LoggedSet(gym.sessionExercises(before).first().id, 1, 60.0, KG, reps = 8, rir = 2, loggedAt = Instant.now()))
            gym.finish(before, Instant.now().minusSeconds(6 * 86400))
        }
        waitFor("Last done: 7 days ago")
        tap("Start")
        waitFor(lastTime)
    }

    private fun type(field: String, text: String) {
        screen.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription(field))
        screen.onNodeWithContentDescription(field).performTextReplacement(text)
    }
    private fun check(set: String) {
        screen.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription("Log $set"))
        tapIcon("Log $set")
    }
    private fun logged() = runBlocking { gym.observeEntries(gym.openSession()!!.id).first() }.flatMap { it.sets }.sortedBy { it.loggedAt }.map { it.short(it.unit ?: KG, Load.WEIGHT, named = it.unit == LB) + (it.rir?.let { r -> " @$r" } ?: "") }
    private fun waitLogged(vararg sets: String) {
        val error = runCatching { screen.waitUntil(5_000) { logged() == sets.toList() } }.exceptionOrNull()
        assertEquals("$error", sets.toList(), logged())
    }

    @Test fun `a full workout is logged, left, taken up again and finished`() {
        startSession()
        check("A1 set 1")
        waitLogged("60 × 8")
        type("Reps, A2 set 1", "10")
        type("RIR, A2 set 1", "1")
        screen.onNodeWithContentDescription("RIR, A2 set 1").performImeAction()
        waitLogged("60 × 8", "10 @1")

        tapIcon("Back")
        waitFor("Resume")
        waitGone("Start")
        tap("Resume")
        waitFor("60 × 8")
        type("Weight, A1 set 2", "62,5")
        check("A1 set 2")
        screen.waitForIdle()
        waitLogged("60 × 8", "10 @1") // no reps: nothing is stored
        type("Reps, A1 set 2", "6")
        check("A1 set 2")
        waitFor("★ New record: 62.5 kg × 6")
        type("Seconds, B set 1", "45")
        check("B set 1")
        waitLogged("60 × 8", "10 @1", "62.5 × 6", "45 s")

        val id = runBlocking { gym.openSession()!!.id }
        tap("Finish")
        waitFor("All the sets are logged.")
        button("Finish", 1).performClick()
        waitFor("Edit") // what was done, locked, with the record beaten: 62.5 kg instead of 60
        waitFor("★ New record")
        assertEquals("In the records, and in its place", 2, screen.onAllNodesWithText("62.5 kg × 6").fetchSemanticsNodes().size)
        tapIcon("Back")
        waitFor("Last done: today")
        assertNotNull(runBlocking { gym.session(id) }!!.endedAt)
        assertNull(runBlocking { gym.openSession() })
    }

    @Test fun `a logged set is corrected, and undone`() {
        startSession()
        check("A1 set 1")
        waitLogged("60 × 8")
        type("Reps, A1 set 1", "9")
        screen.waitForIdle()
        waitLogged("60 × 8") // the stored set stays until it is checked again
        check("A1 set 1")
        waitLogged("60 × 9")
        tapIcon("A1 set 1 is logged: undo")
        waitLogged(*emptyArray())
        check("A1 set 1") // what was typed is still there
        waitLogged("60 × 9")
    }

    @Test fun `every weight is shown in the unit of the app, and stays stored as it was typed`() {
        runBlocking { db.settings().edit { it.copy(unit = LB) } }
        startSession(lastTime = "132.3 × 8") // 60 kg
        check("A1 set 1")
        screen.waitForIdle()
        assertEquals("No plates make 132.3 lb: it is not proposed", emptyList<String>(), logged())
        type("Weight, A1 set 1", "135")
        check("A1 set 1")
        waitLogged("135 lb × 8")

        // The unit changes during the workout: what is logged is converted on the screen only.
        runBlocking { db.settings().edit { it.copy(unit = KG) } }
        waitFor("60 × 8")
        screen.waitUntil(5_000) { text("Weight, A1 set 1") == "61.2" }
        type("Reps, A1 set 1", "9")
        check("A1 set 1")
        waitLogged("135 lb × 9")
        // An exercise with its own unit keeps it.
        runBlocking { gym.update(gym.exerciseNamed("Bench press")!!.copy(unit = LB)) }
        waitFor("132.3 × 8")
        screen.waitUntil(5_000) { text("Weight, A1 set 1") == "135" }
    }

    @Test fun `a superset is changed during the workout, and the routine stays`() {
        startSession()
        check("A1 set 1")
        waitLogged("60 × 8")
        fun rows() = runBlocking { gym.sessionExercises(gym.openSession()!!.id).map { row -> "${row.block}${row.place} " + gym.exercise(row.exerciseId)!!.name } }
        val plan = runBlocking { gym.plan(gym.workouts(gym.routines().single().id).single().id) }

        tap("Edit superset")
        waitFor("The routine does not change.", part = true)
        tap("Pull up", 1) // in the window, over the workout
        tap("Plank", 1)
        tap("Save")
        screen.waitUntil(5_000) { rows() == listOf("00 Bench press", "01 Plank", "10 Pull up") }
        waitLogged("60 × 8")

        tapIcon("Options for A2")
        tap("Edit superset", 1)
        tap("Split the superset")
        waitGone("Superset")
        assertEquals(listOf("00 Bench press", "10 Plank", "20 Pull up"), rows())

        tapIcon("Options for B")
        tap("Make a superset")
        button("Save").assertIsNotEnabled() // one exercise alone is no superset
        tap("Bench press", 1)
        tap("Save")
        waitFor("Superset")
        assertEquals("In the order they were tapped, at the place of the one it starts from", listOf("00 Plank", "01 Bench press", "10 Pull up"), rows())
        assertEquals(plan, runBlocking { gym.plan(gym.workouts(gym.routines().single().id).single().id) })
    }

    @Test fun `sets and exercises are added and removed in the session only`() {
        startSession()
        val plan = runBlocking { gym.plan(gym.workouts(gym.routines().single().id).single().id) }
        tapIcon("Options for A2")
        tap("Remove from this session")
        tap("Remove")
        waitGone("Pull up")
        screen.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Add exercises to this session"))
        tap("Add exercises to this session")
        tap("Cable row")
        tapIcon("Add 1 exercise")
        waitFor("Finish")
        assertEquals(listOf(2, 1, 3), runBlocking { gym.sessionExercises(gym.openSession()!!.id) }.map { it.plannedSets })
        assertEquals(plan, runBlocking { gym.plan(gym.workouts(gym.routines().single().id).single().id) })

        tap("Finish")
        waitFor("Nothing was logged")
        tap("Discard")
        waitFor("Start")
        assertNull(runBlocking { gym.openSession() })
    }

    private fun sets() = runBlocking { gym.sessionExercises(gym.openSession()!!.id) }.map { it.plannedSets }

    @Test fun `a set is slid away, in the session only, and put back`() {
        startSession()
        val plan = runBlocking { gym.plan(gym.workouts(gym.routines().single().id).single().id) }
        check("A1 set 1")
        waitLogged("60 × 8")
        type("Reps, A1 set 2", "7") // typed, not logged yet

        fun slide(by: Int) { screen.onNodeWithContentDescription("Weight, A1 set 1").performTouchInput { swipe(center, center + Offset(by.dp.toPx(), 0f), 300) } }
        slide(-80)
        screen.waitForIdle()
        assertEquals("Too short: nothing is removed", listOf(2, 1, 1), sets())
        slide(200) // from a number field, which would keep the move for itself
        waitFor("A1: set 1 removed")
        waitGone("0 min · 1 of 4 sets")
        waitLogged(*emptyArray())
        assertEquals(listOf(1, 1, 1), sets())
        assertEquals("What was typed follows its set", "7", text("Reps, A1 set 1"))

        tap("Undo")
        waitLogged("60 × 8")
        assertEquals(listOf(2, 1, 1), sets())
        waitFor("0 min · 1 of 4 sets")
        assertEquals(listOf("8", "7"), listOf(text("Reps, A1 set 1"), text("Reps, A1 set 2")))
        assertEquals("The routine does not change", plan, runBlocking { gym.plan(gym.workouts(gym.routines().single().id).single().id) })
    }

    @Test fun `sliding the only set of an exercise asks to remove the exercise`() {
        startSession()
        screen.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription("Log A2 set 1"))
        screen.onNodeWithContentDescription("Log A2 set 1").performTouchInput { swipe(center, center - Offset(300.dp.toPx(), 0f), 300) }
        waitFor("Remove Pull up?")
        tap("Cancel")
        waitGone("Remove Pull up?")
        check("A1 set 1")
        type("Reps, A2 set 1", "10")
        check("A2 set 1") // the line came back
        waitLogged("60 × 8", "10")
    }

    @Test fun `a touched number is replaced by what is typed`() {
        startSession()
        check("A1 set 1")
        waitLogged("60 × 8")
        // One touch only: this environment has no magnifier, which Android shows at the second touch of the same cell.
        screen.onNodeWithContentDescription("Weight, A1 set 1").performTouchInput { click(centerRight - Offset(4f, 0f)) }
        screen.waitForIdle()
        screen.onNodeWithContentDescription("Weight, A1 set 1").performTextInput("65")
        assertEquals("65", text("Weight, A1 set 1"))
    }

    @Test fun `an exercise whose sets are done folds, and opens again`() {
        startSession()
        check("A1 set 1")
        waitLogged("60 × 8")
        type("Reps, A1 set 2", "7")
        type("Weight, A1 set 2", "60")
        check("A1 set 2")
        waitFor("60 × 8, 60 × 7")
        assertEquals(0, screen.onAllNodesWithContentDescription("Weight, A1 set 1").fetchSemanticsNodes().size)
        screen.onNodeWithContentDescription("Weight, A2 set 1").assertIsDisplayed()

        tap("60 × 8, 60 × 7")
        tapIcon("A1 set 2 is logged: undo")
        waitLogged("60 × 8")
        check("A1 set 2") // done again: it folds again
        waitFor("60 × 8, 60 × 7")
        tap("60 × 8, 60 × 7")
        tap("Fold")
        waitFor("60 × 8, 60 × 7")
    }

    @Test fun `the history of an exercise opens from a workout, with all the workouts, and what was typed stays`() {
        runBlocking { // the same exercise, last in another workout
            val (press, row) = gym.exercises().map { it.id }
            val other = gym.addWorkout(gym.addRoutine("Other"), "Upper 2").also { gym.setPlan(it, listOf(listOf(Planned(row, 1)), listOf(Planned(press, 1)))) }
            val session = gym.startSession(other, Instant.now().minusSeconds(3 * 86400), ZoneId.systemDefault())
            gym.logSet(LoggedSet(gym.sessionExercises(session).last().id, 1, 50.0, KG, reps = 9, loggedAt = Instant.now()))
            gym.finish(session, Instant.now().minusSeconds(2 * 86400))
            val shown = gym.addRoutine("Routine")
            db.settings().edit { it.copy(activeRoutineId = shown) }
        }
        startSession { runBlocking { db.settings().get().activeRoutineId!! } }
        type("Reps, A1 set 1", "9") // not logged
        assertEquals("Last time is the one of this workout", 0, screen.onAllNodes(hasText("50 × 9")).fetchSemanticsNodes().size)
        tap("Bench press")
        waitFor("In all your workouts · done 2 times")
        listOf("Upper 2 · B", "50 kg × 9", "Upper · A1", "60 kg × 8").forEach { screen.onNodeWithText(it).assertIsDisplayed() }
        tap("Records")
        waitFor("65 kg") // the last day: 50 kg, 9 reps
        screen.onNodeWithContentDescription("Chart of 2 values, from 80 kg to 65 kg").assertExists() // the day before: 60 kg, 8 reps and 2 left
        listOf("8 reps", "60 kg", "9 reps", "50 kg").forEach { screen.onNodeWithText(it).assertIsDisplayed() }
        tap("Workouts")
        waitFor("Upper · A1")
        assertEquals("Nothing to edit here", 0, screen.onAllNodesWithText("Edit").fetchSemanticsNodes().size)
        tap("Upper · A1") // the whole workout of that day
        waitFor("Pull up")
        tapIcon("Back")
        waitFor("Upper · A1")
        tapIcon("Back")
        waitFor("Finish")
        assertEquals("9", text("Reps, A1 set 1"))
    }

    @Test fun `an exercise is replaced, from the list filtered on its main muscle`() {
        runBlocking { gym.save(Exercise(name = "Zottman press"), setOf(Muscle.CHEST), emptySet()) }
        startSession()
        type("Reps, A1 set 1", "9") // not logged
        tapIcon("Options for A1")
        tap("Replace")
        waitFor("Replace Bench press")
        waitFor("Zottman press")
        fun shown(name: String) = screen.onAllNodesWithText(name).fetchSemanticsNodes().size
        assertEquals("Neither itself nor the back", listOf(0, 0), listOf(shown("Bench press"), shown("Cable row")))
        tap("All")
        waitFor("Cable row")
        assertEquals(0, shown("Bench press"))
        tap("Zottman press")
        waitFor("Finish")
        waitFor("Zottman press")
        assertEquals("What was typed was for the other one", "", text("Reps, A1 set 1"))
        type("Reps, A1 set 1", "10")
        type("Weight, A1 set 1", "30")
        check("A1 set 1")
        waitLogged("30 × 10")
        assertEquals(listOf("Zottman press", "Pull up", "Plank"), runBlocking { gym.sessionExercises(gym.openSession()!!.id).map { gym.exercise(it.exerciseId)!!.name } })
    }

    @Test fun `a workout starts empty, without any routine`() {
        tap("Start an empty workout")
        waitFor("No exercise yet")
        tap("Add exercises to this session")
        tap("Cable row")
        tapIcon("Add 1 exercise")
        waitFor("Finish")
        type("Weight, A set 1", "50")
        type("Reps, A set 1", "12")
        check("A set 1")
        waitLogged("50 × 12")
        tap("Finish")
        waitFor("2 sets not logged: they will not count.")
        button("Finish", 1).performClick()
        waitFor("50 kg × 12")
        assertEquals("The first time beats nothing", 0, screen.onAllNodes(hasText("New record", substring = true)).fetchSemanticsNodes().size)
        tapIcon("Back")
        tap("History")
        waitFor("Free workout")
    }

    @Test fun `a workout left open ends at its last set`() {
        val start = Instant.now().minusSeconds(5 * 3600)
        val id = runBlocking {
            gym.startSession(null, start, ZoneId.systemDefault()).also { id ->
                gym.addToSession(id, listOf(gym.exerciseNamed("Cable row")!!.id))
                gym.logSet(LoggedSet(gym.sessionExercises(id).single().id, 1, 50.0, KG, reps = 12, loggedAt = start.plusSeconds(40 * 60)))
            }
        }
        tap("Resume")
        tap("Finish")
        waitFor("2 sets not logged: they will not count. It ends at your last set, after 40 min.")
        button("Finish", 1).performClick()
        waitFor("Edit")
        assertEquals(40L, runBlocking { gym.session(id)!! }.let { java.time.Duration.between(it.startedAt, it.endedAt).toMinutes() })
    }

    private fun write(field: String, text: String) {
        screen.onNode(hasSetTextAction() and hasText(field)).performTextInput(text)
        tapIcon("Close: $field")
    }
    private fun session(workout: Long) = runBlocking { gym.startSession(workout, Instant.now(), ZoneId.systemDefault()) }

    @Test fun `comments are shown next time, and pinned notes in every routine`() {
        startSession()
        tapIcon("Comment on A1 set 2")
        waitFor("Comment, shown next time")
        fun written(set: String) = hasContentDescription("Comment on $set") and SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Written")
        assertEquals(0, screen.onAllNodes(written("A1 set 2")).fetchSemanticsNodes().size)
        write("Comment, shown next time", "Pain here")
        waitFor("Today")
        waitFor(written("A1 set 2"))
        tapIcon("Comment on A1 set 1")
        write("Pinned to set 1, every time", "Slow")
        waitFor("Slow")
        tapIcon("Options for A1")
        assertEquals(0, screen.onAllNodes(hasText("Pin a note") or hasText("Remove the last set")).fetchSemanticsNodes().size)
        tap("Edit the exercise")
        screen.onNode(hasSetTextAction() and hasText("Pinned note: seat, grip...")).performScrollTo().performTextInput("Seat 4")
        tap("Save")
        waitFor("Finish")
        tap("Seat 4") // a tap on the note leads to where it is written
        waitFor("Edit exercise")
        tapIcon("Back")
        waitFor("Seat 4")

        // No set was logged, but the comments are worth keeping.
        tap("Finish")
        waitFor("4 sets not logged: they will not count.")
        button("Finish", 1).performClick()
        waitFor("Edit")
        tapIcon("Back")
        waitFor("Start")

        val press = runBlocking { gym.exerciseNamed("Bench press")!!.id }
        val upper = runBlocking { gym.workouts(gym.routines().single().id).single().id }
        val other = runBlocking { gym.addWorkout(gym.addRoutine("Other"), "Other upper").also { gym.setPlan(it, listOf(listOf(Planned(press, 1)))) } }
        val elsewhere = session(other)
        tap("Resume")
        waitFor("Seat 4")
        waitFor("Slow")
        screen.waitForIdle()
        assertEquals("Another workout does not compare", 0, screen.onAllNodes(hasText("60 × 8") or hasText("Pain here")).fetchSemanticsNodes().size)
        tapIcon("Back")

        runBlocking { gym.delete(gym.session(elsewhere)!!); gym.setPlan(upper, listOf(listOf(Planned(press, 1)))) }
        waitGone("Resume")
        session(upper)
        tap("Resume")
        waitFor("Seat 4")
        waitFor("60 × 8") // the last sets are older than the last comment
        screen.onNodeWithText("Last time, set 2").assertIsDisplayed()
        screen.onNodeWithText("Pain here").assertIsDisplayed()
        waitGone("Today")
    }

    @Test fun `the rest starts by hand, is changed while it runs, and sets the alarm of the phone`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val context = ApplicationProvider.getApplicationContext<Application>()
        val alarms = context.getSystemService(AlarmManager::class.java)
        fun secondsLeft() = alarms.nextAlarmClock?.let { ((it.triggerTime - System.currentTimeMillis()) / 1000.0).roundToInt() }
        fun settings() = runBlocking { db.settings().get() }
        Shadows.shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        startSession()
        check("A1 set 1")
        waitLogged("60 × 8")
        assertNull("Logging a set does not start it", settings().restEndsAt)

        waitFor("2:00")
        tap("+10")
        waitFor("2:10")
        assertNull("Changing the time does not start it", secondsLeft())
        tap("Rest")
        waitFor("Stop")
        assertEquals(130.0, secondsLeft()!!.toDouble(), 2.0)
        repeat(2) { tap("−10") }
        screen.waitForIdle()
        assertEquals(110.0, secondsLeft()!!.toDouble(), 3.0)
        assertEquals("The time really used is kept", 110, settings().restSeconds)
        tap("Stop")
        waitFor("1:50")
        assertNull(secondsLeft())

        tapIcon("Rest time")
        tap("3:00")
        waitGone("5:00")
        assertEquals(180, settings().restSeconds)
    }
}
