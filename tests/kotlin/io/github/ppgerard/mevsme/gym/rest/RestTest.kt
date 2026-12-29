package io.github.ppgerard.mevsme.gym.rest

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class RestTest {
    private val now = Instant.ofEpochSecond(1000)

    @Test fun `the time changes before and during the rest`() {
        val idle = Settings(restSeconds = 120)
        assertEquals(idle.copy(restSeconds = 130), idle.restChanged(+10, now))
        assertEquals("10 s at least", 10, idle.restChanged(-500, now).restSeconds)
        val running = idle.copy(restEndsAt = now.plusSeconds(60))
        assertEquals(running.copy(restSeconds = 110, restEndsAt = now.plusSeconds(50)), running.restChanged(-10, now))
        val ending = idle.copy(restEndsAt = now.plusSeconds(5))
        assertEquals("Shortened to nothing, it stops", idle.copy(restSeconds = 110), ending.restChanged(-10, now))
        assertEquals("A finished rest does not start again", idle.copy(restSeconds = 130), idle.copy(restEndsAt = now.minusSeconds(5)).restChanged(+10, now))
        assertEquals(listOf("0:05", "1:35", "10:00"), listOf(5, 95, 600).map(::clock))
    }

    @Test fun `the end of the rest alerts with sound and vibration`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val manager = context.getSystemService(NotificationManager::class.java)
        RestAlarm.set(context, Instant.now().plusSeconds(60))
        assertEquals(listOf("rest_running"), manager.activeNotifications.map { it.notification.channelId })
        RestReceiver().onReceive(context, Intent())
        val shown = manager.activeNotifications.single().notification
        assertEquals("rest_over", shown.channelId)
        val channel = manager.getNotificationChannel(shown.channelId)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertTrue(channel.shouldVibrate())
    }
}
