package com.example.periodvibe.navigation

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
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
import com.example.periodvibe.ui.applock.AppLockScreen
import com.example.periodvibe.ui.applock.PinSetupMode
import com.example.periodvibe.ui.applock.PinSetupScreen
import com.example.periodvibe.ui.applock.PinSetupViewModel
import com.example.periodvibe.ui.glass.AdaptiveSheet
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.glass.LocalPageHazeState
import com.example.periodvibe.ui.glass.SheetDragHandleStyle
import com.example.periodvibe.ui.components.LocalTopBarInset
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.glass.supportsListDetailPanes
import com.example.periodvibe.ui.calendar.CalendarScreen
import com.example.periodvibe.ui.home.HomeScreen
import com.example.periodvibe.ui.home.PeriodBottomNavigation
import com.example.periodvibe.ui.home.PeriodTopTabBar
import com.example.periodvibe.ui.home.topTabBarInset
import com.example.periodvibe.ui.history.HistoryScreen
import com.example.periodvibe.ui.onboarding.OnboardingScreen
import com.example.periodvibe.ui.settings.AboutScreen
import com.example.periodvibe.ui.settings.CycleParametersScreen
import com.example.periodvibe.ui.settings.DataManagementScreen
import com.example.periodvibe.ui.settings.DeveloperOptionsScreen
import com.example.periodvibe.ui.settings.PrivacyScreen
import com.example.periodvibe.ui.settings.RemindersScreen
import com.example.periodvibe.ui.settings.SettingsScreen
import com.example.periodvibe.ui.settings.SettingsDetailPlaceholder
import com.example.periodvibe.ui.settings.SettingsViewModel
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.settings.components.LocalSettingsListDetailPane
import com.example.periodvibe.ui.setup.InitialSetupScreen
import com.example.periodvibe.ui.statistics.StatisticsScreen
import com.example.periodvibe.ui.viewmodel.MainViewModel
import com.example.periodvibe.utils.AppLockGuard
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.glass.hazeGlassButton
import com.example.periodvibe.ui.glass.FrostedTopBar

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
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalAnimationApi::class,
    ExperimentalMaterial3WindowSizeClassApi::class
)
@Composable
fun PeriodVibeNavHost(
    mainViewModel: MainViewModel,
    /** 大屏（宽 ≥600dp 且非矮窗）：导航 chrome 走顶部悬浮胶囊，手机档走底栏 */
    largeScreenChrome: Boolean,
    compactBottomBar: Boolean = false,
    modifier: Modifier = Modifier
) {
    // 忘记 PIN 流程需要清数据能力：Activity 作用域实例（与设置页 entry 作用域实例并存，
    // 二者同源于仓库，clearAllData 为仓库操作，无状态冲突）
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val showOnboarding by mainViewModel.showOnboarding.collectAsStateWithLifecycle()
    val settings by mainViewModel.getSettings().collectAsStateWithLifecycle(initialValue = null)

    var showPinSetupSheet by rememberSaveable { mutableStateOf(false) }
    var pinSetupMode by remember { mutableStateOf(PinSetupMode.SETUP) }
    // 锁定发生前的当前返回栈（含二级页面），解锁后恢复到原位置
    var preLockBackStack by rememberSaveable { mutableStateOf<List<Screen>?>(null) }
    // 记录抽屉的一次性请求：底栏/顶栏的记录动作、历史与统计空态的"去记录"都投一次到这里，
    // 由首页条目消费（HomeScreen 按 showRecordSheetOnStart 弹出抽屉）。
    // 用"待消费布尔"而不是计数器：计数器没有消费语义——离开首页再回来时同一个值会再次触发
    // LaunchedEffect，用户没点记录抽屉也会自己弹出来
    var pendingRecordSheet by rememberSaveable { mutableStateOf(false) }
    val pinSetupViewModel: PinSetupViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()

    // 悬浮玻璃底栏的采样源（手机档）：源节点 = 整片页面视口（见 NavDisplay 的 hazeSource），
    // 胶囊/顶栏据此画玻璃——内容从玻璃下滚过。无 chrome 的流程页该 state 无消费者
    val bottomBarHazeState = rememberHazeState()

    // 使用多返回栈导航状态
    // 页面请求收起底栏（历史页多选编辑态）：底栏下滑让位，退出编辑后恢复
    var bottomBarHidden by remember { mutableStateOf(false) }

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
    val darkTheme = isDarkTheme()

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

    // 记录动作：底栏/顶栏那枚记录钮与历史·统计空态的"去记录"共用一条路径。
    // 投一次请求 + 回首页**根部**——记录抽屉挂在首页条目上，且首页栈里若还停着
    // 二级页（历史/统计）时抽屉无处可弹；其它栈的历史保留（不整栈重置）
    val requestRecordSheet: () -> Unit = {
        pendingRecordSheet = true
        navState.navigateToTopLevelRoot(Screen.Home)
    }

    // ==================== 设置页 list/detail 双栏（自适应 skill §3.1） ====================
    // 列表栏 = 设置根页（Screen.Settings），详情栏 = 5 个设置子页（见下方 entry metadata）。
    // 分栏门限 = Tablet 档（宽 ≥840dp 且高 ≥600dp 的常规大屏，见 supportsListDetailPanes）：
    // - Medium 档（600~839dp，典型书本式折叠展开 773dp）并排两栏后放不下
    //   360dp 列表 + 360dp 详情，分栏只会让详情比现状整页推入更挤，故不分栏；
    // - 手机横屏（如 914×411dp）宽度虽落 Expanded，但高 Compact —— 矮窗保留 WideCompact
    //   的"根页双列零滚动 + 纵向压缩"专用构图，不分栏。
    // 场景策略在 enabled=false 时返回 null，自动落回 Nav3 单栏
    // （手机竖/横、折叠展开渲染与改造前逐帧一致，含子页滑入动画）。
    val settingsListDetail = supportsListDetailPanes(
        calculateWindowSizeClass(LocalContext.current as android.app.Activity)
    )
    val listDetailStrategy = remember(settingsListDetail) {
        SettingsListDetailSceneStrategy<Screen>(
            enabled = settingsListDetail,
            detailPlaceholder = { SettingsDetailPlaceholder() }
        )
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
            AppLockScreen(
                // 生物识别解锁开关（设置中手动开启）；开启且设备支持时自动弹系统提示，PIN 始终兜底
                biometricEnabled = settings?.appLockBiometricEnabled == true,
                onUnlock = unlockAndRestore,
                // 忘记 PIN：清除全部数据并重置锁，回引导页（onboarding 完成标记随之清除）
                onForgotPin = {
                    scope.launch {
                        // 先重置锁再清数据：PIN 与 appLockEnabled 必须一起清掉，
                        // 否则本次的 isUnlocked 只是进程内豁免，切后台/重启后仍会弹锁屏
                        // 而 PIN 已被遗忘（见 SettingsViewModel.resetAppLock 注释）
                        settingsViewModel.resetAppLock()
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
                    containerColor = Color.Transparent,
                    // 悬浮底栏占位并进内容 inset：内容从玻璃下滚过，末尾内容不被胶囊永久遮挡
                    contentWindowInsets = bottomBarContentWindowInsets()
                ) { innerPadding ->
                    HomeScreen(
                        onCalendarClick = { navigateToTopLevel(Screen.Calendar) },
                        onHistoryClick = { navigateToDetail(Screen.History) },
                        onSettingsClick = { navigateToDetail(Screen.Settings) },
                        showRecordSheetOnStart = pendingRecordSheet,
                        // 兑现回执：抽屉弹出后清掉请求，避免下次组合重放
                        onRecordSheetRequestHandled = { pendingRecordSheet = false },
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
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = bottomBarContentWindowInsets()
            ) { paddingValues ->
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
        // list/detail 的列表栏：宽屏分栏且未选中设置项时，详情栏显示占位
        entry<Screen.Settings>(metadata = settingsListPaneMetadata()) {
            // 底部导航栏由宿主层常驻提供；inset 仍交给页面内滚动体 contentPadding
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = bottomBarContentWindowInsets()
            ) { paddingValues ->
                CompositionLocalProvider(LocalSettingsListDetailPane provides settingsListDetail) {
                    SettingsScreen(
                        onNavigateToCycleParameters = { navigateToDetail(Screen.CycleParameters) },
                        onNavigateToReminders = { navigateToDetail(Screen.Reminders) },
                        onNavigateToPrivacy = { navigateToDetail(Screen.Privacy) },
                        onNavigateToDataManagement = { navigateToDetail(Screen.DataManagement) },
                        onNavigateToAbout = { navigateToDetail(Screen.About) },
                        // edge-to-edge：insets 交给页面内滚动体做 contentPadding，不在外层裁剪视口
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = paddingValues
                    )
                }
            }
        }

        // 子页面 - 历史记录（带滑动动画）
        entry<Screen.History>(metadata = SlideInFromRightMetadata) {
            HistoryScreen(
                onNavigateBack = goBack,
                // 空态 CTA"去记录"：与底栏记录圆钮走同一条请求路径（回首页 + 弹记录抽屉）
                onNavigateHomeToRecord = requestRecordSheet,
                onNavigateToStatistics = { navigateToDetail(Screen.Statistics) },
                // 多选编辑态：宿主底栏下滑收起（编辑态底部换成删除条）
                onEditModeChange = { bottomBarHidden = it },
                darkTheme = darkTheme
            )
            // 离开本条目时兜底复位，避免带着"已收起"回到其它页
            DisposableEffect(Unit) { onDispose { bottomBarHidden = false } }
        }

        // 子页面 - 统计（带滑动动画）
        entry<Screen.Statistics>(metadata = SlideInFromRightMetadata) {
            StatisticsScreen(
                onNavigateBack = goBack,
                // 空态 CTA"去记录"：与历史页同款，同一条请求路径
                onNavigateHomeToRecord = requestRecordSheet,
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

        // 子页面 - 周期参数设置（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.CycleParameters>(
            metadata = SlideInFromRightMetadata + settingsDetailPaneMetadata()
        ) {
            CompositionLocalProvider(LocalSettingsListDetailPane provides settingsListDetail) {
                CycleParametersScreen(
                    onNavigateBack = goBack
                )
            }
        }

        // 子页面 - 提醒设置（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.Reminders>(
            metadata = SlideInFromRightMetadata + settingsDetailPaneMetadata()
        ) {
            CompositionLocalProvider(LocalSettingsListDetailPane provides settingsListDetail) {
                RemindersScreen(
                    onNavigateBack = goBack
                )
            }
        }

        // 子页面 - 隐私设置（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.Privacy>(
            metadata = SlideInFromRightMetadata + settingsDetailPaneMetadata()
        ) {
            CompositionLocalProvider(LocalSettingsListDetailPane provides settingsListDetail) {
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
        }

        // 子页面 - 数据管理（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.DataManagement>(
            metadata = SlideInFromRightMetadata + settingsDetailPaneMetadata()
        ) {
            CompositionLocalProvider(LocalSettingsListDetailPane provides settingsListDetail) {
                DataManagementScreen(
                    onNavigateBack = goBack
                )
            }
        }

        // 子页面 - 关于（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.About>(
            metadata = SlideInFromRightMetadata + settingsDetailPaneMetadata()
        ) {
            CompositionLocalProvider(LocalSettingsListDetailPane provides settingsListDetail) {
                AboutScreen(
                    onNavigateBack = goBack,
                    onNavigateToDeveloperOptions = { navigateToDetail(Screen.DeveloperOptions) }
                )
            }
        }
    }

    // 导航栏常驻（ChromeHiddenScreens = 加载/引导/初始设置/应用锁除外）：
    // 大屏 = **顶部悬浮胶囊**（iPad 稿件「Tab Bar - iPad」：位置挪到屏幕顶部、
    // 离状态栏一档悬浮，见 PeriodTopTabBar）；
    // 手机 = 底栏（竖屏常规档 / 手机横屏紧凑档，见 PeriodBottomNavigation）；
    // 进入二级页面不再隐藏，仅全屏流程页收起。
    val currentDest = navState.backStack.lastOrNull()
    val chromeVisible = currentDest !in ChromeHiddenScreens
    val showTopTabBar = largeScreenChrome && chromeVisible
    // 顶栏占位（状态栏 + 间隙 + 胶囊）：页面内容从胶囊下沿开始（胶囊仍悬浮在页面之上）
    val statusBarTop = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()
    val topBarInset = if (showTopTabBar) topTabBarInset(statusBarTop) else 0.dp

    Row(modifier = modifier.fillMaxSize()) {
        // 宿主 Scaffold 只承载常驻底栏：目的地的页面级 Scaffold/滚动布局在其上
        // 叠放，statusBars 等纵向 inset 已由内层各自消费，这里仅量出底栏占位。
        // contentWindowInsets 归零（导航条 inset 已由底栏自身 windowInsets 承担），
        // innerPadding 即底栏实测高度（导航条 inset + 悬浮间隙 + 胶囊），
        // 经 LocalBottomBarInset 下发给页面（页面并进自身 contentWindowInsets）。
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            bottomBar = {
                if (!largeScreenChrome && chromeVisible) {
                    // 编辑态收起：只做**淡入淡出**（占位随动画归零，页面内容接管这块空间）
                    AnimatedVisibility(
                        visible = !bottomBarHidden,
                        enter = fadeIn(animationSpec = tween(200)),
                        exit = fadeOut(animationSpec = tween(200))
                    ) {
                        PeriodBottomNavigation(
                            currentTopLevel = navState.topLevelKey,
                            onNavigate = navigateToTopLevel,
                            hazeState = bottomBarHazeState,
                            // 手机横屏 / 矮窗 = 紧凑档（图标 + 文案横排的悬浮胶囊）
                            compact = compactBottomBar
                        )
                    }
                }
            }
        ) { bottomBarPadding ->
            // 底栏占位（无底栏时 0）随组合下发：页面滚动体 / Snackbar / 自带底栏据此让位
            CompositionLocalProvider(
                LocalBottomBarInset provides bottomBarPadding.calculateBottomPadding(),
                // 大屏顶栏占位（无顶栏时 0）：页面内容从悬浮胶囊下沿开始
                LocalTopBarInset provides topBarInset,
                // 全页采样源兜底下发：警示框等独立窗口的玻璃卡要从页面取材质。
                // 页面各自提供的采样源（日历记录抽屉 / 设置子页内容槽）作用域只覆盖
                // 自己那一块，别处弹出的警示框拿不到源 → 一直走不透明降级（两档玻璃
                // 效果也就看不出差别）。这里给整片 NavDisplay 的采样源（悬浮底栏用的
                // 同一个 state），页面内的窗口都能拿到；页面自带的提供者仍优先。
                LocalPageHazeState provides bottomBarHazeState
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 整窗兜底采样层（zIndex = -1，压在 NavDisplay 之下）：
                    // 玻璃件落在"采样源内部"（页内 CTA / 锁屏键盘 / 页内圆钮）或整屏流程里
                    // 自带源时，Haze 2 的 Behind 选择取不到自己那个祖先源——这一层是它们
                    // 唯一能取到的背后层，玻璃因此永远有东西可采、不必再靠不透明的 wash 实底
                    // 撑样子（见 FrostedTopBar 的 hazeGlassButton 说明）。
                    // 层本身只铺一版页面底色：页面各自有实底背景时它整片被盖住，纯粹当采样底。
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(bottomBarHazeState, zIndex = -1f)
                            .background(MaterialTheme.colorScheme.surface)
                    )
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
                        // 设置页 list/detail：整窗 Expanded 时列表栏 + 详情栏并排；
                        // 其余档位该策略返回 null，由 Nav3 默认单栏渲染
                        sceneStrategies = listOf(listDetailStrategy),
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
                            // 悬浮玻璃底栏的采样源：整片页面视口（视口通到屏底，
                            // 内容从玻璃胶囊下滚过；静止时源自带不透明底色）
                            //
                            // 注意：这里**不能** consumeWindowInsets(bottomBarPadding)。
                            // Scaffold 会把自己收到的 contentWindowInsets 再减去祖先已消费的
                            // inset（safeInsets = contentWindowInsets.exclude(consumed)），
                            // 而页面避让底栏靠的正是"页面 contentWindowInsets ∪ LocalBottomBarInset"，
                            // 消费值恰好等于该并集的底边 → 页面拿到 0，滚到末尾的最后一行会永久
                            // 压在玻璃胶囊下（横屏紧凑档胶囊直接盖住首页 CTA / 日历末行）。
                            // 底栏自身的导航条 inset 由 PeriodBottomNavigation 内的
                            // windowInsetsPadding 消费（那是底栏自己的子树），页面侧不重复计。
                            .hazeSource(bottomBarHazeState)
                    )

                    // 大屏顶栏（iPad 稿件「Tab Bar - iPad」）：悬浮在页面**之上**
                    // （采样源与底栏同一个整页视口，内容从玻璃下滚过）；
                    // 页面下移靠的是 LocalTopBarInset，不靠这里占位
                    if (showTopTabBar) {
                        PeriodTopTabBar(
                            currentTopLevel = navState.topLevelKey,
                            onNavigate = navigateToTopLevel,
                            hazeState = bottomBarHazeState,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
    }

    if (showPinSetupSheet) {
        // PIN 设置抽屉（AdaptiveSheet 三形态统一外壳）：
        // 竖屏 = 全宽底部抽屉（现状）；横屏 = 限宽 600 居中（底部沉浸）+ 内容左文右键盘；
        // 平板 = iPad 式居中 form sheet，居中基准即整窗（横向没有常驻栏要扣）。
        // 抽屉面板是独立窗口：把整片页面的采样源一并下发，玻璃面板才有源可采
        // （缺源时 AdaptiveSheet 自动落回不透明容器，与警示框同一降级）
        CompositionLocalProvider(
            LocalPageHazeState provides bottomBarHazeState
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // PIN 抽屉度量按整窗 WSC 取档（抽屉模态盖满全窗，整窗口径天然覆盖）
                val pinWindowClass =
                    calculateWindowSizeClass(LocalContext.current as android.app.Activity)
                val pinMetrics = remember(pinWindowClass) {
                    SettingsMetrics.forWindowSizeClass(pinWindowClass)
                }
                val dismissSheet: () -> Unit = {
                    pinSetupViewModel.resetPin()
                    showPinSetupSheet = false
                }
                val onPinSet: () -> Unit = {
                    // 刚设置/修改完 PIN 即视为已解锁，避免启用应用锁后立即弹锁屏要求再输一次
                    isUnlocked = true
                    lastUnlockedAt = SystemClock.elapsedRealtime()
                }
                AdaptiveSheet(
                    onDismissRequest = dismissSheet,
                    metrics = pinMetrics,
                    // 手柄走记录弹窗同档（60×4 中性灰、贴卡顶 6dp）
                    dragHandleStyle = SheetDragHandleStyle.Design
                ) { sheetScope ->
                PinSetupScreen(
                    onPinSet = {
                        onPinSet()
                        sheetScope.dismissAfterAnimation { showPinSetupSheet = false }
                    },
                    viewModel = pinSetupViewModel,
                    mode = pinSetupMode,
                    metrics = pinMetrics,
                    onCancel = { sheetScope.dismissAfterAnimation { dismissSheet() } }
                )
            }
        }
        }
    }
}
