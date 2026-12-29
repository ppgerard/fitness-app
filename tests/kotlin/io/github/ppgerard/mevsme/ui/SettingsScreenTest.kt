package io.github.ppgerard.mevsme.ui

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
        waitFor("✓ As the phone")
        tap("Dark")
        waitFor("✓ Dark")
        assertEquals(Theme.DARK to WeightUnit.LB, runBlocking { db.settings().get() }.let { it.theme to it.unit })
        tap("Light")
        waitFor("✓ Light")
        assertEquals(Theme.LIGHT, runBlocking { db.settings().get() }.theme)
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
        screen.onNodeWithText("Rest on the lock screen").assertIsDisplayed()
    }
}
