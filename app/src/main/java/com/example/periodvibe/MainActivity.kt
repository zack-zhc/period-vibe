package com.example.periodvibe

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.navigation.PeriodVibeNavHost
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.components.LocalWindowSizeClass
import com.example.periodvibe.ui.components.SimpleAppFormFactorMetrics
import com.example.periodvibe.ui.components.appFormFactorFor
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.viewmodel.MainViewModel
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var notificationScheduler: NotificationScheduler

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        activityScope.launch {
            notificationScheduler.rescheduleAllNotifications()
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // edge-to-edge：应用有自绘导航栏，关闭系统导航栏半透明遮罩，
        // 让底栏/顶栏的颜色真正延伸到屏幕底边（minSdk 31，属性 API 29+ 无需版本判断）
        window.isNavigationBarContrastEnforced = false

        // 请求通知权限 (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            activityScope.launch {
                notificationScheduler.rescheduleAllNotifications()
            }
        }

        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()

            // 根组合只需要设置里的两件事：隐私门（FLAG_SECURE）与动态取色开关。
            // 读同一份 Room 流：设置页改动后这里自动重组，主题立即切换，无需重启 Activity。
            val settings by mainViewModel.getSettings()
                .collectAsStateWithLifecycle(initialValue = null)

            // 隐私门双触发：应用锁或隐私模式任一开启即禁截屏/recents 缩略图
            LaunchedEffect(settings?.appLockEnabled, settings?.privacyModeEnabled) {
                val secure = settings?.let { it.appLockEnabled || it.privacyModeEnabled } == true
                if (secure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // 语言/主题全部跟随系统：manifest 不声明 configChanges，任何配置变化
            // （折叠/旋转/系统语言/系统深浅色）都走默认 Activity 重建，根组合每次
            // 读到的 LocalConfiguration 都是新鲜值，无需自管快照与重启键
            val darkTheme = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

            // 动态取色（Material You）由用户在「设置 → 外观」显式开关，默认关闭保持品牌配色
            PeriodVibeTheme(
                darkTheme = darkTheme,
                dynamicColorEnabled = settings?.dynamicColorEnabled == true
            ) {
                // 整窗 WSC 是全 App 唯一的窗口断点来源：这里取一次档，页面形态
                // （LocalAppFormFactorMetrics）与需要 WSC 的组件（LocalWindowSizeClass）同源
                val windowSizeClass = calculateWindowSizeClass(this@MainActivity)
                CompositionLocalProvider(
                    LocalWindowSizeClass provides windowSizeClass,
                    LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(
                        appFormFactorFor(windowSizeClass)
                    )
                ) {
                    PeriodVibeNavHost(
                        mainViewModel = mainViewModel,
                        // 宽 ≥600dp（WSC 宽非 Compact）用左侧导航轨；手机档用底部导航栏
                        navigationRail =
                            windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
