package io.github.ppgerard.mevsme.gym

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(AndroidJUnit4::class)
class OpenReminderTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val start = Instant.parse("2027-01-04T17:00:00Z")
    private val session = Session(1, null, "Upper", LocalDate.of(2027, 1, 4), start)

    @Test fun `a session open for 3 hours is asked about, once`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        OpenReminder.follow(context, session, start)
        OpenReminder.follow(context, session, start + Duration.ofHours(1)) // the app was started again
        val alarm = alarms.scheduledAlarms.single()
        assertEquals(start + Duration.ofHours(3), Instant.ofEpochMilli(alarm.triggerAtMs))

        @Suppress("DEPRECATION") OpenReceiver().onReceive(context, shadowOf(alarm.operation).savedIntent)
        val shown = manager.activeNotifications.single().notification.extras
        assertEquals("Did you finish your workout?", shown.getString(Notification.EXTRA_TITLE))
        assertEquals("Upper started 3 hours ago and is still open.", shown.getString(Notification.EXTRA_TEXT))

        OpenReminder.follow(context, null)
        assertTrue("Finished: nothing left to ask", manager.activeNotifications.isEmpty() && alarms.scheduledAlarms.isEmpty())
        OpenReminder.follow(context, session, start + Duration.ofHours(4))
        assertTrue("Not at each start of the app", alarms.scheduledAlarms.isEmpty())
    }

    @Config(sdk = [31])
    @Test fun `without the right to exact alarms, it may come a little later`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        OpenReminder.follow(context, session, start)
        assertEquals(start + Duration.ofHours(3), Instant.ofEpochMilli(alarms.scheduledAlarms.single().triggerAtMs))
    }
}
