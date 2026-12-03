@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.example.periodvibe.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.HOME_WEEK_BAR_FUTURE_DAYS
import com.example.periodvibe.domain.model.HOME_WEEK_BAR_PAST_DAYS
import com.example.periodvibe.domain.model.HomeWeekBar
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.buildHomeWeekBars
import com.example.periodvibe.domain.model.phaseWindowForDay
import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.EndPeriodDialog
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.components.SimpleAppFormFactorMetrics
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.bottomSheetSpecMaxWidth
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.components.sheetContentWindowInsets
import com.example.periodvibe.ui.components.sheetTopGap
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.BottomSheetTopShape
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.PhaseData
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// ============================================================================
// 首页 · Phase Sky（「一片天色 + 一张纸」）
// ----------------------------------------------------------------------------
// 用户在首页只问两件事——「我现在处在周期哪儿」「今天该做什么」。
// 这一版把"我现在在哪"做成一片铺满上半屏的相位天色 + 一个只回答
// 「本阶段还剩几天」的一句话 + 今天前后各三天的柱状图；四个阶段怎么分布交给下方的 28 天时间线。
//
// 信息结构：
//   1. 天色：从状态栏铺到「地平线」（下凸浅弧），相位换色时整片过渡；
//   2. Header：页名「今天 · 日期」+ 溢出菜单（设置），标题带 heading 语义；
//   3. Hero：相位 eyebrow + 一句话倒计时 + M3E「滚轮」柱状图（视口 7 根、正中 = 聚焦日、柱高 = 经量）
//      + 墨色 SplitButton（记录/编辑今日 + 相关动作）；
//   4. 纸面：永远展示「当日记录 + 当日贴士」——时间机器下今天也只是普通一天；
//      原先的「接下来」时间线不再出现在首页（预测可在日历/分析查看）。
//   5. 时间机器：左右拨动滚轮（或点侧边柱）把某天转到正中，header/eyebrow/倒计时/天色/CTA 全部跟着换主语；
//      点正中柱、header 的「今天」按钮或尾部菜单「回到今天」回今天；CTA 永远对当前查看日生效（未来日期降级为回到今天）。
//
// 自适应：
//   · 手机竖屏（Portrait）：单列，天色在上、纸面在下，**整页一起滚动**
//     （天色、图表、主操作与纸面同属一个滚动容器，不再出现"上半屏钉死、
//     只有下半屏能滚"的双层滚动）；
//   · 宽窗 / 平板（Wide 以上）：左侧"封面"天色竖栏 + 右侧事实栏；
//   · 手机横屏（WideCompact）：同样双栏（高度只有 400dp 上下，纵向放不下单列），
//     两栏都消费整窗安全区（含挖孔），右栏纵向节奏压缩并收起"当前阶段"长文，
//     保证一屏读完、不被屏幕下沿或挖孔切掉；
//   · 字号放大：图表高度固定、文字可放大，整页可滚动，不钳字号。
//
// 无障碍：
//   · 倒计时合并为单个语义节点，一句话播报「本阶段还剩 N 天，共 M 天」；
//   · 柱状图每根柱是独立可点选节点（日期 + 星期 + 经量/预测/无记录，选中态走 selected 语义）；
//   · 纯装饰（天色/地平线）contentDescription = null；
//   · 更换阶段/进度的动画受系统「减弱动效」控制（减弱时过渡时长为 0）。
// ============================================================================

private val CompactSkyHeight = 536.dp
private val CompactHeightSkyHeight = 360.dp
private val HorizonDip = 36.dp
private val CompactHeightHorizonDip = 24.dp

/**
 * 天色区高度随系统字号放大：这一块是固定高度的封面（背景要画地平线圆弧），
 * 2× 字号下标题/倒计时/图例会长高 100dp 以上，1× 的高度会把 CTA 顶出地平线被纸面截断。
 * 每多 1× 字号补 120dp（最多补到 2.4×，避免极端档位无限拉长）。
 */
@Composable
private fun adaptiveSkyHeight(base: Dp): Dp {
    val fontScale = LocalDensity.current.fontScale
    return base + ((fontScale - 1f).coerceIn(0f, 1.4f) * 120).dp
}

@Composable
fun HomeExpressiveScreen(
    onSettingsClick: () -> Unit,
    onOpenCalendar: () -> Unit,
    isCurrent: Boolean = true,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val homeData by viewModel.homeData.collectAsStateWithLifecycle()
    val showRecordSheet by viewModel.showRecordSheet.collectAsStateWithLifecycle()
    val showNewCycleSheet by viewModel.showNewCycleSheet.collectAsStateWithLifecycle()
    val endPeriodInfo by viewModel.endPeriodInfo.collectAsStateWithLifecycle()
    val showNewCycleConfirmation by viewModel.showNewCycleConfirmation.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val existingRecord by viewModel.existingRecord.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showPhaseDetail by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isCurrent) {
        if (!isCurrent) showOverflowMenu = false
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    val messageRes by viewModel.messageRes.collectAsStateWithLifecycle()
    val successText = messageRes?.let { stringResource(it) }
    LaunchedEffect(successText) {
        if (successText != null) {
            snackbarHostState.showSnackbar(successText, duration = SnackbarDuration.Short)
            viewModel.consumeMessage()
        }
    }

    val bottomBarInset = LocalBottomBarInset.current
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = if (bottomBarInset > 0.dp) bottomBarInset else navBarInset

    val successState = homeData as? HomeUiState.Success
    val reducedMotion = rememberReducedMotion()

    // 逻辑层的跨零点定时刷新在设备深睡时会被推迟（delay 走 uptime，睡眠期不前进）：
    // 回到前台再补一次取数，保证页头日期 / 贴士 / "补记昨天" / 相位天数不滞留在昨天
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    // 面板/对话框共用的"今天"：优先取逻辑层随状态下发的日期（空态也带），
    // 只有状态尚未就绪时才退回当前选中日期，避免 UI 自己再读系统时钟
    val screenToday = when (val state = homeData) {
        is HomeUiState.Success -> state.today
        is HomeUiState.NoData -> state.today
        else -> selectedDate
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomInset)
            )
        }
    ) { _ ->
        AnimatedContent(
            targetState = homeData,
            modifier = Modifier.fillMaxSize(),
            // 以状态类型作内容 key：同类型的数据刷新（保存记录、跨零点重取）只重组、不重放进场，
            // 否则每次刷新都会把整页天色和纸面再淡入一次。
            contentKey = { it::class },
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(durationMillis = 0)) togetherWith fadeOut(tween(durationMillis = 0))
                } else {
                    // M3 fade-through：旧页 60ms 淡出，新页延迟 60ms 淡入并轻微放大。
                    // 空态 ↔ 有数据是整页换骨架（空白滚轮 ⇄ 相位天色），交叉过渡比硬切连贯；
                    // 两侧骨架一致、文字完全不同，所以用 fade-through 而不是纯 crossfade，
                    // 避免两层文字叠在一起发虚。淡出/延迟取 60ms（spec 90ms）以缩短空场时间。
                    (fadeIn(tween(durationMillis = 240, delayMillis = 60)) +
                        scaleIn(
                            animationSpec = tween(durationMillis = 240, delayMillis = 60),
                            initialScale = 0.96f
                        ))
                        .togetherWith(fadeOut(tween(durationMillis = 60)))
                        .using(SizeTransform(clip = false))
                }
            },
            label = "homeState"
        ) { state ->
            when (state) {
                is HomeUiState.Loading -> HomeLoading()

                is HomeUiState.Error -> HomeErrorBody(
                    message = stringResource(state.messageRes),
                    onRetry = { viewModel.refresh() },
                    onOpenCalendar = onOpenCalendar
                )

                is HomeUiState.NoData -> HomeEmptyBody(
                    today = state.today,
                    bottomInset = bottomInset,
                    onStartClick = { viewModel.showNewCycleSheet() },
                    onSettingsClick = onSettingsClick
                )

                is HomeUiState.Success -> PhaseSkySuccessBody(
                    state = state,
                    // 全屏共用一个"今天"（来自逻辑层），UI 不再自己读系统时钟
                    today = state.today,
                    bottomInset = bottomInset,
                    isSaving = isSaving,
                    showOverflowMenu = showOverflowMenu,
                    onOverflowChange = { showOverflowMenu = it },
                    onSettingsClick = onSettingsClick,
                    onStartCycleClick = { viewModel.showNewCycleSheet() },
                    onEndCycleClick = { viewModel.showEndCycleDialog() },
                    onBackfillClick = { viewModel.showRecordSheet(state.today.minusDays(1)) },
                    onPhaseClick = { showPhaseDetail = true },
                    onRecordDate = { date -> viewModel.showRecordSheet(date) }
                )
            }
        }
    }

    if (showRecordSheet || showNewCycleSheet) {
        RecordSheetM3(
            initialDate = selectedDate,
            // 日期标签以逻辑层的 "today" 为基准，避免 UI 自己再读一次系统时间
            today = screenToday,
            hasCurrentCycle = successState?.hasCurrentCycle == true,
            existingRecord = existingRecord,
            onDismiss = {
                if (showRecordSheet) viewModel.hideRecordSheet()
                else viewModel.hideNewCycleSheet()
            },
            onSave = { date, flowLevel, symptoms, mood, note ->
                if (showNewCycleSheet) {
                    viewModel.saveNewCycle(date, flowLevel, symptoms, mood, note)
                } else {
                    viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
                }
            }
        )
    }

    if (endPeriodInfo != null) {
        EndPeriodDialog(
            info = endPeriodInfo!!,
            onConfirm = { endDate -> viewModel.endCycle(endDate) },
            onDismiss = { viewModel.hideEndCycleDialog() }
        )
    }

    if (showNewCycleConfirmation) {
        HomeConfirmDialog(
            title = stringResource(R.string.home_new_cycle_title),
            message = stringResource(R.string.home_new_cycle_message),
            icon = Icons.Rounded.PlayArrow,
            confirmText = stringResource(R.string.cal_start_cycle),
            cancelText = stringResource(R.string.home_cancel),
            onConfirm = { viewModel.confirmNewCycle() },
            onDismiss = { viewModel.cancelNewCycle() }
        )
    }

    if (showPhaseDetail && successState != null) {
        PhaseDetailSheet(
            phase = successState.phase,
            // 阶段第几天 / 总天数由 domain 算好（phaseStartDay / phaseLength），
            // UI 不再按自己的一套四段算法重算，避免和阶段名口径不一致
            phaseDayIndex = (successState.cycleDay - successState.phaseStartDay + 1)
                .coerceIn(1, successState.phaseLength),
            phaseLength = successState.phaseLength,
            onDismiss = { showPhaseDetail = false }
        )
    }
}

