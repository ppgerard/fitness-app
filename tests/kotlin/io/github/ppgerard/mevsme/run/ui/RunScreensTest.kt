package io.github.ppgerard.mevsme.run.ui

import android.content.Context
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.body.BodyPart
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.gym.ui.short
import io.github.ppgerard.mevsme.run.Sample
import io.github.ppgerard.mevsme.run.importRun
import io.github.ppgerard.mevsme.run.runFile
import io.github.ppgerard.mevsme.run.steady
import io.github.ppgerard.mevsme.ui.long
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

    @Test fun `the step rate shows on the run, its kilometres and the progress`() {
        val samples = (0..1200).map { Sample(it, it * 3.0, 150, cadence = if (it < 600) 82.0 else 86.0) }
        share("steps.fit" to runFile(start, samples))
        waitFor("Step rate")
        screen.onNode(hasText("Steps / min") and hasText("168")).assertExists()
        screen.onNode(hasText("Step length") and hasText("1.07 m")).assertExists() // 180 m in a minute
        screen.onNodeWithText("168 /min on average").assertExists()
        screen.onNode(hasText("1") and hasText("5:33") and hasText("164")).assertExists()
        screen.onNode(hasText("3") and hasText("5:33") and hasText("172")).assertExists()
        tapIcon("Back")
        tap("Running")
        tap("Progress")
        waitFor("168 /min")
    }

    @Test fun `a run counts in the calendar and in the week, next to the gym`() {
        val day = LocalDate.now()
        fun at(hour: Int) = day.atTime(hour, 0).toInstant(ZoneOffset.UTC)
        runBlocking {
            gym.finish(gym.startSession(null, at(8), ZoneOffset.UTC), at(9))
            listOf(12 to 1800, 14 to 1200).forEach { (hour, seconds) -> db.importRun(runFile(at(hour), steady(seconds, 3.0)), ZoneOffset.UTC) }
        }
        tap("History")
        waitFor("${day.short()} · 30:00 · 5.40 km")
        screen.onNodeWithText("1 workout · 2 runs").assertExists()
        screen.onNode(hasContentDescription(": Free workout, Run, Run", substring = true)).assertExists()
        tap("Weeks")
        waitFor("This week")
        fun shown(what: String, value: String) = screen.onNode(hasText(what) and hasText(value)).assertExists()
        shown("Runs", "2"); shown("Time", "50 min"); shown("Distance", "9.00 km")
        shown("Workout", "1"); shown("Time", "1 h 0 min"); shown("Sets", "0")
        tap("Months")
        tap("${day.short()} · 20:00 · 3.60 km")
        waitFor("5:33 /km")
    }

    @Test fun `a pain comes from a run, and is asked about after the next one`() {
        val before = Instant.now().minus(Duration.ofDays(2)).truncatedTo(ChronoUnit.SECONDS)
        val first = runBlocking { db.importRun(runFile(before, steady(1800, 3.0)), ZoneOffset.UTC) }.id
        tap("Running")
        tap("5.40 km", 1)
        waitFor("Kilometres")
        screen.onNodeWithText("Note a pain").performScrollTo().performClick()
        waitFor("Run · 5.40 km")
        tap("Shin")
        tap("Save")
        waitFor("Kilometres")
        val pain = runBlocking { db.body().observePains().first().single() }
        assertEquals(listOf(BodyPart.SHIN, "Run · 5.40 km", first, before.atZone(ZoneOffset.UTC).toLocalDate()), listOf(pain.part, pain.origin, pain.sessionId, pain.start))
        waitFor("Shin")
        assertEquals("Not asked about the run it comes from", 0, screen.onAllNodesWithText("Did this pain come back?").fetchSemanticsNodes().size)
        // The next run must start after the note.
        val next = runBlocking { db.importRun(runFile(Instant.now().plusSeconds(60).truncatedTo(ChronoUnit.SECONDS), steady(1200, 3.0)), ZoneOffset.UTC) }.id
        tapIcon("Back")
        tap("3.60 km")
        waitFor("Did this pain come back?")
        tap("Yes")
        screen.waitUntil(5_000) { runBlocking { db.body().observeAnswers().first() }.singleOrNull()?.let { it.cameBack && it.sessionId == next } == true }
    }

    @Test fun `the progress shows the weeks, the best times and the zones`() {
        val today = LocalDate.now()
        runBlocking { listOf(30 to 2.5, 20 to 3.0).forEachIndexed { i, (minutes, speed) -> db.importRun(runFile(today.atTime(8 + i, 0).toInstant(ZoneOffset.UTC), steady(minutes * 60, speed, 150)), ZoneOffset.UTC) } }
        tap("Running")
        tap("Progress")
        waitFor("8.10 km") // this week
        screen.onNodeWithContentDescription("Chart of 12 values", substring = true).assertExists()
        waitFor("16:40") // 3 km at 3 m/s
        assertEquals("400 m, 1 km and 3 km", 3, screen.onAllNodesWithText("5:33 /km").fetchSemanticsNodes().size)
        assertEquals("Chart of 2 values, from 1.00 m to 1.20 m", screen.onNodeWithContentDescription("Chart of 2 values", substring = true).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        screen.onNodeWithText("Highest heart rate: 150 bpm, from your runs").assertExists()
        screen.onNode(hasText("5 · 135+") and hasText("100% · 50 min")).assertExists()

        screen.onNodeWithText("Change").performScrollTo().performClick()
        screen.onNode(hasSetTextAction()).performTextReplacement("200")
        tap("OK")
        waitFor("Highest heart rate: 200 bpm")
        screen.onNode(hasText("3 · 140–159") and hasText("100% · 50 min")).assertExists()
        screen.onNodeWithText("Change").performScrollTo().performClick()
        tap("Use 150, from my runs")
        waitFor("Highest heart rate: 150 bpm, from your runs")

        screen.onNodeWithText("3 km").performScrollTo().performClick()
        waitFor("Kilometres")
        waitFor("100% · 20 min") // the zones of this run only
        tapIcon("Back")
        waitFor("Best times")
    }

    @Test fun `the VMA is estimated, until a run is marked as a test`() {
        val today = LocalDate.now()
        val samples = steady(600, 2.5) + (1..360).map { Sample(600 + it, 1500 + 4.0 * it, 180) } + (1..240).map { Sample(960 + it, 2940 + 2.5 * it, 150) }
        runBlocking { db.importRun(runFile(today.atTime(8, 0).toInstant(ZoneOffset.UTC), samples, laps = listOf(600, 960)), ZoneOffset.UTC) }
        tap("Running")
        tap("Progress")
        waitFor("VMA, estimated")
        // The fastest kilometre, in 4:10, tells 1410 m in 6 minutes: a little under what was run.
        screen.onNodeWithText("≈ 14.1 km/h").assertExists()
        screen.onNodeWithText("From 1 km in 4:10, ${today.long()}.").assertExists()
        screen.onNodeWithText("Open the run").performScrollTo().performClick()
        waitFor("Laps")
        screen.onNode(hasText("1.44 km") and hasText("102%")).assertExists()
        screen.onNodeWithContentDescription("6-minute test").performScrollTo().performClick()
        waitFor("VMA 14.4 km/h")
        waitFor("100%") // the lap of the test
        tapIcon("Back")
        waitFor("VMA, from a test")
        screen.onNodeWithText("≈ 50").assertExists() // 3.5 x 14.4 = 50.4
        screen.onNodeWithText("6-minute test: 1440 m, ${today.long()}.").assertExists()
        screen.onNodeWithText("Paces").performScrollTo().performClick()
        waitFor("Time for a distance")
        listOf("0:50", "1:40", "4:10", "14.4").forEach { screen.onNode(hasText("100%") and hasText(it)).assertExists() }
        screen.onNode(hasText("80%") and hasText("5:13")).assertExists() // 11.52 km/h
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
