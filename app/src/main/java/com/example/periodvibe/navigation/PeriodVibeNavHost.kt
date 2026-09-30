package com.example.periodvibe.navigation

import android.os.SystemClock
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.LocalizedAppContent
import com.example.periodvibe.ui.applock.AppLockScreen
import com.example.periodvibe.ui.applock.PinSetupMode
import com.example.periodvibe.ui.applock.PinSetupScreen
import com.example.periodvibe.ui.applock.PinSetupViewModel
import com.example.periodvibe.ui.components.LocalRailVisible
import com.example.periodvibe.ui.components.railContentStartInset
import com.example.periodvibe.ui.components.railSheetCenterOffset
import com.example.periodvibe.ui.components.IosFormSheet
import com.example.periodvibe.ui.components.rememberIosFormSheetState
import com.example.periodvibe.ui.calendar.CalendarScreen
import com.example.periodvibe.ui.home.HomeScreen
import com.example.periodvibe.ui.home.PeriodBottomNavigation
import com.example.periodvibe.ui.home.PeriodNavigationRail
import com.example.periodvibe.ui.history.HistoryScreen
import com.example.periodvibe.ui.onboarding.OnboardingScreen
import com.example.periodvibe.ui.settings.AboutScreen
import com.example.periodvibe.ui.settings.CycleParametersScreen
import com.example.periodvibe.ui.settings.DataManagementScreen
import com.example.periodvibe.ui.settings.DeveloperOptionsScreen
import com.example.periodvibe.ui.settings.PrivacyScreen
import com.example.periodvibe.ui.settings.RemindersScreen
import com.example.periodvibe.ui.settings.LanguageScreen
import com.example.periodvibe.ui.settings.SettingsScreen
import com.example.periodvibe.ui.settings.SettingsViewModel
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.settings.ThemeScreen
import com.example.periodvibe.ui.setup.InitialSetupScreen
import com.example.periodvibe.ui.statistics.StatisticsScreen
import com.example.periodvibe.ui.viewmodel.MainViewModel
import com.example.periodvibe.util.AppLockGuard
import kotlinx.coroutines.launch

/**
 * 动画时长（毫秒）
 */
private const val ANIMATION_DURATION = 300

/**
 * 二级页面的滑动动画 metadata
 */
private val SlideInFromRightMetadata = metadata {
    // 进入动画：新页面从右侧滑入，旧页面向左滑出一点
    // 纯位移过渡（不带 fadeIn/fadeOut）：alpha 变化会让页面半透明瞬间露出
    // 底层窗口背景，深色模式下表现为白色闪烁
    put(NavDisplay.TransitionKey) {
        slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = tween(ANIMATION_DURATION)
        ) togetherWith
                slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(ANIMATION_DURATION)
                )
    }

    // 返回动画：旧页面从右侧滑出，新页面从左侧滑入
    put(NavDisplay.PopTransitionKey) {
        slideInHorizontally(
            initialOffsetX = { -it / 3 },
            animationSpec = tween(ANIMATION_DURATION)
        ) togetherWith
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(ANIMATION_DURATION)
                )
    }

    // 预测性返回动画
    put(NavDisplay.PredictivePopTransitionKey) {
        slideInHorizontally(
            initialOffsetX = { -it / 3 },
            animationSpec = tween(ANIMATION_DURATION)
        ) togetherWith
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(ANIMATION_DURATION)
                )
    }
}

/**
 * 应用锁门的过渡（design-preview/applock-adaptive-preview.html 揭示编排）：
 * - 锁定（TransitionKey）：门瞬时铺盖（EnterTransition.None）——隐私门先于一切可见，
 *   旧页直接丢弃（ExitTransition.None）；锁定瞬间不做动画，避免旧内容在淡出期仍可见
 * - 解锁（PopTransitionKey）：揭示——门 fadeOut + scaleOut(1→1.03) 掀开，
 *   内容同帧 fadeIn + scaleIn(0.97→1) 浮出（§7 同路径、§12 materialize 的对偶）
 */