// ============================================================================
// 有数据：天色 + 纸面
// ============================================================================

@Composable
private fun PhaseSkySuccessBody(
    state: HomeUiState.Success,
    today: LocalDate,
    bottomInset: Dp,
    isSaving: Boolean,
    showOverflowMenu: Boolean,
    onOverflowChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onPhaseClick: () -> Unit,
    onRecordDate: (LocalDate) -> Unit = {},
    /** 仅供 @Preview 指定初始查看日；运行时默认今天 */
    initialFocusedDate: LocalDate? = null
) {
    val form = LocalAppFormFactorMetrics.current
    val twoPane = form.isTabletForm || form.isCompactHeight

    // 滚轮被拨动时查看日实时跟随，但下方当日卡片的进退场动画要先关掉：
    // 否则一次快速滚动会连续叠出十几份卡片内容
    var isWheelScrolling by remember { mutableStateOf(false) }
    val onWheelScrollChange: (Boolean) -> Unit = { isWheelScrolling = it }

    // 时间机器：整页只有一个日期主语 focusedDate（默认今天）。
    // 滚轮居中 / 点击侧边柱 → 换主语；点正中柱 / 「回到今天」→ 回到今天。
    var focusedEpochDay by rememberSaveable {
        mutableStateOf((initialFocusedDate ?: today).toEpochDay())
    }
    val focusedDate = LocalDate.ofEpochDay(focusedEpochDay)
    val weekDates = remember(state.weekBars) { state.weekBars.map { it.date } }
    LaunchedEffect(weekDates, today) {
        if (state.weekBars.none { it.date.toEpochDay() == focusedEpochDay }) {
            focusedEpochDay = today.toEpochDay()
        }
    }
    val focusedBar = state.weekBars.firstOrNull { it.date == focusedDate }
        ?: state.weekBars.firstOrNull { it.isToday }
    val subjectDate = focusedBar?.date ?: focusedDate
    val subjectPhase = focusedBar?.phase ?: state.phase
    val isTodayFocused = subjectDate == today
    val isFutureFocused = subjectDate.isAfter(today)
    val hasRecord = state.weekRecords[subjectDate] != null
    val focusedInfo = phaseData(subjectPhase)

    // 换查看日时：天色 / 强调色 / ink 一起过渡到那一天的相位色（减弱动效下时长 0）
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val heroColor by animateColorAsState(focusedInfo.heroContainer, effectsSpec, label = "skyHero")
    val accentColor by animateColorAsState(focusedInfo.accent, effectsSpec, label = "skyAccent")
    val inkColor by animateColorAsState(focusedInfo.ink, effectsSpec, label = "skyInk")
    val animatedInfo = focusedInfo.copy(
        heroContainer = heroColor,
        accent = accentColor,
        ink = inkColor
    )

    val cta = resolveFocusedDayCta(
        focusedDate = subjectDate,
        today = today,
        hasRecord = hasRecord,
        hasCurrentCycle = state.hasCurrentCycle,
        canRecord = focusedBar?.canRecord ?: false
    )
    val backToToday: () -> Unit = { focusedEpochDay = today.toEpochDay() }
    val onCtaClick: () -> Unit = {
        when (cta) {
            FocusedDayCta.EditRecord, FocusedDayCta.LogRecord -> onRecordDate(subjectDate)
            FocusedDayCta.StartCycle -> onStartCycleClick()
            FocusedDayCta.BackToToday -> backToToday()
        }
    }

    val header = @Composable { modifier: Modifier ->
        HomeHeader(
            focusedDate = subjectDate,
            isToday = isTodayFocused,
            showBackToToday = !isTodayFocused && !isFutureFocused,
            onBackToToday = backToToday,
            showOverflowMenu = showOverflowMenu,
            onOverflowChange = onOverflowChange,
            onSettingsClick = onSettingsClick,
            modifier = modifier
        )
    }

    // 滚轮滚到某天 → 那天成为主语；点正中那天 → 回到今天
    val onCenterDayChange: (LocalDate) -> Unit = { date -> focusedEpochDay = date.toEpochDay() }
    val onCenterDayClick: (LocalDate) -> Unit = { if (!isTodayFocused) backToToday() }

    if (twoPane) {
        // 双栏（平板 / 手机横屏）：左右两栏都让出整窗安全区——状态栏、导航条以及
        // **挖孔**（displayCutout）都在其中。旧实现只消费 systemBars，而挖孔不属于
        // systemBars：横屏朝向转到另一半时（相机落到屏幕下沿/右下角），右侧纸面的
        // 最后几行会被挖孔区域盖住或切掉，这正是"横屏后右栏内容被截断"的来源。
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            CoverPane(
                state = state,
                info = animatedInfo,
                today = today,
                focusedDate = subjectDate,
                isTodayFocused = isTodayFocused,
                isFutureFocused = isFutureFocused,
                focusedBar = focusedBar,
                phase = subjectPhase,
                cta = cta,
                isSaving = isSaving,
                header = header,
                onCtaClick = onCtaClick,
                onEndCycleClick = onEndCycleClick,
                onBackfillClick = onBackfillClick,
                onBackToToday = backToToday,
                selectedDate = subjectDate,
                initialCenterDate = subjectDate,
                onCenterDayChange = onCenterDayChange,
                onCenterDayClick = onCenterDayClick,
                onScrollInProgressChange = onWheelScrollChange,
                modifier = Modifier
                    .weight(if (form.isTabletForm) 1f else 1.05f)
                    .fillMaxHeight()
            )
            FactsPane(
                state = state,
                focusedDate = subjectDate,
                focusedBar = focusedBar,
                today = today,
                bottomInset = 0.dp,
                // 矮窗（手机横屏 ≈443dp 高）一屏放不下"当前阶段"长文：与竖屏口径一致，
                // 长文留在阶段详情抽屉里，一屏只保留能完整读完的"当日记录 + 当日贴士"。
                showPhaseDetails = !form.isCompactHeight,
                compact = form.isCompactHeight,
                animateDayChange = !isWheelScrolling,
                onRecordDate = onRecordDate,
                onEndCycleClick = onEndCycleClick,
                onPhaseClick = onPhaseClick,
                modifier = Modifier
                    .weight(if (form.isTabletForm) 1.05f else 1f)
                    .fillMaxHeight()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            )
        }
    } else {
        // 单列（手机竖屏）：整页是一条连续长页——天色、图表、主操作与下方纸面同属
        // 一个滚动容器，滚动时一起上移。
        val compactHeight = form.isCompactHeight
        val skyHeight = adaptiveSkyHeight(if (compactHeight) CompactHeightSkyHeight else CompactSkyHeight)
        val dip = if (compactHeight) CompactHeightHorizonDip else HorizonDip

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // 天色底色 + 地平线下凸的圆弧一起成为滚动内容的第一屏。
                    .height(skyHeight + dip)
            ) {
                SkyBackdrop(
                    skyHeight = skyHeight,
                    dip = dip,
                    container = heroColor,
                    glow = accentColor
                )
                HeroArea(
                    state = state,
                    info = animatedInfo,
                    today = today,
                    focusedDate = subjectDate,
                    isTodayFocused = isTodayFocused,
                    isFutureFocused = isFutureFocused,
                    focusedBar = focusedBar,
                    phase = subjectPhase,
                    cta = cta,
                    isSaving = isSaving,
                    header = header,
                    skyHeight = skyHeight,
                    onCtaClick = onCtaClick,
                    onEndCycleClick = onEndCycleClick,
                    onBackfillClick = onBackfillClick,
                    onBackToToday = backToToday,
                    selectedDate = subjectDate,
                    initialCenterDate = subjectDate,
                    onCenterDayChange = onCenterDayChange,
                    onCenterDayClick = onCenterDayClick,
                    onScrollInProgressChange = onWheelScrollChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(skyHeight)
                        .padding(horizontal = 20.dp)
                )
            }
            FactsPane(
                state = state,
                focusedDate = subjectDate,
                focusedBar = focusedBar,
                today = today,
                // 宿主 Scaffold 的页面内容铺满整窗：页面必须自己把底栏高度让出来
                bottomInset = bottomInset,
                showPhaseDetails = false,
                scrollable = false,
                animateDayChange = !isWheelScrolling,
                topSpacer = 0.dp,
                compact = compactHeight,
                onRecordDate = onRecordDate,
                onEndCycleClick = onEndCycleClick,
                onPhaseClick = onPhaseClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalCutoutInsets()
            )
        }
    }
}
// ----------------------------------------------------------------------------
// 手机：天色区（Header + eyebrow + 倒计时 + 柱状图 + 主操作）
// ----------------------------------------------------------------------------
@Composable
private fun HeroArea(
    state: HomeUiState.Success,
    info: PhaseData,
    today: LocalDate,
    focusedDate: LocalDate,
    isTodayFocused: Boolean,
    isFutureFocused: Boolean,
    focusedBar: HomeWeekBar?,
    phase: CyclePhase,
    cta: FocusedDayCta,
    isSaving: Boolean,
    header: @Composable (Modifier) -> Unit,
    skyHeight: Dp,
    onCtaClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onBackToToday: () -> Unit,
    selectedDate: LocalDate,
    initialCenterDate: LocalDate,
    onCenterDayChange: (LocalDate) -> Unit,
    onCenterDayClick: (LocalDate) -> Unit,
    onScrollInProgressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val compactHeight = LocalAppFormFactorMetrics.current.isCompactHeight
    val chartHeight = when {
        compactHeight -> 88.dp
        else -> 128.dp
    }
    val showLate = isTodayFocused && (state.overdueDays ?: 0) > 0
    val eyebrowColor = if (showLate) MaterialTheme.colorScheme.error else info.ink

    Column(
        modifier = modifier.windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        header(Modifier)
        // 天色区里垂直分配留白：Header 贴顶，图表组略偏上居中（不是全堆在顶部）
        Spacer(Modifier.weight(if (compactHeight) 0.35f else 0.55f))

        AnimatedContent(
            targetState = focusedEyebrow(phase, showLate),
            transitionSpec = {
                (fadeIn(tween(280)) + slideInVertically { -it / 3 }) togetherWith
                    (fadeOut(tween(140)) + slideOutVertically { it / 3 })
            },
            label = "phaseEyebrow",
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { text ->
            Text(
                text = text,
                style = AppType.eyebrow(),
                color = eyebrowColor
            )
        }

        Spacer(Modifier.height(if (compactHeight) 8.dp else 12.dp))

        WeekChartHero(
            state = state,
            info = info,
            today = today,
            focusedDate = focusedDate,
            isTodayFocused = isTodayFocused,
            focusedBar = focusedBar,
            chartHeight = chartHeight,
            showLegend = !compactHeight,
            compact = compactHeight,
            selectedDate = selectedDate,
            initialCenterDate = initialCenterDate,
            onCenterDayChange = onCenterDayChange,
            onCenterDayClick = onCenterDayClick,
            onScrollInProgressChange = onScrollInProgressChange
        )

        Spacer(Modifier.height(if (compactHeight) 8.dp else 16.dp))

        HeroPrimaryActions(
            cta = cta,
            focusedDate = focusedDate,
            today = today,
            isTodayFocused = isTodayFocused,
            isFutureFocused = isFutureFocused,
            hasCurrentCycle = state.hasCurrentCycle,
            isSaving = isSaving,
            onCtaClick = onCtaClick,
            onEndCycleClick = onEndCycleClick,
            onBackfillClick = onBackfillClick,
            onBackToToday = onBackToToday
        )
        Spacer(Modifier.weight(if (compactHeight) 0.35f else 0.45f))
    }
}

// ----------------------------------------------------------------------------
// Hero：一句倒计时 + 滚轮柱状图
// ----------------------------------------------------------------------------
private data class CountdownUi(
    val label: String,
    val number: String,
    val suffix: String,
    val sub: String,
    val a11y: String
)

@Composable
private fun WeekChartHero(
    state: HomeUiState.Success,
    info: PhaseData,
    today: LocalDate,
    focusedDate: LocalDate,
    isTodayFocused: Boolean,
    focusedBar: HomeWeekBar?,
    chartHeight: Dp,
    showLegend: Boolean,
    compact: Boolean,
    showCountdownSub: Boolean = true,
    selectedDate: LocalDate? = null,
    initialCenterDate: LocalDate? = null,
    onCenterDayChange: ((LocalDate) -> Unit)? = null,
    onCenterDayClick: ((LocalDate) -> Unit)? = null,
    onScrollInProgressChange: ((Boolean) -> Unit)? = null
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    // 今天保留原有三种倒计时（推迟 / 距下次 / 本阶段）；浏览其它日则用那一天的相位进度
    val countdown = if (isTodayFocused) {
        rememberCountdown(state, today, dateFormatter)
    } else {
        rememberFocusedCountdown(focusedBar)
    }
    val numberSize = if (compact) 28.sp else 40.sp

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.clearAndSetSemantics { contentDescription = countdown.a11y }
        ) {
            Text(
                text = countdown.label,
                style = AppType.ringCaption(),
                color = info.ink,
                modifier = Modifier
                    .alignByBaseline()
                    .padding(end = 6.dp)
            )
            Text(
                text = countdown.number,
                style = AppType.ringNumber(numberSize),
                color = info.ink,
                maxLines = 1,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                text = countdown.suffix,
                style = AppType.ringUnit(numberSize * 0.34f),
                color = info.ink,
                modifier = Modifier
                    .padding(start = 2.dp)
                    .alignByBaseline()
            )
        }
        if (showCountdownSub) {
            Text(
                text = countdown.sub,
                style = AppType.ringCaption(),
                color = info.ink
            )
        }
        Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
        HomeWeekChart(
            bars = state.weekBars,
            heroContainer = info.heroContainer,
            accent = info.accent,
            onAccent = info.onAccent,
            ink = info.ink,
            chartHeight = chartHeight,
            showLegend = showLegend,
            selectedDate = selectedDate,
            initialCenterDate = initialCenterDate,
            onCenterDayChange = onCenterDayChange,
            onCenterDayClick = onCenterDayClick,
            onScrollInProgressChange = onScrollInProgressChange,
            showTodayCaption = !compact
        )
    }
}

