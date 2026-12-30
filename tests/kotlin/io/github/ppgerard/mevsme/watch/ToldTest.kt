package io.github.ppgerard.mevsme.watch

import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.run.DISTANCES
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ToldTest {
    private val zone = ZoneId.of("America/New_York")
    private val now = Instant.parse("2027-01-05T02:00:00Z") // the 4th, 21:00 there
    private val today = LocalDate.of(2027, 1, 4)
    private fun session(told: Told) = told.session(Sport.RUN, "Run", null, now, zone)

    @Test fun `today it has just ended, another day it is at noon`() {
        assertEquals(listOf(now.minusSeconds(1800), now), session(Told(today, 5000.0, 1800)).let { listOf(it.startedAt, it.endedAt) })
        assertEquals("2027-01-03T17:00:00Z", session(Told(today.minusDays(1), 5000.0, 1800)).startedAt.toString())
        assertEquals("It stays on its day", "2027-01-04T05:00:00Z", session(Told(today, 90_000.0, 80_000)).startedAt.toString())
    }

    @Test fun `corrected on the same day, it keeps its start`() {
        val old = session(Told(today, 5000.0, 1800)).copy(id = 7)
        val same = Told(today, 6000.0, 2000).session(Sport.RUN, "Run", old, now.plusSeconds(9000), zone)
        assertEquals(old.copy(endedAt = old.startedAt.plusSeconds(2000)), same)
        assertEquals("2027-01-02T17:00:00Z", Told(today.minusDays(2), 6000.0, 2000).session(Sport.RUN, "Run", old, now, zone).startedAt.toString())
    }

    @Test fun `it is a best time over its own distance only`() {
        fun distances(metres: Double) = Told(today, metres, 1800).distances(DISTANCES)
        assertEquals(listOf(5000), distances(5000.0))
        assertEquals(listOf(5000), distances(5080.0))
        assertEquals("Too short, or too long to tell", emptyList<Int>(), distances(4990.0) + distances(5200.0))
    }
}