private val LockTransitionMetadata = metadata {
    put(NavDisplay.TransitionKey) {
        ContentTransform(EnterTransition.None, ExitTransition.None)
    }
    put(NavDisplay.PopTransitionKey) {
        (fadeIn(animationSpec = tween(ANIMATION_DURATION)) +
                scaleIn(initialScale = 0.97f, animationSpec = tween(ANIMATION_DURATION)))
            .togetherWith(
                fadeOut(animationSpec = tween(ANIMATION_DURATION)) +
                        scaleOut(targetScale = 1.03f, animationSpec = tween(ANIMATION_DURATION))
            )
    }

    // 预测性返回
    put(NavDisplay.PredictivePopTransitionKey) {
        fadeIn(animationSpec = tween(ANIMATION_DURATION)) togetherWith
                fadeOut(animationSpec = tween(ANIMATION_DURATION))
    }
}

/**
 * 创建并记住 TopLevelBackStack 实例（状态可跨配置变更与进程死亡保存）
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun PeriodVibeNavHost(
    mainViewModel: MainViewModel,
    showRail: Boolean,
    modifier: Modifier = Modifier
) {
    // 忘记 PIN 流程需要清数据能力：Activity 作用域实例（与设置页 entry 作用域实例并存，
    // 二者同源于仓库，clearAllData 为仓库操作，无状态冲突）
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val showOnboarding by mainViewModel.showOnboarding.collectAsStateWithLifecycle()
    val settings by mainViewModel.getSettings().collectAsStateWithLifecycle(initialValue = null)

    var showPinSetupSheet by remember { mutableStateOf(false) }
    var pinSetupMode by remember { mutableStateOf(PinSetupMode.SETUP) }
    // 锁定发生前的当前返回栈（含二级页面），解锁后恢复到原位置
    var preLockBackStack by remember { mutableStateOf<List<Screen>?>(null) }
    var showRecordSheetOnHome by remember { mutableStateOf(false) }
    val pinSetupViewModel: PinSetupViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()

    // 使用多返回栈导航状态
    val navState = rememberPeriodVibeNavState()
    val navStateUpdated by androidx.compose.runtime.rememberUpdatedState(navState)
    val showOnboardingUpdated by androidx.compose.runtime.rememberUpdatedState(showOnboarding)
    val settingsUpdated by androidx.compose.runtime.rememberUpdatedState(settings)

    // ==================== 应用锁状态（组合内管理，避免跨组合传播时序问题） ====================
    // 冷启动默认未解锁（false），应用锁开启时进入 AppLock
    // 语言切换导致 Activity 重建时跳过锁屏，避免重建后弹出 PIN 码页面
    var isUnlocked by remember {
        mutableStateOf(
            if (AppLockGuard.skipNextLockDueToLanguageChange) {
                true
            } else {
                false
            }
        )
    }
    // 上次离开前台的时间（elapsedRealtime）
    var lastStoppedAt by remember { mutableStateOf(0L) }
    // 上次解锁的时间（elapsedRealtime），用于自动锁定宽限期判断
    var lastUnlockedAt by remember { mutableStateOf(0L) }

    // 解锁：恢复导航到原位置（冷启动锁定则回首页）。
    // FLAG_SECURE 由 MainActivity 按应用锁开关常驻管理（不做动态切换，避免 recents 预览失效）
    val unlockAndRestore: () -> Unit = {
        isUnlocked = true
        lastUnlockedAt = SystemClock.elapsedRealtime()
        lastStoppedAt = 0L
        val restoreStack = preLockBackStack
        preLockBackStack = null
        if (showOnboardingUpdated == true) {
            navState.resetTo(Screen.Onboarding)
        } else {
            navState.restoreCurrentStack(restoreStack ?: listOf(Screen.Home))
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastStoppedAt = SystemClock.elapsedRealtime()
                    // 切后台立即锁定：导航在后台即切换到锁屏，
                    // 回前台时锁屏已就位，避免"先闪旧页面再出锁屏"。
                    // 系统文件选择器打开期间豁免（返回后不要求重新解锁）
                    if (AppLockGuard.shouldLockOnStop(isUnlocked, settingsUpdated?.appLockEnabled == true)) {
                        isUnlocked = false
                    }
                }
                Lifecycle.Event.ON_START -> {
                    // 从文件选择器返回时清除豁免标记（launcher 回调清除作为双保险），
                    // 确保选择器打开期间再次切后台仍会正常锁定
                    AppLockGuard.isSystemPickerActive = false

                    // 自动锁定宽限期：解锁后 delay 分钟内切回，自动恢复解锁（免重新输入）
                    val delayMinutes = settingsUpdated?.appLockDelayMinutes ?: 0
                    val elapsedSinceUnlock = SystemClock.elapsedRealtime() - lastUnlockedAt
                    if (!isUnlocked && lastUnlockedAt > 0L &&
                        elapsedSinceUnlock < delayMinutes * 60_000L
                    ) {
                        unlockAndRestore()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 在 Composable 销毁前（Activity 重建 / 语言切换）保存当前导航栈，
    // 重建后恢复原页面，避免跳到首页
    DisposableEffect(Unit) {
        onDispose {
            AppLockGuard.latestBackStack = navState.getCurrentStack()
        }
    }

    // 明暗判定基于实际渲染的主题色值：MainActivity 提供的是本地化 Configuration 快照
    // （uiMode 变化时 LocalConfiguration 不刷新），isSystemInDarkTheme() 会停留在启动时的
    // 明暗，与已切换的 colorScheme 分叉（如浅色 UI 加载深色插画）
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // 关键安全修复：导航逻辑 - 修复竞态条件
    LaunchedEffect(showOnboarding, settings, isUnlocked, showPinSetupSheet) {
        val currentSettings = settingsUpdated ?: return@LaunchedEffect
        if (showOnboardingUpdated != null) {
            val currentDest = navStateUpdated.currentDestination

            // 计算是否需要 AppLock。
            // PIN 设置 Sheet 打开期间不抢跑锁定：设置成功落库后 Room settings 流先回传
            // appLockEnabled=true，而 onPinSet 下一帧才把 isUnlocked 置 true，
            // 这个窗口内 LOCKING→LEAVING 会把页面闪跳一遍锁屏页；onPinSet 关 Sheet 前会自行
            // 置已解锁，等它处理即可。Sheet 开着时 appLock 翻 true 只可能来自设置流程本身
            val needsAppLock = currentSettings.appLockEnabled && !isUnlocked && !showPinSetupSheet

            // 计算目标页面
            val targetDestination = when {
                needsAppLock -> Screen.AppLock
                showOnboardingUpdated == true -> Screen.Onboarding
                else -> Screen.Home
            }

            when {
                currentDest == Screen.Loading -> {
                    // 语言切换导致 Compose 重组后，恢复原页面（不跳首页）
                    if (AppLockGuard.skipNextLockDueToLanguageChange) {
                        AppLockGuard.skipNextLockDueToLanguageChange = false
                        val restoreStack = AppLockGuard.latestBackStack
                        AppLockGuard.latestBackStack = null
                        if (restoreStack != null && restoreStack.isNotEmpty() && restoreStack.last() != Screen.Loading) {
                            navStateUpdated.restoreCurrentStack(restoreStack)
                            return@LaunchedEffect
                        }
                    }
                    // 初始加载：直接去目标页面
                    navStateUpdated.replaceWith(targetDestination)
                }
                needsAppLock && currentDest != Screen.AppLock -> {
                    // 需要 AppLock 但不在 AppLock 页面：强制去 AppLock，并记住锁定前的当前返回栈（含二级页面）
                    preLockBackStack = navStateUpdated.getCurrentStack()
                    navStateUpdated.replaceWith(Screen.AppLock)
                }
                !needsAppLock && currentDest == Screen.AppLock -> {
                    // 已解锁或锁已关闭，但页面仍停在锁屏：恢复到锁定前的位置，而不是跳到 Home
                    navStateUpdated.restoreCurrentStack(preLockBackStack ?: listOf(Screen.Home))
                }
            }
        }
    }

    // 导航到子页面
    val navigateToDetail: (Screen) -> Unit = { screen ->
        navState.navigateToDetail(screen)
    }

    // 底部导航栏切换
    val navigateToTopLevel: (Screen) -> Unit = { screen ->
        navState.navigateToTopLevel(screen)
    }

    // 返回上一页
    val goBack: () -> Unit = {
        navState.goBack()
    }

    // 重置到指定页面（用于完成引导等场景）
    val resetTo: (Screen) -> Unit = { screen ->
        navState.resetTo(screen)
    }

    // 使用 entryProvider DSL 定义目的地
    val entryProvider = entryProvider<Screen> {
        // 初始/引导页面
        entry<Screen.Loading> {
            // 用主题背景色填充，避免 Activity 重建时因空内容露出 windowBackground 造成黑屏闪烁
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            )
        }

        entry<Screen.AppLock>(metadata = LockTransitionMetadata) {
            // 门是页不是抽屉（交互稿决策）：全屏不透明铺盖、返回键吞掉、
            // 生物识别交给系统 BiometricPrompt（门上无自建入口）
            LocalizedAppContent {
                AppLockScreen(
                    // 生物识别解锁开关（设置中手动开启）；开启且设备支持时自动弹系统提示，PIN 始终兜底
                    biometricEnabled = settings?.appLockBiometricEnabled == true,
                    onUnlock = unlockAndRestore,
                    // 忘记 PIN：清除全部数据并重置锁，回引导页（onboarding 完成标记随之清除）
                    onForgotPin = {
                        scope.launch {
                            settingsViewModel.clearAllData()
                            isUnlocked = true
                            lastUnlockedAt = SystemClock.elapsedRealtime()
                            lastStoppedAt = 0L
                            preLockBackStack = null
                            navState.resetTo(Screen.Onboarding)
                        }
                    }
                )
            }
        }

        entry<Screen.Onboarding> {
            OnboardingScreen(
                onGetStarted = {
                    mainViewModel.markOnboardingCompleted()
                },
                onComplete = {
                    resetTo(Screen.InitialSetup)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        entry<Screen.InitialSetup> {
            InitialSetupScreen(
                onComplete = {
                    resetTo(Screen.Home)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 顶部级路由 - 首页
        entry<Screen.Home> {
            // 当进入首页时，检查是否需要显示记录弹窗，然后重置状态
            LaunchedEffect(Unit) {
                showRecordSheetOnHome = false
            }

            // 底色用主题 surface 实心填充（纯色无渐变）：Activity 主题为纯浅色 windowBackground，
            // 透明 Scaffold 下必须由这里提供页面底色，否则深色模式露出浅色窗口背景。
            // 底部导航栏由宿主层 Scaffold 常驻提供（见文件尾），页面 Scaffold 不再自带 bottomBar
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent
                ) { innerPadding ->
                    HomeScreen(
                        onCalendarClick = { navigateToTopLevel(Screen.Calendar) },
                        onHistoryClick = { navigateToDetail(Screen.History) },
                        onSettingsClick = { navigateToDetail(Screen.Settings) },
                        showRecordSheetOnStart = showRecordSheetOnHome,
                        darkTheme = darkTheme,
                        // edge-to-edge：纵向 inset 交给页面内滚动体做 contentPadding，不在外层裁剪视口；
                        // 底部扣的是宿主消费后的余量：有底栏时为 0（可滑到导航栏上沿被遮不裁），
                        // 宽屏无底栏时为系统手势条 inset（内容可滑到屏幕底边）
                        modifier = Modifier.fillMaxSize(),
                        contentTopInset = innerPadding.calculateTopPadding(),
                        contentBottomInset = innerPadding.calculateBottomPadding()
                    )
                }
            }
        }

        // 顶部级路由 - 日历
        entry<Screen.Calendar> {
            // 底部导航栏由宿主层常驻提供；inset 仍交给页面内滚动体 contentPadding
            Scaffold(modifier = Modifier.fillMaxSize()) { paddingValues ->
                CalendarScreen(
                    onNavigateToHome = { navigateToTopLevel(Screen.Home) },
                    onNavigateToHistory = { navigateToDetail(Screen.History) },
                    onNavigateToSettings = { navigateToTopLevel(Screen.Settings) },
                    onDateClick = {},
                    // edge-to-edge：insets 交给页面内滚动体做 contentPadding，不在外层裁剪视口
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = paddingValues
                )
            }
        }

        // 顶部级路由 - 设置（iOS 大标题在页面内滚动收起，不设 TopAppBar）
        entry<Screen.Settings> {
            // 底部导航栏由宿主层常驻提供；inset 仍交给页面内滚动体 contentPadding
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.surface
            ) { paddingValues ->
                SettingsScreen(
                    onNavigateToCycleParameters = { navigateToDetail(Screen.CycleParameters) },
                    onNavigateToReminders = { navigateToDetail(Screen.Reminders) },
                    onNavigateToTheme = { navigateToDetail(Screen.Theme) },
                    onNavigateToLanguage = { navigateToDetail(Screen.Language) },
                    onNavigateToPrivacy = { navigateToDetail(Screen.Privacy) },
                    onNavigateToDataManagement = { navigateToDetail(Screen.DataManagement) },
                    onNavigateToAbout = { navigateToDetail(Screen.About) },
                    // edge-to-edge：insets 交给页面内滚动体做 contentPadding，不在外层裁剪视口
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = paddingValues
                )
            }
        }

        // 子页面 - 历史记录（带滑动动画）
        entry<Screen.History>(metadata = SlideInFromRightMetadata) {
            HistoryScreen(
                onNavigateBack = goBack,
                onNavigateHomeToRecord = {
                    showRecordSheetOnHome = true
                    // 最简单直接的方案：重置到 Home
                    resetTo(Screen.Home)
                },
                onNavigateToStatistics = { navigateToDetail(Screen.Statistics) },
                darkTheme = darkTheme
            )
        }

        // 子页面 - 统计（带滑动动画）
        entry<Screen.Statistics>(metadata = SlideInFromRightMetadata) {
            StatisticsScreen(
                onNavigateBack = goBack,
                // 空态 CTA"去记录"：与历史页空态同款，回首页并自动弹出记录 sheet
                onNavigateHomeToRecord = {
                    showRecordSheetOnHome = true
                    resetTo(Screen.Home)
                },
                darkTheme = darkTheme
            )
        }

        // 子页面 - 开发者选项（带滑动动画；磨砂顶栏在页面内）
        entry<Screen.DeveloperOptions>(metadata = SlideInFromRightMetadata) {
            DeveloperOptionsScreen(
                // edge-to-edge：inset 交给页面内滚动体与磨砂顶栏，不在外层裁剪视口
                modifier = Modifier.fillMaxSize(),
                onNavigateBack = goBack,
                onResetOnboarding = {
                    mainViewModel.resetOnboarding {
                        resetTo(Screen.Onboarding)
                    }
                }
            )
        }

        // 子页面 - 周期参数设置（带滑动动画）
        entry<Screen.CycleParameters>(metadata = SlideInFromRightMetadata) {
            CycleParametersScreen(
                onNavigateBack = goBack
            )
        }

        // 子页面 - 提醒设置（带滑动动画）
        entry<Screen.Reminders>(metadata = SlideInFromRightMetadata) {
            RemindersScreen(
                onNavigateBack = goBack
            )
        }

        // 子页面 - 主题设置（带滑动动画）
        entry<Screen.Theme>(metadata = SlideInFromRightMetadata) {
            ThemeScreen(
                onNavigateBack = goBack
            )
        }

        // 子页面 - 语言设置（带滑动动画）
        entry<Screen.Language>(metadata = SlideInFromRightMetadata) {
            LanguageScreen(
                onNavigateBack = goBack
            )
        }

        // 子页面 - 隐私设置（带滑动动画）
        entry<Screen.Privacy>(metadata = SlideInFromRightMetadata) {
            PrivacyScreen(
                onNavigateBack = goBack,
                onNavigateToPinSetup = { mode ->
                    // ViewModel 跨 Sheet 存活：清掉上次会话残留的 PinSet 终态与已输 PIN，
                    // 否则重新开启应用锁时 Sheet 一打开就触发 onPinSet 直接关闭，无法再次开启
                    pinSetupViewModel.resetPin()
                    pinSetupMode = mode
                    showPinSetupSheet = true
                }
            )
        }

        // 子页面 - 数据管理（带滑动动画）
        entry<Screen.DataManagement>(metadata = SlideInFromRightMetadata) {
            DataManagementScreen(
                onNavigateBack = goBack
            )
        }

        // 子页面 - 关于（带滑动动画）
        entry<Screen.About>(metadata = SlideInFromRightMetadata) {
            AboutScreen(
                onNavigateBack = goBack,
                onNavigateToDeveloperOptions = { navigateToDetail(Screen.DeveloperOptions) }
            )
        }
    }

    // 导航栏常驻（ChromeHiddenScreens = 加载/引导/初始设置/应用锁除外）：
    // 手机 = 底栏，宽屏 = 左侧 Rail；进入二级页面不再隐藏，仅全屏流程页收起。
    val currentDest = navState.backStack.lastOrNull()
    val chromeVisible = currentDest !in ChromeHiddenScreens
    val showRailNow = showRail && chromeVisible

    Row(modifier = modifier.fillMaxSize()) {
        if (showRailNow) {
            PeriodNavigationRail(
                currentTopLevel = navState.topLevelKey,
                onNavigate = navigateToTopLevel,
                modifier = Modifier.fillMaxHeight()
            )
        }

        // 横向挖孔 inset 归属依赖 Rail 是否在场（Rail 覆盖挖孔区），向目的地提供
        CompositionLocalProvider(LocalRailVisible provides showRailNow) {
            // 宿主 Scaffold 只承载常驻底栏：目的地的页面级 Scaffold/滚动布局在其上
            // 叠放，statusBars 等纵向 inset 已由内层各自消费，这里仅裁掉底栏高度。
            // contentWindowInsets 归零（导航条 inset 已由底栏自身 windowInsets 承担），
            // innerPadding 即底栏实测高度，供 NavDisplay 裁剪视口 + 消费 inset
            Scaffold(
                modifier = if (showRailNow) Modifier.weight(1f) else Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
                bottomBar = {
                    if (!showRail && chromeVisible) {
                        PeriodBottomNavigation(
                            currentTopLevel = navState.topLevelKey,
                            onNavigate = navigateToTopLevel
                        )
                    }
                }
            ) { bottomBarPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    NavDisplay(
                        backStack = navState.backStack,
                        entryProvider = entryProvider,
                        onBack = goBack,
                        // 显式提供装饰器（传了 entryDecorators 就必须包含默认的 SaveableStateHolder）：
                        // - rememberSaveableStateHolderNavEntryDecorator：保留各条目的组合状态（切 tab / 进程恢复）
                        // - rememberViewModelStoreNavEntryDecorator：为每个 NavEntry 提供独立的 ViewModelStore，
                        //   使 hiltViewModel() 按目的地作用域（push 时创建，pop 时清除），而非 Activity 全局单例
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator()
                        ),
                        // 默认没有动画，子页面通过 metadata 设置自己的动画
                        transitionSpec = {
                            ContentTransform(EnterTransition.None, ExitTransition.None)
                        },
                        popTransitionSpec = {
                            ContentTransform(EnterTransition.None, ExitTransition.None)
                        },
                        predictivePopTransitionSpec = {
                            ContentTransform(EnterTransition.None, ExitTransition.None)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .consumeWindowInsets(bottomBarPadding)
                            .padding(bottom = bottomBarPadding.calculateBottomPadding())
                    )
                }
            }
        }
    }

    if (showPinSetupSheet) {
        // PIN 设置抽屉三形态（settings-adaptive-preview 平板/横屏机位）：
        // 竖屏 = 全宽底部抽屉（现状）；横屏 = 限宽 600 居中 + 内容左文右键盘；
        // 平板 = iPad 式居中 form sheet。宽屏 Rail 常驻在隐私子页也可见，
        // 居中基准须从整窗换成内容区（Rail 之外），遮罩仍盖满全窗。
        // 本块与导航 Row 平级（提供域之外），按当前 chrome 显式重发 Rail 在场值。
        CompositionLocalProvider(LocalRailVisible provides showRailNow) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val pinMetrics = remember(maxWidth, maxHeight) {
                SettingsMetrics.forSize(maxWidth, maxHeight)
            }
            // PIN 抽屉度量按整窗宽高取档（抽屉模态盖满全窗）——
            // 宽屏 Rail 常驻后内容区比整窗窄 80dp，仅居中基准按内容区补偿，
            // 分档阈值与其余设置子页（按内容区分档）的差异不影响 sheet 形态选择
            val dismissSheet: () -> Unit = {
                pinSetupViewModel.resetPin()
                showPinSetupSheet = false
            }
            val onPinSet: () -> Unit = {
                // 刚设置/修改完 PIN 即视为已解锁，避免启用应用锁后立即弹锁屏要求再输一次
                isUnlocked = true
                lastUnlockedAt = SystemClock.elapsedRealtime()
            }
            if (pinMetrics.useCenteredFormSheet) {
                val formState = rememberIosFormSheetState()
                IosFormSheet(
                    state = formState,
                    onDismissRequest = dismissSheet,
                    // 居中在内容区（Rail 之外），遮罩仍盖满全窗
                    contentStartInset = railContentStartInset()
                ) {
                    LocalizedAppContent {
                        PinSetupScreen(
                            onPinSet = {
                                onPinSet()
                                scope.launch { formState.hide() }.invokeOnCompletion {
                                    if (formState.isClosed) showPinSetupSheet = false
                                }
                            },
                            viewModel = pinSetupViewModel,
                            mode = pinSetupMode,
                            metrics = pinMetrics,
                            onCancel = {
                                scope.launch { formState.hide() }.invokeOnCompletion {
                                    if (formState.isClosed) dismissSheet()
                                }
                            }
                        )
                    }
                }
            } else {
                val sheetState = rememberModalBottomSheetState(
                    skipPartiallyExpanded = true
                )
                ModalBottomSheet(
                    onDismissRequest = dismissSheet,
                    sheetState = sheetState,
                    // 宽屏：限宽 600 居中在内容区（Rail 之外），仅限宽形态套用偏移
                    sheetMaxWidth = pinMetrics.bottomSheetMaxWidth,
                    modifier = if (pinMetrics.isWide) Modifier.railSheetCenterOffset() else Modifier,
                    // 面板底色与预览 --sheet-bg 对齐（同首页记录抽屉）。
                    // 注意：不要给 ModalBottomSheet 挂 fillMaxSize——modifier 作用于面板
                    // Surface，会把抽屉撑成整屏高（遮罩/圆角顶全不可见）
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    LocalizedAppContent {
                        PinSetupScreen(
                            onPinSet = {
                                onPinSet()
                                scope.launch {
                                    sheetState.hide()
                                }.invokeOnCompletion {
                                    if (!sheetState.isVisible) {
                                        showPinSetupSheet = false
                                    }
                                }
                            },
                            viewModel = pinSetupViewModel,
                            mode = pinSetupMode,
                            metrics = pinMetrics,
                            onCancel = {
                                scope.launch {
                                    sheetState.hide()
                                }.invokeOnCompletion {
                                    if (!sheetState.isVisible) dismissSheet()
                                }
                            }
                        )
                    }
                }
            }
        }
        }
    }
}
