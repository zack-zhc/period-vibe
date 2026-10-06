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

/**
 * 闹钟调度（AlarmManager 封装）。
 *
 * 除真实闹钟外，本类把"最后一次为此类型设置的触发时间"记进 SharedPreferences
 * （[scheduledAll]）：AlarmManager 没有公开 API 反查自己设过的闹钟，而
 * "提醒到底安排上没有、下次什么时候响"是提醒设置页（下次提醒）与自检必须能回答的问题。
 * 注意这是**我们安排过的意图**，不是系统现状：用户强行停止应用会清掉全部闹钟，
 * 此时记录仍在（展示时按是否已过期区分）。
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @SuppressLint("ScheduleExactAlarm")
    fun schedule(type: NotificationType, dateTime: LocalDateTime, title: String, message: String) {
        try {
            // 先取消同类型的闹钟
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
                // 检查是否有精确闹钟权限
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S ||
                    alarmManager.canScheduleExactAlarms()
                ) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    // 没有权限时使用不精确的闹钟
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
                record(type, triggerAtMillis, repeating = false)
            }
        } catch (e: Exception) {
            // 忽略闹钟设置错误，不影响主要功能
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

    /**
     * 取消所有**依赖周期预测**的提醒，保留与周期无关的类型（每日记录提醒）。
     * 周期数据为空 / 预测不可用时用这个，而不是 [cancelAll]——否则会把刚刚安排好、
     * 且完全不依赖周期数据的每日记录提醒一起取消掉（提醒整体"没生效"的成因之一）。
     */
    fun cancelPredictionReminders() {
        PREDICTION_TYPES.forEach { cancel(it) }
    }

    /**
     * 每日重复提醒（每天同一时间触发，如经期内的卫生用品更换提醒 / 每日记录提醒）。
     * 重复闹钟为不精确触发（间隔一天），体验上对"每天提醒"足够。
     * 仍需处理：经期结束或关闭开关时由调用方 [cancel] 停止。
     */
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

    // ==================== 每日维护闹钟（跨周期自动续排） ====================

    /**
     * 每日维护闹钟：每天唤醒一次重排全部提醒（见 RescheduleReceiver）。
     *
     * 为什么必须有它：一次性提醒（经期/排卵/经期结束/易孕开始）触发后就从系统中消失了，
     * 而"下个周期的提醒"要靠重新预测才能排出来——只依赖"用户主动打开应用"的话，
     * 用户几周不开应用就再也收不到提醒。这里用系统闹钟自己把自己唤醒，不依赖应用被打开。
     *
     * 不精确触发（系统批量调度，凌晨低负载时段）；设备重启后由 BootReceiver 重新安排。
     */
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

    /** 每日维护闹钟是否已安排（自检用：查不到即为未安排） */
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

    // ==================== 调度记录（提醒设置页"下次提醒" / 自检） ====================

    /** 已安排提醒的快照（按触发时间升序） */
    fun scheduledAll(): List<ScheduledAlarm> =
        NotificationType.entries
            .mapNotNull { type ->
                scheduledAt(type)?.let { ScheduledAlarm(type, it, isRepeating(type)) }
            }
            .sortedBy { it.at }

    /** 最后一次为此类型安排的触发时间；从未安排（或已取消）返回 null */
    fun scheduledAt(type: NotificationType): LocalDateTime? {
        val millis = prefs.getLong(keyAt(type), 0L)
        return if (millis > 0L) {
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
        } else {
            null
        }
    }

    /** 该类型是否为每日重复提醒（展示时已过首次触发时间也不算失效） */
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

    /** 一条已安排的提醒 */
    data class ScheduledAlarm(
        val type: NotificationType,
        val at: LocalDateTime,
        val repeating: Boolean
    )

    companion object {
        private const val PREFS_NAME = "period_vibe_alarms"

        /** 每日维护闹钟的触发时刻（凌晨低负载时段；只做重排，不发通知） */
        private val MAINTENANCE_TIME: LocalTime = LocalTime.of(3, 0)

        private const val REQUEST_CODE_RESCHEDULE = 2001

        private fun keyAt(type: NotificationType): String = "at_${type.name}"

        private fun keyRepeating(type: NotificationType): String = "repeating_${type.name}"

        /** 依赖周期数据的提醒类型（[cancelPredictionReminders] 的作用范围） */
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
