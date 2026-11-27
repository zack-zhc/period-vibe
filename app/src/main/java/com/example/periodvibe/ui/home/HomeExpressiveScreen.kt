@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.example.periodvibe.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.phaseWindowForDay
import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.EndPeriodDialog
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.components.sheetContentWindowInsets
import com.example.periodvibe.ui.components.sheetTopGap
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.AppType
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
// 「本阶段还剩几天」的倒计时环；四个阶段怎么分布交给下方的 28 天时间线。
//
// 信息结构：
//   1. 天色：从状态栏铺到「地平线」（下凸浅弧），相位换色时整片过渡；
//   2. Header：页名「今天 · 日期」+ 溢出菜单（设置），标题带 heading 语义；
//   3. Hero：相位 eyebrow + 阶段倒计时环（官方 ProgressIndicator 进度 + 自绘底轨/圆珠）
//      + 环心「本阶段还剩 N 天 / 第 X 天 · 共 Y 天」+ 墨色 SplitButton（记录/编辑今日 + 相关动作）；
//   4. 纸面：接下来（28 天时间线，兼相位图例）+ 预测可信度 +（经期过长提示卡）+ 今日贴士卡。
//
// 自适应：
//   · 手机竖屏（Portrait）：单列，天色在上、纸面在下，**整页一起滚动**
//     （天色、环、主操作与纸面同属一个滚动容器，不再出现"上半屏钉死、
//     只有下半屏能滚"的双层滚动）；
//   · 宽窗 / 平板（Wide 以上）：左侧"封面"天色竖栏 + 右侧事实栏；
//   · 手机横屏（WideCompact）：同样双栏（高度只有 400dp 上下，纵向放不下单列），
//     两栏都消费整窗安全区（含挖孔），右栏纵向节奏压缩并收起"当前阶段"长文，
//     保证一屏读完、不被屏幕下沿或挖孔切掉；
//   · 字号放大：环心文字随环径缩放，整页可滚动，不钳字号。
//
// 无障碍：
//   · 环合并为单个语义节点，一句话播报「本阶段还剩 N 天，共 M 天」；
//   · 环心文字在环语义之外不重复播报；
//   · 纯装饰（天色/地平线/环内光晕）contentDescription = null；
//   · 更换阶段/进度的动画受系统「减弱动效」控制（减弱时过渡时长为 0）。
// ============================================================================