/** 浏览模式下，倒计时读的是「那一天在它所属相位里的进度」。 */
@Composable
private fun rememberFocusedCountdown(bar: HomeWeekBar?): CountdownUi {
    val phase = bar?.phase ?: CyclePhase.LUTEAL
    val phaseDay = bar?.phaseDayIndex ?: 1
    val phaseLength = bar?.phaseLength ?: 1
    val remaining = (phaseLength - phaseDay).coerceAtLeast(0)
    return CountdownUi(
        label = stringResource(R.string.home_remaining_label),
        number = "$remaining",
        suffix = dayUnit(remaining),
        sub = stringResource(R.string.home_ring_day_unit, phaseDay, phaseLength),
        a11y = pluralStringResource(
            R.plurals.home_ring_a11y_v2,
            remaining,
            stringResource(phase.displayNameRes()),
            remaining,
            phaseLength
        )
    )
}

@Composable
private fun focusedEyebrow(phase: CyclePhase, showLate: Boolean): String =
    if (showLate) {
        stringResource(R.string.home_ring_late_label)
    } else {
        stringResource(phase.displayNameRes())
    }

/** 时间机器 CTA 文案：永远说清楚要动哪一天，“今天”只在真的今天出现。 */
@Composable
private fun focusedCtaLabel(
    cta: FocusedDayCta,
    focusedDate: LocalDate,
    today: LocalDate
): String {
    val locale = LocalConfiguration.current.locales[0]
    val dayText = remember(focusedDate, locale) {
        focusedDate.format(AppDateFormats.monthDayFormatter(locale))
    }
    val isToday = focusedDate == today
    return when (cta) {
        FocusedDayCta.EditRecord -> if (isToday) {
            stringResource(R.string.home_edit_today_cta)
        } else {
            stringResource(R.string.home_edit_day_cta, dayText)
        }

        FocusedDayCta.LogRecord -> if (isToday) {
            stringResource(R.string.home_record_today_cta)
        } else {
            stringResource(R.string.home_record_day_cta, dayText)
        }

        FocusedDayCta.StartCycle -> stringResource(R.string.home_start_period_cta)
        FocusedDayCta.BackToToday -> stringResource(R.string.home_back_to_today)
    }
}

