package com.example.periodvibe.utils

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.periodvibe.domain.model.NotificationType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @SuppressLint("ScheduleExactAlarm")
    fun schedule(type: NotificationType, dateTime: LocalDateTime, title: String, message: String) {
        try {
            cancel(type)

            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("title", title)
                putExtra("message", message)
                putExtra("notification_type", type.name)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCodeForType(type),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val triggerAtMillis = dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

            if (triggerAtMillis > System.currentTimeMillis()) {
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                    alarmManager.canScheduleExactAlarms()
                ) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
                record(type, triggerAtMillis, repeating = false)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancel(type: NotificationType) {
        try {
            val intent = Intent(context, NotificationReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCodeForType(type),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            clearRecord(type)
        }
    }

    fun cancelAll() {
        NotificationType.entries.forEach { cancel(it) }
    }

    fun cancelPredictionReminders() {
        PREDICTION_TYPES.forEach { cancel(it) }
    }

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleDaily(
        type: NotificationType,
        startDateTime: LocalDateTime,
        title: String,
        message: String
    ) {
        try {
            cancel(type)

            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("title", title)
                putExtra("message", message)
                putExtra("notification_type", type.name)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCodeForType(type),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val firstTriggerAt = startDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (firstTriggerAt > System.currentTimeMillis()) {
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    firstTriggerAt,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
                record(type, firstTriggerAt, repeating = true)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun scheduleInSeconds(type: NotificationType, seconds: Long, title: String, message: String) {
        val dateTime = LocalDateTime.now().plusSeconds(seconds)
        schedule(type, dateTime, title, message)
    }

    fun scheduleDailyReschedule() {
        try {
            val now = LocalDateTime.now()
            val firstTriggerAt = LocalDateTime.of(LocalDate.now(), MAINTENANCE_TIME)
                .let { if (it.isAfter(now)) it else it.plusDays(1) }
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val pendingIntent = reschedulePendingIntent(PendingIntent.FLAG_UPDATE_CURRENT)
                ?: return
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                firstTriggerAt,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelDailyReschedule() {
        try {
            reschedulePendingIntent(PendingIntent.FLAG_UPDATE_CURRENT)?.let {
                alarmManager.cancel(it)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun isDailyRescheduleScheduled(): Boolean =
        try {
            reschedulePendingIntent(PendingIntent.FLAG_NO_CREATE) != null
        } catch (e: Exception) {
            false
        }

    private fun reschedulePendingIntent(flag: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_RESCHEDULE,
            Intent(context, RescheduleReceiver::class.java),
            flag or PendingIntent.FLAG_IMMUTABLE
        )

    fun scheduledAll(): List<ScheduledAlarm> =
        NotificationType.entries
            .mapNotNull { type ->
                scheduledAt(type)?.let { ScheduledAlarm(type, it, isRepeating(type)) }
            }
            .sortedBy { it.at }

    fun scheduledAt(type: NotificationType): LocalDateTime? {
        val millis = prefs.getLong(keyAt(type), 0L)
        return if (millis > 0L) {
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        } else {
            null
        }
    }

    fun isRepeating(type: NotificationType): Boolean =
        prefs.getBoolean(keyRepeating(type), false)

    private fun record(type: NotificationType, triggerAtMillis: Long, repeating: Boolean) {
        prefs.edit()
            .putLong(keyAt(type), triggerAtMillis)
            .putBoolean(keyRepeating(type), repeating)
            .apply()
    }

    private fun clearRecord(type: NotificationType) {
        prefs.edit()
            .remove(keyAt(type))
            .remove(keyRepeating(type))
            .apply()
    }

    data class ScheduledAlarm(
        val type: NotificationType,
        val at: LocalDateTime,
        val repeating: Boolean
    )

    companion object {
        private const val PREFS_NAME = "period_vibe_alarms"

        private val MAINTENANCE_TIME: LocalTime = LocalTime.of(3, 0)

        private const val REQUEST_CODE_RESCHEDULE = 2001

        private fun keyAt(type: NotificationType): String = "at_${type.name}"

        private fun keyRepeating(type: NotificationType): String = "repeating_${type.name}"

        private val PREDICTION_TYPES = listOf(
            NotificationType.PERIOD_START,
            NotificationType.OVULATION,
            NotificationType.PAD_CHANGE,
            NotificationType.PERIOD_END,
            NotificationType.PERIOD_DUE,
            NotificationType.FERTILE_START
        )

        private fun getRequestCodeForType(type: NotificationType): Int {
            return when (type) {
                NotificationType.PERIOD_START -> 1001
                NotificationType.OVULATION -> 1003
                NotificationType.PAD_CHANGE -> 1005
                NotificationType.MISSED_LOG -> 1006
                NotificationType.PERIOD_END -> 1007
                NotificationType.PERIOD_DUE -> 1008
                NotificationType.FERTILE_START -> 1009
            }
        }
    }
}
