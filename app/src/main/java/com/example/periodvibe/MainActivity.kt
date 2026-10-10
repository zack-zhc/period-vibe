package com.example.periodvibe

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.navigation.PeriodVibeNavHost
import com.example.periodvibe.ui.components.LocalGlassAppearance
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
    ) { _ ->
        activityScope.launch {
            notificationScheduler.rescheduleAllNotifications()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // edge-to-edge：应用有自绘底部导航栏，关闭系统导航栏半透明遮罩，
        // 让底栏/rail 的颜色真正延伸到屏幕底边（minSdk 31，属性 API 29+ 无需版本判断）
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

            // 玻璃效果档位（设置 → 外观）：随设置流更新，经 CompositionLocal 下发全站玻璃面
            var glassAppearance by remember { mutableStateOf(Settings.GlassAppearance.REGULAR) }

            LaunchedEffect(Unit) {
                mainViewModel.getSettings().collect { settings ->
                    settings?.let {
                        glassAppearance = it.glassAppearance
                        // 隐私门双触发：应用锁或隐私模式任一开启即禁截屏/recents 缩略图
                        if (it.appLockEnabled || it.privacyModeEnabled) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                }
            }

            // 语言/主题全部跟随系统：manifest 不声明 configChanges，任何配置变化
            // （折叠/旋转/系统语言/系统深浅色）都走默认 Activity 重建，根组合每次
            // 读到的 LocalConfiguration 都是新鲜值，无需自管快照与重启键
            val darkTheme = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

            PeriodVibeTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalGlassAppearance provides glassAppearance) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        // ==================== 导航铬按窗形分档 ====================
                        // 门限与各页 Material WSC 取档同一套（见 ui/components/AppFormFactor.kt）：
                        // 宽 ≥600dp = WSC 宽度 ≥ Medium；高 <480dp = WSC 高度 Compact。
                        //
                        // - 宽 + 矮（手机横屏 ≈844×390，即 WideCompact 档）：不再放左侧 Rail，
                        //   改底部 Apple 式紧凑玻璃胶囊（横屏顶部空间让给内容，导航收成一条
                        //   图标 + 文案横排的悬浮栏）；矮窗放下 Rail 时左右两栏都被压窄，
                        //   而横屏本来就是"纵向换横向"的构图，底部一条更省。
                        // - 宽 + 够高（Wide / Tablet 档）：左侧 NavigationRail 不变。
                        // - 窄窗（竖屏手机 / 折叠外屏）：竖屏常规底栏不变。
                        val wideWindow = maxWidth >= 600.dp
                        val shortWindow = maxHeight < 480.dp
                        val showRail = wideWindow && !shortWindow
                        PeriodVibeNavHost(
                            mainViewModel = mainViewModel,
                            showRail = showRail,
                            compactBottomBar = wideWindow && shortWindow,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}