private fun focusedCtaIcon(cta: FocusedDayCta): ImageVector = when (cta) {
    FocusedDayCta.EditRecord -> Icons.Rounded.Edit
    FocusedDayCta.LogRecord -> Icons.Rounded.Add
    FocusedDayCta.StartCycle -> Icons.Rounded.PlayArrow
    FocusedDayCta.BackToToday -> Icons.Rounded.Today
}
@Composable
private fun rememberCountdown(
    state: HomeUiState.Success,
    today: LocalDate,
    dateFormatter: DateTimeFormatter
): CountdownUi {
    val overdue = state.overdueDays?.takeIf { it > 0 }
    if (overdue != null) {
        val expected = today.minusDays(overdue.toLong()).format(dateFormatter)
        return CountdownUi(
            label = stringResource(R.string.home_ring_late_label),
            number = "$overdue",
            suffix = dayUnit(overdue),
            sub = stringResource(R.string.home_expected_date, expected),
            a11y = pluralStringResource(R.plurals.home_ring_a11y_late, overdue, overdue)
        )
    }
    if (!state.hasCurrentCycle) {
        val expected = today.plusDays(state.daysUntilPeriod.toLong()).format(dateFormatter)
        return CountdownUi(
            label = stringResource(R.string.home_countdown_to_period),
            number = "${state.daysUntilPeriod}",
            suffix = dayUnit(state.daysUntilPeriod),
            sub = stringResource(R.string.home_expected_date, expected),
            a11y = pluralStringResource(R.plurals.home_ring_a11y_countdown, state.daysUntilPeriod, state.daysUntilPeriod)
        )
    }
    // 阶段第几天 / 总天数：直接消费 domain 算好的 phaseStartDay / phaseLength。
    // 旧实现在这里用 UI 层的四段算法重算一遍（且硬编码黄体期 14 天），
    // 用户改设置里的黄体期后会出现"阶段名与天数各按一套口径"。
    val phaseDay = (state.cycleDay - state.phaseStartDay + 1).coerceIn(1, state.phaseLength)
    val remaining = (state.phaseLength - phaseDay).coerceAtLeast(0)
    return CountdownUi(
        label = stringResource(R.string.home_remaining_label),
        number = "$remaining",
        suffix = dayUnit(remaining),
        sub = stringResource(R.string.home_ring_day_unit, phaseDay, state.phaseLength),
        a11y = pluralStringResource(
            R.plurals.home_ring_a11y_v2,
            remaining,
            stringResource(state.phase.displayNameRes()),
            remaining,
            state.phaseLength
        )
    )
}

/** 倒计时数字后的单位：1 天用单数，避免出现 "1 days"。 */
@Composable
private fun dayUnit(count: Int): String = stringResource(
    if (count == 1) R.string.home_expressive_day_unit else R.string.home_expressive_days_unit
)

