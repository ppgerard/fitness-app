package io.github.ppgerard.mevsme.gym.rest

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.ppgerard.mevsme.MainActivity
import io.github.ppgerard.mevsme.R
import java.time.Instant

/**
 * Alerts at the end of the rest, with the screen off too: the alarm clock of the system wakes the phone and
 * RestReceiver, even when the app was closed. The sound follows the mode of the phone; it always asks to vibrate.
 */
object RestAlarm {
    private const val RUNNING = "rest_running"
    private const val OVER = "rest_over"
    private const val RUNNING_ID = 1
    private const val OVER_ID = 2

    fun set(context: Context, endsAt: Instant) {
        val open = open(context)
        context.getSystemService(AlarmManager::class.java)
            .setAlarmClock(AlarmManager.AlarmClockInfo(endsAt.toEpochMilli(), open), ring(context))
        NotificationManagerCompat.from(context).cancel(OVER_ID)
        show(context, RUNNING_ID, NotificationCompat.Builder(context, RUNNING)
            .setContentTitle("Rest").setWhen(endsAt.toEpochMilli()).setUsesChronometer(true).setChronometerCountDown(true)
            .setOngoing(true).setSilent(true).setTimeoutAfter(endsAt.toEpochMilli() - System.currentTimeMillis()))
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(ring(context))
        NotificationManagerCompat.from(context).cancel(RUNNING_ID)
    }

    fun over(context: Context) {
        NotificationManagerCompat.from(context).cancel(RUNNING_ID)
        show(context, OVER_ID, NotificationCompat.Builder(context, OVER)
            .setContentTitle("Rest is over").setContentText("Next set").setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX).setAutoCancel(true).setTimeoutAfter(60_000))
    }

    /** Without it the alarm goes off, but nothing can be shown, played or vibrated. */
    fun allowed(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun show(context: Context, id: Int, notification: NotificationCompat.Builder) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(RUNNING, "Rest in progress", NotificationManager.IMPORTANCE_LOW))
        manager.createNotificationChannel(
            NotificationChannel(OVER, "Rest is over", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 800)
            },
        )
        val refused = Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (refused) return
        manager.notify(id, notification.setSmallIcon(R.drawable.ic_workout).setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setContentIntent(open(context)).build())
    }

    private fun open(context: Context) = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun ring(context: Context) = PendingIntent.getBroadcast(
        context, 0, Intent(context, RestReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class RestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = RestAlarm.over(context)
}
