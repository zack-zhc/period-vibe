@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.example.periodvibe.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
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
import com.example.periodvibe.domain.model.HOME_CHART_SCROLL_FUTURE_DAYS
import com.example.periodvibe.domain.model.HOME_CHART_SCROLL_PAST_DAYS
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
            // 空态与有数据是同一棵树（同一个 contentKey）：切换时只换槽位内容，
            // 天色 / 柱状图 / CTA 由 PhaseSkyHomeBody 内部原地过渡，不能在这里重建。
            // Loading / Error ↔ 首页才是整页换骨架，走 fade-through。
            contentKey = { state ->
                if (state is HomeUiState.NoData || state is HomeUiState.Success) {
                    "homeScene"
                } else {
                    state::class
                }
            },
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(durationMillis = 0)) togetherWith fadeOut(tween(durationMillis = 0))
                } else {
                    // M3 fade-through：旧页 60ms 淡出，新页延迟 60ms 淡入并轻微放大。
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

                is HomeUiState.NoData, is HomeUiState.Success -> {
                    val today = when (state) {
                        is HomeUiState.NoData -> state.today
                        is HomeUiState.Success -> state.today
                        else -> return@AnimatedContent
                    }
                    PhaseSkyHomeBody(
                        homeState = state,
                        bottomInset = bottomInset,
                        isSaving = isSaving,
                        showOverflowMenu = showOverflowMenu,
                        onOverflowChange = { showOverflowMenu = it },
                        onSettingsClick = onSettingsClick,
                        onStartCycleClick = { viewModel.showNewCycleSheet() },
                        onEndCycleClick = { viewModel.showEndCycleDialog() },
                        onBackfillClick = { viewModel.showRecordSheet(today.minusDays(1)) },
                        onPhaseClick = { showPhaseDetail = true },
                        onRecordDate = { date -> viewModel.showRecordSheet(date) }
                    )
                }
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
// 首页主体：空态与有数据共用同一棵「天色 + 纸面」骨架
//
// 两种状态不是两棵树互相淡入淡出，而是同一棵树换内容：天色颜色、眉心、倒计时/主张、
// 柱状图数据、主按钮、纸面各在自己槽位里原地过渡。柱高由 HomeWeekChart 内部
// animateFloatAsState 插值，所以第一根经期柱是"从空柱长出来"的，而不是换了一张图。
// Loading / Error ↔ 首页仍是整页 fade-through（那才是整页换骨架）。
// ============================================================================

private class HomeHeroModel(
    val success: HomeUiState.Success?,
    val today: LocalDate,
    val weekBars: List<HomeWeekBar>,
    val subjectDate: LocalDate,
    val subjectPhase: CyclePhase,
    val focusedBar: HomeWeekBar?,
    val isTodayFocused: Boolean,
    val isFutureFocused: Boolean,
    val info: PhaseData,
    val cta: FocusedDayCta,
    val countdown: CountdownUi?,
    val isWheelScrolling: Boolean,
    val onWheelScrollChange: (Boolean) -> Unit,
    val backToToday: () -> Unit,
    val onCenterDayChange: ((LocalDate) -> Unit)?,
    val onCenterDayClick: ((LocalDate) -> Unit)?
)

/**
 * 空态的滚轮：与有数据共用同一段 90/45 天窗口，只是每天都是「无记录」。
 *
 * 窗口必须和有数据一致（而不是只取 7 根）：这样数据到达时柱状图条目按日期对齐，
 * 柱高能原地插值长出来，滚动列表也不会因为条目数变化而丢掉"今天居中"。
 */
private fun emptyWeekBars(today: LocalDate): List<HomeWeekBar> =
    (-HOME_CHART_SCROLL_PAST_DAYS..HOME_CHART_SCROLL_FUTURE_DAYS).map { offset ->
        HomeWeekBar(
            date = today.plusDays(offset.toLong()),
            phase = CyclePhase.LUTEAL,
            isToday = offset == 0,
            canRecord = offset <= 0
        )
    }

@Composable
private fun emptySkyInfo(): PhaseData {
    val container = MaterialTheme.colorScheme.secondaryContainer
    val ink = MaterialTheme.colorScheme.onSecondaryContainer
    val accent = MaterialTheme.colorScheme.primary
    return PhaseData(
        container = container,
        onContainer = MaterialTheme.colorScheme.onSecondaryContainer,
        accent = accent,
        onAccent = MaterialTheme.colorScheme.onPrimary,
        accentText = accent,
        heroContainer = container,
        ink = ink,
        icon = Icons.Rounded.Add
    )
}

@Composable
private fun rememberHomeHeroModel(
    success: HomeUiState.Success?,
    today: LocalDate,
    initialFocusedDate: LocalDate?
): HomeHeroModel {
    // 滚轮被拨动时查看日实时跟随，但下方当日卡片的进退场动画要先关掉：
    // 否则一次快速滚动会连续叠出十几份卡片内容
    var isWheelScrolling by remember { mutableStateOf(false) }
    val onWheelScrollChange: (Boolean) -> Unit = { isWheelScrolling = it }
    val weekBars = remember(success, today) {
        success?.weekBars ?: emptyWeekBars(today)
    }

    // 时间机器：整页只有一个日期主语 focusedDate（默认今天）。
    // 空态只有今天可选，滚轮回调为 null（列表不可拨动）。
    var focusedEpochDay by rememberSaveable {
        mutableStateOf((initialFocusedDate ?: today).toEpochDay())
    }
    val focusedDate = LocalDate.ofEpochDay(focusedEpochDay)
    val weekDates = remember(weekBars) { weekBars.map { it.date } }
    LaunchedEffect(weekDates, today) {
        if (weekBars.none { it.date.toEpochDay() == focusedEpochDay }) {
            focusedEpochDay = today.toEpochDay()
        }
    }
    val focusedBar = weekBars.firstOrNull { it.date == focusedDate }
        ?: weekBars.firstOrNull { it.isToday }
    val subjectDate = focusedBar?.date ?: focusedDate
    val subjectPhase = focusedBar?.phase ?: success?.phase ?: CyclePhase.LUTEAL
    val isTodayFocused = subjectDate == today
    val isFutureFocused = subjectDate.isAfter(today)

    // 空态用无相位的中性天色；数据到达后同一组 animateColorAsState 原地过渡到相位色
    val targetInfo = if (success == null) emptySkyInfo() else phaseData(subjectPhase)
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val heroColor by animateColorAsState(targetInfo.heroContainer, effectsSpec, label = "skyHero")
    val accentColor by animateColorAsState(targetInfo.accent, effectsSpec, label = "skyAccent")
    val inkColor by animateColorAsState(targetInfo.ink, effectsSpec, label = "skyInk")
    val info = targetInfo.copy(
        heroContainer = heroColor,
        accent = accentColor,
        ink = inkColor
    )

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val countdown = if (success != null) {
        if (isTodayFocused) {
            rememberCountdown(success, today, dateFormatter)
        } else {
            rememberFocusedCountdown(focusedBar)
        }
    } else {
        null
    }

    val hasRecord = success?.weekRecords?.get(subjectDate) != null
    val cta = if (success != null) {
        resolveFocusedDayCta(
            focusedDate = subjectDate,
            today = today,
            hasRecord = hasRecord,
            hasCurrentCycle = success.hasCurrentCycle,
            canRecord = focusedBar?.canRecord ?: false
        )
    } else {
        FocusedDayCta.StartCycle
    }

    val backToToday: () -> Unit = { focusedEpochDay = today.toEpochDay() }
    return HomeHeroModel(
        success = success,
        today = today,
        weekBars = weekBars,
        subjectDate = subjectDate,
        subjectPhase = subjectPhase,
        focusedBar = focusedBar,
        isTodayFocused = isTodayFocused,
        isFutureFocused = isFutureFocused,
        info = info,
        cta = cta,
        countdown = countdown,
        isWheelScrolling = isWheelScrolling,
        onWheelScrollChange = onWheelScrollChange,
        backToToday = backToToday,
        onCenterDayChange = if (success == null) {
            null
        } else {
            { date -> focusedEpochDay = date.toEpochDay() }
        },
        onCenterDayClick = if (success == null) {
            null
        } else {
            { if (!isTodayFocused) backToToday() }
        }
    )
}

/**
 * 首页主体（空态 / 有数据共用）：`homeState` 只会是 [HomeUiState.NoData] 或
 * [HomeUiState.Success]，由 HomeExpressiveScreen 以同一个 contentKey 挂载，
 * 状态切换时这棵树不重建，槽位内的动画才有连续的主语。
 */
@Composable
private fun PhaseSkyHomeBody(
    homeState: HomeUiState,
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
    val today = when (homeState) {
        is HomeUiState.NoData -> homeState.today
        is HomeUiState.Success -> homeState.today
        else -> return
    }
    val success = homeState as? HomeUiState.Success
    val empty = success == null
    val reducedMotion = rememberReducedMotion()
    val model = rememberHomeHeroModel(success, today, initialFocusedDate)

    val onCtaClick: () -> Unit = {
        when (model.cta) {
            FocusedDayCta.EditRecord, FocusedDayCta.LogRecord -> onRecordDate(model.subjectDate)
            FocusedDayCta.StartCycle -> onStartCycleClick()
            FocusedDayCta.BackToToday -> model.backToToday()
        }
    }

    val header = @Composable { modifier: Modifier ->
        HomeHeader(
            focusedDate = model.subjectDate,
            isToday = model.isTodayFocused,
            showBackToToday = !model.isTodayFocused && !model.isFutureFocused && success != null,
            onBackToToday = model.backToToday,
            showOverflowMenu = showOverflowMenu,
            onOverflowChange = onOverflowChange,
            onSettingsClick = onSettingsClick,
            modifier = modifier
        )
    }

    if (twoPane) {
        // 双栏（平板 / 手机横屏）：左右两栏各自让出整窗安全区——状态栏、导航条以及
        // **挖孔**（displayCutout）都在其中：横屏朝向转到另一半时，右侧纸面的最后几行
        // 会被挖孔区域盖住或切掉。
        // 横屏（窗口宽 > 高，含手机横屏与平板横屏）：封面卡面铺到屏幕上下沿、Start 侧贴住
        // 导航轨，把整条屏幕高度还给封面；竖置的双栏（平板竖屏）仍是四边留 12dp 的浮卡。
        val bleed = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
        Row(modifier = Modifier.fillMaxSize()) {
            SkyCoverPane(
                model = model,
                header = header,
                isSaving = isSaving,
                onStartCycleClick = onStartCycleClick,
                onCtaClick = onCtaClick,
                onEndCycleClick = onEndCycleClick,
                onBackfillClick = onBackfillClick,
                bleed = bleed,
                modifier = Modifier
                    .weight(if (form.isTabletForm) 1f else 1.05f)
                    .fillMaxHeight()
            )
            AnimatedContent(
                targetState = empty,
                transitionSpec = { homePaperTransition(reducedMotion) },
                label = "homePaperWide",
                modifier = Modifier
                    .weight(if (form.isTabletForm) 1.05f else 1f)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyFactsPane(
                        bottomInset = 0.dp,
                        compact = form.isCompactHeight,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    FactsPane(
                        state = success!!,
                        focusedDate = model.subjectDate,
                        focusedBar = model.focusedBar,
                        today = today,
                        bottomInset = 0.dp,
                        // 矮窗（手机横屏 ≈443dp 高）一屏放不下"当前阶段"长文：与竖屏口径一致，
                        // 长文留在阶段详情抽屉里，一屏只保留能完整读完的"当日记录 + 当日贴士"。
                        showPhaseDetails = !form.isCompactHeight,
                        compact = form.isCompactHeight,
                        animateDayChange = !model.isWheelScrolling,
                        onRecordDate = onRecordDate,
                        onEndCycleClick = onEndCycleClick,
                        onPhaseClick = onPhaseClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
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
                    container = model.info.heroContainer,
                    glow = model.info.accent
                )
                SkyHeroColumn(
                    model = model,
                    header = header,
                    isSaving = isSaving,
                    onStartCycleClick = onStartCycleClick,
                    onCtaClick = onCtaClick,
                    onEndCycleClick = onEndCycleClick,
                    onBackfillClick = onBackfillClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(skyHeight)
                        .padding(horizontal = 20.dp)
                )
            }
            AnimatedContent(
                targetState = empty,
                transitionSpec = { homePaperTransition(reducedMotion) },
                label = "homePaper",
                modifier = Modifier.fillMaxWidth()
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyFactsPane(
                        bottomInset = bottomInset,
                        scrollable = false,
                        topSpacer = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalCutoutInsets()
                    )
                } else {
                    FactsPane(
                        state = success!!,
                        focusedDate = model.subjectDate,
                        focusedBar = model.focusedBar,
                        today = today,
                        // 宿主 Scaffold 的页面内容铺满整窗：页面必须自己把底栏高度让出来
                        bottomInset = bottomInset,
                        showPhaseDetails = false,
                        scrollable = false,
                        animateDayChange = !model.isWheelScrolling,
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
    }
}

/** 纸面槽位（当日记录 ⇄ 记录后可获得）的原地过渡：淡入 + 轻微上移，高度平滑。 */
private fun homePaperTransition(reducedMotion: Boolean): ContentTransform {
    val enterMs = if (reducedMotion) 0 else 240
    val enterDelay = if (reducedMotion) 0 else 60
    val exitMs = if (reducedMotion) 0 else 120
    return (fadeIn(tween(durationMillis = enterMs, delayMillis = enterDelay)) +
        slideInVertically(tween(durationMillis = enterMs, delayMillis = enterDelay)) { it / 16 }) togetherWith
        (fadeOut(tween(durationMillis = exitMs)) +
            slideOutVertically(tween(durationMillis = exitMs)) { -it / 16 })
}

// ----------------------------------------------------------------------------
// 手机：天色区（Header + 眉心 + 倒计时/主张 + 柱状图 + 主操作）
// ----------------------------------------------------------------------------
@Composable
private fun SkyHeroColumn(
    model: HomeHeroModel,
    header: @Composable (Modifier) -> Unit,
    isSaving: Boolean,
    onStartCycleClick: () -> Unit,
    onCtaClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val empty = model.success == null
    val compactHeight = LocalAppFormFactorMetrics.current.isCompactHeight
    val chartHeight = if (compactHeight) 88.dp else 128.dp
    val showLate = model.isTodayFocused && (model.success?.overdueDays ?: 0) > 0
    val eyebrowColor = if (showLate) MaterialTheme.colorScheme.error else model.info.ink
    val reducedMotion = rememberReducedMotion()

    Column(
        modifier = modifier.windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        header(Modifier)
        // 天色区里垂直分配留白：Header 贴顶，图表组略偏上居中（不是全堆在顶部）
        Spacer(Modifier.weight(if (compactHeight) 0.35f else 0.55f))

        AnimatedContent(
            targetState = if (empty) null else focusedEyebrow(model.subjectPhase, showLate),
            transitionSpec = {
                val enter = tween<Float>(if (reducedMotion) 0 else 220)
                val exit = tween<Float>(if (reducedMotion) 0 else 120)
                (fadeIn(enter) + slideInVertically { -it / 4 }) togetherWith
                    (fadeOut(exit) + slideOutVertically { it / 4 })
            },
            label = "homeEyebrow",
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) { text ->
            Text(
                text = text ?: stringResource(R.string.home_empty_eyebrow),
                style = AppType.eyebrow(),
                color = eyebrowColor
            )
        }

        Spacer(Modifier.height(if (compactHeight) 8.dp else 12.dp))

        // 空态主张 ⇄ 倒计时：同一槽位原地交叉过渡，容器高度跟着动画（下方图表随之上移）
        AnimatedContent(
            targetState = empty,
            transitionSpec = {
                val enter = tween<Float>(
                    durationMillis = if (reducedMotion) 0 else 240,
                    delayMillis = if (reducedMotion) 0 else 50
                )
                val exit = tween<Float>(if (reducedMotion) 0 else 120)
                (fadeIn(enter) + scaleIn(enter, initialScale = 0.98f)) togetherWith
                    fadeOut(exit) using SizeTransform(clip = false)
            },
            label = "homeCountdown",
            modifier = Modifier.fillMaxWidth()
        ) { isEmpty ->
            if (isEmpty) {
                EmptyIntroBlock(ink = model.info.ink, showMessage = true)
            } else {
                CountdownBlock(
                    countdown = model.countdown!!,
                    info = model.info,
                    compact = compactHeight
                )
            }
        }

        Spacer(Modifier.height(if (compactHeight) 10.dp else 18.dp))

        HomeWeekChart(
            bars = model.weekBars,
            heroContainer = model.info.heroContainer,
            accent = model.info.accent,
            onAccent = model.info.onAccent,
            ink = model.info.ink,
            chartHeight = chartHeight,
            showLegend = !compactHeight && !empty,
            selectedDate = model.subjectDate,
            initialCenterDate = model.subjectDate,
            onCenterDayChange = model.onCenterDayChange,
            onCenterDayClick = model.onCenterDayClick,
            onScrollInProgressChange = model.onWheelScrollChange,
            showTodayCaption = !compactHeight
        )

        AnimatedVisibility(
            visible = empty,
            enter = fadeIn(tween(if (reducedMotion) 0 else 200)),
            exit = fadeOut(tween(if (reducedMotion) 0 else 90))
        ) {
            Text(
                text = stringResource(R.string.home_empty_chart_hint),
                style = AppType.footnote(),
                color = model.info.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(if (compactHeight) 8.dp else 16.dp))

        AnimatedContent(
            targetState = empty,
            transitionSpec = {
                val enter = tween<Float>(
                    durationMillis = if (reducedMotion) 0 else 220,
                    delayMillis = if (reducedMotion) 0 else 40
                )
                val exit = tween<Float>(if (reducedMotion) 0 else 120)
                fadeIn(enter) togetherWith fadeOut(exit) using SizeTransform(clip = false)
            },
            label = "homeCta",
            modifier = Modifier.fillMaxWidth()
        ) { isEmpty ->
            if (isEmpty) {
                EmptyStartButton(onClick = onStartCycleClick)
            } else {
                HeroPrimaryActions(
                    cta = model.cta,
                    focusedDate = model.subjectDate,
                    today = model.today,
                    isTodayFocused = model.isTodayFocused,
                    isFutureFocused = model.isFutureFocused,
                    hasCurrentCycle = model.success?.hasCurrentCycle == true,
                    isSaving = isSaving,
                    onCtaClick = onCtaClick,
                    onEndCycleClick = onEndCycleClick,
                    onBackfillClick = onBackfillClick,
                    onBackToToday = model.backToToday
                )
            }
        }
        Spacer(Modifier.weight(if (compactHeight) 0.35f else 0.45f))
    }
}

// ----------------------------------------------------------------------------
// Hero 文本槽：一句倒计时（有数据时）
// ----------------------------------------------------------------------------
@Composable
private fun CountdownBlock(
    countdown: CountdownUi,
    info: PhaseData,
    compact: Boolean,
    modifier: Modifier = Modifier,
    showSub: Boolean = true
) {
    val numberSize = if (compact) 28.sp else 40.sp
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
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
        if (showSub) {
            Text(
                text = countdown.sub,
                style = AppType.ringCaption(),
                color = info.ink,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ----------------------------------------------------------------------------
// Hero 文本槽：空态主张（无数据时）
// ----------------------------------------------------------------------------
@Composable
private fun EmptyIntroBlock(
    ink: Color,
    showMessage: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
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
    }
}

// ----------------------------------------------------------------------------
// Hero 文本槽：一句倒计时（有数据时）
// ----------------------------------------------------------------------------
private data class CountdownUi(
    val label: String,
    val number: String,
    val suffix: String,
    val sub: String,
    val a11y: String
)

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
// 平板 / 横屏：左侧"封面"天色竖栏（与手机同一套槽位，只是度量按机位压缩）
// ----------------------------------------------------------------------------
@Composable
private fun SkyCoverPane(
    model: HomeHeroModel,
    header: @Composable (Modifier) -> Unit,
    isSaving: Boolean,
    onStartCycleClick: () -> Unit,
    onCtaClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * 横屏：卡面铺到屏幕上下沿、Start 侧与导航轨对齐，只保留 End 侧的 12dp 间隙与圆角。
     * 版心（header / 图表 / CTA）跟着贴到卡面上下沿：header 只让系统栏、CTA 只让底栏，
     * 中间内容在两者之间居中；左右留白沿用有间隙时的 12dp 卡内边距 + 20dp 版心。
     */
    bleed: Boolean = false
) {
    val form = LocalAppFormFactorMetrics.current
    val empty = model.success == null
    // 封面栏是固定高度的装饰性卡片：字号放大到 2× 时内容会超出卡面被圆角裁掉，
    // 大字号下改为可滚动 + 压缩柱区；平板封面高 852dp，2× 仍有富余，阈值取得更高。
    val fontScale = LocalDensity.current.fontScale
    val scrollFallback = if (form.isTabletForm) fontScale > 2.6f else fontScale > 1.3f
    val chartHeight = when {
        form.isTabletForm -> 176.dp
        scrollFallback -> 56.dp
        else -> 84.dp
    }
    val showLate = model.isTodayFocused && (model.success?.overdueDays ?: 0) > 0
    val eyebrowColor = if (showLate) MaterialTheme.colorScheme.error else model.info.ink
    val reducedMotion = rememberReducedMotion()

    Box(
        modifier = modifier
            // Start 侧的挖孔/侧边系统栏已由导航轨让开，铺满时只让 End 侧；竖向交给卡内容
            .windowInsetsPadding(
                if (bleed) {
                    WindowInsets.safeDrawing.only(WindowInsetsSides.End)
                } else {
                    WindowInsets.safeDrawing
                }
            )
            .then(if (bleed) Modifier.padding(end = 12.dp) else Modifier.padding(12.dp))
            .clip(RoundedCornerShape(topEnd = 40.dp, bottomEnd = 40.dp))
            .background(model.info.heroContainer)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val glowCenter = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.08f)
            val glowRadius = size.width * 1.1f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        model.info.accent.copy(alpha = 0.16f),
                        model.info.accent.copy(alpha = 0f)
                    ),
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
                .then(
                    if (bleed) {
                        Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)
                        )
                    } else {
                        Modifier
                    }
                )
                .then(if (scrollFallback) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(
                    start = if (bleed) 32.dp else 20.dp,
                    end = 20.dp,
                    top = if (bleed) 0.dp else 8.dp,
                    bottom = if (bleed) 0.dp else 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            header(Modifier.fillMaxWidth())
            if (scrollFallback) {
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }

            AnimatedContent(
                targetState = if (empty) null else focusedEyebrow(model.subjectPhase, showLate),
                transitionSpec = {
                    val enter = tween<Float>(if (reducedMotion) 0 else 220)
                    val exit = tween<Float>(if (reducedMotion) 0 else 120)
                    (fadeIn(enter) + slideInVertically { -it / 4 }) togetherWith
                        (fadeOut(exit) + slideOutVertically { it / 4 })
                },
                label = "coverEyebrow"
            ) { text ->
                Text(
                    text = text ?: stringResource(R.string.home_empty_eyebrow),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 6.sp
                    ),
                    color = eyebrowColor
                )
            }
            Spacer(Modifier.height(4.dp))

            AnimatedContent(
                targetState = empty,
                transitionSpec = {
                    val enter = tween<Float>(
                        durationMillis = if (reducedMotion) 0 else 240,
                        delayMillis = if (reducedMotion) 0 else 50
                    )
                    val exit = tween<Float>(if (reducedMotion) 0 else 120)
                    (fadeIn(enter) + scaleIn(enter, initialScale = 0.98f)) togetherWith
                        fadeOut(exit) using SizeTransform(clip = false)
                },
                label = "coverCountdown",
                modifier = Modifier.fillMaxWidth()
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyIntroBlock(ink = model.info.ink, showMessage = !form.isCompactHeight)
                } else {
                    CountdownBlock(
                        countdown = model.countdown!!,
                        info = model.info,
                        compact = form.isCompactHeight,
                        // 横屏 + 大字号时封面栏放不下三行说明：省掉与右栏重复的「第 X 天，共 Y 天」
                        showSub = !(form.isCompactHeight && fontScale > 1.3f)
                    )
                }
            }

            Spacer(Modifier.height(if (scrollFallback) 12.dp else 18.dp))

            HomeWeekChart(
                bars = model.weekBars,
                heroContainer = model.info.heroContainer,
                accent = model.info.accent,
                onAccent = model.info.onAccent,
                ink = model.info.ink,
                chartHeight = chartHeight,
                showLegend = !empty && form.isTabletForm,
                selectedDate = model.subjectDate,
                initialCenterDate = model.subjectDate,
                onCenterDayChange = model.onCenterDayChange,
                onCenterDayClick = model.onCenterDayClick,
                onScrollInProgressChange = model.onWheelScrollChange,
                showTodayCaption = !form.isCompactHeight
            )

            AnimatedVisibility(
                visible = empty && !form.isCompactHeight,
                enter = fadeIn(tween(if (reducedMotion) 0 else 200)),
                exit = fadeOut(tween(if (reducedMotion) 0 else 90))
            ) {
                Text(
                    text = stringResource(R.string.home_empty_chart_hint),
                    style = AppType.footnote(),
                    color = model.info.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (scrollFallback) {
                Spacer(Modifier.height(12.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }

            AnimatedContent(
                targetState = empty,
                transitionSpec = {
                    val enter = tween<Float>(
                        durationMillis = if (reducedMotion) 0 else 220,
                        delayMillis = if (reducedMotion) 0 else 40
                    )
                    val exit = tween<Float>(if (reducedMotion) 0 else 120)
                    fadeIn(enter) togetherWith fadeOut(exit) using SizeTransform(clip = false)
                },
                label = "coverCta",
                modifier = Modifier.fillMaxWidth()
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyStartButton(
                        onClick = onStartCycleClick,
                        modifier = Modifier.widthIn(max = 420.dp)
                    )
                } else {
                    HeroPrimaryActions(
                        cta = model.cta,
                        focusedDate = model.subjectDate,
                        today = model.today,
                        isTodayFocused = model.isTodayFocused,
                        isFutureFocused = model.isFutureFocused,
                        hasCurrentCycle = model.success?.hasCurrentCycle == true,
                        isSaving = isSaving,
                        onCtaClick = onCtaClick,
                        onEndCycleClick = onEndCycleClick,
                        onBackfillClick = onBackfillClick,
                        onBackToToday = model.backToToday,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                    )
                }
            }
            // 铺满时 CTA 的底边就是底部安全距离本身，不再留 12dp 尾距
            if (!bleed) Spacer(Modifier.height(12.dp))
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
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 27,
                daysUntilPeriod = 1,
                phase = CyclePhase.LUTEAL,
                recordedOffsets = setOf(-3)
            ),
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
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.MEDIUM, -1 to FlowLevel.HEAVY, 0 to FlowLevel.LIGHT)
            ),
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

@Preview(showBackground = true, name = "首页 Phase Sky · 平板横屏（铺满）", widthDp = 1180, heightDp = 820)
@Composable
private fun HomePhaseSkyPreviewTablet() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.Tablet)
        ) {
            PhaseSkyHomeBody(
                homeState = previewState(
                    cycleDay = 27,
                    daysUntilPeriod = 1,
                    phase = CyclePhase.LUTEAL,
                    recordedOffsets = setOf(-3)
                ),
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
}

@Preview(showBackground = true, name = "首页 Phase Sky · 浅色（经期 · 三档经量）")
@Composable
private fun HomePhaseSkyPreviewMenstrualLight() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.LIGHT, -1 to FlowLevel.MEDIUM, 0 to FlowLevel.HEAVY)
            ),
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
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 14,
                daysUntilPeriod = 14,
                phase = CyclePhase.OVULATION,
                recordedOffsets = setOf(-1)
            ),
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
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.LIGHT, -1 to FlowLevel.MEDIUM, 0 to FlowLevel.HEAVY)
            ),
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
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 27,
                daysUntilPeriod = 1,
                phase = CyclePhase.LUTEAL,
                recordedOffsets = setOf(-3)
            ),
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
        PhaseSkyHomeBody(
            homeState = HomeUiState.NoData(LocalDate.now()),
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

@Preview(showBackground = true, name = "首页空态 Phase Sky · 深色", widthDp = 393, heightDp = 852)
@Composable
private fun HomeEmptyPreviewDark() {
    PeriodVibeTheme(darkTheme = true) {
        PhaseSkyHomeBody(
            homeState = HomeUiState.NoData(LocalDate.now()),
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

@Preview(showBackground = true, name = "首页空态 Phase Sky · 平板横屏（铺满）", widthDp = 1180, heightDp = 820)
@Composable
private fun HomeEmptyPreviewTablet() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.Tablet)
        ) {
            PhaseSkyHomeBody(
                homeState = HomeUiState.NoData(LocalDate.now()),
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
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 平板竖屏（浮卡）", widthDp = 820, heightDp = 1180)
@Composable
private fun HomeEmptyPreviewTabletPortrait() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.Tablet)
        ) {
            PhaseSkyHomeBody(
                homeState = HomeUiState.NoData(LocalDate.now()),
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
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 手机横屏", widthDp = 844, heightDp = 390)
@Composable
private fun HomeEmptyPreviewLandscape() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.WideCompact)
        ) {
            PhaseSkyHomeBody(
                homeState = HomeUiState.NoData(LocalDate.now()),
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
}
