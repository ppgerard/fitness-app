package io.github.ppgerard.mevsme.watch.ui

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.run.runFile
import io.github.ppgerard.mevsme.run.steady
import io.github.ppgerard.mevsme.swim.swimFile
import io.github.ppgerard.mevsme.watch.FakeWebsite
import io.github.ppgerard.mevsme.watch.IntervalsIcu
import io.github.ppgerard.mevsme.watch.packed
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AutomaticImportTest : ScreenTest() {
    private val first = LocalDate.now().minusDays(20)
    private fun at(days: Long) = first.plusDays(days).atTime(8, 0).toInstant(ZoneOffset.UTC)
    /** What the website holds: a number, a type and a file. */
    private val there = mutableListOf(
        Triple(1L, "Run", packed(runFile(at(1), steady(1200, 3.0)))), Triple(2L, "Swim", packed(swimFile(at(2), List(8) { 30.0 }))),
        Triple(3L, "OpenWaterSwim", packed(runFile(at(3), steady(600, 1.0), sport = 5))),
    )
    private var isRefused = false
    private val site = FakeWebsite { path ->
        if (isRefused) 401 to ByteArray(0)
        else if ("activities" in path) 200 to there.filter { (number) -> "${first.plusDays(number)}" >= path.substringAfter("oldest=").take(10) }
            .joinToString(",", "[", "]") { (number, type) -> """{"id":"i$number","type":"$type","source":"SUUNTO","file_type":"fit","start_date_local":"${first.plusDays(number)}T08:00:00"}""" }.toByteArray()
        else there.find { "/i${it.first}/" in path }?.let { 200 to it.third } ?: (404 to ByteArray(0))
    }
    override fun website(key: String) = IntervalsIcu(key, site.address)
    @After fun close() = site.close()

    private fun runs() = runBlocking { db.run().observeRuns().first() }
    private fun swims() = runBlocking { db.swim().observeSwims().first() }

    @Test fun `the new runs and swims come once, and what is deleted stays so`() {
        isRefused = true
        tap("Running")
        tap("Set up the automatic import")
        screen.onNodeWithText("Connect").assertIsNotEnabled()
        screen.onNode(hasText("API key")).performScrollTo().performTextReplacement(" secret ")
        button("Connect").performScrollTo()
        tap("Connect")
        waitFor("intervals.icu refuses the key.")
        isRefused = false
        button("Connect").performScrollTo()
        tap("Connect")
        waitFor("1 new run. 1 new swim. 1 could not be read: a swim in open water, or a file the app does not know.")
        assertEquals(listOf(3600.0) to listOf(200.0), runs().map { it.run.metres } to swims().map { it.swim.metres })
        assertEquals("The spaces around the key are left out", setOf<String?>("API_KEY:secret"), site.asked.map { it.second }.toSet())

        runBlocking { gym.delete(runs().single().session) }
        there += Triple(5L, "Run", packed(runFile(at(5), steady(600, 3.0))))
        val before = site.asked.size
        tap("Check now")
        waitFor("1 new run.")
        assertEquals("Only the new one", listOf(1800.0), runs().map { it.run.metres })
        assertEquals("The list, then one file", 2, site.asked.size - before)

        isRefused = true // the key was replaced on the website
        tap("Check now")
        waitFor("intervals.icu refuses the key.")
        waitFor("Set it up once")
    }
}