// ----------------------------------------------------------------------------
// 平板 / 横屏：左侧"封面"天色竖栏
// ----------------------------------------------------------------------------
@Composable
private fun CoverPane(
    state: HomeUiState.Success,
    info: PhaseData,
    today: LocalDate,
    focusedDate: LocalDate,
    isTodayFocused: Boolean,
    isFutureFocused: Boolean,
    focusedBar: HomeWeekBar?,
    phase: CyclePhase,
    cta: FocusedDayCta,
    isSaving: Boolean,
    header: @Composable (Modifier) -> Unit,
    onCtaClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onBackToToday: () -> Unit,
    selectedDate: LocalDate,
    initialCenterDate: LocalDate,
    onCenterDayChange: (LocalDate) -> Unit,
    onCenterDayClick: (LocalDate) -> Unit,
    onScrollInProgressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val form = LocalAppFormFactorMetrics.current
    // 封面栏是固定高度的装饰性卡片：字号放大到 2× 时，标题 + 倒计时 + 图例 + 主按钮会超出
    // 卡片高度被圆角裁掉（实测横屏 2× 字号时 CTA 只剩一条边）。大字号下改为可滚动 + 压缩柱区，
    // 保证所有内容都能通过滚动读到，不钳字号。平板封面高 852dp，2× 仍有富余，阈值取得更高。
    val fontScale = LocalDensity.current.fontScale
    val scrollFallback = if (form.isTabletForm) fontScale > 2.6f else fontScale > 1.3f
    val chartHeight = when {
        form.isTabletForm -> 176.dp
        scrollFallback -> 56.dp
        else -> 84.dp
    }
    val showLate = isTodayFocused && (state.overdueDays ?: 0) > 0
    val eyebrowColor = if (showLate) MaterialTheme.colorScheme.error else info.ink

    Box(
        modifier = modifier
            .padding(12.dp)
            .clip(RoundedCornerShape(topEnd = 40.dp, bottomEnd = 40.dp))
            .background(info.heroContainer)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val glowCenter = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.08f)
            val glowRadius = size.width * 1.1f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(info.accent.copy(alpha = 0.16f), info.accent.copy(alpha = 0f)),
                    center = glowCenter,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = glowCenter
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (scrollFallback) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            header(Modifier.fillMaxWidth())
            if (scrollFallback) {
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }
            Text(
                text = focusedEyebrow(phase, showLate),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 6.sp
                ),
                color = eyebrowColor
            )
            Spacer(Modifier.height(4.dp))
            WeekChartHero(
                state = state,
                info = info,
                today = today,
                focusedDate = focusedDate,
                isTodayFocused = isTodayFocused,
                focusedBar = focusedBar,
                chartHeight = chartHeight,
                showLegend = form.isTabletForm,
                compact = form.isCompactHeight,
                // 横屏 + 大字号时封面栏放不下三行说明：省掉与右栏重复的「第 X 天，共 Y 天」
                showCountdownSub = !(form.isCompactHeight && fontScale > 1.3f),
                selectedDate = selectedDate,
                initialCenterDate = initialCenterDate,
                onCenterDayChange = onCenterDayChange,
                onCenterDayClick = onCenterDayClick,
                onScrollInProgressChange = onScrollInProgressChange
            )
            if (scrollFallback) {
                Spacer(Modifier.height(12.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }
            HeroPrimaryActions(
                cta = cta,
                focusedDate = focusedDate,
                today = today,
                isTodayFocused = isTodayFocused,
                isFutureFocused = isFutureFocused,
                hasCurrentCycle = state.hasCurrentCycle,
                isSaving = isSaving,
                onCtaClick = onCtaClick,
                onEndCycleClick = onEndCycleClick,
                onBackfillClick = onBackfillClick,
                onBackToToday = onBackToToday,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
@Composable
private fun FactsPane(
    state: HomeUiState.Success,
    focusedDate: LocalDate,
    focusedBar: HomeWeekBar?,
    today: LocalDate,
    bottomInset: Dp,
    showPhaseDetails: Boolean,
    onRecordDate: (LocalDate) -> Unit,
    onEndCycleClick: () -> Unit,
    onPhaseClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** 矮窗（手机横屏）：纵向节奏整体压缩，保证一屏内能完整读完 */
    compact: Boolean = false,
    /** false 时由外层页面统一滚动（竖屏整页滚动），本组件不再自带竖向滚动 */
    scrollable: Boolean = true,
    /** 滚轮正在实时切换查看日：当日卡片直接换，不叠 200ms 的进退场（否则一次滚动会叠出十几份内容） */
    animateDayChange: Boolean = true,
    topSpacer: Dp = if (compact) 16.dp else 32.dp
) {
    val sectionGap = if (compact) 8.dp else 12.dp
    val blockGap = if (compact) 14.dp else 24.dp
    val promptGap = if (compact) 10.dp else 16.dp
    val reducedMotion = rememberReducedMotion()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 20.dp)
    ) {
        // 与天色下沿的圆弧留出呼吸；竖屏整页滚动时调用方传 0。
        Spacer(Modifier.height(topSpacer))
        // 时间机器：纸面永远展示「当前查看日」的当日记录，滚到哪就是哪一天
        AnimatedContent(
            targetState = focusedDate,
            transitionSpec = {
                if (!animateDayChange) {
                    (fadeIn(tween(0)) togetherWith fadeOut(tween(0)))
                        .using(SizeTransform(clip = false) { _, _ -> tween(0) })
                } else {
                    val enterMillis = if (reducedMotion) 0 else 200
                    val enterDelay = if (reducedMotion) 0 else 60
                    val exitMillis = if (reducedMotion) 0 else 120
                    ((fadeIn(tween(enterMillis, delayMillis = enterDelay)) +
                        slideInVertically(tween(enterMillis, delayMillis = enterDelay)) { it / 12 }) togetherWith
                        (fadeOut(tween(exitMillis)) +
                            slideOutVertically(tween(exitMillis)) { -it / 12 }))
                        .using(SizeTransform(clip = false))
                }
            },
            label = "focusedDayContent",
            modifier = Modifier.fillMaxWidth()
        ) { date ->
            Column(Modifier.fillMaxWidth()) {
                val bar = focusedBar?.takeIf { it.date == date }
                    ?: state.weekBars.firstOrNull { it.date == date }
                val record = state.weekRecords[date]
                val phase = bar?.phase ?: state.phase

                Text(
                    text = stringResource(R.string.home_selected_day_section),
                    style = AppType.sectionLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
                if (bar != null) {
                    SelectedDayCard(
                        bar = bar,
                        date = date,
                        record = record,
                        isFuture = date.isAfter(today),
                        canRecord = bar.canRecord,
                        compact = compact,
                        onEdit = { onRecordDate(date) }
                    )
                }

                // 经期过长提示只在看今天时出现（它是"现在该不该结束"的今日动作）
                if (date == today && state.suggestEndPeriod) {
                    Spacer(Modifier.height(promptGap))
                    EndPeriodPromptCard(dayCount = state.cycleDay, onClick = onEndCycleClick)
                }

                Spacer(Modifier.height(blockGap))
                TipCard(
                    phase = phase,
                    title = stringResource(R.string.home_selected_day_tip),
                    tip = todayTip(phase, date),
                    onClick = onPhaseClick
                )

                if (showPhaseDetails) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.home_current_phase),
                        style = AppType.sectionLabel(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(expressivePhaseDescriptionRes(phase)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PillShape)
                            .clickable(onClick = onPhaseClick)
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.home_tip_more),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(sectionGap))
        Spacer(Modifier.height(bottomInset + if (compact) 16.dp else 24.dp))
    }
}
/** 页名/查看日期 + 回到今天 + 溢出菜单（设置）。标题带 heading 语义：读屏可按标题跳转。 */
@Composable
private fun HomeHeader(
    focusedDate: LocalDate,
    isToday: Boolean,
    showBackToToday: Boolean,
    onBackToToday: () -> Unit,
    showOverflowMenu: Boolean,
    onOverflowChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(focusedDate, locale) {
        focusedDate.format(AppDateFormats.monthDayWeekdayFormatter(locale))
    }
    // 时间机器：不是今天就不出现"今天"二字，日期本身就是标题
    val title = if (isToday) {
        stringResource(R.string.home_page_title) + " · " + dateText
    } else {
        dateText
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (showBackToToday) {
            IconButton(onClick = onBackToToday) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = stringResource(R.string.home_back_to_today),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Box {
            IconButton(onClick = { onOverflowChange(true) }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.home_more),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            AppMenu(expanded = showOverflowMenu, onDismissRequest = { onOverflowChange(false) }) {
                AppMenuItem(
                    text = stringResource(R.string.set_title),
                    leadingIcon = Icons.Rounded.Settings,
                    onClick = {
                        onOverflowChange(false)
                        onSettingsClick()
                    }
                )
            }
        }
    }
}
/**
 * Hero 主操作区：未来日期是只读态，只有「回到今天 / 结束周期」两件事——
 * 并排两个按钮，不再塞下拉菜单；其余查看日仍是「主操作 + 更多」的 SplitButton。
 */
@Composable
private fun HeroPrimaryActions(
    cta: FocusedDayCta,
    focusedDate: LocalDate,
    today: LocalDate,
    isTodayFocused: Boolean,
    isFutureFocused: Boolean,
    hasCurrentCycle: Boolean,
    isSaving: Boolean,
    onCtaClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onBackToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val target = if (isFutureFocused) 1f else 0f
    // 单 CTA ↔ 双按钮的分裂/融合：0→0.5 单 CTA 横向压扁淡出，0.5→1 双按钮从中心展开；
    // 反向播放就是两枚按钮向中间收拢、融合成一根 CTA。
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            tween(durationMillis = 300, easing = FastOutSlowInEasing)
        },
        label = "heroActionsMorph"
    )
    val singleProgress = (progress * 2f).coerceIn(0f, 1f)
    val dualProgress = ((progress - 0.5f) * 2f).coerceIn(0f, 1f)
    val morphOrigin = TransformOrigin(0.5f, 0.5f)
    val singleEnabled = !isSaving && progress < 0.5f
    val dualEnabled = !isSaving && progress >= 0.5f
    // 两层在动画期间叠加；非激活层仍带 pointerInput（禁用态 Button 也会参与命中测试），
    // 会把点击从下面的激活层抢走。用 zIndex 保证"视觉上在上"的那层同时是命中测试的最上层。
    val singleZ = if (isFutureFocused) 0f else 1f
    val dualZ = if (isFutureFocused) 1f else 0f

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(singleZ)
                .graphicsLayer {
                    alpha = 1f - singleProgress
                    scaleX = 1f - 0.45f * singleProgress
                    transformOrigin = morphOrigin
                }
                .then(if (progress > 0.3f) Modifier.clearAndSetSemantics { } else Modifier)
        ) {
            SplitPrimaryButton(
                label = focusedCtaLabel(cta, focusedDate, today),
                icon = focusedCtaIcon(cta),
                enabled = singleEnabled,
                hasCurrentCycle = hasCurrentCycle,
                isSaving = isSaving,
                onMainClick = onCtaClick,
                onEndPeriod = onEndCycleClick,
                secondaryLabel = if (isTodayFocused) {
                    stringResource(R.string.home_backfill_yesterday)
                } else {
                    stringResource(R.string.home_back_to_today)
                },
                secondaryIcon = if (isTodayFocused) Icons.Rounded.Edit else Icons.Rounded.Today,
                onSecondary = if (isTodayFocused) onBackfillClick else onBackToToday,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(dualZ)
                .graphicsLayer {
                    alpha = dualProgress
                    scaleX = 0.55f + 0.45f * dualProgress
                    transformOrigin = morphOrigin
                }
                .then(if (progress < 0.7f) Modifier.clearAndSetSemantics { } else Modifier)
        ) {
            FutureDualActions(
                enabled = dualEnabled,
                hasCurrentCycle = hasCurrentCycle,
                onBackToToday = onBackToToday,
                onEndCycleClick = onEndCycleClick
            )
        }
    }
}

/** 未来日期只读态的两枚按钮组；大字号下自动改上下排列。 */
@Composable
private fun FutureDualActions(
    enabled: Boolean,
    hasCurrentCycle: Boolean,
    onBackToToday: () -> Unit,
    onEndCycleClick: () -> Unit
) {
    val stacked = LocalDensity.current.fontScale > 1.5f
    if (!stacked) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroDualButton(
                label = stringResource(R.string.home_back_to_today),
                icon = Icons.Rounded.Today,
                filled = true,
                enabled = enabled,
                onClick = onBackToToday,
                modifier = Modifier.weight(1f)
            )
            HeroDualButton(
                label = stringResource(R.string.home_end_cycle_cta),
                icon = Icons.Rounded.EventAvailable,
                filled = false,
                enabled = enabled && hasCurrentCycle,
                onClick = onEndCycleClick,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroDualButton(
                label = stringResource(R.string.home_back_to_today),
                icon = Icons.Rounded.Today,
                filled = true,
                enabled = enabled,
                onClick = onBackToToday,
                modifier = Modifier.fillMaxWidth()
            )
            HeroDualButton(
                label = stringResource(R.string.home_end_cycle_cta),
                icon = Icons.Rounded.EventAvailable,
                filled = false,
                enabled = enabled && hasCurrentCycle,
                onClick = onEndCycleClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
/** 未来日期只读态的两枚并排按钮之一：filled = 回到今天，tonal = 结束周期。 */
@Composable
private fun HeroDualButton(
    label: String,
    icon: ImageVector,
    filled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val height = 56.dp
    val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(height))
        )
        Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        Text(
            text = label,
            style = if (filled) {
                MaterialTheme.typography.labelLargeEmphasized
            } else {
                MaterialTheme.typography.labelLarge
            },
            maxLines = 1
        )
    }
    val buttonModifier = modifier.heightIn(min = height)
    val contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
    if (filled) {
        Button(
            onClick = onClick,
            shapes = ButtonDefaults.shapesFor(height),
            enabled = enabled,
            modifier = buttonModifier,
            contentPadding = contentPadding,
            content = content
        )
    } else {
        FilledTonalButton(
            onClick = onClick,
            shapes = ButtonDefaults.shapesFor(height),
            enabled = enabled,
            modifier = buttonModifier,
            contentPadding = contentPadding,
            content = content
        )
    }
}

