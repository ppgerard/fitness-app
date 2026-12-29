package io.github.ppgerard.mevsme.run.ui

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.run.Sample
import io.github.ppgerard.mevsme.run.runFile
import io.github.ppgerard.mevsme.run.steady
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows

@RunWith(AndroidJUnit4::class)
class RunScreensTest : ScreenTest() {
    private val start = Instant.parse("2027-01-04T17:00:00Z")
    private fun runs() = runBlocking { db.run().observeRuns().first() }

    /** Another app shares these files. */
    private fun share(vararg files: Pair<String, ByteArray>) {
        val resolver = Shadows.shadowOf(ApplicationProvider.getApplicationContext<Context>().contentResolver)
        shared = files.map { (name, bytes) -> Uri.parse("content://watch/$name").also { resolver.registerInputStream(it, bytes.inputStream()) } }
    }

    @Test fun `a shared run opens at once, is listed, and can be deleted`() {
        val file = runFile(start, steady(1800, 3.0, 155), ascent = 42)
        share("evening.fit" to file)
        waitFor("5.40 km")
        listOf("30:00", "5:33 /km", "42 m").forEach { screen.onNodeWithText(it).assertIsDisplayed() }
        waitFor("Kilometres")
        screen.onNodeWithText("5:33 /km on average").assertExists()
        screen.onNodeWithText("400 m").performScrollTo() // what is left after 5 km
        assertEquals("No lap on the watch", 0, screen.onAllNodesWithText("Laps").fetchSemanticsNodes().size)
        tapIcon("Back")
        tap("Running")
        waitFor("January 2027")
        screen.onNodeWithText("30:00 · 5:33 /km · 155 bpm").assertIsDisplayed()

        share("evening.fit" to file) // again: the same run opens
        waitFor("Climb")
        assertEquals(1, runs().size)
        screen.onNodeWithText("Delete this run").performScrollTo().performClick()
        waitFor("Delete this run?")
        tap("Delete")
        waitFor("No run yet")
        assertEquals(0, runs().size)
    }

    @Test fun `several files give a report, with the reason of each refusal`() {
        share(
            "a.fit" to runFile(start, steady(600, 3.0)), "b.fit" to runFile(start.plusSeconds(86_400), steady(600, 3.0)), "c.fit" to runFile(start, steady(600, 3.0)),
            "swim.fit" to runFile(start, listOf(Sample(0, 0.0), Sample(60, 50.0)), sport = 5), "photo.jpg" to ByteArray(500) { 7 },
        )
        waitFor("2 new runs.\n1 already there.\nswim.fit: it is not a run.\nphoto.jpg: it is not a FIT file.")
        tap("OK")
        tap("Running")
        waitFor("3.60 km") // the month
        assertEquals(2, screen.onAllNodesWithText("1.80 km").fetchSemanticsNodes().size)
    }
}
