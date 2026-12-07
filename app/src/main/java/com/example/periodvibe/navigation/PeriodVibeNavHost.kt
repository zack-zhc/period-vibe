package com.example.periodvibe.navigation

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.applock.AppLockScreen
import com.example.periodvibe.ui.applock.PinSetupMode
import com.example.periodvibe.ui.applock.PinSetupScreen
import com.example.periodvibe.ui.applock.PinSetupViewModel
import com.example.periodvibe.ui.components.AdaptiveSheet
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.LocalNavRailVisible
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.currentWindowSizeClass
import com.example.periodvibe.ui.components.supportsListDetailPanes
import com.example.periodvibe.ui.calendar.CalendarExpressiveScreen
import com.example.periodvibe.ui.home.HomeExpressiveScreen
import com.example.periodvibe.ui.home.PeriodBottomNavigation
import com.example.periodvibe.ui.home.PeriodNavigationRail
import com.example.periodvibe.ui.home.RecordSheetHeightFraction
import com.example.periodvibe.ui.components.LocalCardPopCommitted
import com.example.periodvibe.ui.components.LocalCardPopInProgress
import com.example.periodvibe.ui.components.LocalCardSwipeEdge
import com.example.periodvibe.ui.components.PredictiveBackCard
import com.example.periodvibe.ui.history.HistoryExpressiveDetailScreen
import com.example.periodvibe.ui.history.HistoryExpressiveScreen
import com.example.periodvibe.ui.onboarding.OnboardingM3Screen
import com.example.periodvibe.ui.settings.CycleParametersM3Screen
import com.example.periodvibe.ui.settings.DataManagementM3Screen
import com.example.periodvibe.ui.settings.DeveloperOptionsM3Screen
import com.example.periodvibe.ui.settings.PrivacyM3Screen
import com.example.periodvibe.ui.settings.RemindersM3Screen
import com.example.periodvibe.ui.settings.SettingsExpressiveScreen
import com.example.periodvibe.ui.settings.SettingsDetailItem
import com.example.periodvibe.ui.settings.SettingsViewModel
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.settings.components.LocalSettingsListDetailPane
import com.example.periodvibe.ui.setup.InitialSetupM3Screen
import com.example.periodvibe.ui.statistics.StatisticsExpressiveScreen
import com.example.periodvibe.ui.viewmodel.MainViewModel
import com.example.periodvibe.utils.AppLockGuard
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * 动画时长（毫秒）
 */
private const val ANIMATION_DURATION = 300

// ----------------------------------------------------------------------------
// 返回方向的转场
// ----------------------------------------------------------------------------
// 普通返回（页面返回按钮 / 系统返回键）走原来的滑动转场：旧页面从右侧滑出、
// 新页面从左侧滑入，这是本 App 一贯的「页面正常返回」观感。
//
// 预测性返回手势则走预测性转场，横向落点随手势起始边缘（左 / 右）不同——与系统
// 跨 Activity 默认动画一致：左边缘滑动时当前页贴右收拢，右边缘滑动时在屏幕中央缩放：
// - 详情页（历史详情 / 设置子页 / 开发者选项）由 ui/components/PredictiveBackCard
//   在页面内容里绘制「卡片收合」（缩放、圆角、投影、背后压暗），转场本身不再叠加
//   缩放/淡出，动画时长由卡片动画承担；
// - 其余页面保留官方预测性返回缩放：当前页 100% → 90%、前 35% 进度淡出，
//   上一页 110% → 100%、后 65% 进度淡入，插值器 (.1, .1, 0, 1)。
//   理由见 https://developer.android.com/design/ui/mobile/guides/patterns/predictive-back
private const val PREDICTIVE_POP_DURATION = 350
private val PREDICTIVE_POP_FADE_OUT_DURATION = (PREDICTIVE_POP_DURATION * 0.35f).toInt()
private val PredictivePopEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

