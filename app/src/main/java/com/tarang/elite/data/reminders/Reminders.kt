package com.tarang.elite.data.reminders

import android.Manifest
import android.annotation.SuppressLint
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
import androidx.core.content.ContextCompat
import com.tarang.elite.MainActivity
import com.tarang.elite.R
import com.tarang.elite.TarangApp
import com.tarang.elite.data.db.AppDatabase
import com.tarang.elite.data.db.ReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Day helpers for [ReminderEntity.daysMask] (bit 0 = Monday … bit 6 = Sunday). */
object ReminderDays {
    const val EVERY_DAY = 0b1111111
    const val WEEKDAYS = 0b0011111
    fun has(mask: Int, dayOfWeek: Int): Boolean = mask and (1 shl (dayOfWeek - 1)) != 0
    fun toggle(mask: Int, dayOfWeek: Int): Int = mask xor (1 shl (dayOfWeek - 1))
    fun describe(mask: Int): String = when (mask) {
        EVERY_DAY -> "Every day"
        WEEKDAYS -> "Weekdays"
        0b1100000 -> "Weekends"
        0 -> "No days"
        else -> (1..7).filter { has(mask, it) }.joinToString(" ") {
            java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.UK)
        }
    }
}

/** Works out when a reminder next fires and keeps AlarmManager in step with the database. */
class ReminderScheduler(private val context: Context, private val db: AppDatabase) {

    private val dao get() = db.reminderDao()
    private val alarms get() = context.getSystemService(AlarmManager::class.java)

    fun reminders(): Flow<List<ReminderEntity>> = dao.all()

    suspend fun save(reminder: ReminderEntity): Long {
        val returned = dao.upsert(reminder)
        val id = if (reminder.id != 0L) reminder.id else returned
        dao.byId(id)?.let { schedule(it) }
        return id
    }

    suspend fun delete(id: Long) {
        cancel(id)
        dao.delete(id)
    }

    suspend fun rescheduleAll() {
        dao.allOnce().forEach { schedule(it) }
    }

    fun schedule(reminder: ReminderEntity) {
        val next = nextTrigger(reminder, LocalDateTime.now())
        if (!reminder.enabled || next == null) {
            cancel(reminder.id)
            return
        }
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Inexact but Doze-safe: no special alarm permission needed, usually within a few minutes.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pendingIntent(reminder.id))
    }

    private fun cancel(id: Long) {
        alarms.cancel(pendingIntent(id))
    }

    private fun pendingIntent(id: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        id.toInt(),
        Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val EXTRA_ID = "reminder_id"

        /** Next moment strictly after [now] on an enabled day and not past [ReminderEntity.endDate]. */
        fun nextTrigger(r: ReminderEntity, now: LocalDateTime): LocalDateTime? {
            if (r.daysMask == 0) return null
            val end = r.endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            for (offset in 0..7) {
                val date = now.toLocalDate().plusDays(offset.toLong())
                if (end != null && date.isAfter(end)) return null
                if (!ReminderDays.has(r.daysMask, date.dayOfWeek.value)) continue
                val at = date.atTime(r.hour, r.minute)
                if (at.isAfter(now)) return at
            }
            return null
        }
    }
}

object ReminderNotifications {
    const val CHANNEL_GENTLE = "reminders_gentle"
    const val CHANNEL_ALERT = "reminders_alert"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_GENTLE, "Gentle reminders", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Silent — appears quietly in the notification shade"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERT, "Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Sound or vibration, per your phone settings"
            },
        )
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // checked in canPost()
    fun show(context: Context, reminder: ReminderEntity) {
        if (!canPost(context)) return
        ensureChannels(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(
            context,
            if (reminder.gentle) CHANNEL_GENTLE else CHANNEL_ALERT,
        )
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(reminder.title)
            .setContentText("Tarang Elite")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (reminder.gentle) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(reminder.id.toInt(), notification)
        } catch (_: SecurityException) {
        }
    }
}

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/** Fires a reminder, then books its next occurrence. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? TarangApp ?: return
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_ID, -1L)
        if (id < 0) return
        val pending = goAsync()
        receiverScope.launch {
            try {
                val dao = app.container.database.reminderDao()
                val reminder = dao.byId(id)
                if (reminder != null && reminder.enabled) {
                    ReminderNotifications.show(app, reminder)
                    if (ReminderScheduler.nextTrigger(reminder, LocalDateTime.now()) == null) {
                        dao.upsert(reminder.copy(enabled = false)) // finished its run (e.g. 7-day block)
                    } else {
                        app.container.reminders.schedule(reminder)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Alarms are cleared on reboot and app updates — put them back. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? TarangApp ?: return
        val pending = goAsync()
        receiverScope.launch {
            try {
                app.container.reminders.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}