private val CompactSkyHeight = 536.dp
private val CompactHeightSkyHeight = 360.dp
private val HorizonDip = 36.dp
private val CompactHeightHorizonDip = 24.dp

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
        when (val state = homeData) {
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
                onRecordClick = { viewModel.showRecordSheet() },
                onStartCycleClick = { viewModel.showNewCycleSheet() },
                onEndCycleClick = { viewModel.showEndCycleDialog() },
                onBackfillClick = { viewModel.showRecordSheet(state.today.minusDays(1)) },
                onOpenCalendar = onOpenCalendar,
                onPhaseClick = { showPhaseDetail = true }
            )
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
    onRecordClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onOpenCalendar: () -> Unit,
    onPhaseClick: () -> Unit
) {
    val info = phaseData(state.phase)
    val form = LocalAppFormFactorMetrics.current
    val twoPane = form.isTabletForm || form.isCompactHeight

    // 换阶段时：天色 / 强调色 / ink 一起过渡
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val heroColor by animateColorAsState(info.heroContainer, effectsSpec, label = "skyHero")
    val accentColor by animateColorAsState(info.accent, effectsSpec, label = "skyAccent")
    val inkColor by animateColorAsState(info.ink, effectsSpec, label = "skyInk")
    val animatedInfo = info.copy(
        heroContainer = heroColor,
        accent = accentColor,
        ink = inkColor
    )

    val header = @Composable { modifier: Modifier ->
        HomeHeader(
            today = today,
            showOverflowMenu = showOverflowMenu,
            onOverflowChange = onOverflowChange,
            onSettingsClick = onSettingsClick,
            modifier = modifier
        )
    }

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
                isSaving = isSaving,
                header = header,
                onRecordClick = onRecordClick,
                onStartCycleClick = onStartCycleClick,
                onEndCycleClick = onEndCycleClick,
                onBackfillClick = onBackfillClick,
                modifier = Modifier
                    .weight(if (form.isTabletForm) 1f else 1.05f)
                    .fillMaxHeight()
            )
            FactsPane(
                state = state,
                info = info,
                today = today,
                bottomInset = 0.dp,
                // 矮窗（手机横屏 ≈443dp 高）一屏放不下"当前阶段"长文：旧实现把它
                // 排在可视区下沿之外，用户看到的是被切在半截的最后一行（还得盲滚）。
                // 与竖屏口径一致：长文留在阶段详情抽屉里（点今日贴士卡打开），
                // 一屏只保留能完整读完的"接下来 + 今日贴士"。
                showPhaseDetails = !form.isCompactHeight,
                // 矮窗整体压缩纵向节奏，把可读内容收进一屏
                compact = form.isCompactHeight,
                onOpenCalendar = onOpenCalendar,
                onEndCycleClick = onEndCycleClick,
                onPhaseClick = onPhaseClick,
                modifier = Modifier
                    .weight(if (form.isTabletForm) 1.05f else 1f)
                    .fillMaxHeight()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            )
        }
    } else {
        // 单列（手机竖屏）：整页是一条连续长页——天色、环、主操作与下方纸面同属
        // 一个滚动容器，滚动时一起上移。旧实现把天色区钉死在上半屏、只让下半屏
        // 自己滚（最多只挪几十 dp），读起来像"页面里套了个小滚动框"。
        val compactHeight = form.isCompactHeight
        val skyHeight = if (compactHeight) CompactHeightSkyHeight else CompactSkyHeight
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
                    // 高度多留一个 HorizonDip，圆弧最低点（h + dip）不会被 Box 裁断。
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
                    isSaving = isSaving,
                    header = header,
                    skyHeight = skyHeight,
                    dip = dip,
                    onRecordClick = onRecordClick,
                    onStartCycleClick = onStartCycleClick,
                    onEndCycleClick = onEndCycleClick,
                    onBackfillClick = onBackfillClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(skyHeight)
                        .padding(horizontal = 20.dp)
                )
            }
            FactsPane(
                state = state,
                info = info,
                today = today,
                // 宿主 Scaffold 的页面内容铺满整窗（大屏是导航轨，手机是压在内容之上的
                // 底栏）：页面必须自己把底栏高度让出来，滚动内容尾部才不会藏进底栏后面。
                bottomInset = bottomInset,
                showPhaseDetails = false,
                // 外层已经是滚动容器：这里不能再套一层竖向滚动
                scrollable = false,
                // 天色容器已把地平线的下凸计入高度，纸面首行从弧底开始即可
                topSpacer = 0.dp,
                onOpenCalendar = onOpenCalendar,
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
// 手机：天色区（Header + eyebrow + 环 + 主操作）
// ----------------------------------------------------------------------------
@Composable
private fun HeroArea(
    state: HomeUiState.Success,
    info: PhaseData,
    today: LocalDate,
    isSaving: Boolean,
    header: @Composable (Modifier) -> Unit,
    skyHeight: Dp,
    dip: Dp,
    onRecordClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compactHeight = LocalAppFormFactorMetrics.current.isCompactHeight
    val ringSize = when {
        compactHeight -> 148.dp
        else -> 256.dp
    }
    val eyebrowColor = if ((state.overdueDays ?: 0) > 0) {
        MaterialTheme.colorScheme.error
    } else {
        info.ink
    }

    Column(
        modifier = modifier.windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        header(Modifier)
        // 天色区里垂直分配留白：Header 贴顶，环组略偏上居中（不是全堆在顶部）
        Spacer(Modifier.weight(if (compactHeight) 0.35f else 0.55f))

        AnimatedContent(
            targetState = phaseEyebrow(state),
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

        CountdownHero(
            state = state,
            info = info,
            today = today,
            ringSize = ringSize
        )

        Spacer(Modifier.height(if (compactHeight) 8.dp else 16.dp))

        SplitPrimaryButton(
            label = ctaLabel(state),
            icon = ctaIcon(state),
            enabled = !isSaving,
            hasCurrentCycle = state.hasCurrentCycle,
            isSaving = isSaving,
            onMainClick = {
                if (state.hasCurrentCycle) onRecordClick() else onStartCycleClick()
            },
            onEndPeriod = onEndCycleClick,
            onBackfill = onBackfillClick
        )
        Spacer(Modifier.weight(if (compactHeight) 0.35f else 0.45f))
    }
}

// ----------------------------------------------------------------------------
// 倒计时环 + 环心文字
// ----------------------------------------------------------------------------
private data class CountdownUi(
    val label: String,
    val number: String,
    val suffix: String,
    val sub: String,
    val progress: Float,
    val a11y: String
)

@Composable
private fun CountdownHero(
    state: HomeUiState.Success,
    info: PhaseData,
    today: LocalDate,
    ringSize: Dp
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val countdown = rememberCountdown(state, today, dateFormatter)

    val reducedMotion = rememberReducedMotion()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val animatedProgress by animateFloatAsState(
        targetValue = countdown.progress,
        animationSpec = if (reducedMotion) tween(durationMillis = 0) else spatialSpec,
        label = "countdownProgress"
    )

    val numberSize = (ringSize.value * 0.30f).coerceIn(34f, 96f).sp
    val unitSize = (numberSize.value * 0.26f).sp

    Box(
        modifier = Modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        PhaseCountdownRing(
            progress = animatedProgress,
            accent = info.accent,
            containerColor = info.heroContainer,
            diameter = ringSize,
            contentDescription = countdown.a11y
        )
        AnimatedContent(
            targetState = countdown,
            transitionSpec = {
                (fadeIn(tween(if (reducedMotion) 0 else 280)) + slideInVertically { it / 4 }) togetherWith
                    (fadeOut(tween(if (reducedMotion) 0 else 140)) + slideOutVertically { -it / 4 })
            },
            label = "countdownText"
        ) { value ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = value.label,
                    style = AppType.ringPhaseLabel(),
                    color = info.ink
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = value.number,
                        style = AppType.ringNumber(numberSize),
                        color = info.ink,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline()
                    )
                    Text(
                        text = value.suffix,
                        style = AppType.ringUnit(unitSize),
                        color = info.ink,
                        modifier = Modifier
                            .padding(start = 2.dp)
                            .alignByBaseline()
                    )
                }
                Text(
                    text = value.sub,
                    style = AppType.ringCaption(),
                    color = info.ink
                )
            }
        }
    }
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
            progress = 1f,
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
            progress = (1f - state.daysUntilPeriod.toFloat() / state.cycleLength).coerceIn(0f, 1f),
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
        progress = (phaseDay.toFloat() / state.phaseLength).coerceIn(0f, 1f),
        a11y = pluralStringResource(
            R.plurals.home_ring_a11y_v2,
            remaining,
            stringResource(state.phase.displayNameRes()),
            remaining,
            state.phaseLength
        )
    )
}

