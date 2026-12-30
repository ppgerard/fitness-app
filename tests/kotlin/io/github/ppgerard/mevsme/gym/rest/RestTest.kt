package io.github.ppgerard.mevsme.gym.rest

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.Vibrator
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ppgerard.mevsme.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowPowerManager
import java.time.Instant
import java.util.concurrent.TimeUnit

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

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val alarms = Shadows.shadowOf(context.getSystemService(AlarmManager::class.java))
    private val vibrator = Shadows.shadowOf(context.getSystemService(Vibrator::class.java))
    private fun shown() = manager.activeNotifications.map { it.notification.channelId }

    @Before fun allowed() = ShadowAlarmManager.setCanScheduleExactAlarms(true) // as on a phone, when the app is installed

    /** Starts a rest of a minute. Returns its service. */
    private fun startRest(): ServiceController<RestService> {
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        RestAlarm.set(context, Instant.now().plusSeconds(60))
        return Robolectric.buildService(RestService::class.java, Shadows.shadowOf(context).nextStartedService).create().startCommand(0, 1)
    }

    @Test fun `the app counts the rest itself, and vibrates as an alarm`() {
        val service = startRest()
        val timer = Shadows.shadowOf(service.get()).lastForegroundNotification
        assertEquals("rest_timer", timer.channelId)
        assertEquals("On the lock screen", Notification.VISIBILITY_PUBLIC, timer.visibility)
        assertTrue("The phone stays awake", ShadowPowerManager.getLatestWakeLock().isHeld)

        ShadowLooper.idleMainLooper(58, TimeUnit.SECONDS)
        assertFalse("Not before the end", vibrator.isVibrating)
        ShadowLooper.idleMainLooper(2, TimeUnit.SECONDS)
        assertTrue(vibrator.isVibrating)
        if (Build.VERSION.SDK_INT >= 31) assertEquals(VibrationAttributes.USAGE_ALARM, (vibrator.vibrationAttributesFromLastVibration as VibrationAttributes).usage)
        else assertEquals(AudioAttributes.USAGE_ALARM, vibrator.audioAttributesFromLastVibration?.usage)
        assertTrue("rest_end" in shown())
        assertTrue("The alarm clock has nothing left to do", alarms.scheduledAlarms.isEmpty())

        ShadowLooper.idleMainLooper(4, TimeUnit.SECONDS)
        assertTrue(Shadows.shadowOf(service.get()).isStoppedBySelf)
        service.destroy()
        assertFalse("The phone may sleep again", ShadowPowerManager.getLatestWakeLock().isHeld)
    }

    @Test fun `without the service, the alarm clock alerts, once`() {
        startRest().destroy()
        @Suppress("DEPRECATION") val alarm = Shadows.shadowOf(alarms.scheduledAlarms.single().operation).savedIntent
        RestReceiver().onReceive(context, alarm)
        assertTrue(vibrator.isVibrating)
        assertTrue("rest_end" in shown())
        manager.cancelAll()
        RestReceiver().onReceive(context, alarm)
        assertEquals(emptyList<String>(), shown())
    }

    @Test fun `a stopped rest does not alert`() {
        startRest()
        RestAlarm.cancel(context)
        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertEquals(RestService::class.java.name, Shadows.shadowOf(context).nextStoppedService.component!!.className)
    }

    /** On Android 12, the user can take the exact alarms away in the settings of the phone. */
    @Config(sdk = [31])
    @Test fun `without the right to exact alarms, the app alone counts the rest`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val service = startRest()
        assertTrue(alarms.scheduledAlarms.isEmpty())
        ShadowLooper.idleMainLooper(61, TimeUnit.SECONDS)
        assertTrue(vibrator.isVibrating && "rest_end" in shown())
        service.destroy()
    }
}
