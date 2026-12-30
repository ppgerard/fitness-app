package io.github.ppgerard.mevsme.watch

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The list is written as the description of the website says: the fields without a value are absent. */
@RunWith(AndroidJUnit4::class)
class IntervalsIcuTest {
    private val day = LocalDate.of(2027, 1, 4)
    private fun <T> ask(vararg answers: Pair<String, Pair<Int, ByteArray>>, question: suspend (IntervalsIcu, FakeWebsite) -> T): T =
        FakeWebsite { path -> answers.firstOrNull { it.first in path }?.second ?: (404 to ByteArray(0)) }.use { runBlocking { question(IntervalsIcu("secret", it.address), it) } }
    private fun problem(vararg answers: Pair<String, Pair<Int, ByteArray>>, question: suspend (IntervalsIcu) -> Any) = ask(*answers) { site, _ -> runCatching { question(site) }.exceptionOrNull()?.message }

    @Test fun `the runs and the swims with a file are listed`() {
        val list = """[
            {"id":"i5","type":"Run","source":"SUUNTO","file_type":"fit","start_date_local":"2027-01-06T07:35:18"},
            {"id":"i4","type":"TrailRun","source":"SUUNTO","file_type":"fit","start_date_local":"2027-01-05T07:35:18"},
            {"id":"i3","type":"Swim","source":"GARMIN_CONNECT","file_type":"fit","start_date_local":"2027-01-05T06:00:00"},
            {"id":"i2","type":"Ride","source":"SUUNTO","file_type":"fit","start_date_local":"2027-01-04T07:35:18"},
            {"id":"i1","type":"Run","source":"MANUAL","start_date_local":"2027-01-04T07:35:18"},
            {"id":"77","source":"STRAVA","start_date_local":"2027-01-04T07:35:18"}]"""
        ask("activities" to (200 to list.toByteArray())) { site, fake ->
            val listing = site.activities(day)
            assertEquals(listOf("i5" to day.plusDays(2), "i4" to day.plusDays(1), "i3" to day.plusDays(1)), listing.runsAndSwims.map { it.id to it.day })
            assertEquals(1, listing.fromStrava)
            assertEquals(listOf("/api/v1/athlete/0/activities?oldest=2027-01-04&fields=id,type,source,file_type,start_date_local" to "API_KEY:secret"), fake.asked.toList())
        }
    }

    @Test fun `a file comes compressed or not`() {
        val file = ByteArray(3000) { it.toByte() }
        ask("i1/file" to (200 to packed(file)), "i2/file" to (200 to file)) { site, _ -> listOf("i1", "i2").forEach { assertArrayEquals(file, site.file(it)) } }
        assertEquals("the file is damaged", problem("i1/file" to (200 to packed(file).copyOf(40))) { it.file("i1") })
        assertEquals("the website does not have it", problem { it.file("i1") })
    }

    @Test fun `each problem is told in words`() {
        assertEquals("intervals.icu refuses the key.", problem("activities" to (401 to ByteArray(0))) { it.activities(day) })
        assertEquals("intervals.icu asks to wait: too many files at once.", problem("activities" to (429 to ByteArray(0))) { it.activities(day) })
        assertEquals("intervals.icu does not answer as expected (503).", problem("activities" to (503 to ByteArray(0))) { it.activities(day) })
        listOf("<html>", "{}", """[{"id":"i1","type":"Run","file_type":"fit"}]""", """[{"id":"i1","type":"Run","file_type":"fit","start_date_local":"soon"}]""").forEach { text ->
            assertEquals(text, "intervals.icu gave a list that the app cannot read.", problem("activities" to (200 to text.toByteArray())) { it.activities(day) })
        }
        val closed = FakeWebsite { 200 to ByteArray(0) }.also { it.close() }.address
        assertEquals("No connection to intervals.icu.", runCatching { runBlocking { IntervalsIcu("secret", closed).activities(day) } }.exceptionOrNull()?.message)
    }
}
