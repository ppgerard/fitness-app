package io.github.ppgerard.mevsme.swim.ui

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.body.BodyPart
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.gym.ui.short
import io.github.ppgerard.mevsme.run.runFile
import io.github.ppgerard.mevsme.run.steady
import io.github.ppgerard.mevsme.swim.Stroke
import io.github.ppgerard.mevsme.swim.swimFile
import io.github.ppgerard.mevsme.watch.importActivity
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h3000dp") // all of a page is there without scrolling
class SwimScreensTest : ScreenTest() {
    private val start = Instant.parse("2027-01-04T17:00:00Z")
    private fun swims() = runBlocking { db.swim().observeSwims().first() }

    /** Another app shares this file. */
    private fun share(name: String, bytes: ByteArray) {
        val uri = Uri.parse("content://watch/$name")
        Shadows.shadowOf(ApplicationProvider.getApplicationContext<Context>().contentResolver).registerInputStream(uri, bytes.inputStream())
        shared = listOf(uri)
    }

    @Test fun `a shared swim opens at once, with its sets, and can be deleted`() {
        val file = swimFile(start, List(4) { 30.0 } + List(8) { 27.0 }, mapOf(4 to 45.0))
        share("pool.fit", file)
        waitFor("Pool swim")
        shown("Distance", "300 m"); shown("Time", "5:36"); shown("Pace", "1:52 /100 m")
        shown("Pool", "25 m"); shown("Rest", "0:45")
        shown("100 m", "2:00", "0:45"); shown("200 m", "1:48", "3:36", "–")
        shown("Average", "1:52 /100 m"); shown("Fastest", "1:48 /100 m")
        waitFor(hasContentDescription("Chart of 6 values, from 2:00 /100 m to 1:48 /100 m"))
        tapIcon("Back")
        tap("Swimming")
        waitFor("1 swim · 300 m")
        screen.onNodeWithText("5:36 · 1:52 /100 m").assertIsDisplayed()

        share("pool.fit", file) // again: the same swim opens
        waitFor("Pool swim")
        assertEquals(1, swims().size)
        screen.onNodeWithText("Delete this swim").performScrollTo().performClick()
        waitFor("Delete this swim?")
        tap("Delete")
        waitFor("No swim yet")
        assertEquals(0, swims().size)
    }

    @Test fun `the stroke is chosen by hand, and taken back`() {
        share("pool.fit", swimFile(start, List(4) { 30.0 }))
        waitFor("Stroke")
        assertEquals("Not guessed", null, swims().single().swim.stroke)
        tap("Breaststroke")
        waitChosen("Breaststroke")
        screen.onNodeWithText("Breaststroke").assertIsSelected()
        assertEquals(Stroke.BREASTSTROKE, swims().single().swim.stroke)
        tapIcon("Back")
        tap("Swimming")
        tap("Breaststroke") // on its card
        waitChosen("Breaststroke")
        tap("Breaststroke")
        screen.waitUntil(5_000) { swims().single().swim.stroke == null }
        tapIcon("Back")
        waitFor("Stroke not chosen")
    }

    @Test fun `a swim without its lengths shows its totals`() {
        share("totals.fit", swimFile(start, List(40) { 30.0 }, told = false))
        shown("Distance", "1000 m"); shown("Time", "20:00"); shown("Pace", "2:00 /100 m")
        waitFor("The file holds the totals only: the lengths, the sets and the best times are not known.")
        tapIcon("Back")
        tap("Swimming")
        screen.onNodeWithContentDescription("Add a swim").assertIsDisplayed()
    }

    @Test fun `a swim counts in the calendar and in the totals, next to the gym and the runs`() {
        val day = LocalDate.now()
        fun at(hour: Int) = day.atTime(hour, 0).toInstant(ZoneOffset.UTC)
        runBlocking {
            gym.finish(gym.startSession(null, at(8), ZoneOffset.UTC), at(9))
            db.importActivity(runFile(at(12), steady(1800, 3.0)), ZoneOffset.UTC)
            val swim = db.importActivity(swimFile(at(17), List(40) { 30.0 }, mapOf(20 to 60.0)), ZoneOffset.UTC)
            db.swim().setStroke(swim.id, Stroke.FREESTYLE)
        }
        tap("History")
        waitFor("${day.short()} · 20:00 · 1000 m")
        waitFor("2:00 /100 m · Freestyle")
        waitFor("1 workout · 1 run · 1 swim")
        waitFor(hasContentDescription(": Free workout, Run, Swim", substring = true))
        tap("Totals")
        waitFor("This week")
        shown("Swim", "1"); shown("Time", "20 min"); shown("Distance", "1000 m")
        shown("Run", "1"); shown("Distance", "5.40 km")
        shown("Workout", "1")
        tap("Calendar")
        tap("${day.short()} · 20:00 · 1000 m")
        waitFor("Pool swim")
    }

    @Test fun `a pain comes from a swim, and is asked about after the next one`() {
        val before = Instant.now().minus(Duration.ofDays(2)).truncatedTo(ChronoUnit.SECONDS)
        val first = runBlocking { db.importActivity(swimFile(before, List(40) { 30.0 }), ZoneOffset.UTC) }.id
        tap("Swimming")
        tap("20:00 · 2:00 /100 m")
        tap("Note a pain")
        waitFor("Swim · 1000 m")
        tap("Shoulder")
        tap("Save")
        waitFor("Pool swim")
        waitFor("Shoulder")
        val pain = runBlocking { db.body().observePains().first().single() }
        assertEquals(listOf(BodyPart.SHOULDER, "Swim · 1000 m", first), listOf(pain.part, pain.origin, pain.sessionId))
        // The next swim must start after the note.
        runBlocking { db.importActivity(swimFile(Instant.now().plusSeconds(60).truncatedTo(ChronoUnit.SECONDS), List(20) { 30.0 }), ZoneOffset.UTC) }
        tapIcon("Back")
        tap("10:00 · 2:00 /100 m")
        waitFor("Shoulder: how was it with this swim?")
    }

    @Test fun `the progress shows the weeks and the best times of a stroke`() {
        val today = LocalDate.now()
        runBlocking {
            listOf(30.0 to null, 25.0 to Stroke.FREESTYLE, 35.0 to Stroke.BREASTSTROKE).forEachIndexed { i, (seconds, stroke) ->
                val swim = db.importActivity(swimFile(today.atTime(8 + i, 0).toInstant(ZoneOffset.UTC), List(8) { seconds }), ZoneOffset.UTC)
                db.swim().setStroke(swim.id, stroke)
            }
        }
        tap("Swimming")
        waitFor("3 swims · 600 m")
        tap("Progress")
        shown("This week", "600 m")
        waitChosen("Breaststroke") // of the last swim
        waitFor("4:40"); waitFor("2:20 /100 m")
        tap("Freestyle")
        waitChosen("Freestyle")
        assertEquals("50, 100 and 200 m", 3, screen.onAllNodesWithText("1:40 /100 m").fetchSemanticsNodes().size)
        waitFor("0:50"); waitFor("3:20")
        tap("Not chosen")
        waitFor("4:00")
        tap("200 m")
        waitFor("Pool swim")
        shown("Time", "4:00")
    }
}
