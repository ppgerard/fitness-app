package io.github.ppgerard.mevsme.body.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.body.Relapse
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import io.github.ppgerard.mevsme.ui.long
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h2000dp")
class NoFapScreenTest : ScreenTest() {
    private fun relapses() = runBlocking { db.body().observeRelapses().first() }.map { it.day }
    private fun cell(day: LocalDate, told: String) = hasContentDescription("${day.dayOfMonth} ${day.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}: $told")

    private fun show() = runBlocking { db.settings().edit { it.copy(showNoFap = true) } }

    @Test fun `the tracker shows once it is asked for in the settings`() {
        tap("Body")
        waitFor("Pain and injuries")
        assertEquals(0, screen.onAllNodesWithText("No fap").fetchSemanticsNodes().size)
        tapIcon("Settings")
        screen.onNode(hasText("Show the tracker") and hasRole(Role.Switch)).performScrollTo().performClick()
        tapIcon("Back")
        waitFor("No fap")
        waitFor("Log the last relapse: the days count from it.")
    }

    @Test fun `a relapse is logged on a day, counts the days, and is removed`() {
        show()
        val before = today.minusMonths(1).withDayOfMonth(15)
        tap("Body")
        tap("Calendar")
        tapIcon("Month before")
        waitFor(cell(before, "nothing logged"))
        screen.onNode(cell(before, "nothing logged")).performClick()
        tap("Log a relapse on ${before.long()}")
        waitFor(cell(before, "relapse"))
        waitFor("1 relapse")
        val days = (today.toEpochDay() - before.toEpochDay()).toInt()
        shown("$days days", "since the last relapse, ${before.long()}")
        waitFor(cell(before.plusDays(1), "without"))
        assertEquals("Before the first one, nothing is known", 1, screen.onAllNodes(cell(before.minusDays(1), "nothing logged")).fetchSemanticsNodes().size)

        tapIcon("Month after")
        waitFor("0 relapses")
        waitFor(cell(today, "without"))
        screen.onNode(cell(today, "without")).performClick()
        tap("Log a relapse today")
        shown("0 days", "since the last relapse, ${today.long()}")
        assertEquals(listOf(today, before), relapses())
        tap("Remove the relapse today")
        shown("$days days", "since the last relapse, ${before.long()}")
        assertEquals(listOf(before), relapses())
        tapIcon("Back")
        shown("$days days", "since the last relapse, ${before.long()}")
    }

    @Test fun `the days go on when the app stays open overnight`() {
        show()
        val last = today.minusDays(3)
        runBlocking { db.body().save(Relapse(last)) }
        tap("Body")
        shown("3 days", "since the last relapse, ${last.long()}")
        tap("Calendar")
        waitFor("Log a relapse today")
        today = today.plusDays(1)
        leaveAndComeBack()
        shown("4 days", "since the last relapse, ${last.long()}")
        tap("Log a relapse today")
        shown("0 days", "since the last relapse, ${today.long()}")
        assertEquals(listOf(today, last), relapses())
    }

    @Test fun `a day to come cannot be chosen`() {
        show()
        runBlocking { db.body().save(Relapse(today.minusDays(1))) }
        tap("Body")
        tap("Calendar")
        shown("1 day", "since the last relapse, ${today.minusDays(1).long()}")
        val past = YearMonth.from(today).let { month -> (1..month.lengthOfMonth()).map(month::atDay) }.count { it <= today }
        val cells = listOf("relapse", "without", "nothing logged").sumOf { screen.onAllNodes(hasContentDescription(": $it", substring = true)).fetchSemanticsNodes().size }
        assertEquals(past, cells)
    }
}
