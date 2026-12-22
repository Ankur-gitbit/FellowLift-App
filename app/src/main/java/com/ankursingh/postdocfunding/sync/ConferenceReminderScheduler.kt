package com.ankursingh.postdocfunding.sync

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ankursingh.postdocfunding.R
import com.ankursingh.postdocfunding.util.ConferenceEvent
import java.time.LocalDate
import java.time.ZoneId

/**
 * Per-event conference deadline reminder scheduler using AlarmManager + NotificationCompat
 * (reusing existing POST_NOTIFICATIONS permission).
 */
object ConferenceReminderScheduler {
    const val CHANNEL_ID = "fellowlift_conf_reminders"

    fun scheduleForEvent(context: Context, ev: ConferenceEvent): String {
        val targetIso = when {
            ev.abstractDeadline.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) -> ev.abstractDeadline
            ev.registrationDeadline.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) -> ev.registrationDeadline
            ev.startDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) -> ev.startDate
            else -> return "No dated deadline found to schedule a reminder — verify on Official Website."
        }
        val label = when (targetIso) {
            ev.abstractDeadline -> "Abstract deadline"
            ev.registrationDeadline -> "Registration deadline"
            else -> "Conference start"
        }
        val triggerDate = LocalDate.parse(targetIso).minusDays(7)
        val effectiveDate = if (triggerDate.isBefore(LocalDate.now())) LocalDate.now() else triggerDate
        val triggerMs = effectiveDate.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            .coerceAtLeast(System.currentTimeMillis() + 5_000L)

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildPendingIntent(context, ev.id, ev.title, "$label on $targetIso (TZ: ${ev.timeZone})")
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi) }
        return "Reminder set for $effectiveDate 09:00 ($label: $targetIso)"
    }

    fun cancelForEvent(context: Context, eventId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildPendingIntent(context, eventId, "", "")
        am.cancel(pi)
    }

    private fun buildPendingIntent(context: Context, eventId: String, title: String, body: String): PendingIntent {
        val intent = Intent(context, ConferenceReminderReceiver::class.java).apply {
            putExtra("event_id", eventId)
            putExtra("title", title)
            putExtra("body", body)
        }
        return PendingIntent.getBroadcast(
            context,
            eventId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class ConferenceReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title").orEmpty().ifBlank { "Conference Reminder" }
        val body = intent.getStringExtra("body").orEmpty()
        val id = intent.getStringExtra("event_id").orEmpty().hashCode()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    ConferenceReminderScheduler.CHANNEL_ID,
                    "Conference & Seminar Deadlines",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
        val notif = NotificationCompat.Builder(context, ConferenceReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.fellowlift_logo)
            .setContentTitle("Upcoming: $title")
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notif) }
    }
}
