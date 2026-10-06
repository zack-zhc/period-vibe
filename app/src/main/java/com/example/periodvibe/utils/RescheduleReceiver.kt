package com.example.periodvibe.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 每日维护闹钟的接收器（[AlarmScheduler.scheduleDailyReschedule]）：重排全部提醒。
 *
 * 一次性提醒触发后即从系统消失，"下个周期的提醒"必须重新预测才能排出来。
 * 这里有系统闹钟把自己每天唤醒一次，因此**不需要用户打开应用**也能续排；
 * 用户改了数据/设置时另有即时重排（设置页 ViewModel、首页 ViewModel、启动、重启、日期时间变化）。
 */
@AndroidEntryPoint
class RescheduleReceiver : BroadcastReceiver() {

    @Inject
    lateinit var notificationScheduler: NotificationScheduler

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.i(TAG, "daily maintenance: rescheduling reminders")
                notificationScheduler.rescheduleAllNotifications()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "PV-NOTIF"
    }
}
