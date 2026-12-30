package io.github.ppgerard.mevsme.watch.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.swim.Stroke
import io.github.ppgerard.mevsme.watch.Best
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h1200dp")
class ToldScreensTest : ScreenTest() {
    private fun field(name: String): SemanticsNodeInteraction = screen.onNode(hasText(name) and hasSetTextAction())
    private fun tapBelow(text: String) { waitFor(text); screen.onNodeWithText(text).performScrollTo().performClick() }
    private fun runs() = runBlocking { db.run().observeRuns().first() }
    private fun swims() = runBlocking { db.swim().observeSwims().first() }

    @Test fun `a run without the watch is entered, corrected and deleted`() {
        tap("Running")
        waitFor("No run yet")
        tapIcon("Add a run")
        tap("Enter by hand")
        waitFor("Distance and time")
        screen.onNodeWithText("Save").assertIsNotEnabled()
        field("Distance").performTextReplacement("5")
        field("min").performTextReplacement("25")
        waitFor("5:00 /km")
        field("s").performTextReplacement("30")
        waitFor("5:06 /km")
        field("bpm").performTextReplacement("20")
        screen.onNodeWithText("Save").assertIsNotEnabled()
        field("bpm").performTextReplacement("152")
        tap("Save")
        waitFor("25:30 · 5:06 /km · 152 bpm")
        val run = runs().single()
        assertEquals(listOf(today, 5000.0, 1530, 152), listOf(run.session.day, run.run.metres, run.run.seconds, run.run.heart))
        assertEquals(listOf(Best(5000, 1530.0, run.session.id, today)), runBlocking { db.run().observeBests().first() })

        tap("25:30 · 5:06 /km · 152 bpm")
        waitFor("Entered by hand")
        tapBelow("Correct")
        waitFor("Correct the run")
        field("Distance").performTextReplacement("4,2")
        field("h").performTextReplacement("1")
        tap("Save")
        shown("4.20 km", "Distance")
        shown("1:25:30", "Time")
        assertEquals("No best time any more", emptyList<Best>(), runBlocking { db.run().observeBests().first() })
        tapBelow("Delete this run")
        tap("Delete")
        waitFor("No run yet")
        assertEquals(0, runs().size)
    }

    @Test fun `a swim without the watch is entered in metres, with its stroke`() {
        tap("Swimming")
        waitFor("No swim yet")
        tapIcon("Add a swim")
        tap("Enter by hand")
        waitFor("Distance and time")
        field("Distance").performTextReplacement("1000")
        field("min").performTextReplacement("20")
        waitFor("2:00 /100 m")
        tap("Breaststroke")
        tap("Save")
        waitFor("20:00 · 2:00 /100 m")
        assertEquals(listOf(1000.0, 1200, Stroke.BREASTSTROKE), swims().single().swim.let { listOf(it.metres, it.seconds, it.stroke) })
        tap("20:00 · 2:00 /100 m")
        waitFor("Entered by hand")
        tapBelow("Correct")
        waitFor("Correct the swim")
        waitFor(hasText("1000") and hasSetTextAction())
        tapIcon("Back")
        tapBelow("Delete this swim")
        waitFor(hasText("It has no file: it is lost for good.", substring = true))
        tap("Delete")
        waitFor("No swim yet")
    }
}
