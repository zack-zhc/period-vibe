package com.example.periodvibe.ui.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 监听系统日期/时间/时区/语言变化，刷新桌面小组件并重排提醒。
 * 数据变更导致的刷新由 [WidgetUpdater]（repository 钩子）负责。
 *
 * 提醒一并重排的原因：闹钟按墙钟（RTC）定时，跨天/改时间/换时区后"下次经期前 3 天
 * 09:00"对应的绝对时刻会变；DATE_CHANGED 也正是"新的一天开始"的天然重排时机。
 */
@AndroidEntryPoint
class WidgetRefreshReceiver : BroadcastReceiver() {

    @Inject
    lateinit var widgetUpdater: WidgetUpdater

    @Inject
    lateinit var notificationScheduler: NotificationScheduler

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != Intent.ACTION_DATE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_LOCALE_CHANGED
        ) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("PV-LOG", "WidgetRefreshReceiver: action=$action")
                widgetUpdater.refresh()
                notificationScheduler.rescheduleAllNotifications()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