/** 圆环数字后的单位：1 天用单数，避免出现 "1 days"。 */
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
    isSaving: Boolean,
    header: @Composable (Modifier) -> Unit,
    onRecordClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val form = LocalAppFormFactorMetrics.current
    val ringSize = if (form.isTabletForm) 300.dp else 176.dp
    val eyebrowColor = if ((state.overdueDays ?: 0) > 0) {
        MaterialTheme.colorScheme.error
    } else {
        info.ink
    }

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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            header(Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
            Text(
                text = phaseEyebrow(state),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 6.sp
                ),
                color = eyebrowColor
            )
            Spacer(Modifier.height(4.dp))
            CountdownHero(state = state, info = info, today = today, ringSize = ringSize)
            Spacer(Modifier.weight(1f))
            SplitPrimaryButton(
                label = ctaLabel(state),
                icon = ctaIcon(state),
                enabled = !isSaving,
                hasCurrentCycle = state.hasCurrentCycle,
                isSaving = isSaving,
                onMainClick = {
                    if (state.hasCurrentCycle) onRecordClick() else onStartCycleClick()
                },
                onEndPeriod = onEndCycleClick,
                onBackfill = onBackfillClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

// ----------------------------------------------------------------------------
// 纸面：接下来（时间线）+ 可信度 + 经期过长提示 + 今日贴士（+ 平板上的阶段说明）
// ----------------------------------------------------------------------------
@Composable
private fun FactsPane(
    state: HomeUiState.Success,
    info: PhaseData,
    today: LocalDate,
    bottomInset: Dp,
    showPhaseDetails: Boolean,
    onOpenCalendar: () -> Unit,
    onEndCycleClick: () -> Unit,
    onPhaseClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** 矮窗（手机横屏）：纵向节奏整体压缩，保证一屏内能完整读完 */
    compact: Boolean = false,
    /** false 时由外层页面统一滚动（竖屏整页滚动），本组件不再自带竖向滚动 */
    scrollable: Boolean = true,
    topSpacer: Dp = if (compact) 16.dp else 32.dp
) {
    val sectionGap = if (compact) 8.dp else 12.dp
    val blockGap = if (compact) 14.dp else 24.dp
    val promptGap = if (compact) 10.dp else 16.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 20.dp)
    ) {
        // 与天色下沿的圆弧留出呼吸：地平线最低点比天际线低 HorizonDip，
        // 纸面首行不能再贴边（16dp 时会和弧线黏在一起）。
        // 竖屏整页滚动时，天色容器已把 HorizonDip 计入高度，调用方传 0。
        Spacer(Modifier.height(topSpacer))
        Text(
            text = stringResource(R.string.home_section_next),
            style = AppType.sectionLabel(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(if (compact) 6.dp else 8.dp))

        ForecastTimelineCard(
            cycleDay = state.cycleDay,
            cycleLength = state.cycleLength,
            periodLength = state.periodLength,
            lutealPhase = state.lutealPhase,
            today = today,
            ovulationDate = state.ovulationDate,
            overdueDays = state.overdueDays,
            hasCurrentCycle = state.hasCurrentCycle,
            onClick = onOpenCalendar
        )

        Spacer(Modifier.height(sectionGap))
        ConfidenceRow(state = state)

        if (state.suggestEndPeriod) {
            Spacer(Modifier.height(promptGap))
            EndPeriodPromptCard(dayCount = state.cycleDay, onClick = onEndCycleClick)
        }

        Spacer(Modifier.height(blockGap))
        TipCard(
            phase = state.phase,
            tip = todayTip(state.phase, today),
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
                text = stringResource(expressivePhaseDescriptionRes(state.phase)),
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

        Spacer(Modifier.height(bottomInset + if (compact) 16.dp else 24.dp))
    }
}

// ----------------------------------------------------------------------------
// 小部件
// ----------------------------------------------------------------------------

/** 页名 + 日期 + 溢出菜单（设置）。标题带 heading 语义：读屏可按标题跳转。 */
@Composable
private fun HomeHeader(
    today: LocalDate,
    showOverflowMenu: Boolean,
    onOverflowChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(today, locale) {
        today.format(AppDateFormats.monthDayWeekdayFormatter(locale))
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.home_page_title) + " · " + dateText,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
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
 * M3 Expressive SplitButton（**M 号** · filled 变体）：前段 = 记录/编辑今日（或开始经期），
 * 尾段 = 相关动作菜单。
 *
 * 几何对齐 m3.material.io/components/split-button/specs 的 measurements 图：
 *   · 尺寸：spec 分 XS/S/M/L/XL（高 32/40/56/96/136dp），本按钮高 56dp = **M 号**；
 *   · 外角全圆 = 高/2（28dp）；两段间距 **2dp**；
 *   · 内角按尺寸固定：XS/S/M = **4dp**，L = 8dp，XL = 12dp（M 号取 4dp，不随按压变化）；
 *   · 尾段与按钮等高、等宽（56×56），展开菜单时按 spec 做 **shape morph**：
 *     前段内角 4dp → 全圆（前段变成完整药丸）、尾段四角全圆（变成正圆），
 *     读作两段"拆开"；收起后回到 4dp 的内角拼接态；
 *   · 展开/收起时图标**向内旋转 180°**（guidelines：用标准动效，不用 expressive 弹簧），
 *     展开后容器不换颜色角色，只叠 12% onPrimary 状态层（见下）；
 *   · 菜单与按钮间距 **4dp**，并对齐尾段（guidelines: "The menu should be 4dp from the split button"）；
 *   · 颜色取 filled 变体（primary / onPrimary），禁用态走 onSurface 12% / 38%。
 *
 * 无障碍：两段是各自独立的按钮节点（读屏先前段、再尾段）；尾段的描述随展开状态变化。
 */
@Composable
private fun SplitPrimaryButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    hasCurrentCycle: Boolean,
    isSaving: Boolean,
    onMainClick: () -> Unit,
    onEndPeriod: () -> Unit,
    onBackfill: () -> Unit,
    modifier: Modifier = Modifier
) {
    // spec 尺寸表：XS 32 / S 40 / M 56 / L 96 / XL 136（本按钮 = M）
    val height = 56.dp
    // 外角 = 高/2（全圆）；内角 = M 号固定 4dp（spec：XS/S/M 4dp，L 8dp，XL 12dp）
    val outerCorner = height / 2
    val innerCorner = 4.dp
    var menuOpen by remember { mutableStateOf(false) }

    val leadingInteraction = remember { MutableInteractionSource() }
    val reducedMotion = rememberReducedMotion()
    val rotationDuration = if (reducedMotion) 0 else 200

    // 展开态 shape morph：内角 4dp → 全圆（前段成完整药丸、尾段成 56×56 正圆）。
    // 动效走主题 spatial 曲线（expressive 弹簧）；减弱动效时瞬时切换。
    val morphSpec = if (reducedMotion) {
        tween<Dp>(durationMillis = 0)
    } else {
        MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
    }
    val leadingInner by animateDpAsState(
        targetValue = if (menuOpen) outerCorner else innerCorner,
        animationSpec = morphSpec,
        label = "leadingInnerCorner"
    )
    val trailingInner by animateDpAsState(
        targetValue = if (menuOpen) outerCorner else innerCorner,
        animationSpec = morphSpec,
        label = "trailingInnerCorner"
    )
    // guidelines：菜单按钮 180° 向内旋转用**标准动效**（不是 expressive 弹簧）
    val iconRotation by animateFloatAsState(
        targetValue = if (menuOpen) 180f else 0f,
        animationSpec = tween(durationMillis = rotationDuration),
        label = "menuIconRotation"
    )

    val container = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    val content = if (enabled) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    // M3 SplitButton：尾段菜单展开时容器**不换颜色角色**，只叠一层 onPrimary 12% 状态层
    // （split-button spec 的 selected 态；参考实现里 primary 叠 12% onPrimary 得到浅一档的同族色）。
    // 用 compositeOver 而不是 lerp：状态层是"压在容器上"的，不是换成另一个角色色。
    val trailingContainer by animateColorAsState(
        targetValue = if (enabled && menuOpen) {
            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f).compositeOver(container)
        } else {
            container
        },
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 120),
        label = "trailingMenuStateLayer"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 前段：主操作
        Surface(
            onClick = onMainClick,
            enabled = enabled,
            shape = RoundedCornerShape(
                topStart = outerCorner,
                bottomStart = outerCorner,
                topEnd = leadingInner,
                bottomEnd = leadingInner
            ),
            color = container,
            contentColor = content,
            interactionSource = leadingInteraction,
            modifier = Modifier
                .weight(1f)
                .height(height)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSaving) {
                    LoadingIndicator(
                        modifier = Modifier.size(20.dp),
                        color = content
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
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
                        style = AppType.primaryActionLabel(),
                        maxLines = 1
                    )
                }
            }
        }

        // 尾段：展开一组相关动作
        Box {
            Surface(
                onClick = { menuOpen = true },
                enabled = enabled,
                shape = RoundedCornerShape(
                    topStart = trailingInner,
                    bottomStart = trailingInner,
                    topEnd = outerCorner,
                    bottomEnd = outerCorner
                ),
                color = trailingContainer,
                contentColor = content,
                modifier = Modifier.size(width = height, height = height)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(
                            if (menuOpen) R.string.home_split_more_expanded else R.string.home_split_more
                        ),
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                rotationZ = iconRotation
                            }
                    )
                }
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
                    text = stringResource(R.string.home_backfill_yesterday),
                    leadingIcon = Icons.Rounded.Edit,
                    enabled = true,
                    onClick = {
                        menuOpen = false
                        onBackfill()
                    }
                )
            }
        }
    }
}