@Composable
private fun SplitPrimaryButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    hasCurrentCycle: Boolean,
    isSaving: Boolean,
    onMainClick: () -> Unit,
    onEndPeriod: () -> Unit,
    secondaryLabel: String,
    secondaryIcon: ImageVector,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier
) {
    // M3 Expressive 尺寸档：本按钮 = M（56dp）。圆角与按下形变（药丸 → 收窄圆角）来自
    // SplitButtonShapes 的 M token，展开菜单时尾段由 checked shape 变成正圆。
    // 高度随系统字号放大：M 档的纵向内边距 16×2 + 标签行高，固定 56dp 在 2× 字号会把标签裁掉。
    val minHeight = with(LocalDensity.current) {
        MaterialTheme.typography.labelLargeEmphasized.lineHeight.toDp() + 32.dp
    }
    val height = maxOf(56.dp, minHeight)
    var menuOpen by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val rotationDuration = if (reducedMotion) 0 else 200
    val iconRotation by animateFloatAsState(
        targetValue = if (menuOpen) 180f else 0f,
        animationSpec = tween(durationMillis = rotationDuration),
        label = "menuIconRotation"
    )
    val colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SplitButtonDefaults.LeadingButton(
            onClick = onMainClick,
            modifier = Modifier
                .weight(1f)
                .height(height),
            enabled = enabled,
            shapes = SplitButtonDefaults.leadingButtonShapesFor(height),
            colors = colors,
            contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(height)
        ) {
            if (isSaving) {
                LoadingIndicator(
                    modifier = Modifier.size(20.dp),
                    color = LocalContentColor.current
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(SplitButtonDefaults.leadingButtonIconSizeFor(height))
                )
            }
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
            AnimatedContent(
                targetState = label,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically { it / 3 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically { -it / 3 })
                },
                label = "ctaLabel"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box {
            SplitButtonDefaults.TrailingButton(
                checked = menuOpen,
                onCheckedChange = { menuOpen = it },
                modifier = Modifier.size(height),
                colors = colors,
                contentPadding = SplitButtonDefaults.trailingButtonContentPaddingFor(height)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (menuOpen) R.string.home_split_more_expanded else R.string.home_split_more
                    ),
                    modifier = Modifier
                        .size(SplitButtonDefaults.trailingButtonIconSizeFor(height))
                        .graphicsLayer { rotationZ = iconRotation }
                )
            }
            AppMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                offset = DpOffset(x = 0.dp, y = 4.dp)
            ) {
                AppMenuItem(
                    text = stringResource(R.string.home_end_cycle_cta),
                    leadingIcon = Icons.Rounded.EventAvailable,
                    enabled = hasCurrentCycle,
                    onClick = {
                        menuOpen = false
                        onEndPeriod()
                    }
                )
                AppMenuItem(
                    text = secondaryLabel,
                    leadingIcon = secondaryIcon,
                    enabled = true,
                    onClick = {
                        menuOpen = false
                        onSecondary()
                    }
                )
            }
        }
    }
}

@Composable
private fun TipCard(phase: CyclePhase, title: String, tip: String, onClick: () -> Unit) {
    val info = phaseData(phase)
    Surface(
        onClick = onClick,
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(info.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = info.icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = info.accentText
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AppType.timelineLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SelectedDayCard(
    bar: HomeWeekBar,
    date: LocalDate,
    record: DailyRecord?,
    isFuture: Boolean,
    canRecord: Boolean,
    compact: Boolean,
    onEdit: () -> Unit
) {
    val phaseInfo = phaseData(bar.phase)
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(date, locale) {
        date.format(AppDateFormats.monthDayWeekdayFormatter(locale))
    }
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = dateText,
                    style = AppType.cardTitle(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(PillShape)
                        .background(phaseInfo.container)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(bar.phase.displayNameRes()),
                        style = MaterialTheme.typography.labelMedium,
                        color = phaseInfo.accentText
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            if (record == null) {
                Text(
                    text = stringResource(R.string.home_selected_day_empty),
                    style = AppType.supporting(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val hintRes = when {
                    isFuture -> R.string.home_selected_day_future
                    !canRecord -> R.string.home_selected_day_unrecordable
                    else -> null
                }
                if (hintRes != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(hintRes),
                        style = AppType.footnote(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!isFuture && canRecord) {
                    DayActionRow(
                        label = stringResource(R.string.home_selected_day_add),
                        icon = Icons.Rounded.Add,
                        onClick = onEdit
                    )
                }
            } else {
                val flowText = if (record.isPeriod) {
                    record.flowLevel?.let { stringResource(it.displayNameRes()) }
                        ?: stringResource(R.string.home_selected_day_no_flow)
                } else {
                    stringResource(R.string.home_selected_day_no_flow)
                }
                val symptomSeparator = stringResource(R.string.home_selected_day_separator)
                val symptomNames = record.symptoms
                    .sortedBy { it.ordinal }
                    .map { stringResource(it.displayNameRes()) }
                DayDetailRow(label = stringResource(R.string.home_selected_day_flow_label), value = flowText)
                if (symptomNames.isNotEmpty()) {
                    DayDetailRow(
                        label = stringResource(R.string.record_symptoms_label),
                        value = symptomNames.joinToString(separator = symptomSeparator)
                    )
                }
                record.mood?.let { mood ->
                    DayDetailRow(
                        label = stringResource(R.string.record_mood_label_dated),
                        value = stringResource(mood.displayNameRes())
                    )
                }
                record.note?.takeIf { it.isNotBlank() }?.let { note ->
                    DayDetailRow(
                        label = stringResource(R.string.record_note_label),
                        value = note
                    )
                }
                DayActionRow(
                    label = stringResource(R.string.home_selected_day_edit),
                    icon = Icons.Rounded.Edit,
                    onClick = onEdit
                )
            }
        }
    }
}

@Composable
private fun DayDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = AppType.supporting(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DayActionRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(PillShape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun EndPeriodPromptCard(dayCount: Int, onClick: () -> Unit) {
    val container = MaterialTheme.colorScheme.tertiaryContainer
    val content = MaterialTheme.colorScheme.onTertiaryContainer
    Surface(
        onClick = onClick,
        shape = ListCardShape,
        color = container,
        contentColor = content,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_end_period_prompt_title, dayCount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = content
                )
                Text(
                    text = stringResource(R.string.home_end_period_prompt_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = content,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 天色背景：实色相位底 + 右上角极淡相位光晕 + 下沿下凸浅弧
// ----------------------------------------------------------------------------
@Composable
private fun SkyBackdrop(
    skyHeight: Dp,
    dip: Dp,
    container: Color,
    glow: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val h = skyHeight.toPx()
        val d = dip.toPx()
        val skyPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, h)
            quadraticTo(size.width / 2f, h + d * 2f, 0f, h)
            close()
        }
        drawPath(path = skyPath, color = container)
        clipPath(skyPath) {
            val glowCenter = androidx.compose.ui.geometry.Offset(size.width * 0.86f, h * 0.06f)
            val glowRadius = size.width * 0.95f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.16f), glow.copy(alpha = 0f)),
                    center = glowCenter,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = glowCenter
            )
        }
    }
}

// ============================================================================
// 空态 / 加载 / 错误
// ============================================================================

@Composable
private fun HomeEmptyBody(
    today: LocalDate,
    bottomInset: Dp,
    onStartClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val form = LocalAppFormFactorMetrics.current
    val twoPane = form.isTabletForm || form.isCompactHeight
    var showOverflowMenu by remember { mutableStateOf(false) }

    val header: @Composable (Modifier) -> Unit = { modifier ->
        HomeHeader(
            focusedDate = today,
            isToday = true,
            showBackToToday = false,
            onBackToToday = {},
            showOverflowMenu = showOverflowMenu,
            onOverflowChange = { showOverflowMenu = it },
            onSettingsClick = onSettingsClick,
            modifier = modifier
        )
    }

    if (twoPane) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            EmptyCoverPane(
                today = today,
                header = header,
                onStartClick = onStartClick,
                modifier = Modifier
                    .weight(if (form.isTabletForm) 1f else 1.05f)
                    .fillMaxHeight()
            )
            EmptyFactsPane(
                bottomInset = 0.dp,
                compact = form.isCompactHeight,
                modifier = Modifier
                    .weight(if (form.isTabletForm) 1.05f else 1f)
                    .fillMaxHeight()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            )
        }
    } else {
        val skyHeight = adaptiveSkyHeight(CompactSkyHeight)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(skyHeight + HorizonDip)
            ) {
                SkyBackdrop(
                    skyHeight = skyHeight,
                    dip = HorizonDip,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    glow = MaterialTheme.colorScheme.primary
                )
                EmptyHeroArea(
                    today = today,
                    header = header,
                    onStartClick = onStartClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(skyHeight)
                        .padding(horizontal = 20.dp)
                )
            }
            EmptyFactsPane(
                bottomInset = bottomInset,
                scrollable = false,
                topSpacer = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalCutoutInsets()
            )
        }
    }
}

