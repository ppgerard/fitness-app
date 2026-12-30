package io.github.ppgerard.mevsme.ui

import java.time.DayOfWeek
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarTest {
    @Test fun `each day of a month is under its weekday, once`() {
        for (month in 0L..60) {
            val shown = YearMonth.of(2024, 1).plusMonths(month)
            val weeks = shown.weeks()
            assertEquals("$shown", (1..shown.lengthOfMonth()).toList(), weeks.flatten().filterNotNull().map { it.dayOfMonth })
            weeks.forEach { week ->
                assertEquals(7, week.size)
                week.forEachIndexed { i, day -> if (day != null) assertEquals("$day", DayOfWeek.of(i + 1), day.dayOfWeek) }
            }
        }
    }
}
