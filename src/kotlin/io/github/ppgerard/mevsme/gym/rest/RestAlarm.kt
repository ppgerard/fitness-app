package io.github.ppgerard.mevsme.gym.rest

import android.Manifest
import android.app.AlarmManager
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import io.github.ppgerard.mevsme.MainActivity
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.tr
import java.time.Instant

/** Shows a notification, when the user allows them. */
fun show(context: Context, id: Int, notification: Notification) {
    val refused = Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    if (!refused) context.getSystemService(NotificationManager::class.java).notify(id, notification)
}

/** What a touch on a notification does. */
fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
    context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
)

/** On Android 12, the user can take the exact alarms away in the settings of the phone: asking for one would then close the app. */
fun AlarmManager.canBeExact() = Build.VERSION.SDK_INT < 31 || canScheduleExactAlarms()

/**
 * Alerts at the end of the rest, with the screen off too. Two ways lead to [over], and the first one counts:
 * - [RestService] keeps the app awake during the rest and shows the time left. Some phones ignore the alarm of an app
 *   that sleeps, or do not let its notifications vibrate: so the app stays awake, and vibrates by itself.
 * - the alarm clock of the system, for when the service was stopped.
 */
object RestAlarm {
    private const val RUNNING = "rest_timer"
    private const val OVER = "rest_end"
    private const val OVER_ID = 2
    const val RUNNING_ID = 1
    const val ENDS_AT = "endsAt"
    private val VIBRATION = longArrayOf(0, 400, 200, 400, 200, 800)
    val VIBRATION_MILLIS = VIBRATION.sum()

    private var alerted = 0L

    fun set(context: Context, endsAt: Instant) {
        val end = endsAt.toEpochMilli()
        context.getSystemService(AlarmManager::class.java).run { if (canBeExact()) setAlarmClock(AlarmManager.AlarmClockInfo(end, openApp(context)), ring(context, end)) }
        NotificationManagerCompat.from(context).cancel(OVER_ID)
        try {
            context.startForegroundService(Intent(context, RestService::class.java).putExtra(ENDS_AT, end))
        } catch (e: IllegalStateException) {
            // The screen was turned off at once: the alarm clock is left.
            if (Build.VERSION.SDK_INT < 31 || e !is ForegroundServiceStartNotAllowedException) throw e
            show(context, RUNNING_ID, running(context, end))
        }
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(ring(context, 0))
        context.stopService(Intent(context, RestService::class.java))
        NotificationManagerCompat.from(context).cancel(RUNNING_ID)
    }

    /** On the main thread only. */
    fun over(context: Context, end: Long) {
        if (alerted == end) return
        alerted = end
        context.getSystemService(AlarmManager::class.java).cancel(ring(context, end))
        NotificationManagerCompat.from(context).cancel(RUNNING_ID)
        vibrate(context)
        val late = (System.currentTimeMillis() - end) / 1000
        show(context, OVER_ID, builder(context, OVER)
            .setContentTitle(tr("Rest is over", "Repos terminé")).setContentText(if (late < 3) tr("Next set", "Série suivante") else tr("Next set. This alert is $late s late.", "Série suivante. Cette alerte a $late s de retard."))
            .setCategory(NotificationCompat.CATEGORY_ALARM).setPriority(NotificationCompat.PRIORITY_MAX).setAutoCancel(true).setTimeoutAfter(600_000).build())
    }

    /** Without it the phone vibrates, but shows nothing. */
    fun allowed(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun running(context: Context, end: Long): Notification {
        val left = end - System.currentTimeMillis()
        val view = RemoteViews(context.packageName, R.layout.rest_timer)
        view.setTextViewText(R.id.title, tr("Rest", "Repos"))
        view.setChronometer(R.id.time, SystemClock.elapsedRealtime() + left, null, true)
        view.setChronometerCountDown(R.id.time, true)
        return builder(context, RUNNING).setContentTitle(tr("Rest", "Repos")).setCustomContentView(view).setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setShowWhen(false).setOngoing(true).setOnlyAlertOnce(true).setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE).setTimeoutAfter(left.coerceAtLeast(1)).build()
    }

    /** As an alarm does: a notification or a silent mode has no say in it. */
    private fun vibrate(context: Context) {
        val vibrator = context.getSystemService(Vibrator::class.java)
        val effect = VibrationEffect.createWaveform(VIBRATION, -1)
        if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        else @Suppress("DEPRECATION") vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
    }

    private fun builder(context: Context, channel: String): NotificationCompat.Builder {
        val manager = context.getSystemService(NotificationManager::class.java)
        // A channel cannot be changed once it exists: these two replace the ones of 0.2.0.
        listOf("rest_running", "rest_over").forEach(manager::deleteNotificationChannel)
        // Of normal importance, without sound: the lock screen may hide what is less important.
        manager.createNotificationChannel(NotificationChannel(RUNNING, tr("Rest in progress", "Repos en cours"), NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null) })
        manager.createNotificationChannel(NotificationChannel(OVER, tr("Rest is over", "Repos terminé"), NotificationManager.IMPORTANCE_HIGH))
        return NotificationCompat.Builder(context, channel).setSmallIcon(R.drawable.ic_workout)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setContentIntent(openApp(context))
    }

    private fun ring(context: Context, end: Long) = PendingIntent.getBroadcast(
        context, 0, Intent(context, RestReceiver::class.java).putExtra(ENDS_AT, end), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class RestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        RestAlarm.over(context, intent.getLongExtra(RestAlarm.ENDS_AT, 0))
        context.stopService(Intent(context, RestService::class.java))
    }
}

/** Runs during a rest only. */
class RestService : Service() {
    private val timer = Handler(Looper.getMainLooper())
    private val awake by lazy { getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mevsme:rest").apply { setReferenceCounted(false) } }

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        val end = intent.getLongExtra(RestAlarm.ENDS_AT, 0)
        val left = (end - System.currentTimeMillis()).coerceAtLeast(0)
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, RestAlarm.RUNNING_ID, RestAlarm.running(this, end), type)
        awake.acquire(left + 10_000)
        timer.removeCallbacksAndMessages(null)
        timer.postDelayed({
            RestAlarm.over(this, end)
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }, left)
        timer.postDelayed({ stopSelf() }, left + RestAlarm.VIBRATION_MILLIS + 500)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        timer.removeCallbacksAndMessages(null)
        awake.release()
    }
}
