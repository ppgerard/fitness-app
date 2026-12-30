package io.github.ppgerard.mevsme.body.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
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

    private fun days(days: String, last: LocalDate) = waitFor(hasContentDescription("$days since the last relapse, ${last.long()}"))
    /** Not in the part of the page that shows at first. */
    private fun tapBelow(text: String) { waitFor(text); screen.onNodeWithText(text).performScrollTo().performClick() }

    @Test fun `the tracker shows once it is asked for in the settings`() {
        tap("Body")
        waitFor("Pain and injuries")
        assertEquals(0, screen.onAllNodesWithText("No fap").fetchSemanticsNodes().size)
        tapIcon("Settings")
        screen.onNode(hasText("Show the tracker") and hasRole(Role.Switch)).performScrollTo().performClick()
        tapIcon("Back")
        waitFor("No fap")
        tap("Start")
        tap("Start today")
        days("0 days", today)
        waitFor("This is the start. Tomorrow is day 1.")
        waitFor("1 day to 1 day")
        assertEquals(listOf(today), relapses())
    }

    @Test fun `a relapse is logged on a day, counts the days, and is removed`() {
        show()
        val before = today.minusMonths(1).withDayOfMonth(15)
        tap("Body")
        tap("Start")
        screen.onNodeWithContentDescription("Month before").performScrollTo().performClick()
        waitFor(cell(before, "nothing logged"))
        screen.onNode(cell(before, "nothing logged")).performScrollTo().performClick()
        tapBelow("Log a relapse on ${before.long()}")
        waitFor(cell(before, "relapse"))
        val count = (today.toEpochDay() - before.toEpochDay()).toInt()
        days("$count days", before)
        waitFor(cell(before.plusDays(1), "held"))
        waitFor("${before.lengthOfMonth() - 15} days held")
        assertEquals("Before the first one, nothing is known", 1, screen.onAllNodes(cell(before.minusDays(1), "nothing logged")).fetchSemanticsNodes().size)

        screen.onNodeWithContentDescription("Month after").performScrollTo().performClick()
        waitFor(cell(today, "held"))
        screen.onNode(cell(today, "held")).performScrollTo().performClick()
        tapBelow("Log a relapse today")
        days("0 days", today)
        waitFor("A relapse does not erase what you did. You held ${count - 1} days before, and you can do it again.")
        waitFor(hasContentDescription("1 week: reached"))
        assertEquals(listOf(today, before), relapses())
        tapBelow("Remove the relapse today")
        days("$count days", before)
        assertEquals(listOf(before), relapses())
        tapIcon("Back")
        days("$count days", before)
    }

    @Test fun `your reason and an urge that passed are kept`() {
        show()
        runBlocking { db.body().save(Relapse(today.minusDays(12))) }
        tap("Body")
        waitFor("2 days to 2 weeks")
        tap("Open")
        waitFor("To be the one who decides", part = true) // until you write your own
        tapBelow("Change")
        waitFor(hasSetTextAction() and hasText("To be the one who decides", substring = true))
        screen.onNode(hasSetTextAction()).performTextReplacement("To be free")
        tapBelow("Save")
        waitFor("To be free")
        screen.onNodeWithText("I feel an urge").performScrollTo().performClick()
        waitFor("Breathe in")
        waitFor("To be free")
        tap("It passed, I held")
        shown("1", "Urge held")
        assertEquals(listOf("To be free", 1), runBlocking { db.settings().get() }.let { listOf(it.noFapReason, it.urgesHeld) })
    }

    @Test fun `the days go on when the app stays open overnight`() {
        show()
        val last = today.minusDays(3)
        runBlocking { db.body().save(Relapse(last)) }
        tap("Body")
        days("3 days", last)
        tap("Open")
        waitFor("Log a relapse today")
        today = today.plusDays(1)
        leaveAndComeBack()
        days("4 days", last)
        tapBelow("Log a relapse today")
        days("0 days", today)
        assertEquals(listOf(today, last), relapses())
    }

    @Test fun `a day to come cannot be chosen`() {
        show()
        runBlocking { db.body().save(Relapse(today.minusDays(1))) }
        tap("Body")
        tap("Open")
        days("1 day", today.minusDays(1))
        val past = YearMonth.from(today).let { month -> (1..month.lengthOfMonth()).map(month::atDay) }.count { it <= today }
        val cells = listOf("relapse", "held", "nothing logged").sumOf { screen.onAllNodes(hasContentDescription(": $it", substring = true)).fetchSemanticsNodes().size }
        assertEquals(past, cells)
    }
}