// 空态天色区：与有数据页同一套 Header / 眉心 / 地平线 / 主按钮节奏，中间由
// 「7 天滚轮（全空）+ 一句承诺」代替倒计时，让人第一眼看到的是记录后会得到什么。
@Composable
private fun EmptyHeroArea(
    today: LocalDate,
    header: @Composable (Modifier) -> Unit,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chartHeight = if (LocalDensity.current.fontScale > 1.3f) 96.dp else 128.dp
    Column(
        modifier = modifier.windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        header(Modifier)
        Spacer(Modifier.weight(0.5f))
        EmptyStatement(
            today = today,
            chartHeight = chartHeight,
            showMessage = true,
            showChartHint = true
        )
        Spacer(Modifier.weight(0.35f))
        EmptyStartButton(onClick = onStartClick)
        Spacer(Modifier.height(16.dp))
    }
}

// 平板的「封面」天色栏：与成功态 CoverPane 同族的圆角卡面，内容随高度压缩。
@Composable
private fun EmptyCoverPane(
    today: LocalDate,
    header: @Composable (Modifier) -> Unit,
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val form = LocalAppFormFactorMetrics.current
    val accent = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.secondaryContainer
    val fontScale = LocalDensity.current.fontScale
    val scrollFallback = if (form.isTabletForm) fontScale > 2.6f else fontScale > 1.3f
    val chartHeight = when {
        form.isTabletForm -> 176.dp
        form.isCompactHeight -> 72.dp
        scrollFallback -> 56.dp
        else -> 84.dp
    }

    Box(
        modifier = modifier
            .padding(12.dp)
            .clip(RoundedCornerShape(topEnd = 40.dp, bottomEnd = 40.dp))
            .background(container)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val glowCenter = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.08f)
            val glowRadius = size.width * 1.1f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.10f), accent.copy(alpha = 0f)),
                    center = glowCenter,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = glowCenter
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (scrollFallback) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            header(Modifier.fillMaxWidth())
            if (scrollFallback) {
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }
            EmptyStatement(
                today = today,
                chartHeight = chartHeight,
                showMessage = !form.isCompactHeight,
                showChartHint = !form.isCompactHeight
            )
            if (scrollFallback) {
                Spacer(Modifier.height(12.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }
            EmptyStartButton(
                onClick = onStartClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

// 空态眉心 + 承诺语 + 空白滚轮：两个机位（竖屏天色区 / 平板封面栏）共用。
@Composable
private fun EmptyStatement(
    today: LocalDate,
    chartHeight: Dp,
    showMessage: Boolean,
    showChartHint: Boolean,
    modifier: Modifier = Modifier
) {
    val ink = MaterialTheme.colorScheme.onSecondaryContainer
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.home_empty_eyebrow),
            style = AppType.eyebrow(),
            color = ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.home_empty_title),
            style = AppType.emptyTitle(),
            color = ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp)
        )
        if (showMessage) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.home_empty_message),
                style = AppType.emptyBody(),
                color = ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )
        }
        Spacer(Modifier.height(if (showMessage) 18.dp else 12.dp))
        EmptyWeekChart(
            today = today,
            chartHeight = chartHeight,
            showHint = showChartHint
        )
    }
}

// 空态的主按钮：M3 Expressive Filled Button（M 档 56dp，按下时从药丸收窄圆角）。
@Composable
private fun EmptyStartButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val height = 56.dp
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapesFor(height),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height),
        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(height))
        )
        Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        Text(
            text = stringResource(R.string.home_empty_cta),
            style = MaterialTheme.typography.labelLargeEmphasized
        )
    }
}

/**
 * 空态的滚轮柱状图：7 根全是「无记录」柱，正中是今天。
 *
 * 柱子只是图形契约（高 0.18、中性色），相位取 LUTEAL 是为了不点亮排卵/经期提示色，
 * 不代表这里真的存在一个周期——没有周期时 domain 的 [buildHomeWeekBars] 直接返回空列表。
 */
@Composable
private fun EmptyWeekChart(
    today: LocalDate,
    chartHeight: Dp,
    showHint: Boolean,
    modifier: Modifier = Modifier
) {
    val container = MaterialTheme.colorScheme.secondaryContainer
    val ink = MaterialTheme.colorScheme.onSecondaryContainer
    val hintText = stringResource(R.string.home_empty_chart_hint)
    val bars = remember(today) {
        (-HOME_WEEK_BAR_PAST_DAYS..HOME_WEEK_BAR_FUTURE_DAYS).map { offset ->
            HomeWeekBar(
                date = today.plusDays(offset.toLong()),
                phase = CyclePhase.LUTEAL,
                isToday = offset == 0
            )
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HomeWeekChart(
            bars = bars,
            heroContainer = container,
            accent = MaterialTheme.colorScheme.primary,
            onAccent = MaterialTheme.colorScheme.onPrimary,
            ink = ink,
            chartHeight = chartHeight,
            showLegend = false,
            selectedDate = today,
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = hintText }
        )
        if (showHint) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = hintText,
                style = AppType.footnote(),
                color = ink,
                textAlign = TextAlign.Center
            )
        }
    }
}

// 空态纸面：与成功态「当日记录 / 当日贴士」同族的整行卡片，大字号下不再两列挤到截断。
@Composable
private fun EmptyFactsPane(
    bottomInset: Dp,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    scrollable: Boolean = true,
    topSpacer: Dp = if (compact) 16.dp else 32.dp
) {
    val gap = if (compact) 12.dp else 14.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(topSpacer))
        Text(
            text = stringResource(R.string.home_feature_preview_title),
            style = AppType.sectionLabel(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
        EmptyFeatureRow(
            icon = Icons.Rounded.CalendarMonth,
            title = stringResource(R.string.home_feature_prediction),
            description = stringResource(R.string.home_feature_prediction_desc)
        )
        Spacer(Modifier.height(gap))
        EmptyFeatureRow(
            icon = Icons.Rounded.AutoAwesome,
            title = stringResource(R.string.home_feature_tips),
            description = stringResource(R.string.home_feature_tips_desc)
        )
        Spacer(Modifier.height(gap))
        EmptyFeatureRow(
            icon = Icons.Rounded.Lock,
            title = stringResource(R.string.set_feature_privacy),
            description = stringResource(R.string.set_feature_privacy_sub)
        )
        Spacer(Modifier.height(bottomInset + if (compact) 16.dp else 24.dp))
    }
}

/** 空态"记录后可获得"整行卡片：与成功态 TipCard 同族（ListCardShape + 图标瓷贴 + 两行文本） */
@Composable
private fun EmptyFeatureRow(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AppType.cardTitle(),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = AppType.supporting(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HomeLoading() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .windowInsetsPadding(WindowInsets.systemBars),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            LoadingIndicator(
                modifier = Modifier.size(48.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.home_loading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HomeErrorBody(
    message: String,
    onRetry: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = stringResource(R.string.home_error_title),
                style = AppType.cardTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            FilledTonalButton(
                onClick = onRetry,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .heightIn(min = 48.dp),
                shape = PillShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.home_error_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            TextButton(onClick = onOpenCalendar) {
                Text(text = stringResource(R.string.home_error_open_calendar))
            }
        }
    }
}

// ============================================================================
// 阶段详情 / 确认弹窗 / 文案与时间
// ============================================================================

@Composable
private fun PhaseDetailSheet(
    phase: CyclePhase,
    phaseDayIndex: Int,
    phaseLength: Int,
    onDismiss: () -> Unit
) {
    val info = phaseData(phase)
    val tips = stringArrayResource(getTodayTipResArray(phase))
    // 阶段详情：按内容/满高起始，不先停在半高（原因见 ui/components/AdaptiveSheet.kt）；
    // 形状 / 限宽 / 顶边让位 / 系统栏 inset 统一走 ui/components/AdaptiveSheet.kt。
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val topGap = sheetTopGap()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.padding(top = topGap),
        sheetState = sheetState,
        sheetMaxWidth = bottomSheetSpecMaxWidth(),
        shape = BottomSheetTopShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { sheetContentWindowInsets() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(info.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = info.icon,
                        contentDescription = null,
                        tint = info.accentText,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(phase.displayNameRes()),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.home_ring_day_unit,
                            phaseDayIndex,
                            phaseLength
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(expressivePhaseDescriptionRes(phase)),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 20.dp)
            )

            Text(
                text = stringResource(R.string.home_phase_dialog_tips),
                style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp)
            )
            tips.forEach { tip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(info.accent)
                    )
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeConfirmDialog(
    title: String,
    message: String,
    icon: ImageVector,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = cancelText)
            }
        }
    )
}

