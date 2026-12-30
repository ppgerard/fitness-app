package io.github.ppgerard.mevsme.run

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class OutlineTest {
    private val start = Instant.parse("2027-01-04T17:00:00Z")
    private fun track(place: (Int) -> Pair<Double, Double>?) =
        readRun(runFile(start, (0..600).map { second -> place(second).let { Sample(second, second * 3.0, lat = it?.first, lon = it?.second) } }), ZoneOffset.UTC)

    @Test fun `the outline of a square is a square`() {
        // At 60 degrees north, a degree of longitude is half as long.
        val square = track { s -> val side = 150.0; val at = s % 150 / side * 0.004
            when (s / 150) { 0 -> 60.0 to 5 + 2 * at; 1 -> 60 + at to 5.008; 2 -> 60.004 to 5.008 - 2 * at; 3 -> 60.004 - at to 5.0; else -> 60.0 to 5.0 } }
        val dots = points(outline(square))
        assertEquals(60, dots.size)
        assertEquals(0f to 1f, dots.first()) // south-west: the bottom left
        assertTrue(dots.all { (x, y) -> minOf(x, y, 1 - x, 1 - y) < 0.02f })
        assertTrue("$dots", listOf(0f to 0f, 0f to 1f, 1f to 0f, 1f to 1f).all { corner -> dots.any { (x, y) -> Math.abs(x - corner.first) < 0.08f && Math.abs(y - corner.second) < 0.08f } })
    }

    @Test fun `a run without positions has no outline`() {
        assertEquals("", outline(track { null }))
        assertEquals(emptyList<Pair<Float, Float>>(), points(""))
    }
}
