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
import com.example.periodvibe.ui.glass.LocalGlassBase
import com.example.periodvibe.ui.glass.LocalGlassTier
import com.example.periodvibe.ui.glass.LocalLiquidLensEnabled
import com.example.periodvibe.ui.glass.glassBaseFor
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.viewmodel.MainViewModel
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.periodvibe.ui.glass.AppFormFactor
import com.example.periodvibe.ui.glass.appFormFactorFor
import com.example.periodvibe.ui.glass.SimpleAppFormFactorMetrics
import com.example.periodvibe.ui.glass.LocalAppFormFactorMetrics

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

            // 玻璃基材档位（设置 → 通用 · 玻璃效果）：collect 到新值就重注入 LocalGlassBase，
            // 整棵树的玻璃件（底栏 / 抽屉 / 动作组 / 按钮 / 警示框）立即换基材，无需重启
            var glassEffect by remember { mutableStateOf(Settings.GlassEffect.REGULAR) }
            // 底栏液态透镜的 AGSL 开关（开发者选项）：同样 collect 到就重注入
            var liquidLensEnabled by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                mainViewModel.getSettings().collect { settings ->
                    settings?.let {
                        glassEffect = it.glassEffect
                        liquidLensEnabled = it.liquidLensEnabled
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
                CompositionLocalProvider(
                    LocalGlassBase provides glassBaseFor(glassEffect, darkTheme),
                    LocalGlassTier provides glassEffect,
                    LocalLiquidLensEnabled provides liquidLensEnabled
                ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    // ==================== 导航铬按窗形分档 ====================
                    // 门限与各页 Material WSC 取档同一套（见 ui/components/AppFormFactor.kt）：
                    // 宽 ≥600dp = WSC 宽度 ≥ Medium；高 <480dp = WSC 高度 Compact。
                    //
                    // - 宽 + 矮（手机横屏 ≈844×390，即 WideCompact 档）：底部 Apple 式紧凑
                    //   玻璃胶囊（横屏顶部空间让给内容，导航收成一条图标 + 文案横排的悬浮栏）。
                    // - 宽 + 够高（Wide / Tablet / 展开态折叠屏）：导航 chrome 挪到**屏幕顶部**
                    //   的悬浮玻璃胶囊（iPad 稿件「Tab Bar - iPad」，见 PeriodTopTabBar）。
                    // - 窄窗（竖屏手机 / 折叠外屏）：竖屏常规底栏不变。
                    val wideWindow = maxWidth >= 600.dp
                    val shortWindow = maxHeight < 480.dp
                    // 组件库的默认形态度量：全 App 只在此处 provide 一次，
                    // 于是 ui/glass 里的 AdaptiveSheet 等组件不传 metrics 也能按当前窗口摆对
                    CompositionLocalProvider(
                        LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(
                            appFormFactorFor(maxWidth, maxHeight)
                        )
                    ) {
                        PeriodVibeNavHost(
                            mainViewModel = mainViewModel,
                            largeScreenChrome = wideWindow && !shortWindow,
                            compactBottomBar = wideWindow && shortWindow,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                }
            }
        }
    }
}