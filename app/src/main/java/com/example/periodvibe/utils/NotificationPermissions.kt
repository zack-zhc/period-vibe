package com.example.periodvibe.utils

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat

// ============================================================================
// 系统侧提醒可用性检查。
//
// "提醒开关开着但收不到"最常见的两个系统级原因（两者都不会报错，闹钟照常触发，
// 通知被系统丢掉）：
// 1. 通知权限 / 应用通知被关闭——Android 13+ 的 POST_NOTIFICATIONS 被拒，
//    或用户在系统里关掉了本应用的通知；
// 2. 提醒渠道被关闭——Android 8+ 渠道级开关被关掉。
// 这两种状态必须在 UI 上明确告知（提醒设置页横幅），否则用户只会看到
// "开关都是开的，但从来没响过"。
// ============================================================================

object NotificationPermissions {

    /** 系统是否允许本应用发通知（含 POST_NOTIFICATIONS 与用户手动关闭通知） */
    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** 提醒渠道是否被关闭（Android 8 以下无渠道概念，恒为 false） */
    fun isChannelBlocked(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val systemManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as android.app.NotificationManager
        val channel = systemManager.getNotificationChannel(NotificationManager.CHANNEL_ID)
            ?: return false
        return channel.importance == android.app.NotificationManager.IMPORTANCE_NONE
    }

    /** 精确闹钟权限（Android 12+）；未授权时退化为不精确闹钟，仍会触发，只是不保证准点 */
    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }
}
