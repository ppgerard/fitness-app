package io.github.ppgerard.mevsme.run.ui

import android.content.Context
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.body.BodyPart
import io.github.ppgerard.mevsme.gym.monday
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.gym.ui.short
import io.github.ppgerard.mevsme.run.Sample
import io.github.ppgerard.mevsme.run.runFile
import io.github.ppgerard.mevsme.run.steady
import io.github.ppgerard.mevsme.swim.swimFile
import io.github.ppgerard.mevsme.ui.long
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
        shown("Time", "30:00"); shown("Pace", "5:33 /km"); shown("Climb", "42 m")
        waitFor("Per kilometre")
        shown("Average", "5:33 /km"); shown("Average", "155 bpm")
        shown("0.40", "5:33") // what is left after 5 km
        assertEquals("No lap on the watch", 0, screen.onAllNodesWithText("Laps").fetchSemanticsNodes().size)
        tapIcon("Back")
        tap("Running")
        waitFor("January 2027")
        waitFor("1 run · 5.40 km")
        screen.onNodeWithText("30:00 · 5:33 /km · 155 bpm").assertIsDisplayed()

        share("evening.fit" to file) // again: the same run opens
        waitFor("Climb")
        assertEquals(1, runs().size)
        waitFor("Delete this run") // it comes with the details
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
        shown("Step rate", "168 /min"); shown("Step length", "1.07 m") // 180 m in a minute
        shown("Average", "168 /min"); shown("Highest", "172 /min")
        shown("1", "5:33", "164"); shown("3", "5:33", "172")
        tapIcon("Back")
        tap("Running")
        tap("Progress")
        shown("Latest", "168 /min")
    }

    private fun switch(text: String) = screen.onNode(hasText(text) and isToggleable())
    private fun place(text: String) = switch(text).fetchSemanticsNode().boundsInRoot
    private fun waitOn(text: String, on: Boolean) = waitFor(hasText(text) and if (on) isOn() else isOff())

    @Test fun `the average stays while a finger is on a chart`() {
        val samples = (0..1200).map { Sample(it, it * 3.0, if (it < 600) 140 else 160) }
        share("run.fit" to runFile(start, samples))
        shown("Average", "150 bpm")
        val chart = screen.onNodeWithContentDescription("Chart of 151 values, from 140 bpm to 160 bpm").performScrollTo()
        chart.performTouchInput { down(centerLeft); moveBy(Offset(200f, 0f)); moveBy(Offset(100f, 0f)) }
        shown("Average", "150 bpm"); shown("Highest", "160 bpm")
        chart.performTouchInput { up() }
        shown("Average", "150 bpm"); shown("Highest", "160 bpm")
    }

    @Test fun `a trail counts in the weeks, not in the best times`() {
        val today = LocalDate.now()
        val hills = steady(1800, 3.0).map { Sample(it.second, it.metres, 150, altitude = 500 + it.second / 10.0, lat = 45 + it.second * 2e-5, lon = 6.0) }
        share("hills.fit" to runFile(today.atTime(8, 0).toInstant(ZoneOffset.UTC), hills, ascent = 180, kind = 3))
        waitFor("Trail run")
        waitOn("Trail run", true)
        waitFor(hasContentDescription("Route of the run")) // no map in the tests: the route alone
        shown("1", "5:33", "+33") // the height of a kilometre
        shown("Climb", "180 m"); shown("Lowest", "500 m"); shown("Highest", "680 m")
        tapIcon("Back")
        tap("Running")
        waitFor("Trail · 180 m of climb")
        shown("Distance", "5.40 km") // of this week
        tap("Progress")
        shown("This week", "5.40 km")
        assertEquals(0, screen.onAllNodesWithText("Best times").fetchSemanticsNodes().size)
        tap("Runs")
        tap("30:00 · 5:33 /km · 150 bpm")
        waitOn("Trail run", true)
        switch("6-minute test").assertIsNotEnabled()
        switch("6-minute test").performScrollTo()
        // The words are a part of the button, and it stays where it is: a second tap at the same place undoes the first one.
        val place = place("Trail run") to place("6-minute test")
        listOf(false, true, false).forEach { on ->
            screen.onNodeWithText("Left out of the best times", substring = true, useUnmergedTree = true).performClick()
            waitOn("Trail run", on)
            assertEquals(place, place("Trail run") to place("6-minute test"))
        }
        switch("6-minute test").assertIsEnabled()
        tapIcon("Back")
        tap("Progress")
        waitFor("Best times")
    }

    @Test fun `a slide shows the week before, then the progress`() {
        val today = LocalDate.now()
        val monday = today.monday
        runBlocking { listOf(monday.minusDays(16) to 1200, monday.minusDays(3) to 1800).forEach { (day, seconds) -> db.importActivity(runFile(day.atTime(8, 0).toInstant(ZoneOffset.UTC), steady(seconds, 3.0)), ZoneOffset.UTC) } }
        tap("Running")
        waitFor("No run yet. Last week: 5.40 km, 1 run.")
        screen.onNodeWithContentDescription("Week after").assertIsNotEnabled()
        slide(hasText("This week"), right = true, below = 60)
        waitFor("Last week")
        waitFor("1 run.") // nothing in the week before
        shown("Distance", "5.40 km")
        tapIcon("Week before")
        waitFor("No run. The week before: 3.60 km, 1 run.")
        tapIcon("Week before")
        shown("Distance", "3.60 km")
        screen.onNodeWithContentDescription("Week before").assertIsNotEnabled()
        repeat(3) { tapIcon("Week after") }
        waitFor("This week")
        slide(hasText("This week"), right = false, below = 60)
        waitFor("Distance per week")
        slide(hasText("Runs"), right = true, below = 50)
        waitFor("No run yet. Last week: 5.40 km, 1 run.")
    }

    @Test fun `a run counts in the calendar and in the week, next to the gym`() {
        val day = LocalDate.now()
        fun at(hour: Int) = day.atTime(hour, 0).toInstant(ZoneOffset.UTC)
        runBlocking {
            gym.finish(gym.startSession(null, at(8), ZoneOffset.UTC), at(9))
            listOf(12 to 1800, 14 to 1200).forEach { (hour, seconds) -> db.importActivity(runFile(at(hour), steady(seconds, 3.0)), ZoneOffset.UTC) }
        }
        tap("History")
        waitFor("${day.short()} · 30:00 · 5.40 km")
        screen.onNodeWithText("1 workout · 2 runs").assertExists()
        screen.onNode(hasContentDescription(": Free workout, Run, Run", substring = true)).assertExists()
        tap("Totals")
        waitFor("This week")
        shown("Runs", "2"); shown("Time", "50 min"); shown("Distance", "9.00 km")
        shown("Workout", "1"); shown("Time", "1 h 0 min"); shown("Sets", "0")
        tap("Calendar")
        tap("${day.short()} · 20:00 · 3.60 km")
        waitFor("5:33 /km")
    }

    @Test fun `a pain comes from a run, and is asked about after the next one`() {
        val before = Instant.now().minus(Duration.ofDays(2)).truncatedTo(ChronoUnit.SECONDS)
        val first = runBlocking { db.importActivity(runFile(before, steady(1800, 3.0)), ZoneOffset.UTC) }.id
        tap("Running")
        tap("30:00 · 5:33 /km · 150 bpm")
        waitFor("Per kilometre")
        screen.onNodeWithText("Note a pain").performScrollTo().performClick()
        waitFor("Run · 5.40 km")
        tap("Shin")
        tap("Save")
        waitFor("Per kilometre")
        val pain = runBlocking { db.body().observePains().first().single() }
        assertEquals(listOf(BodyPart.SHIN, "Run · 5.40 km", first, before.atZone(ZoneOffset.UTC).toLocalDate()), listOf(pain.part, pain.origin, pain.sessionId, pain.start))
        waitFor("Shin")
        assertEquals("Not asked about the run it comes from", 0, screen.onAllNodesWithText("Shin: how was it with this run?").fetchSemanticsNodes().size)
        // The next run must start after the note.
        val next = runBlocking { db.importActivity(runFile(Instant.now().plusSeconds(60).truncatedTo(ChronoUnit.SECONDS), steady(1200, 3.0)), ZoneOffset.UTC) }.id
        tapIcon("Back")
        tap("20:00 · 5:33 /km · 150 bpm")
        waitFor("Shin: how was it with this run?")
        tap("It hurt")
        screen.waitUntil(5_000) { runBlocking { db.body().observeAnswers().first() }.singleOrNull()?.let { it.cameBack && it.sessionId == next } == true }
    }

    @Test fun `the distance per week goes back in time`() {
        val today = LocalDate.now()
        runBlocking { listOf(0L to 1200, 13L * 7 to 1800, 14L * 7 to 600).forEach { (ago, seconds) -> db.importActivity(runFile(today.minusDays(ago).atTime(0, 5).toInstant(ZoneOffset.UTC), steady(seconds, 3.0)), ZoneOffset.UTC) } }
        tap("Running")
        tap("Progress")
        waitFor("The last 12 weeks")
        shown("This week", "3.60 km")
        screen.onNodeWithContentDescription("12 weeks after").assertIsNotEnabled()
        slide(hasText("The last 12 weeks"), right = true, below = 150) // on the chart itself
        shown("Total", "7.20 km"); shown("Average", "2.40 km"); shown("Most", "5.40 km") // over the three weeks since the first run
        waitGone("The last 12 weeks")
        screen.onNodeWithContentDescription("12 weeks before").assertIsNotEnabled()
        tapIcon("12 weeks after")
        waitFor("The last 12 weeks")
    }

    @Test fun `the progress shows the weeks, the best times and the zones`() {
        val today = LocalDate.now()
        runBlocking { listOf(30 to 2.5, 20 to 3.0).forEachIndexed { i, (minutes, speed) -> db.importActivity(runFile(today.atTime(8 + i, 0).toInstant(ZoneOffset.UTC), steady(minutes * 60, speed, 150)), ZoneOffset.UTC) } }
        tap("Running")
        tap("Progress")
        shown("This week", "8.10 km"); shown("Average", "8.10 km")
        screen.onNodeWithContentDescription("Chart of 12 values", substring = true).assertExists()
        waitFor("16:40") // 3 km at 3 m/s
        assertEquals("400 m, 1 km and 3 km", 3, screen.onAllNodesWithText("5:33 /km").fetchSemanticsNodes().size)
        assertEquals("Chart of 2 values, from 1.00 m to 1.20 m", screen.onNodeWithContentDescription("Chart of 2 values", substring = true).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        screen.onNodeWithText("Highest heart rate: 150 bpm, from your runs").assertExists()
        shown("5 Maximum", "135+ bpm", "100%", "50 min")

        screen.onNodeWithText("Change").performScrollTo().performClick()
        screen.onNode(hasSetTextAction()).performTextReplacement("200")
        tap("OK")
        waitFor("Highest heart rate: 200 bpm")
        shown("3 Steady", "140–159 bpm", "100%", "50 min")
        screen.onNodeWithText("Change").performScrollTo().performClick()
        tap("Use 150, from my runs")
        waitFor("Highest heart rate: 150 bpm, from your runs")

        screen.onNodeWithText("3 km").performScrollTo().performClick()
        waitFor("Per kilometre")
        shown("100%", "20 min") // the zones of this run only
        tapIcon("Back")
        waitFor("Best times")
    }

    @Test fun `the zones are those of the watch when its file tells them`() {
        share("run.fit" to runFile(start, steady(1200, 3.0, 150), zones = listOf(0f, 144f, 154f, 164f, 174f)))
        waitFor("Zones set on your watch, as in your last run.")
        shown("1 Very easy", "under 144 bpm", "0%"); shown("2 Easy", "144–153 bpm", "100%", "20 min"); shown("5 Maximum", "174+ bpm")
        assertEquals("Nothing to change here", 0, screen.onAllNodesWithText("Change").fetchSemanticsNodes().size)
    }

    @Test fun `the VMA is estimated, until a run is marked as a test`() {
        val today = LocalDate.now()
        val samples = steady(600, 2.5) + (1..360).map { Sample(600 + it, 1500 + 4.0 * it, 180) } + (1..240).map { Sample(960 + it, 2940 + 2.5 * it, 150) }
        runBlocking { db.importActivity(runFile(today.atTime(8, 0).toInstant(ZoneOffset.UTC), samples, laps = listOf(600, 960)), ZoneOffset.UTC) }
        tap("Running")
        tap("Progress")
        waitFor("VMA, estimated")
        // The fastest kilometre, in 4:10, tells 1410 m in 6 minutes: a little under what was run.
        screen.onNodeWithText("≈ 14.1 km/h").assertExists()
        screen.onNodeWithText("From 1 km in 4:10, ${today.long()}.").assertExists()
        screen.onNodeWithText("Open the run").performScrollTo().performClick()
        waitFor("Per kilometre") // first
        tap("Laps")
        waitFor("Per lap")
        waitFor("1.44 km · 6:00 · 180 bpm · 102% VMA")
        screen.onNodeWithText("they give your VMA: 14.4 km/h.", substring = true).performScrollTo().performClick()
        waitOn("6-minute test", true)
        waitFor("1.44 km · 6:00 · 180 bpm · 100% VMA") // the lap of the test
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
            "swim.fit" to swimFile(start, List(4) { 30.0 }), "bike.fit" to runFile(start, steady(600, 8.0), sport = 2), "photo.jpg" to ByteArray(500) { 7 },
        )
        waitFor("2 new runs.\n1 new swim.\n1 already there.\nbike.fit: it is neither a run nor a swim.\nphoto.jpg: it is not a FIT file.")
        tap("OK")
        tap("Running")
        waitFor("2 runs · 3.60 km") // the month
        assertEquals(2, screen.onAllNodesWithText("1.80 km").fetchSemanticsNodes().size)
    }
}