@Composable
private fun ConfidenceRow(state: HomeUiState.Success) {
    // 样本不足的过滤已在 GetHomeDataUseCase 完成（confidence 为 null 即不展示）
    val confidence = state.confidence ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = stringResource(
                R.string.home_confidence_format,
                stringResource(confidence.displayNameRes()),
                state.confidenceSampleCount
            ),
            style = AppType.footnote(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TipCard(phase: CyclePhase, tip: String, onClick: () -> Unit) {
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
                    text = stringResource(R.string.home_today_tip),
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
    val container = MaterialTheme.colorScheme.secondaryContainer
    val content = MaterialTheme.colorScheme.onSecondaryContainer
    val accent = MaterialTheme.colorScheme.primary
    var showOverflowMenu by remember { mutableStateOf(false) }

    // 插画光晕：装饰性，受系统「减弱动效」控制（减弱时取静态相位）
    val reducedMotion = rememberReducedMotion()
    val haloPhase = if (reducedMotion) {
        0.35f
    } else {
        val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "emptyHalo")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(durationMillis = 1800),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "emptyHaloPhase"
        )
        animated
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        SkyBackdrop(
            skyHeight = CompactSkyHeight,
            dip = HorizonDip,
            container = container,
            glow = accent
        )
        Column(Modifier.fillMaxSize()) {
            // 天色区：与有数据页同一套 Header / 地平线 / 主按钮节奏
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CompactSkyHeight)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp)
            ) {
                HomeHeader(
                    today = today,
                    showOverflowMenu = showOverflowMenu,
                    onOverflowChange = { showOverflowMenu = it },
                    onSettingsClick = onSettingsClick,
                    modifier = Modifier
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        content.copy(alpha = 0.12f * (0.8f + 0.2f * haloPhase)),
                                        content.copy(alpha = 0f)
                                    )
                                )
                            )
                    )
                    PhaseBloomFlower(size = 140.dp)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.home_empty_eyebrow),
                    style = AppType.eyebrow(),
                    color = content,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_empty_title),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = content,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 340.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.home_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = content,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 320.dp)
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onStartClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = PillShape
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_empty_cta),
                        style = AppType.primaryActionLabel()
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            Spacer(Modifier.height(HorizonDip + 8.dp))

            // 纸面：记录后可获得什么（空态不放"接下来"占位，避免让人以为已有预测）
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalCutoutInsets()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_feature_preview_title),
                    style = AppType.sectionLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EmptyFeatureCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = stringResource(R.string.home_feature_prediction),
                        description = stringResource(R.string.home_feature_prediction_desc),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    EmptyFeatureCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = stringResource(R.string.home_feature_tips),
                        description = stringResource(R.string.home_feature_tips_desc),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                Spacer(Modifier.height(bottomInset + 24.dp))
            }
        }
    }
}

