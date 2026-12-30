package io.github.ppgerard.mevsme.run

import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.gym.Sport
import io.github.ppgerard.mevsme.watch.Best
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VmaTest {
    private val day = LocalDate.of(2027, 1, 4)
    private fun run(id: Long, day: LocalDate, sixMinutes: Double?, isTest: Boolean) = PastRun(
        Session(id, null, "Run", day, day.atTime(18, 0).toInstant(ZoneOffset.UTC), day.atTime(19, 0).toInstant(ZoneOffset.UTC), Sport.RUN), Run(id, 5000.0, 1800, sixMinutes = sixMinutes, isTest = isTest),
    )

    @Test fun `a test of 6 minutes gives the VMA and the VO2max`() {
        val vma = vma(listOf(run(1, day, 1500.0, true), run(2, day, 1600.0, false)), emptyList())!!
        assertEquals(15.0, vma.kmh, 1e-9)
        assertEquals("3.5 x VMA", 52.5, vma.vo2max, 1e-9)
        assertEquals(1L, vma.from.sessionId)
        assertNull("Nothing marked, nothing known", vma(listOf(run(2, day, 1600.0, false)), emptyList()))
    }

    @Test fun `a best time estimates the VMA by the formula of Riegel`() {
        // 5 km in 20 min: 5000 x (6 / 20) ^ (1 / 1.06) = 1605.7 m in 6 minutes
        assertEquals(16.06, estimate(Best(5000, 1200.0, 1, day))!!.kmh, 0.01)
        // The other way round, it gives the time back.
        assertEquals(1200.0, 360 * Math.pow(5000 / (estimate(Best(5000, 1200.0, 1, day))!!.kmh * 100), 1.06), 1e-6)
        assertEquals("6 minutes are 6 minutes", 15.0, estimate(Best(1500, 360.0, 1, day))!!.kmh, 1e-9)
        assertNull("Too short for the formula", estimate(Best(1000, 209.0, 1, day)))
        assertNull("The formula is wrong on a marathon", estimate(Best(42_195, 4 * 3600.0, 1, day)))
    }

    @Test fun `the last test counts, unless a later run says better`() {
        val test = run(1, day, 1500.0, true)
        val fast = Best(5000, 1200.0, 2, day.plusDays(7)) // 16.1 km/h
        val slow = Best(5000, 1800.0, 3, day.plusDays(7)) // 11 km/h
        assertEquals("The best of the estimates", 2L to false, vma(emptyList(), listOf(slow, fast))!!.let { it.from.sessionId to it.isTest })
        assertEquals("An easy run after the test says nothing", 1L, vma(listOf(test), listOf(slow))!!.from.sessionId)
        assertEquals("A better run after the test", 2L, vma(listOf(test), listOf(slow, fast))!!.from.sessionId)
        assertEquals("The test is newer", 1L, vma(listOf(test), listOf(fast.copy(day = day)))!!.from.sessionId)
        assertEquals("The last test, even slower", 14.0, vma(listOf(test, run(4, day.plusDays(60), 1400.0, true)), listOf(fast))!!.kmh, 1e-9)
    }

    @Test fun `the paces are parts of the VMA`() {
        val vma = Vma(15.0, true, Best(1500, 360.0, 1, day))
        assertEquals("15 km/h is 4 min per km", 240.0, vma.seconds(1000.0, 1.0), 1e-9)
        assertEquals(80.0, vma.seconds(400.0, 1.2), 1e-9)
        assertEquals("12 km/h", 0.8, vma.part(Part(0.0, 60.0, 200.0, 60.0, null)), 1e-9)
    }
}
