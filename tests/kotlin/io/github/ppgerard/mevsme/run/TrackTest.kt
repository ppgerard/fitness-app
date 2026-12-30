package io.github.ppgerard.mevsme.run

import io.github.ppgerard.mevsme.watch.FitWriter
import io.github.ppgerard.mevsme.watch.UnreadableFile
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackTest {
    private val start = Instant.parse("2027-01-04T17:00:00Z")
    private val paris = ZoneId.of("Europe/Paris")
    private fun problem(bytes: ByteArray) = (runCatching { readRun(bytes, paris) }.exceptionOrNull() as UnreadableFile).message

    @Test fun `a distance that the watch writes late does not make a fast start`() {
        // As the Suunto does: for 8 s the heart rate only, then 34 m at once. The run itself is at 2.5 m/s.
        val run = readRun(runFile(start, listOf(Sample(0, 0.0)) + (1..7).map { Sample(it, heart = 102) } + (0..400).map { Sample(8 + it, 34 + it * 2.5) }), paris)
        assertEquals(setOf(400), run.moments().map { Math.round(it.pace).toInt() }.toSet())
    }

    @Test fun `an even run gives its distance, time, heart rate and kilometres`() {
        val run = readRun(runFile(start, steady(1000, 2.5), ascent = 12, utcOffset = 3600), ZoneOffset.UTC)
        assertEquals(start, run.start)
        assertEquals("The clock of the watch, not the one of the phone", ZoneOffset.ofHours(1), run.zone)
        assertEquals(listOf<Any?>(2500.0, 1000, 150, 150, 12), listOf(run.metres, run.moving, run.heart, run.maxHeart, run.ascent))
        val parts = run.kilometres()
        assertEquals(listOf(1000.0 to 400.0, 1000.0 to 400.0, 500.0 to 200.0), parts.map { it.metres to it.seconds })
        assertEquals(emptyList<Any>(), run.laps())
        assertEquals("Without the clock of the watch", paris, readRun(runFile(start, steady(10, 3.0), utcOffset = null), paris).zone)
    }

    @Test fun `a pause does not count in the pace, but counts in a best time`() {
        val first = steady(400, 2.5) // 1 km, then 2 minutes of rest, then 1 km
        val samples = first + steady(400, 2.5, from = Sample(520, 1000.0))
        listOf(
            "told by the watch" to runFile(start, samples, stops = listOf(400..520)),
            "a silence of the watch" to runFile(start, samples),
        ).forEach { (how, file) ->
            val run = readRun(file, paris)
            assertEquals(how, 800, run.moving)
            assertEquals(how, 920, run.seconds)
            assertEquals(how, listOf(400.0, 400.0), run.kilometres().map { it.seconds })
            assertEquals(how, 400.0, run.best(1000.0)!!, 1e-6)
            assertEquals("$how: the rest is in it", 920.0, run.best(2000.0)!!, 1e-6)
            assertEquals(how, 800.0, run.hearts().values.sum(), 1e-6)
        }
    }

    @Test fun `the best time is found in the middle, between two points`() {
        // 3 m/s, then 5 m/s for 1000 m, then 3 m/s; one point every 7 seconds
        val metres = { t: Int -> if (t <= 100) 3.0 * t else if (t <= 300) 300 + 5.0 * (t - 100) else 1300 + 3.0 * (t - 300) }
        val run = readRun(runFile(start, (0..600 step 7).map { Sample(it, metres(it)) }), paris)
        assertEquals(200.0, run.best(1000.0)!!, 2.0)
        assertEquals("200 s at 5 m/s and 160 s at 3 m/s", 1480.0, run.farthest(360)!!, 10.0)
        assertNull(run.best(5000.0))
        assertNull(run.farthest(3600))
    }

    @Test fun `the step rate is a mean over the time in motion, for each part too`() {
        // 10 minutes at 160 steps, 5 at 175 (a half step on one leg), and a pause between, when the watch counts some steps
        val samples = (0..600).map { Sample(it, it * 3.0, cadence = 80.0) } + (601..700).map { Sample(it, 1800.0, cadence = 20.0) } + (701..1000).map { Sample(it, 1800 + (it - 700) * 4.0, cadence = 87.5) }
        val run = readRun(runFile(start, samples, laps = listOf(700), stops = listOf(600..700)), paris)
        assertEquals("(600 x 160 + 300 x 175) / 900", 165, run.cadence)
        assertEquals(listOf<Int?>(160, 175), run.laps().map { it.cadence })
        assertEquals(listOf<Int?>(160, 175), run.moments(100).let { listOf(it[10], it[90]) }.map { it.cadence })
        assertEquals("3000 m in 900 s at 165 steps", 1.21, Run(1, 3000.0, 900, cadence = 165).step!!, 0.005)
        assertNull(Run(1, 3000.0, 900).step)
    }

    @Test fun `the curves have the pace, the heart rate and the altitude at each step`() {
        val samples = (0..600).map { Sample(it, if (it <= 300) 2.0 * it else 600 + 4.0 * (it - 300), if (it < 300) 120 else 160, 100 + it / 10.0) }
        val moments = readRun(runFile(start, samples), paris).moments(100)
        assertEquals(101, moments.size)
        assertEquals(1800.0, moments.last().metres, 1e-9)
        assertEquals("2 m/s, then 4 m/s", listOf(500.0, 250.0), listOf(moments[10], moments[90]).map { it.pace })
        assertEquals(listOf<Int?>(120, 160), listOf(moments[10], moments[90]).map { it.heart })
        assertEquals(109.0, moments[10].altitude!!, 0.11) // 180 m, after 90 s
    }

    @Test fun `the route is drawn north up, with its true shape`() {
        // 0.01 degree to the north, then 0.02 to the east, at 60 degrees north, where a degree of longitude is half as long
        val run = readRun(runFile(start, listOf(Sample(0, lat = 60.0, lon = 5.0), Sample(5, lat = 60.01, lon = 5.0), Sample(10, lat = 60.01, lon = 5.02))), paris)
        val (a, b, c) = flat(run)
        assertEquals(1112.0, a.y, 2.0)
        assertEquals(0.0, b.y, 0.5)
        assertEquals("As far to the east as to the north", 1112.0, c.x, 2.0)
        assertEquals(0.0, a.x, 0.5)
    }

    @Test fun `standing still before the start is not in a best time`() {
        val still = (0..60).map { Sample(it, 0.0, 90) }
        val run = readRun(runFile(start, still + steady(300, 4.0, from = Sample(61, 0.0))), paris)
        assertEquals(250.0, run.best(1000.0)!!, 1.01)
    }

    @Test fun `laps come from the watch, with the end when it forgot it`() {
        val run = readRun(runFile(start, steady(900, 3.0), laps = listOf(300, 600)), paris)
        assertEquals(listOf(900.0 to 300.0, 900.0 to 300.0, 900.0 to 300.0), run.laps().map { it.metres to it.seconds })
        assertEquals("One lap is the whole run", emptyList<Any>(), readRun(runFile(start, steady(900, 3.0), laps = listOf(900)), paris).laps())
    }

    @Test fun `the totals of the watch are kept only when the points agree`() {
        val near = readRun(runFile(start, steady(1000, 3.0), totalMetres = 3010.0, totalSeconds = 1003.2, heart = 152), paris)
        assertEquals(listOf<Any?>(3010.0, 1003, 152), listOf(near.metres, near.moving, near.heart))
        val wrong = readRun(runFile(start, steady(1000, 3.0), totalMetres = 2000.0, totalSeconds = 700.0, heart = 120), paris)
        assertEquals(listOf<Any?>(3000.0, 1000, 150), listOf(wrong.metres, wrong.moving, wrong.heart))
    }

    @Test fun `values spread over several messages of a second come together, and missing distances are filled in`() {
        val run = readRun(runFile(start, listOf(Sample(0, 0.0, 100), Sample(0, lat = 45.0, lon = 5.0), Sample(4, heart = 120), Sample(8, 20.0, 130, 251.4, cadence = 85.0), Sample(9))), paris)
        assertEquals(listOf(0.0, 10.0, 20.0, 20.0), run.points.map { it.metres })
        assertEquals(45.0, run.points.first().lat!!, 1e-6)
        assertEquals(100, run.points.first().heart)
        assertEquals(251.4, run.points[2].altitude!!, 0.01)
        assertEquals("Steps of both legs", 170, run.cadence)
    }

    @Test fun `without distance, the positions give it`() {
        val run = readRun(runFile(start, (0..100).map { Sample(it, lat = 45.0 + it * 0.00003, lon = 5.0) }), paris) // 0.003 degree of latitude
        assertEquals(333.6, run.metres, 0.5)
        assertNull(run.heart)
    }

    @Test fun `what is not a run is refused`() {
        assertEquals("it holds no activity", problem(FitWriter().message(0, Triple(0, FitWriter.Type.ENUM, 4)).bytes()))
        assertEquals("it holds no measure", problem(runFile(start, listOf(Sample(0, 0.0)))))
    }

    @Test fun `a heart rate holds until the next one, not over a silence`() {
        // The watch writes it every second time, then nothing for 30 s, then again.
        val samples = steady(120, 3.0, null).map { Sample(it.second, it.metres, if (it.second in 60..89 || it.second % 2 == 1) null else if (it.second < 60) 140 else 160, cadence = if (it.second % 3 == 0) 85.0 else null) }
        val run = readRun(runFile(start, samples), ZoneOffset.UTC)
        assertEquals("58 is the last second with 140, and it holds for 10 more", mapOf(140 to 69.0, 160 to 30.0), run.hearts())
        assertEquals(170, run.cadence)
        assertEquals(listOf(140, null, 160), listOf(59, 75, 91).map { run.points[it].heart })
    }
}