/** 空态"记录后可获得"卡片：与成功态卡片同族（24dp 超椭圆 + surfaceContainerLow + 图标瓷贴） */
@Composable
private fun EmptyFeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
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
            Spacer(Modifier.height(12.dp))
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // 与记录抽屉同一条规则（ui/components/AdaptiveSheet.kt）：手机横屏（矮窗）时
    // 面板不顶到屏幕边，顶部让出状态栏 + 8dp，上圆角与拖拽条完整可见；
    // 内容 inset 相应只保留底部导航条，避免顶端再被状态栏 inset 压一次。
    val topGap = sheetTopGap()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.padding(top = topGap),
        sheetState = sheetState,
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
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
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
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.set_close),
                        tint = MaterialTheme.colorScheme.onSurface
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
private fun ctaLabel(state: HomeUiState.Success): String = when {
    !state.hasCurrentCycle -> stringResource(R.string.home_start_period_cta)
    state.hasTodayRecord -> stringResource(R.string.home_edit_today_cta)
    else -> stringResource(R.string.home_record_today_cta)
}

private fun ctaIcon(state: HomeUiState.Success): ImageVector = when {
    !state.hasCurrentCycle -> Icons.Rounded.PlayArrow
    state.hasTodayRecord -> Icons.Rounded.Edit
    else -> Icons.Rounded.Add
}

