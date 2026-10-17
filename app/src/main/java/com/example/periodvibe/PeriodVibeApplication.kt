package com.example.periodvibe

import android.app.Application
import com.example.periodvibe.ui.widget.WidgetUpdater
import com.example.periodvibe.utils.NotificationManager
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.HiltAndroidApp
import dev.chrisbanes.haze.HazeFeatureFlags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class PeriodVibeApplication : Application() {

    @Inject
    lateinit var notificationScheduler: NotificationScheduler

    @Inject
    lateinit var widgetUpdater: WidgetUpdater

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @OptIn(dev.chrisbanes.haze.ExperimentalHazeApi::class)
    override fun onCreate() {
        super.onCreate()
        // 让 HazeInput.Backdrop 走原生 backdrop（Android 12+ 的窗口级 blur-behind）：
        // 抽屉 / 警示框这类**独立窗口**只有这条路能采到窗口背后的内容，
        // 否则玻璃只能画出自己的 backgroundColor。官方 sample 也是这么用的。
        // 该开关在 modifier 节点 attach 时读取，所以必须在界面起来之前设。
        HazeFeatureFlags.isPlatformBackdropEnabled = true

        val notificationManager = NotificationManager(this)
        notificationManager.createNotificationChannel()

        // 应用启动时重新安排通知，并刷新桌面小组件（同步日期变化）
        applicationScope.launch {
            notificationScheduler.rescheduleAllNotifications()
            widgetUpdater.refresh()
        }
    }
}
