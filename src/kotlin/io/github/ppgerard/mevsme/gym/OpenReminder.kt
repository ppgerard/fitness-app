package io.github.ppgerard.mevsme.gym

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.ppgerard.mevsme.R
import io.github.ppgerard.mevsme.gym.rest.canBeExact
import io.github.ppgerard.mevsme.gym.rest.openApp
import io.github.ppgerard.mevsme.gym.rest.show
import io.github.ppgerard.mevsme.gym.ui.sessionName
import io.github.ppgerard.mevsme.tr
import java.time.Instant

/** Asks about a session still open after [LONG_SESSION]: its end was probably forgotten. */
object OpenReminder {
    private const val CHANNEL = "workout_open"
    private const val ID = 3 // 1 and 2 are the rest
    private const val NAME = "name"

    /** To call with the open session each time it changes, null when there is none. */
    fun follow(context: Context, open: Session?, now: Instant = Instant.now()) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (open == null) {
            alarms.cancel(ring(context, ""))
            NotificationManagerCompat.from(context).cancel(ID)
        } else if (!open.isLong(now)) { // else it was already asked: not again at each start of the app
            val at = (open.startedAt + LONG_SESSION).toEpochMilli()
            if (alarms.canBeExact()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring(context, open.name))
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring(context, open.name))
        }
    }

    fun ask(context: Context, intent: Intent) {
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, tr("Workout left open", "Séance restée ouverte"), NotificationManager.IMPORTANCE_DEFAULT))
        show(context, ID, NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_workout)
            .setContentTitle(tr("Did you finish your workout?", "As-tu fini ta séance ?")).setContentText(sessionName(intent.getStringExtra(NAME).orEmpty()).let {
                tr("$it started ${LONG_SESSION.toHours()} hours ago and is still open.", "$it a commencé il y a ${LONG_SESSION.toHours()} heures, et est toujours ouverte.")
            })
            .setContentIntent(openApp(context)).setAutoCancel(true).build())
    }

    private fun ring(context: Context, name: String) = PendingIntent.getBroadcast(
        context, 0, Intent(context, OpenReceiver::class.java).putExtra(NAME, name), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class OpenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = OpenReminder.ask(context, intent)
}
