package com.example.periodvibe

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.navigation.PeriodVibeNavHost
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

    // 系统暗色/亮色模式快照。manifest 声明了 configChanges="uiMode"，
    // 系统切换主题时 Activity 不重建、只调 onConfigurationChanged。
    // 但 configChanges 下 resources.configuration 不一定及时更新，
    // 改用 UiModeManager.nightMode 查询真实系统暗色状态（前后台均可靠）。
    private val systemNightMode = mutableStateOf(false)

    private fun refreshSystemNightMode() {
        val uiModeManager = getSystemService(android.app.UiModeManager::class.java)
        systemNightMode.value = uiModeManager?.nightMode == android.app.UiModeManager.MODE_NIGHT_YES
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(
            com.example.periodvibe.util.LanguageManager.applyToConfiguration(
                com.example.periodvibe.util.LanguageManager.readStoredLanguage(newBase),
                newBase
            )
        )
        refreshSystemNightMode()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshSystemNightMode()
    }

    override fun onResume() {
        super.onResume()
        // app 从后台回到前台时，系统主题可能已变化但 onConfigurationChanged 未触发
        refreshSystemNightMode()
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // 无论用户是否同意，我们都继续安排通知（如果有权限的话）
        activityScope.launch {
            notificationScheduler.rescheduleAllNotifications()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 请求通知权限 (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // 旧版本 Android 不需要请求通知权限，直接安排通知
            activityScope.launch {
                notificationScheduler.rescheduleAllNotifications()
            }
        }

        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            var themeMode by remember { mutableStateOf(Settings.ThemeMode.SYSTEM) }

            LaunchedEffect(Unit) {
                mainViewModel.getSettings().collect { settings ->
                    settings?.let {
                        themeMode = it.themeMode
                        // 应用锁开启时 FLAG_SECURE 常驻：最近任务预览始终模糊/隐藏。
                        // 不做动态 addFlags/clearFlags 切换——同一会话内多次切换后
                        // 部分系统版本不再更新 recents 预览，模糊会失效。
                        if (it.appLockEnabled) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                }
            }

            // 系统暗色/亮色模式：从 UiModeManager 派生（onConfigurationChanged / onResume 刷新）。
            // configChanges="uiMode" 下 resources.configuration 不一定及时更新，
            // 改用 UiModeManager.nightMode 查询真实系统暗色状态，前后台切换均可靠。
            val systemInDark = systemNightMode.value

            val darkTheme = when (themeMode) {
                Settings.ThemeMode.LIGHT -> false
                Settings.ThemeMode.DARK -> true
                Settings.ThemeMode.SYSTEM -> systemInDark
                Settings.ThemeMode.DYNAMIC -> systemInDark
            }

            PeriodVibeTheme(
                darkTheme = darkTheme,
                dynamicColor = themeMode == Settings.ThemeMode.DYNAMIC
            ) {
                // 用 BoxWithConstraints 而非 WindowSizeClass/screenWidthDp 判断导航形态：
                // 折叠屏展开时系统只派发窗口尺寸变化（ViewRootImpl relayout），
                // 不派发 Configuration 变更给声明了 configChanges 的 Activity，
                // 导致 LocalConfiguration 与 calculateWindowSizeClass 都不更新。
                // BoxWithConstraints 基于布局测量，窗口尺寸一变即重组，可靠。
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val showRail = maxWidth >= 600.dp
                    PeriodVibeNavHost(
                        mainViewModel = mainViewModel,
                        showRail = showRail,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