@Composable
private fun phaseEyebrow(state: HomeUiState.Success): String = when {
    (state.overdueDays ?: 0) > 0 -> stringResource(R.string.home_ring_late_label)
    else -> stringResource(state.phase.displayNameRes())
}

/** 今日贴士：按阶段取 string-array，按一年中的第几天取一条（当天稳定、隔天换一条） */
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
    suggestEndPeriod: Boolean = false
): HomeUiState.Success {
    // 预览也走同一份 domain 相位窗口，避免预览示例和真实口径不一致
    val cycleLength = 28
    val periodLength = 5
    val lutealPhase = 14
    val window = phaseWindowForDay(cycleDay, cycleLength, periodLength, lutealPhase)
    return HomeUiState.Success(
        today = LocalDate.now(),
        cycleDay = cycleDay,
        daysUntilPeriod = daysUntilPeriod,
        phase = phase,
        hasCurrentCycle = hasCurrentCycle,
        cycleLength = cycleLength,
        periodLength = periodLength,
        phaseStartDay = window?.startDay ?: 1,
        phaseLength = window?.let { it.endDay - it.startDay + 1 } ?: cycleLength,
        lutealPhase = lutealPhase,
        ovulationDate = LocalDate.now().plusDays(19),
        overdueDays = overdueDays,
        hasTodayRecord = hasTodayRecord,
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
            state = previewState(cycleDay = 23, daysUntilPeriod = 6, phase = CyclePhase.LUTEAL),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onOpenCalendar = {},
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
                cycleDay = 2,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true
            ),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onOpenCalendar = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 平板双栏", widthDp = 1180, heightDp = 820)
@Composable
private fun HomePhaseSkyPreviewTablet() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkySuccessBody(
            state = previewState(cycleDay = 23, daysUntilPeriod = 6, phase = CyclePhase.LUTEAL),
            today = LocalDate.now(),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onOpenCalendar = {},
            onPhaseClick = {}
        )
    }
}
