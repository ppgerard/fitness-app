package io.github.ppgerard.mevsme.ui

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.Settings
import io.github.ppgerard.mevsme.data.Theme
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.ui.ScreenTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest : ScreenTest() {
    private fun notifications(on: Boolean) =
        shadowOf(ApplicationProvider.getApplicationContext<Context>().getSystemService(NotificationManager::class.java)).setNotificationsEnabled(on)

    @Test fun `the theme is chosen, and the rest stays as it was`() {
        runBlocking { db.settings().edit { it.copy(unit = WeightUnit.LB) } }
        tapIcon("Settings")
        waitChosen("Auto")
        tap("Dark")
        waitChosen("Dark")
        assertEquals(Theme.DARK to WeightUnit.LB, runBlocking { db.settings().get() }.let { it.theme to it.unit })
        tap("Light")
        waitChosen("Light")
        assertEquals(Theme.LIGHT, runBlocking { db.settings().get() }.theme)
    }

    @Test fun `a tab is hidden from what is stored, and the last one stays`() {
        val two = Tab.entries.dropLast(2).fold(Settings()) { settings, tab -> settings.with(tab, false) }
        assertEquals(setOf(Tab.BODY, Tab.EXERCISES), Tab.entries.toSet() - two.hidden)
        val one = two.with(Tab.BODY, false)
        assertEquals("Two quick taps do not hide everything", one, one.with(Tab.EXERCISES, false))
        assertEquals(two, one.with(Tab.BODY, true))
        assertEquals("", Settings().with(Tab.BODY, false).with(Tab.BODY, true).hiddenTabs)
    }

    @Test fun `a tab is hidden, and comes back`() {
        fun tab(name: String) = screen.onAllNodes(hasText(name) and hasRole(Role.Tab)).fetchSemanticsNodes().size
        fun switch(name: String) = screen.onNode(hasText(name) and hasRole(Role.Switch)).performScrollTo()
        tap("Running")
        waitFor("No run yet")
        tapIcon("Settings") // there on each tab
        switch("Running").performClick()
        switch("Workout").performClick() // the first tab too
        switch("Swimming").performClick()
        waitGone("Map behind a run")
        assertEquals(setOf("WORKOUT", "RUNNING", "SWIMMING"), runBlocking { db.settings().get() }.hiddenTabs.split(",").toSet())
        tapIcon("Back")
        waitFor("No workout done yet") // the page of a hidden tab leaves its place to the first one shown
        assertEquals(listOf(0, 0, 0, 1, 1, 1), listOf("Workout", "Running", "Swimming", "History", "Body", "Exercises").map(::tab))
        tap("Body")
        waitFor("Body weight")
        tapIcon("Settings")
        listOf("History", "Body").forEach { switch(it).performClick() }
        waitFor(hasText("Exercises") and hasRole(Role.Switch) and isNotEnabled()) // one stays
        switch("Running").performClick()
        switch("Exercises").performClick()
        waitFor("Map behind a run")
        tapIcon("Back")
        waitFor("No run yet")
        assertEquals("One tab alone needs no bar", 0, screen.onAllNodes(hasRole(Role.Tab)).fetchSemanticsNodes().size)
    }

    @Test fun `the notifications are spoken of only when they are off`() {
        notifications(true)
        tapIcon("Settings")
        waitFor("Backup")
        assertEquals(0, screen.onAllNodesWithText("Allow the notifications").fetchSemanticsNodes().size)
        tapIcon("Back")
        notifications(false)
        tapIcon("Settings")
        waitFor("Allow the notifications")
        screen.onNodeWithText("Notifications").performScrollTo().assertIsDisplayed()
    }

    @Test fun `every licence can be read in the app`() {
        tapIcon("Settings")
        waitFor("About")
        screen.onNodeWithText("Licences").performScrollTo().performClick()
        val files = ApplicationProvider.getApplicationContext<Context>().assets.list("licences")!!.toSet()
        assertEquals(files, Licence.entries.map { it.file }.toSet())
        Licence.entries.forEach {
            tap(it.label)
            waitFor(hasText("Copyright", substring = true) or hasText("Apache License", substring = true))
            tapIcon("Back")
            waitFor(it.used)
        }
    }
}
