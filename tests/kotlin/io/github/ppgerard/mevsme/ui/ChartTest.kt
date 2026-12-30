package io.github.ppgerard.mevsme.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChartTest {
    @Test fun `the scale of a chart is round and frames the values`() {
        assertEquals(listOf(60.0, 65.0, 70.0, 75.0), ticks(61.0, 74.0))
        assertEquals("A flat curve too", listOf(76.0, 78.0, 80.0), ticks(77.0, 77.0))
        assertEquals("Steps per minute, close to each other", listOf(161.0, 162.0, 163.0), ticks(161.0, 162.0, WHOLE))
        assertEquals("Paces", listOf(270.0, 300.0, 330.0, 360.0), ticks(280.0, 355.0, ROUND_TIMES))
        val random = Random(1)
        repeat(2_000) {
            val a = random.nextDouble(0.0, 300.0)
            val b = a + random.nextDouble(0.0, 100.0) * if (it % 5 == 0) 0.0 else 1.0
            val scale = ticks(a, b)
            assertTrue("$a..$b: $scale", scale.first() <= a + 1e-9 && scale.last() >= b - 1e-9 && scale.size in 3..6)
        }
    }
}