@Composable
private fun todayTip(phase: CyclePhase, today: LocalDate): String {
    val tips = stringArrayResource(getTodayTipResArray(phase))
    return remember(phase, tips.size, today.dayOfYear) {
        if (tips.isEmpty()) "" else tips[today.dayOfYear % tips.size]
    }
}

fun getTodayTipResArray(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRATION -> R.array.home_tips_menstruation
    CyclePhase.FOLLICULAR -> R.array.home_tips_follicular
    CyclePhase.OVULATION -> R.array.home_tips_ovulation
    CyclePhase.FERTILE -> R.array.home_tips_fertile
    CyclePhase.LUTEAL -> R.array.home_tips_luteal
    CyclePhase.SAFE -> R.array.home_tips_safe
}

private fun expressivePhaseDescriptionRes(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRATION -> R.string.phase_desc_menstruation
    CyclePhase.FOLLICULAR -> R.string.phase_desc_follicular
    CyclePhase.OVULATION -> R.string.phase_desc_ovulation
    CyclePhase.FERTILE -> R.string.phase_desc_fertile
    CyclePhase.LUTEAL -> R.string.phase_desc_luteal
    CyclePhase.SAFE -> R.string.phase_desc_safe
}

// ============================================================================
// 预览
// ============================================================================

private fun previewState(
    cycleDay: Int,
    daysUntilPeriod: Int,
    phase: CyclePhase,
    hasTodayRecord: Boolean = false,
    overdueDays: Int? = null,
    hasCurrentCycle: Boolean = true,
    suggestEndPeriod: Boolean = false,
    flows: Map<Int, FlowLevel> = emptyMap(),
    recordedOffsets: Set<Int> = emptySet()
): HomeUiState.Success {
    // 预览也走同一份 domain 相位窗口与柱状图构建器，避免预览示例和真实口径不一致
    val cycleLength = 28
    val periodLength = 5
    val lutealPhase = 14
    val today = LocalDate.now()
    val cycleStart = today.minusDays((cycleDay - 1).toLong())
    val window = phaseWindowForDay(cycleDay, cycleLength, periodLength, lutealPhase)
    val cycles = listOf(
        Cycle(
            id = 1,
            startDate = cycleStart.minusDays(cycleLength.toLong()),
            endDate = cycleStart.minusDays(1),
            cycleLength = cycleLength,
            periodLength = periodLength,
            isCompleted = true
        ),
        Cycle(
            id = 2,
            startDate = cycleStart,
            endDate = null,
            cycleLength = null,
            periodLength = null,
            isCompleted = !hasCurrentCycle
        )
    )
    val records = flows.map { (offset, flow) ->
        DailyRecord(
            date = today.plusDays(offset.toLong()),
            cycleId = 2,
            isPeriod = true,
            flowLevel = flow
        )
    } + recordedOffsets.map { offset ->
        DailyRecord(
            date = today.plusDays(offset.toLong()),
            cycleId = 2,
            isPeriod = false
        )
    }
    val weekBars = buildHomeWeekBars(
        today = today,
        cycles = cycles,
        records = records,
        cycleLength = cycleLength,
        periodLength = periodLength,
        lutealPhase = lutealPhase
    )
    return HomeUiState.Success(
        today = today,
        cycleDay = cycleDay,
        daysUntilPeriod = daysUntilPeriod,
        phase = phase,
        hasCurrentCycle = hasCurrentCycle,
        cycleLength = cycleLength,
        periodLength = periodLength,
        phaseStartDay = window?.startDay ?: 1,
        phaseLength = window?.let { it.endDay - it.startDay + 1 } ?: cycleLength,
        lutealPhase = lutealPhase,
        ovulationDate = today.plusDays(19),
        overdueDays = overdueDays,
        hasTodayRecord = hasTodayRecord,
        weekBars = weekBars,
        weekRecords = records.associateBy { it.date },
        confidence = Prediction.ConfidenceLevel.MEDIUM,
        confidenceSampleCount = 8,
        suggestEndPeriod = suggestEndPeriod
    )
}

@Preview(showBackground = true, name = "首页 Phase Sky · 浅色（黄体期）")
@Composable
private fun HomePhaseSkyPreviewLight() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkySuccessBody(
            state = previewState(
                cycleDay = 27,
                daysUntilPeriod = 1,
                phase = CyclePhase.LUTEAL,
                recordedOffsets = setOf(-3)
            ),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 深色（经期）")
@Composable
private fun HomePhaseSkyPreviewDark() {
    PeriodVibeTheme(darkTheme = true) {
        PhaseSkySuccessBody(
            state = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.MEDIUM, -1 to FlowLevel.HEAVY, 0 to FlowLevel.LIGHT)
            ),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 平板双栏", widthDp = 1180, heightDp = 820)
@Composable
private fun HomePhaseSkyPreviewTablet() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkySuccessBody(
            state = previewState(
                cycleDay = 27,
                daysUntilPeriod = 1,
                phase = CyclePhase.LUTEAL,
                recordedOffsets = setOf(-3)
            ),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 浅色（经期 · 三档经量）")
@Composable
private fun HomePhaseSkyPreviewMenstrualLight() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkySuccessBody(
            state = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.LIGHT, -1 to FlowLevel.MEDIUM, 0 to FlowLevel.HEAVY)
            ),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 浅色（排卵日）")
@Composable
private fun HomePhaseSkyPreviewOvulation() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkySuccessBody(
            state = previewState(
                cycleDay = 14,
                daysUntilPeriod = 14,
                phase = CyclePhase.OVULATION,
                recordedOffsets = setOf(-1)
            ),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 选中昨天（当日记录）")
@Composable
private fun HomePhaseSkyPreviewSelectedRecordedDay() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkySuccessBody(
            state = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.LIGHT, -1 to FlowLevel.MEDIUM, 0 to FlowLevel.HEAVY)
            ),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {},
            onRecordDate = {},
            initialFocusedDate = LocalDate.now().minusDays(1)
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 选中预测经期日")
@Composable
private fun HomePhaseSkyPreviewSelectedPredictedDay() {
    PeriodVibeTheme(darkTheme = true) {
        PhaseSkySuccessBody(
            state = previewState(
                cycleDay = 27,
                daysUntilPeriod = 1,
                phase = CyclePhase.LUTEAL,
                recordedOffsets = setOf(-3)
            ),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {},
            onRecordDate = {},
            initialFocusedDate = LocalDate.now().plusDays(2)
        )
    }
}

// ============================================================================
// 预览 · 空态（与成功态同一套「天色 + 纸面」构图）
// ============================================================================

@Preview(showBackground = true, name = "首页空态 Phase Sky · 浅色", widthDp = 393, heightDp = 852)
@Composable
private fun HomeEmptyPreviewLight() {
    PeriodVibeTheme(darkTheme = false) {
        HomeEmptyBody(
            today = LocalDate.now(),
            bottomInset = 0.dp,
            onStartClick = {},
            onSettingsClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 深色", widthDp = 393, heightDp = 852)
@Composable
private fun HomeEmptyPreviewDark() {
    PeriodVibeTheme(darkTheme = true) {
        HomeEmptyBody(
            today = LocalDate.now(),
            bottomInset = 0.dp,
            onStartClick = {},
            onSettingsClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 平板双栏", widthDp = 1180, heightDp = 820)
@Composable
private fun HomeEmptyPreviewTablet() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.Tablet)
        ) {
            HomeEmptyBody(
                today = LocalDate.now(),
                bottomInset = 0.dp,
                onStartClick = {},
                onSettingsClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 手机横屏", widthDp = 844, heightDp = 390)
@Composable
private fun HomeEmptyPreviewLandscape() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.WideCompact)
        ) {
            HomeEmptyBody(
                today = LocalDate.now(),
                bottomInset = 0.dp,
                onStartClick = {},
                onSettingsClick = {}
            )
        }
    }
}
