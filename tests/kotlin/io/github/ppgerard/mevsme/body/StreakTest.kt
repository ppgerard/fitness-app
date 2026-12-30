package io.github.ppgerard.mevsme.body

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakTest {
    private val today = LocalDate.of(2027, 3, 31)
    /** Relapses, so many days ago. */
    private fun streak(vararg ago: Int) = Streak(ago.map { Relapse(today.minusDays(it.toLong())) }, today)

    @Test fun `the days count from the last relapse, and the longest time is kept`() {
        streak(5, 40, 60).run {
            assertEquals(5, now)
            assertEquals("From 40 to 5 days ago, both left out", 34, longest)
            assertFalse(isRecord)
            assertEquals(Goal(7, "1 week"), next)
        }
        assertEquals(12, streak(12).longest)
        assertFalse("Nothing to beat yet", streak(12).isRecord)
        assertTrue(streak(12, 20).isRecord)
        assertEquals("Two days in a row", 0, streak(0, 1).longest)
    }

    @Test fun `the last days leave out the relapses, and what is not known`() {
        streak(5, 10, 40).run { assertEquals(listOf(30, 28), listOf(recent, held)) }
        streak(4).run { assertEquals("Known since 4 days ago only", listOf(4, 4), listOf(recent, held)) }
        streak(29, 50).run { assertEquals(listOf(30, 29), listOf(recent, held)) }
        streak(30, 50).run { assertEquals("Just out of the 30 days", listOf(30, 30), listOf(recent, held)) }
        streak(0).run { assertEquals(listOf(0, 0), listOf(recent, held)) }
    }

    @Test fun `there is always a next goal`() {
        assertEquals(Goal(1, "1 day"), streak(0).next)
        assertEquals("A goal reached today is behind", Goal(14, "2 weeks"), streak(7).next)
        assertEquals(Goal(730, "2 years"), streak(365).next)
        assertEquals(Goal(730, "2 years"), streak(729).next)
        assertEquals(Goal(1095, "3 years"), streak(730).next)
    }

    @Test fun `the message says what matters on that day`() {
        assertEquals("This is the start. Tomorrow is day 1.", streak(0).message)
        assertEquals("A relapse does not erase what you did. You held 19 days before, and you can do it again.", streak(0, 20).message)
        assertEquals("1 week reached today. Well done!", streak(7, 30).message)
        assertEquals("3 days to a new record.", streak(5, 13).message)
        assertEquals("As long as the longest one", "1 day to a new record.", streak(5, 11).message)
        assertEquals("A record: you never held this long. Each day makes it longer.", streak(5, 10).message)
        assertTrue((1..400).all { streak(it).message.isNotEmpty() })
    }
}