private fun predictivePopTransform(): ContentTransform {
    val scaleSpec = tween<Float>(PREDICTIVE_POP_DURATION, easing = PredictivePopEasing)
    return (
        scaleIn(initialScale = 1.1f, animationSpec = scaleSpec) +
            fadeIn(
                animationSpec = tween(
                    durationMillis = PREDICTIVE_POP_DURATION - PREDICTIVE_POP_FADE_OUT_DURATION,
                    delayMillis = PREDICTIVE_POP_FADE_OUT_DURATION,
                    easing = PredictivePopEasing
                )
            )
        ).togetherWith(
        scaleOut(targetScale = 0.9f, animationSpec = scaleSpec) +
            fadeOut(
                animationSpec = tween(
                    durationMillis = PREDICTIVE_POP_FADE_OUT_DURATION,
                    easing = PredictivePopEasing
                )
            )
    )
}

/**
 * 详情页预测性返回手势：卡片外观由 PredictiveBackCard 绘制，方向随手势起始边缘镜像
 * （左边缘滑动靠右收拢、右边缘滑动靠左收拢），预测性转场本身不叠加缩放/淡出。
 */
private val CardPopMetadata = metadata {
    put(NavDisplay.PredictivePopTransitionKey) {
        ContentTransform(EnterTransition.None, ExitTransition.None)
    }
}

