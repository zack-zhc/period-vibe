package com.example.periodvibe

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.navigation.PeriodVibeNavHost
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.viewmodel.MainViewModel
import com.example.periodvibe.util.LanguageManager
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/**
 * 包装 Activity 上下文：只替换 Resources 为本地化版本，baseContext 仍为 Activity。
 * Hilt 的 findActivity() 会逐层解开 ContextWrapper，因此 hiltViewModel() 正常工作。
 */
private class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

/** 应用 UI 目标语言（null = 跟随 Activity 自身配置） */
val LocalAppLocale = staticCompositionLocalOf<Locale?> { null }

/**
 * 在 Popup/Dialog 等独立窗口内重新提供本地化 Context/Configuration。
 * 这些窗口内部会用自身 view context 覆盖掉 MainActivity 顶层的本地化提供值，
 * 因此弹窗/Sheet 内容必须显式包一层。
 */
@Composable
fun LocalizedAppContent(content: @Composable () -> Unit) {
    val locale = LocalAppLocale.current
    if (locale == null) {
        content()
        return
    }
    val context = LocalContext.current
    val localizedConfig = Configuration(context.resources.configuration).apply { setLocale(locale) }
    val localized = context.createConfigurationContext(localizedConfig)
    val wrapper = LocalizedContextWrapper(context, localized.resources)
    CompositionLocalProvider(
        LocalContext provides wrapper,
        LocalConfiguration provides localized.resources.configuration
    ) {
        content()
    }
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var notificationScheduler: NotificationScheduler

    @Inject
    lateinit var languageManager: LanguageManager

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // 系统暗色/亮色模式快照。manifest 声明了 configChanges="uiMode"，
    // 系统切换主题时 Activity 不重建、只调 onConfigurationChanged。
    private val systemNightMode = mutableStateOf(false)

    // 语言切换时触发 Compose 重组（key 变更），实现无重建、无黑屏的语言切换
    private val localeRestartKey = mutableIntStateOf(0)

    // 当前 UI 语言（由用户设置解析出的 Locale）；null 表示直接用 Activity 自身配置
    private val appUiLocale = mutableStateOf<Locale?>(null)

    private fun refreshSystemNightMode() {
        val uiModeManager = getSystemService(android.app.UiModeManager::class.java)
        systemNightMode.value = uiModeManager?.nightMode == android.app.UiModeManager.MODE_NIGHT_YES
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(
            LanguageManager.applyToConfiguration(
                LanguageManager.readStoredLanguage(newBase),
                newBase
            )
        )
        refreshSystemNightMode()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshSystemNightMode()
        // 跟随系统语言时，设备语言变化后刷新 UI 语言。
        // 固定语言（zh/en）不受系统 Configuration 影响，避免屏幕尺寸变化导致的语言翻转。
        if (LanguageManager.readStoredLanguage(this) == LanguageManager.LANG_SYSTEM) {
            val deviceLocale = LanguageManager.resolveLocale(LanguageManager.LANG_SYSTEM, this)
            if (appUiLocale.value != deviceLocale) {
                appUiLocale.value = deviceLocale
                localeRestartKey.intValue++
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // app 从后台回到前台时，系统主题可能已变化但 onConfigurationChanged 未触发
        refreshSystemNightMode()
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        activityScope.launch {
            notificationScheduler.rescheduleAllNotifications()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 跟随系统语言时先落初始快照：否则启动后首次任意 Configuration 变化
        // （明暗切换/旋转，manifest 声明了 configChanges 不重建 Activity）会让
        // onConfigurationChanged 看到 appUiLocale 从 null 翻成设备语言，误判为
        // 语言变更而重启整棵 Compose 树（含 NavHost），把引导/初始设置打断回首页
        if (LanguageManager.readStoredLanguage(this) == LanguageManager.LANG_SYSTEM) {
            appUiLocale.value = LanguageManager.resolveLocale(LanguageManager.LANG_SYSTEM, this)
        }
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
            // Activity 自行处理 configChanges（折叠/旋转不重建）：根组合必须先订阅 Compose
            // 内置 LocalConfiguration（唯一新鲜的配置信号），否则折叠后根不重组，下方提供的
            // 本地化配置快照与全窗模态分档全部停在旧值。读取须在根部的 override 之前
            // （override 之后只能拿到快照值）
            val systemConfig = LocalConfiguration.current
            val mainViewModel: MainViewModel = hiltViewModel()
            var themeMode by remember { mutableStateOf(Settings.ThemeMode.SYSTEM) }

            LaunchedEffect(Unit) {
                mainViewModel.getSettings().collect { settings ->
                    settings?.let {
                        themeMode = it.themeMode
                        // 隐私门双触发：应用锁或隐私模式任一开启即禁截屏/recents 缩略图
                        if (it.appLockEnabled || it.privacyModeEnabled) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                }
            }

            // 语言变更（用户操作）是 UI 语言的唯一驱动来源
            LaunchedEffect(Unit) {
                languageManager.languageFlow.drop(1).collect { language ->
                    appUiLocale.value = LanguageManager.resolveLocale(language, this@MainActivity)
                    localeRestartKey.intValue++
                }
            }

            val systemInDark = systemNightMode.value

            val darkTheme = when (themeMode) {
                Settings.ThemeMode.LIGHT -> false
                Settings.ThemeMode.DARK -> true
                Settings.ThemeMode.SYSTEM -> systemInDark
            }

            // 语言变更时通过 key 重启 Compose 树；用包装 Context 提供本地化 Resources，
            // 不篡改 Activity 的 Resources，避免与系统 Configuration 管理冲突导致语言翻转
            key(localeRestartKey.intValue) {
                val uiLocale = appUiLocale.value
                val contentContext: Context = if (uiLocale != null) {
                    val localizedConfig = Configuration(systemConfig).apply {
                        setLocale(uiLocale)
                    }
                    val localizedContext = createConfigurationContext(localizedConfig)
                    LocalizedContextWrapper(this@MainActivity, localizedContext.resources)
                } else {
                    this@MainActivity
                }
                val localizedConfig = Configuration(contentContext.resources.configuration).apply {
                    // 包装上下文快照的尺寸字段以新鲜系统配置为准（语言 override 只改 locale）
                    screenWidthDp = systemConfig.screenWidthDp
                    screenHeightDp = systemConfig.screenHeightDp
                }
                CompositionLocalProvider(
                    LocalContext provides contentContext,
                    LocalConfiguration provides localizedConfig,
                    LocalAppLocale provides uiLocale
                ) {
                    PeriodVibeTheme(darkTheme = darkTheme) {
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
    }
}