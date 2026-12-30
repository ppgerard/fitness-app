package io.github.ppgerard.mevsme.run

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.AppDatabase
import io.github.ppgerard.mevsme.watch.Best
import io.github.ppgerard.mevsme.watch.Week
import io.github.ppgerard.mevsme.watch.importActivity
import io.github.ppgerard.mevsme.watch.weeks
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressTest {
    private val db = Room.inMemoryDatabaseBuilder<AppDatabase>(ApplicationProvider.getApplicationContext<Context>()).setDriver(AndroidSQLiteDriver()).build()
    private val monday = LocalDate.of(2027, 1, 4)

    @After fun close() = db.close()

    /** Runs that day at 18:00: [seconds] at [speed] m/s. */
    private suspend fun run(day: LocalDate, seconds: Int, speed: Double, heart: Int? = 150) =
        db.importActivity(runFile(day.atTime(18, 0).toInstant(ZoneOffset.UTC), steady(seconds, speed, heart)), ZoneOffset.UTC).id
    private suspend fun runs() = db.run().observeRuns().first()

    @Test fun `the weeks add up the runs from Monday to Sunday, and an empty one is there`() = runBlocking {
        run(monday.minusDays(1), 600, 3.0) // the Sunday of the week before
        run(monday, 1000, 3.0)
        run(monday.plusDays(6), 500, 4.0)
        assertEquals(
            listOf(Week(monday.minusWeeks(2), 0, 0.0, 0), Week(monday.minusWeeks(1), 1, 1800.0, 600), Week(monday, 2, 5000.0, 1500)),
            weeks(runs(), monday.plusDays(2), 3),
        )
    }

    @Test fun `the best time of each distance comes with its run`() = runBlocking {
        val long = run(monday, 2000, 3.0) // 6 km
        val fast = run(monday.plusDays(2), 300, 4.0) // 1.2 km
        assertEquals(
            listOf(Best(400, 100.0, fast, monday.plusDays(2)), Best(1000, 250.0, fast, monday.plusDays(2)), Best(3000, 1000.0, long, monday), Best(5000, 1666.667, long, monday)),
            db.run().observeBests().first().map { it.copy(seconds = Math.round(it.seconds * 1000) / 1000.0) },
        )
    }

    @Test fun `the distance of a heartbeat`() {
        assertEquals("3 m/s is 180 m in a minute, at 150 beats", 1.2, Run(1, 5400.0, 1800, heart = 150).metresPerBeat!!, 1e-9)
        assertNull("No heart rate", Run(1, 5400.0, 1800).metresPerBeat)
        assertNull("Too short", Run(1, 1500.0, 599, heart = 150).metresPerBeat)
    }

    @Test fun `each heart rate falls in one zone`() {
        assertEquals(listOf(96, 115, 134, 153, 172), zoneStarts(191)) // 95.5, 114.6, 133.7, 152.8 and 171.9
        val hearts = mapOf(95 to 1.0, 96 to 2.0, 114 to 4.0, 115 to 8.0, 134 to 16.0, 171 to 32.0, 172 to 64.0, 200 to 128.0)
        assertEquals("95 is under zone 1, and 200 above the highest", listOf(6.0, 8.0, 16.0, 32.0, 192.0), zones(hearts, zoneStarts(191)))
        assertEquals("A bound belongs to the zone it opens", listOf(0.0, 0.0, 0.0, 0.0, 1.0), zones(mapOf(180 to 1.0), zoneStarts(200)))
    }

    @Test fun `the zones are those of the last watch that tells them`() = runBlocking {
        assertNull(db.run().observeWatchZones().first())
        suspend fun add(day: Long, vararg zones: Float) = db.importActivity(runFile(monday.plusDays(day).atTime(18, 0).toInstant(ZoneOffset.UTC), steady(300, 3.0), zones = zones.toList()), ZoneOffset.UTC)
        add(2, 0f, 144f, 154f, 164f, 174f)
        add(0, 0f, 130f, 140f, 150f, 160f)
        add(4) // another watch, which does not tell them
        add(5, 0f, 144f, 0f, 0f, 0f) // no order: not zones
        assertEquals(listOf(0, 144, 154, 164, 174), zoneStarts(db.run().observeWatchZones().first()!!))
        assertEquals("Zone 1 has no lower end", listOf(3.0, 4.0, 0.0, 0.0, 8.0), zones(mapOf(60 to 1.0, 143 to 2.0, 144 to 4.0, 174 to 8.0), listOf(0, 144, 154, 164, 174)))
    }

    @Test fun `the time at each heart rate adds up over the last days`() = runBlocking {
        run(monday.minusDays(1), 600, 3.0, 140)
        run(monday, 600, 3.0, 140)
        run(monday.plusDays(1), 300, 3.0, 160)
        assertEquals(listOf(HeartTime(140, 600.0), HeartTime(160, 300.0)), db.run().observeHearts(monday).first())
    }

    @Test fun `the highest heart rate is one that was held, not a jump of the sensor`() = runBlocking {
        assertNull(db.run().observeHighest().first())
        val samples = (0..600).map { Sample(it, it * 3.0, if (it == 300) 230 else if (it in 400..404) 186 else if (it in 405..409) 185 else 150) }
        db.importActivity(runFile(monday.atTime(18, 0).toInstant(ZoneOffset.UTC), samples), ZoneOffset.UTC)
        assertEquals(185, db.run().observeHighest().first())
    }
}
