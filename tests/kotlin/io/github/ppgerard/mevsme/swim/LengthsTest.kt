package io.github.ppgerard.mevsme.swim

import io.github.ppgerard.mevsme.watch.UnreadableFile
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class LengthsTest {
    private val start = Instant.parse("2027-01-06T11:30:00Z")
    private val paris = ZoneId.of("Europe/Paris")
    private fun read(file: ByteArray) = readSwim(file, paris)
    private fun problem(file: ByteArray) = (runCatching { read(file) }.exceptionOrNull() as UnreadableFile).message

    @Test fun `a swim has its totals, its pool and its clock`() {
        val swim = readSwim(swimFile(start, List(40) { 30.4 }, mapOf(20 to 60.0), utcOffset = 3600), ZoneOffset.UTC)
        assertEquals(listOf(start, ZoneOffset.ofHours(1), 25.0, 1000.0, 1216), listOf(swim.start, swim.zone, swim.pool, swim.metres, swim.moving))
        assertEquals("With the rest", 1276.0, swim.seconds.toDouble(), 1.0)
        assertEquals("Without the clock of the watch", paris, read(swimFile(start, listOf(30.0), utcOffset = null)).zone)
    }

    @Test fun `a stop at the wall cuts the swim in sets, a second of rounding does not`() {
        val times = List(4) { 28.7 } + List(8) { 31.3 } + List(2) { 25.0 }
        for (idle in listOf(false, true)) {
            val swim = read(swimFile(start, times, mapOf(4 to 20.0, 12 to 45.0), idle = idle))
            val sets = swim.sets()
            assertEquals(listOf(100.0, 200.0, 50.0), sets.map { it.metres })
            listOf(114.8, 250.4, 50.0).zip(sets).forEach { (seconds, set) -> assertEquals(seconds, set.seconds, 1e-6) }
            assertEquals(20.0, sets[0].rest!!, 1.0)
            assertEquals(45.0, sets[1].rest!!, 1.0)
            assertEquals("Nothing after the last set", null, sets[2].rest)
            assertEquals(65.0, swim.rest, 2.0)
            assertEquals(125.2, sets[1].pace, 1e-6)
        }
    }

    @Test fun `a rest is right when the starts written by the watch fall behind`() {
        val swim = read(swimFile(start, List(40) { 27.6 } + List(4) { 25.0 }, mapOf(40 to 60.0), behind = true))
        assertEquals(listOf(1000.0, 100.0), swim.sets().map { it.metres })
        assertEquals("Not 24 s more, lost in 40 roundings", 60.0, swim.rest, 1.0)
        assertEquals(1264.0, swim.seconds.toDouble(), 1.0)
    }

    @Test fun `a wait before the first length is not a rest`() {
        val swim = read(swimFile(start, List(8) { 30.0 }, mapOf(0 to 20.0, 4 to 45.0)))
        assertEquals(start, swim.start)
        assertEquals(listOf(100.0, 100.0), swim.sets().map { it.metres })
        assertEquals(45.0, swim.rest, 1.0)
    }

    @Test fun `a best time is made of whole lengths, and a rest inside counts`() {
        val swim = read(swimFile(start, listOf(30.0, 24.0, 23.0, 30.0, 20.0, 20.0), mapOf(4 to 60.0)))
        assertEquals("The two after the rest", 40.0, swim.best(50)!!, 1e-6)
        assertEquals("100 m from the start, not through the rest", 107.0, swim.best(100)!!, 1e-6)
        assertEquals("Longer than the swim", null, swim.best(200))
        val rested = read(swimFile(start, List(4) { 25.0 }, mapOf(2 to 30.0)))
        assertEquals("No 100 m without the rest", 130.0, rested.best(100)!!, 1e-6)
    }

    @Test fun `the distances depend on the pool`() {
        val fifty = read(swimFile(start, List(4) { 50.0 }, pool = 50.0))
        assertEquals(listOf(50.0, 100.0, 200.0), listOf(50, 100, 200).map { fifty.best(it) })
        val third = read(swimFile(start, List(6) { 40.0 }, pool = 33.33))
        assertEquals("50 m is no whole number of lengths, 100 m is three", listOf(null, 120.0, 240.0), listOf(50, 100, 200).map { third.best(it) })
        val yards = read(swimFile(start, List(8) { 25.0 }, pool = 22.86))
        assertEquals(listOf(null, null), listOf(50, 100).map { yards.best(it) })
        assertEquals("The size of the pool, from the distance", 25.0, read(swimFile(start, List(8) { 30.0 }, pool = null, metres = 200.0)).pool!!, 1e-6)
    }

    @Test fun `the pace is told each 50 m, without the rests`() {
        val swim = read(swimFile(start, listOf(30.0, 32.0, 24.0, 26.0, 28.0), mapOf(2 to 40.0)))
        assertEquals(listOf(50.0 to 124.0, 100.0 to 100.0, 125.0 to 112.0), swim.paces().map { (metres, pace) -> metres to Math.round(pace * 1000) / 1000.0 })
        assertEquals("Each length of a long pool", listOf(50.0, 100.0), read(swimFile(start, listOf(50.0, 55.0), pool = 50.0)).paces().map { it.first })
    }

    @Test fun `without its lengths a swim keeps its totals`() {
        val swim = read(swimFile(start, List(40) { 30.0 }, mapOf(20 to 60.0), told = false))
        assertEquals(listOf(1000.0, 1200, 1260), listOf(swim.metres, swim.moving, swim.seconds))
        assertEquals(listOf(emptyList<Any>(), emptyList<Any>(), null), listOf(swim.sets(), swim.paces(), swim.best(100)))
    }

    @Test fun `the lengths are right when the watch disagrees with them`() {
        assertEquals(1000.0, read(swimFile(start, List(40) { 30.0 }, metres = 1500.0)).metres, 1e-6)
    }

    @Test fun `the files that are no pool swim are refused with the reason`() {
        assertEquals("it is a swim in open water, and the app reads pool swims only", problem(swimFile(start, List(4) { 30.0 }, kind = 18)))
        assertEquals("it holds no length", problem(swimFile(start, List(4) { 30.0 }, told = false, metres = null)))
    }
}