/**
 * 二级页面的转场 metadata：进入为横向滑动；普通返回为反向滑动；预测性返回默认是官方缩放。
 * 详情页再叠加 [CardPopMetadata] 覆盖预测性返回项，走卡片收合。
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

    // 普通返回动画：旧页面从右侧滑出，新页面从左侧滑入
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

    // 预测性返回手势动画：官方预测性返回缩放（手势拖动时由 Nav3 seek）
    put(NavDisplay.PredictivePopTransitionKey) { predictivePopTransform() }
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
    ExperimentalMaterial3AdaptiveApi::class
)
@Composable
fun PeriodVibeNavHost(
    mainViewModel: MainViewModel,
    /** 宽 ≥600dp：一级导航改用左侧 NavigationRail（M3 自适应）；否则用底部导航栏 */
    navigationRail: Boolean,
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
    val pinSetupViewModel: PinSetupViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()

    // 使用多返回栈导航状态
    // 页面请求收起底栏（历史页多选编辑态）：底栏下滑让位，退出编辑后恢复
    var bottomBarHidden by remember { mutableStateOf(false) }

    val navState = rememberPeriodVibeNavState()
    val navStateUpdated by androidx.compose.runtime.rememberUpdatedState(navState)
    val showOnboardingUpdated by androidx.compose.runtime.rememberUpdatedState(showOnboarding)
    val settingsUpdated by androidx.compose.runtime.rememberUpdatedState(settings)

    // 当前这次页面退出是否由「预测性返回手势」触发，卡片外观只画在手势返回上：
    // - 预测性返回手势开始（Nav3 同一个 NavigationEventDispatcher 进入 InProgress）置 true，
    //   并记下起始边缘（左 / 右）供卡片决定收拢落点（左侧贴右、右侧居中）；
    //   手势提交后 Nav3 还要把卡片收合动画走完，因此 Idle 时不立即清掉，留到下一次导航动作；
    // - 普通返回（页面返回按钮 / 系统返回键）在 goBack() 里清掉，走 SlideInFromRightMetadata
    //   的普通滑动转场；
    // - 前进、切 tab、重置、锁定 / 解锁恢复：置 false。
    var cardPopInProgress by remember { mutableStateOf(false) }
    var cardPopSwipeEdge by remember { mutableIntStateOf(NavigationEvent.EDGE_LEFT) }
    // 手势是否已松手提交：卡片只在提交后淡出，拖动 / 悬停期间保持完全不透明
    var cardPopCommitted by remember { mutableStateOf(false) }
    val navigationEventDispatcher =
        LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(navigationEventDispatcher) {
        navigationEventDispatcher?.transitionState?.collect { transitionState ->
            if (transitionState is NavigationEventTransitionState.InProgress) {
                cardPopInProgress = true
                cardPopCommitted = false
                cardPopSwipeEdge = transitionState.latestEvent.swipeEdge
            }
        }
    }

    // ==================== 应用锁状态 ====================
    // 解锁状态的真值放在进程级 AppLockGuard，组合内只是镜像成可观察状态。
    // 横竖屏 / 折叠展开 / 系统深浅色切换都会重建 Activity，`remember` 随之归零，
    // 只存在组合里会导致"刚输过 PIN 又要验证"；进程级字段随重建保留、随进程被杀归零，
    // 于是重建后保持解锁，冷启动与进程恢复仍必须验证。
    var isUnlocked by remember { mutableStateOf(AppLockGuard.isUnlocked) }
    // 写解锁状态必须走这里，保证组合镜像与进程级真值同步（重建后新组合从真值恢复）
    fun setUnlocked(unlocked: Boolean) {
        isUnlocked = unlocked
        AppLockGuard.isUnlocked = unlocked
    }
    // 上次离开前台的时间（elapsedRealtime）
    var lastStoppedAt by remember { mutableLongStateOf(0L) }

    // 解锁（PIN / 生物识别 / 刚设置完 PIN）：记下解锁时刻供宽限期使用
    fun markUnlocked() {
        setUnlocked(true)
        AppLockGuard.lastUnlockedAt = SystemClock.elapsedRealtime()
        lastStoppedAt = 0L
    }

    // 解锁：恢复导航到原位置（冷启动锁定则回首页）。
    // FLAG_SECURE 由 MainActivity 按应用锁开关常驻管理（不做动态切换，避免 recents 预览失效）
    val unlockAndRestore: () -> Unit = {
        markUnlocked()
        cardPopInProgress = false
        val restoreStack = preLockBackStack
        preLockBackStack = null
        if (showOnboardingUpdated == true) {
            navState.resetTo(Screen.Onboarding)
        } else {
            navState.restoreCurrentStack(restoreStack ?: listOf(Screen.Home))
        }
    }

    // 切后台立即锁定：导航在后台即切换到锁屏，
    // 回前台时锁屏已就位，避免"先闪旧页面再出锁屏"。
    // 系统文件选择器打开期间豁免（返回后不要求重新解锁）
    //
    // 键必须稳定，不能拿 isUnlocked / settings 当键：LifecycleStartEffect 在键变化时
    // 会先 dispose（等价于走一遍 onStopOrDispose）再重启——解锁（isUnlocked=true）或
    // 改任一设置（settings 重新发射）都会被当成"切到后台"，立刻把 isUnlocked 打回
    // false，于是解锁即重锁、回到锁屏页空白。回调里读的都是快照状态，调用时取到的
    // 已是最新值，不需要用键驱动重启。
    //
    // 配置变更（横竖屏 / 折叠展开 / 深浅色）也会让 Activity 走一遍 ON_STOP 再重建：
    // 那一趟 stop 不是"切到后台"，靠 Activity.isChangingConfigurations 区分并豁免。
    val activity = LocalContext.current as? android.app.Activity
    LifecycleStartEffect(Unit) {
        // 从文件选择器返回时清除豁免标记（launcher 回调清除作为双保险），
        // 确定选择器打开期间再次切后台仍会正常锁定
        AppLockGuard.isSystemPickerActive = false

        // 自动锁定宽限期：解锁后 delay 分钟内切回，自动恢复解锁（免重新输入）
        val delayMinutes = settingsUpdated?.appLockDelayMinutes ?: 0
        val elapsedSinceUnlock = SystemClock.elapsedRealtime() - AppLockGuard.lastUnlockedAt
        if (!isUnlocked && AppLockGuard.lastUnlockedAt > 0L &&
            elapsedSinceUnlock < delayMinutes * 60_000L
        ) {
            unlockAndRestore()
        }
        onStopOrDispose {
            // ON_STOP / 组合销毁时都要走：前者记时间并按需锁定，后者无需清理
            // （读取的都是组合内状态）
            lastStoppedAt = SystemClock.elapsedRealtime()
            // 横竖屏 / 折叠展开 / 系统深浅色切换会让 Activity 走一遍 ON_STOP 再重建：
            // 这一趟不是"切到后台"，不能按后台锁定，否则重建后就要重新验证 PIN
            val changingConfigurations = activity?.isChangingConfigurations == true
            if (AppLockGuard.shouldLockOnStop(
                    isUnlocked = isUnlocked,
                    appLockEnabled = settingsUpdated?.appLockEnabled == true,
                    isChangingConfigurations = changingConfigurations
                )
            ) {
                setUnlocked(false)
            }
        }
    }

    // 关键安全修复：导航逻辑 - 修复竞态条件
    LaunchedEffect(showOnboarding, settings, isUnlocked, showPinSetupSheet) {
        val currentSettings = settingsUpdated ?: return@LaunchedEffect
        if (showOnboardingUpdated != null) {
            val currentDest = navStateUpdated.currentDestination
            // 这些分支都是整体替换 / 恢复返回栈，不是返回动作，不能带卡片
            cardPopInProgress = false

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
                    // 初始加载：直接去目标页面。
                    // Activity 重建 / 进程恢复时返回栈由 rememberSerializable 自行还原，
                    // 不会停在 Loading，这里无需额外的"恢复原页面"分支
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
        cardPopInProgress = false
        navState.navigateToDetail(screen)
    }

    // 历史列表 → 单次经期详情：宽屏 list/detail 下反复点行时"替换详情"而不是层层压栈，
    // 否则返回会先回到上一个被点开的经期（用户预期是回到列表/占位）。
    val openHistoryDetail: (Long) -> Unit = { cycleId ->
        cardPopInProgress = false
        if (navState.currentDestination is Screen.HistoryDetail) {
            navState.goBack()
        }
        navState.navigateToDetail(Screen.HistoryDetail(cycleId))
    }

    // 底部导航栏切换
    val navigateToTopLevel: (Screen) -> Unit = { screen ->
        cardPopInProgress = false
        navState.navigateToTopLevel(screen)
    }

    // 返回上一页
    val goBack: () -> Unit = {
        // 预测性返回手势提交时，NavDisplay 也经由 onBack 调到这里：此刻 navigationevent
        // 的手势状态仍是 InProgress（它在回调返回后才回到 Idle），标记为已提交，
        // 卡片从这一刻开始淡出；其余来源（页面返回按钮 / 系统返回键）是普通返回，
        // 清掉标记走普通滑动转场。
        if (navigationEventDispatcher?.transitionState?.value
                !is NavigationEventTransitionState.InProgress
        ) {
            cardPopInProgress = false
            cardPopCommitted = false
        } else {
            cardPopCommitted = true
        }
        navState.goBack()
    }

    // 重置到指定页面（用于完成引导等场景）
    val resetTo: (Screen) -> Unit = { screen ->
        cardPopInProgress = false
        navState.resetTo(screen)
    }

    // ==================== 设置页 / 历史页 list/detail 双栏（Material3 Adaptive × Nav3 Scene） ====================
    // 两处 list/detail 共用同一档门限与同一个 Scene 策略：
    // - 设置：列表栏 = 设置根页，详情栏 = 4 个设置子页；
    // - 历史：列表栏 = 历史记录页，详情栏 = 单次经期详情。
    // 分栏门限 = WSC 派生的 Tablet 档（宽 Expanded ≥840dp 且高度非 Compact ≥480dp，
    // 见 supportsListDetailPanes），与页面形态、PIN 度量同源：
    // - 宽 Medium（600~839dp，典型书本式折叠展开 773dp）落 Wide，并排两栏后放不下
    //   360dp 列表 + 360dp 详情，故不分栏；
    // - 手机横屏（如 914×411dp）宽 Expanded 但高度 Compact → WideCompact，
    //   矮窗保留"根页双列零滚动 + 纵向压缩"专用构图，不分栏。
    // 门限不满足时不注册策略，Nav3 自动落回单栏
    // （手机竖/横、折叠展开渲染与改造前逐帧一致，含子页滑入动画）。
    val listDetailPanes = supportsListDetailPanes(currentWindowSizeClass())
    // 不覆盖 directive，直接用官方默认：Expanded 档给 2 分区 / 24dp 分区留白 / 360dp 列表栏，
    // Large/XLarge 档给 3 分区 / 24dp 留白 / 412dp 列表栏。
    val listDetailStrategy = rememberListDetailSceneStrategy<Screen>(
        // 关键：默认的 PopUntilScaffoldValueChange 在 list/detail 下感知不到"列表 → 列表+详情"
        // （两种状态都是两栏，scaffold value 相同），返回会被判成"离开场景"直接弹出整个设置组。
        // PopUntilContentChange 按内容变判断：详情 → 占位、连续详情 → 上一个详情，逐层后退。
        backNavigationBehavior = BackNavigationBehavior.PopUntilContentChange
    )
    // 官方策略默认在 Expanded 档（宽 ≥840dp）就会分栏，本项目按同一份 WSC 的
    // Tablet 档（高度非 Compact）控制门限（见 supportsListDetailPanes）：
    // 不满足就不把策略放进链里
    val sceneStrategies: List<SceneStrategy<Screen>> =
        if (listDetailPanes) listOf(listDetailStrategy) else emptyList()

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
            // 生物识别交给系统 BiometricPrompt（键盘下方有重试标识，不自建识别面板）
            AppLockScreen(
                // 生物识别解锁开关（设置中手动开启）；开启且设备支持时自动弹系统提示，
                // 取消后可用键盘下方指纹标识手动重试，PIN 始终兜底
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
                        markUnlocked()
                        preLockBackStack = null
                        resetTo(Screen.Onboarding)
                    }
                }
            )
        }

        entry<Screen.Onboarding> {
            // 引导页 = M3 Expressive 版（旧 iOS 玻璃分页版已删除）。
            // 完成标记只写一次：由这里统一调用并更新 showOnboarding 流，
            // OnboardingViewModel 只负责发"完成"事件。
            OnboardingM3Screen(
                onComplete = {
                    mainViewModel.markOnboardingCompleted()
                    resetTo(Screen.InitialSetup)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        entry<Screen.InitialSetup> {
            // 初始设置 = M3 Expressive 版（旧 iOS 玻璃表单版已删除）
            InitialSetupM3Screen(
                onComplete = {
                    resetTo(Screen.Home)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 顶部级路由 - 首页
        entry<Screen.Home> {
            // 首页 = M3 Expressive 版（旧 iOS 玻璃版已删除）
            HomeExpressiveScreen(
                // 顶栏 3 点菜单里的"设置"：设置已从底栏移除，这里作为子页面压栈
                // （返回即回首页），不再是切 tab
                onSettingsClick = { navigateToDetail(Screen.Settings) },
                // 统计瓦片 → 日历（日期类数据的自然下一步，瓦片因此可点）
                onOpenCalendar = { navigateToTopLevel(Screen.Calendar) },
                // 首页在最上层时才是"当前"：离开时首页要收起自己挂的临时浮层（溢出菜单）
                isCurrent = navState.currentDestination == Screen.Home,
                // edge-to-edge：页面自带 Scaffold（大标题栏 + 滚动体），
                // 底部导航占位经 LocalBottomBarInset 下发；宽屏时页面位于左侧导航轨右侧
                modifier = Modifier.fillMaxSize()
            )
        }

        // 顶部级路由 - 日历
        entry<Screen.Calendar> {
            // 日历页 = M3 Expressive 版（旧 iOS 版已删除）
            CalendarExpressiveScreen(
                onNavigateToHistory = { navigateToDetail(Screen.History) },
                // 溢出菜单里的设置：与首页/分析同一条路径（设置作为子页面压栈，返回回日历）
                onNavigateToSettings = { navigateToDetail(Screen.Settings) },
                onDateClick = {},
                modifier = Modifier.fillMaxSize()
            )
        }

        // 子页面 - 设置（iOS 大标题在页面内滚动收起，不设 TopAppBar）
        // 设置已从底栏移除：由首页/日历的 3 点菜单压栈进入，窄窗整页滑入（顶栏带返回钮），
        // 返回回来源页；宽屏仍走 list/detail——本页是列表栏，未选中设置项时详情栏显示占位
        entry<Screen.Settings>(
            metadata = SettingsListDetailMetadata.ListPane +
                SlideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                // 底部导航栏由宿主层常驻提供；inset 仍交给页面内滚动体 contentPadding
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentWindowInsets = bottomBarContentWindowInsets()
                ) { paddingValues ->
                    CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                        // 设置主页 = M3 Expressive 版（原 iOS 分组列表版已删除）
                        SettingsExpressiveScreen(
                            onNavigateToCycleParameters = {
                                navigateToDetail(Screen.CycleParameters)
                            },
                            onNavigateToReminders = { navigateToDetail(Screen.Reminders) },
                            onNavigateToPrivacy = { navigateToDetail(Screen.Privacy) },
                            onNavigateToDataManagement = {
                                navigateToDetail(Screen.DataManagement)
                            },
                            // 关于已并进本页：只剩版本行连点 10 次的隐藏入口去开发者选项
                            onNavigateToDeveloperOptions = {
                                navigateToDetail(Screen.DeveloperOptions)
                            },
                            // 双栏列表栏的选中态：栈顶是哪个设置子页，哪一行就是"当前"
                            // （窄窗单页渲染时页面会忽略它，行保持普通按钮语义）
                            selectedItem = when (navState.backStack.lastOrNull()) {
                                Screen.CycleParameters -> SettingsDetailItem.CycleParameters
                                Screen.Reminders -> SettingsDetailItem.Reminders
                                Screen.Privacy -> SettingsDetailItem.Privacy
                                Screen.DataManagement -> SettingsDetailItem.DataManagement
                                else -> null
                            },
                            // 双栏列表栏里不出返回钮（返回语义交给详情栏与系统返回）
                            onNavigateBack = goBack,
                            // edge-to-edge：insets 交给页面内滚动体做 contentPadding，不在外层裁剪视口
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = paddingValues
                        )
                    }
                }
            }
        }

        // 子页面 - 历史记录（列表；宽屏为 list/detail 的列表栏，详情栏为单次经期详情）
        entry<Screen.History>(
            metadata = HistoryListDetailMetadata.ListPane +
                SlideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                // 历史页 = M3 Expressive 列表版：行点进详情，每日记录/编辑/删除在详情页
                HistoryExpressiveScreen(
                    onNavigateBack = goBack,
                    // 浏览态点一行：压入详情（宽屏 Tablet 档进详情栏）
                    onCycleClick = openHistoryDetail,
                    // 多选编辑态：宿主底栏下滑收起，批量选择时保专注（删除入口在顶栏）
                    onEditModeChange = { bottomBarHidden = it },
                    // 进入多选前先关掉详情栏：批量选择与单条详情不同时出现
                    onRequestExitDetail = {
                        if (navState.currentDestination is Screen.HistoryDetail) goBack()
                    },
                    // 双栏列表栏：隐藏返回钮（返回语义交给详情栏与系统返回），并高亮当前详情行
                    listDetailPane = listDetailPanes,
                    selectedCycleId = (navState.backStack.lastOrNull() as? Screen.HistoryDetail)?.cycleId
                )
            }
            // 离开本条目时兜底复位，避免带着"已收起"回到其它页
            DisposableEffect(Unit) { onDispose { bottomBarHidden = false } }
        }

        // 子页面 - 单次经期详情（宽屏为 list/detail 的详情栏；窄窗整页滑入）
        entry<Screen.HistoryDetail>(
            metadata = HistoryListDetailMetadata.DetailPane +
                SlideInFromRightMetadata +
                CardPopMetadata
        ) { key ->
            PredictiveBackCard {
                HistoryExpressiveDetailScreen(
                    cycleId = key.cycleId,
                    listDetailPane = listDetailPanes,
                    onNavigateBack = goBack,
                    // 删除成功后：双栏下退回占位、单栏下退回列表
                    onDeleted = goBack,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 顶部级路由 - 分析（底栏第三个 tab）
        // 作为 tab 根页不再有返回钮（返回手势由 TopLevelBackStack.goBack 切回首页），
        // 故不带 SlideInFromRight 动画：切 tab 是横向换栈，不是页面压栈
        entry<Screen.Statistics> {
            // 分析页 = M3 Expressive 版（旧 iOS 版已删除）
            StatisticsExpressiveScreen(
                // 顶栏 3 点菜单里的"设置"：与首页/日历同一条路径（设置作为子页面压栈，
                // 返回回分析页——分析是 tab 根页，设置不占它的栈根）
                onNavigateToSettings = { navigateToDetail(Screen.Settings) }
            )
        }

        // 子页面 - 开发者选项（带滑动动画；磨砂顶栏在页面内）
        entry<Screen.DeveloperOptions>(metadata = SlideInFromRightMetadata + CardPopMetadata) {
            PredictiveBackCard {
                DeveloperOptionsM3Screen(
                    // edge-to-edge：inset 交给页面自身的 Scaffold（M3 顶栏 + 滚动体）
                    modifier = Modifier.fillMaxSize(),
                    onNavigateBack = goBack,
                    onResetOnboarding = {
                        mainViewModel.resetOnboarding {
                            resetTo(Screen.Onboarding)
                        }
                    }
                )
            }
        }

        // 子页面 - 周期参数设置（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.CycleParameters>(
            metadata = SettingsListDetailMetadata.DetailPane +
                SlideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                    CycleParametersM3Screen(
                        onNavigateBack = goBack
                    )
                }
            }
        }

        // 子页面 - 提醒设置（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.Reminders>(
            metadata = SettingsListDetailMetadata.DetailPane +
                SlideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                    RemindersM3Screen(
                        onNavigateBack = goBack
                    )
                }
            }
        }

        // 子页面 - 隐私设置（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.Privacy>(
            metadata = SettingsListDetailMetadata.DetailPane +
                SlideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                    PrivacyM3Screen(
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
        }

        // 子页面 - 数据管理（宽屏为 list/detail 详情栏；窄窗仍带滑动动画整页推入）
        entry<Screen.DataManagement>(
            metadata = SettingsListDetailMetadata.DetailPane +
                SlideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                    DataManagementM3Screen(
                        onNavigateBack = goBack
                    )
                }
            }
        }
    }

    // 导航 chrome（M3 自适应，见 PeriodBottomNavigation / PeriodNavigationRail）：
    // - 宽 <600dp（手机竖屏）：底部 ShortNavigationBar（64dp 通栏 + 手势条 inset）；
    // - 宽 ≥600dp（横屏手机 / 折叠展开 / 平板）：左侧 NavigationRail（80dp 通栏）。
    // 全屏流程页（加载/引导/初始设置/应用锁）不显示；设置流程（自带返回钮、点不亮任何
    // tab）收起导航 chrome——与改造前手机档一致，大屏也因此把整幅宽度让给 list/detail。
    val currentDest = navState.backStack.lastOrNull()
    val chromeVisible = currentDest !in ChromeHiddenScreens &&
        currentDest !in BottomBarHiddenScreens
    val showRail = navigationRail && chromeVisible
    val showBottomBar = !navigationRail && chromeVisible

    Row(modifier = modifier.fillMaxSize()) {
        // 大屏：左侧导航轨常驻（状态栏 / 导航条 inset 由 NavigationRail 自己消费）
        if (showRail) {
            PeriodNavigationRail(
                currentTopLevel = navState.topLevelKey,
                onNavigate = navigateToTopLevel,
                modifier = Modifier.fillMaxHeight()
            )
        }
        // 宿主 Scaffold 只承载常驻底栏：目的地的页面级 Scaffold/滚动布局在其上
        // 叠放，statusBars 等纵向 inset 已由内层各自消费，这里仅量出底栏占位。
        // contentWindowInsets 归零（导航条 inset 已由底栏自身 windowInsets 承担），
        // innerPadding 即底栏实测高度，经 LocalBottomBarInset 下发给页面
        // （页面并进自身 contentWindowInsets）。
        Scaffold(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                // 左侧有导航轨时，Start 侧的挖孔/系统 inset 已由轨道让开：
                // 这里对内容区消费掉它，页面的顶栏与 horizontalCutoutInsets 不再重复内缩
                .then(
                    if (showRail) {
                        Modifier.consumeWindowInsets(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                        )
                    } else {
                        Modifier
                    }
                ),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            bottomBar = {
                // 收起的三种来源，统一走淡入淡出（占位随动画归零，页面内容接管这块空间）：
                // 宽屏导航轨档 / 全屏流程页 / 设置流程 / 历史页多选编辑态
                AnimatedVisibility(
                    visible = showBottomBar && !bottomBarHidden,
                    enter = fadeIn(animationSpec = tween(200)),
                    exit = fadeOut(animationSpec = tween(200))
                ) {
                    // 导航栏只做导航：周期动作（记录 / 结束周期）在内容区卡片里
                    PeriodBottomNavigation(
                        currentTopLevel = navState.topLevelKey,
                        onNavigate = navigateToTopLevel
                    )
                }
            }
        ) { bottomBarPadding ->
            // 底栏占位（无底栏时 0）随组合下发：页面滚动体 / Snackbar / 自带底栏据此让位
            CompositionLocalProvider(
                LocalBottomBarInset provides bottomBarPadding.calculateBottomPadding(),
                // 左侧导航轨可见时，页面横向挖孔只让 End 侧（Start 已由轨道让开）
                LocalNavRailVisible provides showRail,
                // 卡片外观只在手势返回时出现（并按手势起始边缘决定落点）；push / 切 tab 的退出不画
                LocalCardPopInProgress provides cardPopInProgress,
                LocalCardSwipeEdge provides cardPopSwipeEdge,
                LocalCardPopCommitted provides cardPopCommitted
            ) {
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
                    // 设置页 list/detail：WSC 派生的 Tablet 档（宽 ≥840dp 且高度非 Compact）
                    // 列表栏 + 详情栏并排；其余档位不注册策略，由 Nav3 默认单栏渲染
                    sceneStrategies = sceneStrategies,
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
                    // 场景底色：Material 的 ListDetailPaneScaffold 自己不画底，官方 24dp 分区留白会
                    // 直接露出 windowBackground（深色下是纯黑，两栏之间形成一条黑缝）。
                    // 给 NavDisplay 铺主题 surface 后，留白变成同色呼吸感；单栏页面的滑入/返回是
                    // 纯位移、页面本身不透明，铺底不改变原有观感。
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                )
            }
        }
    }


    if (showPinSetupSheet) {
        // PIN 设置抽屉：AdaptiveSheet 按窗口形态给底部抽屉（手机 / 宽屏）或居中大对话框（平板）。
        // 度量读根节点 provide 的整窗 WSC，与页面形态同源。
        val pinWindowClass = currentWindowSizeClass()
        val pinMetrics = remember(pinWindowClass) {
            SettingsMetrics.forWindowSizeClass(pinWindowClass)
        }
        val dismissSheet: () -> Unit = {
            pinSetupViewModel.resetPin()
            showPinSetupSheet = false
        }
        val onPinSet: () -> Unit = {
            // 刚设置/修改完 PIN 即视为已解锁，避免启用应用锁后立即弹锁屏要求再输一次
            markUnlocked()
        }
        AdaptiveSheet(
            onDismissRequest = dismissSheet,
            metrics = pinMetrics,
            // 竖屏高度与记录抽屉同档（满高：面板顶端停在状态栏下沿）
            phoneHeightFraction = RecordSheetHeightFraction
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
