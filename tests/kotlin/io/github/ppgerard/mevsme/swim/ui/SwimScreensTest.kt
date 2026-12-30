package io.github.ppgerard.mevsme.swim.ui

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.swim.Stroke
import io.github.ppgerard.mevsme.swim.swimFile
import java.time.Instant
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
        screen.onNodeWithContentDescription("Import swims").assertIsDisplayed()
    }
}
