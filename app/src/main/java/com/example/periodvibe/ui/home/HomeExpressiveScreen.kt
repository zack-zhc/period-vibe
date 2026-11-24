@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.EndPeriodDialog
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.LocalTopBarInset
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

// ============================================================================
// 首页 · Material 3 Expressive 版（旧 iOS 玻璃版 HomeScreen.kt 保留可回滚）
//
// 设计意图（先定信息，再定样式）：
//   用户在首页只问两件事——「我现在处在周期的哪儿」「今天该做什么」。
//   因此首屏只有一个高饱和焦点（相位着色的 Hero 卡：相位环 + 大号日数 + 动作），
//   其余内容（下次经期 / 预计排卵 / 今日贴士）保持平静，作为可扫读的支撑信息。
//
// 信息结构：
//   1. 顶栏 = LargeFlexibleTopAppBar：页名「今天」+「问候 · 日期 · 相位」副标题，滚动收起；
//      title 带 heading 语义（读屏可按标题跳转）。应用级与语境级动作收进 3 点菜单
//      （结束本次经期 / 设置）——菜单因此是"一组动作"，不再是单项菜单。
//   2. Hero = 相位色卡面（CardShape 34dp 连续圆角，底色取 PhaseData.heroContainer 令牌）：
//      可擦洗相位环 + 环心「相位 / 第 N 天 / 共 N 天」+ 唯一主操作。
//      相位色随相位（擦洗时随预览日）平滑换色：颜色在这里解释状态，而不是装饰。
//   3. 今日概览 = 两枚等宽统计瓦片（下次经期 / 预计排卵），大数字 + 单位 + 日期；
//      瓦片可点（打开日历），不再是"看着能点但没反应"的卡。
//   4. 今日贴士 = 一张可点卡片：相位图标 + 当日贴士 + chevron，
//      点开 M3 底部弹窗读阶段说明与更多贴士。
//   5. 空态 = primaryContainer 高饱和 Hero（绽放花插画 + 一句主标题 + 开始按钮）
//      + 两张功能预告卡；加载态用 M3 形变加载指示器；失败态给「重试」出口。
//
// 自适应：窗口宽 ≥840dp（M3 Expanded）双列（Hero 主栏 weight 1.3 / 概览与贴士副栏 1）；
//   Compact/Medium 单列限宽 640dp；矮窗（横屏等）压缩环形与顶栏。
//   断点按**窗口**宽度取（不是内容宽度）——导航轨在 600dp 就出现，内容宽会少掉 80dp，
//   用内容宽当断点会让 Medium 档永远拿不到双列。宽屏内容限宽 1080dp 居中。
//
// 无障碍：动作按钮 ≥52dp、图标钮 48dp、可点卡片 ≥72dp；相位着色文字用 ink 令牌
//   （tone 30/85，压在 heroContainer 上 6.7–7.1:1）；环合并成单个语义节点并提供
//   「上一天/下一天/回到今天」自定义动作（与擦洗手势等价）；环心文字在 fontScale ≥1.3
//   时移出环外（改布局，不钳字号）；装饰图标 contentDescription=null；
//   常驻脉冲动效受系统「减弱动效」控制，且滚出视口即停。
// ============================================================================

/** 窄窗内容限宽：行长可读，留白即层级 */
private val CompactContentMaxWidth = 640.dp

/** 宽窗内容限宽：双列也不把正文拉成超长行 */
private val WideContentMaxWidth = 1080.dp

/** 双列断点：M3 Expanded（窗口宽 ≥840dp）。按窗口宽取，不用内容宽 */
private const val TwoColumnBreakpointDp = 840

/** Compact 宽度上限（窗口宽 <600dp）：左右 20dp 还是 24dp 的分界 */
private const val CompactWidthBreakpointDp = 600

/** 环心文字移出环外的字号阈值：再大环心装不下，改布局而不是钳字号 */
private const val RingTextStackFontScale = 1.3f

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun HomeExpressiveScreen(
    // 顶栏 3 点菜单里的「设置」：设置作为子页面压栈（返回即回首页）
    onSettingsClick: () -> Unit,
    /** 统计瓦片 → 日历：日期类数据点开就能看上下文，瓦片因此不是"看着能点"的假象 */
    onOpenCalendar: () -> Unit,
    /** 首页条目当前是否在最上层：离开时收起临时浮层（溢出菜单） */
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

    // 离开首页（切 tab / 进二级页）时收起菜单，避免带着展开态回到别的页面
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

    // 成功反馈：保存 / 开始新经期 / 结束经期各一条短 Snackbar（不挡操作、不要求确认）
    val messageRes by viewModel.messageRes.collectAsStateWithLifecycle()
    val successText = messageRes?.let { stringResource(it) }
    LaunchedEffect(successText) {
        if (successText != null) {
            snackbarHostState.showSnackbar(successText, duration = SnackbarDuration.Short)
            viewModel.consumeMessage()
        }
    }

    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    val topAppBarState = rememberTopAppBarState()
    // 矮窗用单行顶栏 + pinned：单行栏配 exitUntilCollapsed 会整条滚出视口，
    // 横屏时就完全没有页名了（大标题栏则收敛到 64dp，可以滚走）
    val scrollBehavior = if (compactHeight) {
        TopAppBarDefaults.pinnedScrollBehavior(topAppBarState)
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    }

    val successState = homeData as? HomeUiState.Success
    // 时钟：问候与日期每 30 秒对齐一次（跨时段 / 跨零点不留在旧值，不再用组合期一次性快照）
    val now = rememberCurrentDateTime()
    // 顶栏 title 恒为页名（不再在加载时显示应用名、有数据时跳成问候语）
    val titleText = stringResource(R.string.home_page_title)
    val subtitleText = when (val state = homeData) {
        is HomeUiState.Success -> {
            val locale = LocalConfiguration.current.locales[0]
            val dateText = remember(now.toLocalDate(), locale) {
                now.toLocalDate().format(AppDateFormats.monthDayWeekdayFormatter(locale))
            }
            stringResource(homeGreetingRes(now.toLocalTime())) + " · " + dateText + " · " +
                stringResource(state.phase.displayNameRes())
        }

        is HomeUiState.NoData -> stringResource(R.string.home_welcome_subtitle)
        is HomeUiState.Error -> stringResource(R.string.home_error_message)
        HomeUiState.Loading -> stringResource(R.string.home_loading)
    }

    // 底部让位：有悬浮底栏时它的占位已含导航条；无底栏（宽屏顶栏档）时补手势条 inset
    val bottomBarInset = LocalBottomBarInset.current
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = if (bottomBarInset > 0.dp) bottomBarInset else navBarInset

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        // inset 由顶栏、滚动体与 Snackbar 各自消费，这里不再裁视口
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomInset)
            )
        },
        topBar = {
            val extraTop = homeTopBarExtraTop()
            val appBarColors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            val actions: @Composable RowScope.() -> Unit = {
                HomeOverflowMenu(
                    expanded = showOverflowMenu,
                    onExpandedChange = { showOverflowMenu = it },
                    onSettingsClick = onSettingsClick
                )
            }
            // title 是页名，带 heading 语义：读屏可按标题跳转，也不再随状态换词
            val title: @Composable () -> Unit = {
                Text(
                    text = titleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
            }
            if (compactHeight) {
                // 矮窗：单行顶栏，大标题栏会把正文挤到导航条下面
                TopAppBar(
                    title = title,
                    actions = actions,
                    colors = appBarColors,
                    scrollBehavior = scrollBehavior,
                    modifier = Modifier.padding(top = extraTop)
                )
            } else {
                LargeFlexibleTopAppBar(
                    // 标题/副标题不写死字号：大标题栏自己按展开/收起插值文本样式
                    title = title,
                    subtitle = {
                        Text(
                            text = subtitleText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = actions,
                    colors = appBarColors,
                    scrollBehavior = scrollBehavior,
                    modifier = Modifier.padding(top = extraTop)
                )
            }
        }
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        when (val state = homeData) {
            is HomeUiState.Loading -> HomeLoading(
                topInset = topInset,
                bottomInset = bottomInset,
                modifier = Modifier.fillMaxSize()
            )

            is HomeUiState.Error -> HomeErrorBody(
                message = stringResource(state.messageRes),
                topInset = topInset,
                bottomInset = bottomInset,
                onRetry = { viewModel.refresh() },
                onOpenCalendar = onOpenCalendar,
                modifier = Modifier.fillMaxSize()
            )

            is HomeUiState.NoData -> HomeEmptyBody(
                topInset = topInset,
                bottomInset = bottomInset,
                scrollState = scrollState,
                onStartClick = { viewModel.showNewCycleSheet() }
            )

            is HomeUiState.Success -> HomeDataBody(
                state = state,
                topInset = topInset,
                bottomInset = bottomInset,
                scrollState = scrollState,
                today = now.toLocalDate(),
                isSaving = isSaving,
                onRecordClick = { viewModel.showRecordSheet() },
                onStartCycleClick = { viewModel.showNewCycleSheet() },
                onEndCycleClick = { viewModel.showEndCycleDialog() },
                onOpenCalendar = onOpenCalendar,
                onPhaseClick = { showPhaseDetail = true }
            )
        }
    }

    // ---------------- 记录 / 新周期弹窗（M3 Expressive 底部弹窗） ----------------
    if (showRecordSheet || showNewCycleSheet) {
        RecordSheetM3(
            initialDate = selectedDate,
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

    // ---------------- 阶段详情：M3 底部弹窗 ----------------
    if (showPhaseDetail && successState != null) {
        val cycleDay = successState.cycleDay
        val phaseDayIndex = remember(cycleDay, successState.cycleLength, successState.periodLength) {
            buildPhaseSegments(successState.cycleLength, successState.periodLength)
                .firstOrNull { cycleDay in it.startDay..it.endDay }
                ?.let { cycleDay - it.startDay + 1 } ?: cycleDay
        }
        PhaseDetailSheet(
            phase = successState.phase,
            phaseDayIndex = phaseDayIndex,
            cycleLength = successState.cycleLength,
            onDismiss = { showPhaseDetail = false }
        )
    }
}

// ----------------------------------------------------------------------------
// 顶栏溢出菜单：只放「设置」。
//
// 这是**有意的产品决定**：首页当前只有一个应用级动作，按 M3 的"菜单承载一组动作"
// 严格说单项菜单不最优（多一次点击）；但顶栏形态需要与日历页、分析页保持一致
// （那里也是 3 点菜单），所以保留菜单、只收敛选项。
// 「结束本次经期」不在这里——它是内容区动作，住在 Hero 卡底（见 CycleHeroCard）。
// 将来若出现第二个应用级动作（如"关于/帮助"），直接加进这个菜单即可。
// ----------------------------------------------------------------------------
@Composable
private fun HomeOverflowMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit
) {
    Box {
        IconButton(onClick = { onExpandedChange(true) }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.home_more),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        AppMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            AppMenuItem(
                text = stringResource(R.string.set_title),
                leadingIcon = Icons.Rounded.Settings,
                onClick = {
                    onExpandedChange(false)
                    onSettingsClick()
                }
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 有数据：Hero + 今日概览 + 今日贴士
// ----------------------------------------------------------------------------
@Composable
private fun HomeDataBody(
    state: HomeUiState.Success,
    topInset: Dp,
    bottomInset: Dp,
    scrollState: ScrollState,
    today: LocalDate,
    isSaving: Boolean,
    onRecordClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onOpenCalendar: () -> Unit,
    onPhaseClick: () -> Unit
) {
    // 相位环擦洗（仅当前周期存在时可擦洗；预测模式退回静态环）
    val scrubState = rememberCycleRingScrubState(
        todayDay = state.cycleDay,
        cycleLength = state.cycleLength,
        enabled = state.hasCurrentCycle
    )
    val displayDay = scrubState?.previewDay ?: state.cycleDay
    val previewing = scrubState?.isPreviewing == true
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520

    // 断点按**窗口**宽取（不是内容宽）：导航轨在 600dp 就出现，内容宽会少 80dp，
    // 用内容宽当断点会让 Medium 档永远落单列。
    val windowWidthDp = LocalConfiguration.current.screenWidthDp
    val usesTwoColumns = windowWidthDp >= TwoColumnBreakpointDp
    val compactWidth = windowWidthDp < CompactWidthBreakpointDp
    val horizontalPadding = if (compactWidth) 20.dp else 24.dp
    val contentMaxWidth = if (usesTwoColumns) WideContentMaxWidth else CompactContentMaxWidth

    // 大字：环是固定直径的图形，字号放大到 1.3× 以上时把环心文字移到环下（改布局，不钳字号）
    val ringTextInline = LocalDensity.current.fontScale < RingTextStackFontScale

    // 标记脉冲只在 Hero 还在视口内、且系统未要求减弱动效时运行
    val reducedMotion = rememberReducedMotion()
    val windowHeightPx = with(LocalDensity.current) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }
    var heroOnScreen by remember { mutableStateOf(true) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // 横向挖孔在滚动体消费：内容让开，顶栏材质自己处理
                .horizontalCutoutInsets()
                .verticalScroll(scrollState)
                .padding(top = topInset, bottom = bottomInset + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
            ) {
                if (usesTwoColumns) {
                    // 双列：Hero 占主栏（1.3），概览与贴士占副栏（1）。
                    // 非等分是因为右栏内容天然比 Hero 矮，等分会在右下留一块空白。
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        CycleHeroCard(
                            state = state,
                            displayDay = displayDay,
                            previewing = previewing,
                            scrubState = scrubState,
                            ringSize = when {
                                !ringTextInline -> if (compactHeight) 150.dp else 176.dp
                                compactHeight -> 180.dp
                                else -> 248.dp
                            },
                            ringTextInline = ringTextInline,
                            isSaving = isSaving,
                            markerAnimated = heroOnScreen && !reducedMotion,
                            onRecordClick = onRecordClick,
                            onStartCycleClick = onStartCycleClick,
                            onEndCycleClick = onEndCycleClick,
                            modifier = Modifier
                                .weight(1.3f)
                                .onGloballyPositioned { coords ->
                                    val bounds = coords.boundsInWindow()
                                    heroOnScreen = bounds.bottom > 0f && bounds.top < windowHeightPx
                                }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            if (state.suggestEndPeriod) {
                                EndPeriodPromptCard(
                                    dayCount = state.cycleDay,
                                    onClick = onEndCycleClick
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                            GlanceSection(
                                daysUntilPeriod = state.daysUntilPeriod,
                                overdueDays = state.overdueDays,
                                ovulationDate = state.ovulationDate,
                                confidence = state.confidence,
                                confidenceSampleCount = state.confidenceSampleCount,
                                today = today,
                                onOpenCalendar = onOpenCalendar
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            PhaseTipCard(
                                phase = state.phase,
                                onOpenPhase = onPhaseClick
                            )
                        }
                    }
                } else {
                    CycleHeroCard(
                        state = state,
                        displayDay = displayDay,
                        previewing = previewing,
                        scrubState = scrubState,
                        ringSize = when {
                            !ringTextInline -> 150.dp
                            compactHeight -> 172.dp
                            else -> 236.dp
                        },
                        ringTextInline = ringTextInline,
                        isSaving = isSaving,
                        markerAnimated = heroOnScreen && !reducedMotion,
                        onRecordClick = onRecordClick,
                        onStartCycleClick = onStartCycleClick,
                        onEndCycleClick = onEndCycleClick,
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val bounds = coords.boundsInWindow()
                            heroOnScreen = bounds.bottom > 0f && bounds.top < windowHeightPx
                        }
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    if (state.suggestEndPeriod) {
                        EndPeriodPromptCard(
                            dayCount = state.cycleDay,
                            onClick = onEndCycleClick
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    GlanceSection(
                        daysUntilPeriod = state.daysUntilPeriod,
                        overdueDays = state.overdueDays,
                        ovulationDate = state.ovulationDate,
                        confidence = state.confidence,
                        confidenceSampleCount = state.confidenceSampleCount,
                        today = today,
                        onOpenCalendar = onOpenCalendar
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    PhaseTipCard(
                        phase = state.phase,
                        onOpenPhase = onPhaseClick
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

// ----------------------------------------------------------------------------
// Hero：相位令牌卡 + 可擦洗相位环 + 唯一主操作
//
// 与上一版的三点差异：
// 1. 卡面与 ink 取 PhaseData.heroContainer / ink 令牌，屏幕层不再 compositeOver；
// 2. 「结束经期」移出 Hero（进顶栏菜单），动作槽只留一个视觉主导动作；
// 3. 大字时环心文字移到环下（改布局不钳字号），环合并成单个语义节点 + 步进动作。
// ----------------------------------------------------------------------------
@Composable
private fun CycleHeroCard(
    state: HomeUiState.Success,
    displayDay: Int,
    previewing: Boolean,
    scrubState: CycleRingScrubState?,
    ringSize: Dp,
    ringTextInline: Boolean,
    isSaving: Boolean,
    markerAnimated: Boolean,
    onRecordClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cycleDay = state.cycleDay
    val cycleLength = state.cycleLength
    val periodLength = state.periodLength
    val phase = state.phase
    val hasCurrentCycle = state.hasCurrentCycle
    val daysUntilPeriod = state.daysUntilPeriod
    val overdueDays = state.overdueDays?.takeIf { it > 0 }

    // 强调相位：擦洗时取预览日所属弧段，平时取当前相位
    val accentPhase = if (scrubState != null) {
        phaseForDay(displayDay, cycleLength, periodLength)
    } else {
        emphasisPhaseFor(cycleDay, cycleLength, periodLength, phase)
    }
    val accentInfo = phaseData(accentPhase)

    // 颜色与动效都走主题令牌：颜色 change 用 effects spec（非空间），
    // 入场缩放用 spatial spec —— 不再写死 tween(320) / spring(...)。
    val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    val container by animateColorAsState(
        targetValue = accentInfo.heroContainer,
        animationSpec = colorSpec,
        label = "heroContainer"
    )
    val ink by animateColorAsState(
        targetValue = accentInfo.ink,
        animationSpec = colorSpec,
        label = "heroInk"
    )

    // 入场：淡入 + 轻微缩放。用 rememberSaveable：NavDisplay 切走会销毁组合，
    // 用 remember 的话每次切回首页都重播一遍入场。
    var entered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val entryAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = effectsSpec,
        label = "heroAlpha"
    )
    val entryScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.96f,
        animationSpec = spatialSpec,
        label = "heroScale"
    )

    // 环心大数字：settle 日变化时弹性回位（拖拽途中不反复重启动画）
    val numberScale = remember { Animatable(1f) }
    val scrubbing = scrubState?.isScrubbing == true
    val settledDay = if (scrubbing) null else displayDay
    LaunchedEffect(settledDay) {
        if (settledDay != null) {
            numberScale.snapTo(1.06f)
            numberScale.animateTo(targetValue = 1f, animationSpec = spatialSpec)
        }
    }

    // 环心数字字号随环径收缩（矮窗 / 窄屏不顶出色带）
    val numberSize = (ringSize.value * 0.27f).coerceIn(34f, 62f).sp
    val phaseName = stringResource(accentPhase.displayNameRes())

    // 环的读屏描述：一句话说全（子节点文字被 clearAndSetSemantics 清掉，不会重复朗读）
    val ringDescription = when {
        previewing -> stringResource(R.string.home_a11y_ring_preview, displayDay, phaseName)
        hasCurrentCycle -> stringResource(R.string.home_a11y_ring_day, displayDay, phaseName, cycleLength)
        overdueDays != null -> stringResource(R.string.home_a11y_ring_late, overdueDays, phaseName)
        daysUntilPeriod > 0 -> stringResource(R.string.home_a11y_ring_countdown, daysUntilPeriod, phaseName)
        else -> stringResource(R.string.home_a11y_ring_today, phaseName)
    }
    // 擦洗手势的等价路径：步进与回到今天挂成自定义动作（TalkBack / 键盘可用）
    val ringActions = if (scrubState != null) {
        val nextLabel = stringResource(R.string.home_a11y_next_day)
        val prevLabel = stringResource(R.string.home_a11y_prev_day)
        val todayLabel = stringResource(R.string.home_back_to_today)
        listOf(
            CustomAccessibilityAction(nextLabel) { scrubState.step(1); true },
            CustomAccessibilityAction(prevLabel) { scrubState.step(-1); true },
            CustomAccessibilityAction(todayLabel) { scrubState.backToToday(); true }
        )
    } else {
        emptyList()
    }

    val ringContent: @Composable () -> Unit = {
        when {
            hasCurrentCycle -> RingCenterContent(
                icon = accentInfo.icon,
                label = phaseName,
                numberSize = numberSize,
                big = ringBigDayLine(
                    prefix = stringResource(R.string.home_ring_day_prefix_short),
                    number = "$displayDay",
                    suffix = stringResource(R.string.home_ring_day_suffix_short),
                    numberColor = ink
                ),
                sub = if (previewing) {
                    stringResource(R.string.home_expressive_preview)
                } else {
                    stringResource(R.string.home_ring_day_sub, cycleLength)
                },
                subHighlighted = previewing,
                accent = ink,
                scale = numberScale.value,
                capFontScale = ringTextInline
            )

            // 推迟：与「今日概览」的结论必须一致（此前环心说"今天"、瓦片说"已推迟"）
            overdueDays != null -> RingCenterContent(
                icon = Icons.Rounded.WaterDrop,
                label = stringResource(R.string.home_ring_late_label),
                numberSize = numberSize,
                big = ringBigDayLine(
                    prefix = stringResource(R.string.home_ring_day_prefix_short),
                    number = "$overdueDays",
                    suffix = stringResource(R.string.home_ring_day_suffix_short),
                    numberColor = ink
                ),
                sub = stringResource(R.string.home_ring_late_sub),
                subHighlighted = true,
                accent = ink,
                scale = numberScale.value,
                capFontScale = ringTextInline
            )

            daysUntilPeriod > 0 -> RingCenterContent(
                icon = Icons.Rounded.WaterDrop,
                label = stringResource(R.string.home_ring_left_prefix),
                numberSize = numberSize,
                big = ringBigDayLine(
                    prefix = stringResource(R.string.home_ring_left_prefix_short),
                    number = "$daysUntilPeriod",
                    suffix = stringResource(R.string.home_ring_left_suffix_short),
                    numberColor = ink
                ),
                sub = stringResource(R.string.home_ring_left_sub),
                subHighlighted = false,
                accent = ink,
                scale = numberScale.value,
                capFontScale = ringTextInline
            )

            else -> RingCenterContent(
                icon = Icons.Rounded.WaterDrop,
                label = stringResource(R.string.home_ring_today_label),
                numberSize = numberSize,
                big = ringBigDayLine(
                    prefix = "",
                    number = stringResource(R.string.home_ring_today),
                    suffix = "",
                    numberColor = ink
                ),
                sub = null,
                subHighlighted = false,
                accent = ink,
                scale = numberScale.value,
                capFontScale = ringTextInline
            )
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = entryScale
                scaleY = entryScale
                alpha = entryAlpha
            },
        shape = CardShape,
        color = container,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CyclePhaseWheel(
                cycleDay = cycleDay,
                cycleLength = cycleLength,
                periodLength = periodLength,
                currentPhase = phase,
                containerColor = container,
                size = ringSize,
                strokeWidth = if (ringSize < 200.dp) 12.dp else 15.dp,
                scrubState = scrubState,
                contentDescription = ringDescription,
                accessibilityActions = ringActions,
                animateMarker = markerAnimated
            ) {
                if (ringTextInline) ringContent()
            }

            // 大字：文字移到环下，按系统字号自由放大（不再钳在 1.3×）
            if (!ringTextInline) {
                Spacer(modifier = Modifier.height(12.dp))
                ringContent()
            }

            // 动作槽：固定最小高度，擦洗进出时卡片高度不变
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    previewing && scrubState != null -> FilledTonalButton(
                        onClick = { scrubState.backToToday() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = CircleShape
                    ) {
                        Text(
                            text = stringResource(R.string.home_back_to_today),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    hasCurrentCycle -> RecordTodayButton(
                        hasTodayRecord = state.hasTodayRecord,
                        enabled = !isSaving,
                        onClick = onRecordClick,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 预测模式：主操作是开始新经期
                    else -> Button(
                        onClick = onStartCycleClick,
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_period_started),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // 卡底次要动作：结束本次经期。
            // 它属于"经期进行中"这几天的主任务之一，所以必须能看见（不能只藏在 overflow 里）；
            // 但它是改变数据的动作，故降到 TextButton、与主操作纵向分离，不与主按钮争焦点。
            // 擦洗预览时先收起：此时唯一的偏离出口是「回到今天」。
            if (hasCurrentCycle && !previewing) {
                TextButton(
                    onClick = onEndCycleClick,
                    enabled = !isSaving,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_end_cycle_cta),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordTodayButton(
    hasTodayRecord: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = if (hasTodayRecord) Icons.Rounded.Edit else Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(
                if (hasTodayRecord) R.string.cal_edit_record
                else R.string.cal_record_today
            ),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

// 环心三段式文案：相位（图标 + 名称）/ 大号数字 / 次级说明。
//
// capFontScale = true 时局部钳制 fontScale：这是**环内**布局的兜底（环是固定直径的图形）。
// 真正的大字方案是环外排版——fontScale ≥ 1.3 时调用方传 false 并把这段文字放到环下方，
// 那时字号按系统偏好自由放大。
@Composable
private fun RingCenterContent(
    icon: ImageVector,
    label: String,
    big: AnnotatedString,
    sub: String?,
    subHighlighted: Boolean,
    accent: Color,
    scale: Float,
    capFontScale: Boolean,
    numberSize: TextUnit = 56.sp
) {
    val density = LocalDensity.current
    val content: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = AppType.ringPhaseLabel(),
                    color = accent
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = big,
                style = AppType.ringNumber(numberSize),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
            )
            if (sub != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = sub,
                    style = AppType.ringCaption(),
                    color = if (subHighlighted) {
                        accent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
    if (capFontScale) {
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = density.density,
                fontScale = density.fontScale.coerceAtMost(RingTextStackFontScale)
            )
        ) { content() }
    } else {
        content()
    }
}

// 「第 X 天」三段式：前缀/后缀小号半粗，数字特粗放大并取相位强调色
private fun ringBigDayLine(
    prefix: String,
    number: String,
    suffix: String,
    numberColor: Color
): AnnotatedString = buildAnnotatedString {
    withStyle(
        SpanStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp
        )
    ) { append(prefix) }
    withStyle(
        SpanStyle(
            fontWeight = FontWeight.Bold,
            color = numberColor
        )
    ) { append(number) }
    withStyle(
        SpanStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp
        )
    ) { append(suffix) }
}

// ----------------------------------------------------------------------------
// 经期过长提示：超过"预测经期长度 + 2 天"时问一句"是否已经结束"
// （点开结束经期对话框，可补一个结束日——避免用户随手点结束、结果把整月补成经期）
// ----------------------------------------------------------------------------
@Composable
private fun EndPeriodPromptCard(
    dayCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = MaterialTheme.colorScheme.tertiaryContainer
    val content = MaterialTheme.colorScheme.onTertiaryContainer
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ListCardShape,
        color = container,
        contentColor = content
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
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

/**
 * 下次经期的三种读数。**状态自己决定 value / unit / supporting**，屏幕层不再无条件拼「天」——
 * 旧写法把「今天」+「天」拼成「今天 天」，把「推迟 3 天」拼成「3 天 + 已推迟」（会被读成"还有 3 天"）。
 */
private sealed interface PeriodCountdown {
    data class In(val days: Int, val date: String) : PeriodCountdown
    data object Today : PeriodCountdown
    data class Late(val days: Int) : PeriodCountdown
}

@Composable
private fun GlanceSection(
    daysUntilPeriod: Int,
    overdueDays: Int?,
    ovulationDate: LocalDate?,
    confidence: Prediction.ConfidenceLevel?,
    confidenceSampleCount: Int,
    today: LocalDate,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val periodPhase = phaseData(CyclePhase.MENSTRATION)
    val ovulationPhase = phaseData(CyclePhase.OVULATION)

    val overdue = overdueDays?.takeIf { it > 0 }
    // 下次经期：优先推迟（error 色 + 「已推迟」文字双通道），其次今天，再次倒计时
    val countdown: PeriodCountdown = when {
        overdue != null -> PeriodCountdown.Late(overdue)
        daysUntilPeriod <= 0 -> PeriodCountdown.Today
        else -> PeriodCountdown.In(
            days = daysUntilPeriod,
            date = remember(daysUntilPeriod, today, dateFormatter) {
                today.plusDays(daysUntilPeriod.toLong()).format(dateFormatter)
            }
        )
    }
    val periodValue: String
    val periodUnit: String?
    val periodSupporting: String
    val periodValueColor: Color
    when (countdown) {
        is PeriodCountdown.In -> {
            periodValue = "${countdown.days}"
            periodUnit = stringResource(R.string.home_expressive_days_unit)
            periodSupporting = countdown.date
            periodValueColor = MaterialTheme.colorScheme.onSurface
        }

        PeriodCountdown.Today -> {
            periodValue = stringResource(R.string.home_ring_today)
            // 今天没有"天数"可加：unit 必须为空，否则渲染成「今天 天」
            periodUnit = null
            periodSupporting = stringResource(R.string.home_next_period_today)
            periodValueColor = MaterialTheme.colorScheme.onSurface
        }

        is PeriodCountdown.Late -> {
            periodValue = "${countdown.days}"
            periodUnit = stringResource(R.string.home_expressive_days_unit)
            periodSupporting = stringResource(R.string.home_expressive_late)
            periodValueColor = MaterialTheme.colorScheme.error
        }
    }

    // 预计排卵：日期 + 距今天数（已过/未估算时只给能确定的那一部分）
    val ovulationDays = ovulationDate?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val ovulationValue = ovulationDate?.format(dateFormatter)
    val ovulationSupporting = when {
        ovulationDate == null -> stringResource(R.string.home_expressive_not_yet)
        ovulationDays != null && ovulationDays >= 0 -> stringResource(R.string.home_days_later, ovulationDays)
        else -> stringResource(R.string.home_expressive_passed)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(text = stringResource(R.string.home_expressive_glance))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatTile(
                label = stringResource(R.string.home_next_period),
                value = periodValue,
                unit = periodUnit,
                supporting = periodSupporting,
                valueColor = periodValueColor,
                // 推迟态：说明文字也走 error，且颜色来自同一个语义判断（不再靠颜色相等反推）
                supportingColor = if (countdown is PeriodCountdown.Late) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                icon = Icons.Rounded.WaterDrop,
                iconTint = periodPhase.accentText,
                iconContainer = periodPhase.container,
                onClick = onOpenCalendar,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            StatTile(
                label = stringResource(R.string.home_expressive_ovulation),
                value = ovulationValue ?: "—",
                unit = null,
                supporting = ovulationSupporting,
                icon = PhaseIcons.Ovulation,
                iconTint = ovulationPhase.accentText,
                iconContainer = ovulationPhase.container,
                valueSize = 26.sp,
                onClick = onOpenCalendar,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
        // 预测可信度：样本足够（≥2 个周期长度）才展示，避免"0 个周期也显示可信度中"
        if (confidence != null && confidenceSampleCount >= 2) {
            Row(
                modifier = Modifier.padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        confidenceSampleCount
                    ),
                    style = AppType.footnote(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    unit: String?,
    supporting: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    supportingColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueSize: TextUnit = 30.sp
) {
    val containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    val contentColor = MaterialTheme.colorScheme.onSurface
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = label,
                style = AppType.statLabel(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = AppType.statValue(valueSize),
                    color = valueColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 3.dp, bottom = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = supporting,
                style = AppType.supporting(),
                color = supportingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (onClick != null) {
        // 有动作就用可点 Surface：M3 会合并子级语义并给 role=Button，
        // 不再出现"卡片外观但点了没反应"
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = ListCardShape,
            color = containerColor,
            contentColor = contentColor
        ) { content() }
    } else {
        Surface(
            modifier = modifier,
            shape = ListCardShape,
            color = containerColor,
            contentColor = contentColor
        ) { content() }
    }
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = AppType.sectionLabel(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

// ----------------------------------------------------------------------------
// 今日贴士：相位图标 + 贴士正文 + chevron（整卡一个可点目标，点开阶段详情）
// ----------------------------------------------------------------------------
@Composable
private fun PhaseTipCard(
    phase: CyclePhase,
    onOpenPhase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val info = phaseData(phase)
    val tips = stringArrayResource(getTodayTipResArray(phase))
    // 按一年中的第几天取一条：当天稳定，隔天换一条（与旧版「今日贴士」同源数据）
    val tip = remember(phase, tips.size) {
        if (tips.isEmpty()) null else tips[LocalDate.now().dayOfYear % tips.size]
    }

    Surface(
        onClick = onOpenPhase,
        modifier = modifier.fillMaxWidth(),
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(info.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = info.icon,
                    contentDescription = null,
                    tint = info.accentText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_today_tip),
                    style = AppType.statLabel(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tip != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tip,
                        style = AppType.cardBody(),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 空态：primaryContainer 高饱和 Hero（绽放花 + 主标题 + 开始 CTA）+ 功能预告
// ----------------------------------------------------------------------------
@Composable
private fun HomeEmptyBody(
    topInset: Dp,
    bottomInset: Dp,
    scrollState: ScrollState,
    onStartClick: () -> Unit
) {
    val windowWidthDp = LocalConfiguration.current.screenWidthDp
    val usesTwoColumns = windowWidthDp >= TwoColumnBreakpointDp
    val compactWidth = windowWidthDp < CompactWidthBreakpointDp
    val horizontalPadding = if (compactWidth) 20.dp else 24.dp
    val contentMaxWidth = if (usesTwoColumns) WideContentMaxWidth else CompactContentMaxWidth

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .horizontalCutoutInsets()
                .verticalScroll(scrollState)
                .padding(top = topInset, bottom = bottomInset + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
            ) {
                if (usesTwoColumns) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        EmptyBloomHero(
                            onStartClick = onStartClick,
                            modifier = Modifier.weight(1.3f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            FeaturePreviewSection()
                        }
                    }
                } else {
                    EmptyBloomHero(onStartClick = onStartClick)
                    Spacer(modifier = Modifier.height(32.dp))
                    FeaturePreviewSection()
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun EmptyBloomHero(
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 入场：淡入 + 轻微缩放（与有数据页 Hero 同一节奏），同样只在首次进入时播一次
    var entered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = effectsSpec,
        label = "emptyAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.96f,
        animationSpec = spatialSpec,
        label = "emptyScale"
    )

    // 插画外呼吸光环：系统要求减弱动效时改为静态（不调时长，直接停）
    val reducedMotion = rememberReducedMotion()
    val haloColor = MaterialTheme.colorScheme.onPrimaryContainer
    val haloPhase: Float = if (reducedMotion) {
        0.35f
    } else {
        val haloTransition = rememberInfiniteTransition(label = "emptyHalo")
        val animated by haloTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "emptyHaloPhase"
        )
        animated
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            },
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(172.dp)
                    .drawBehind {
                        val baseRadius = size.minDimension / 2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    haloColor.copy(alpha = 0.10f * (0.8f + 0.2f * haloPhase)),
                                    haloColor.copy(alpha = 0f)
                                ),
                                center = center,
                                radius = baseRadius
                            ),
                            radius = baseRadius * (1f + 0.08f * haloPhase),
                            center = center
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                PhaseBloomFlower(size = 148.dp)
            }
            Text(
                text = stringResource(R.string.home_empty_title),
                style = AppType.emptyTitle(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 20.dp)
            )
            Text(
                text = stringResource(R.string.home_empty_message),
                style = AppType.emptyBody(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 320.dp)
            )
            Button(
                onClick = onStartClick,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .widthIn(min = 200.dp)
                    .heightIn(min = 52.dp),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.cal_start_cycle),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun FeaturePreviewSection(modifier: Modifier = Modifier) {
    val primaryIcon = MaterialTheme.colorScheme.primary
    val tipsPhase = phaseData(CyclePhase.OVULATION)
    val tipsAccent = tipsPhase.accent
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(text = stringResource(R.string.home_feature_preview_title))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                icon = Icons.Rounded.CalendarMonth,
                iconTint = primaryIcon,
                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                title = stringResource(R.string.home_feature_prediction),
                description = stringResource(R.string.home_feature_prediction_desc),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            FeatureCard(
                icon = Icons.Rounded.AutoAwesome,
                iconTint = tipsAccent,
                iconContainer = tipsPhase.container,
                title = stringResource(R.string.home_feature_tips),
                description = stringResource(R.string.home_feature_tips_desc),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun FeatureCard(
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = AppType.cardTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = AppType.supporting(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 加载态：M3 形变加载指示器
// ----------------------------------------------------------------------------
@Composable
private fun HomeLoading(
    topInset: Dp,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .padding(top = topInset, bottom = bottomInset),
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

// ----------------------------------------------------------------------------
// 错误态：一句原因 + 重试 + 备用出口
//
// 旧实现没有 Error 分支：读不到数据就永远停在加载中，用户没有恢复路径。
// 这里给"重试"（主操作）与"打开日历"（备用出口：周期数据看得到部分历史）。
// ----------------------------------------------------------------------------
@Composable
private fun HomeErrorBody(
    message: String,
    topInset: Dp,
    bottomInset: Dp,
    onRetry: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .padding(top = topInset, bottom = bottomInset)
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
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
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

// ----------------------------------------------------------------------------
// 阶段详情：M3 底部弹窗（说明 + 今日贴士）。
// 关闭交给拖动条 / 遮罩 / 返回键 + 右上 ✕（与记录抽屉一致），不再额外放一个底部按钮。
// ----------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhaseDetailSheet(
    phase: CyclePhase,
    phaseDayIndex: Int,
    cycleLength: Int,
    onDismiss: () -> Unit
) {
    val info = phaseData(phase)
    val tips = stringArrayResource(getTodayTipResArray(phase))
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                                cycleLength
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

// ----------------------------------------------------------------------------
// M3 确认弹窗（开始新周期）
// ----------------------------------------------------------------------------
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

// ----------------------------------------------------------------------------
// 文案映射与顶栏让位
// ----------------------------------------------------------------------------

/** 时钟：每 30 秒对齐一次系统时间，供顶栏问候与日期使用（跨零点自动换日） */
@Composable
private fun rememberCurrentDateTime(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = LocalDateTime.now()
        }
    }
    return now
}

private fun homeGreetingRes(time: LocalTime): Int {
    val hour = time.hour
    return when (hour) {
        in 5..11 -> R.string.home_greeting_morning
        in 12..17 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
}

private fun expressivePhaseDescriptionRes(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRATION -> R.string.phase_desc_menstruation
    CyclePhase.FOLLICULAR -> R.string.phase_desc_follicular
    CyclePhase.OVULATION -> R.string.phase_desc_ovulation
    CyclePhase.FERTILE -> R.string.phase_desc_fertile
    CyclePhase.LUTEAL -> R.string.phase_desc_luteal
    CyclePhase.SAFE -> R.string.phase_desc_safe
}

/**
 * 顶部 chrome 占位：宽屏已改为左侧导航轨，顶部不再有悬浮胶囊（恒为 0）。
 * 仍读 [LocalTopBarInset]，将来若恢复顶部 chrome 不必再改各页。
 */
@Composable
private fun homeTopBarExtraTop(): Dp = LocalTopBarInset.current

// ============================================================================
// 预览
// ============================================================================

private fun previewSuccess(
    cycleDay: Int,
    daysUntilPeriod: Int,
    phase: CyclePhase,
    hasTodayRecord: Boolean = false,
    overdueDays: Int? = null,
    suggestEndPeriod: Boolean = false,
    hasCurrentCycle: Boolean = true
) = HomeUiState.Success(
    cycleDay = cycleDay,
    daysUntilPeriod = daysUntilPeriod,
    phase = phase,
    totalCycles = 8,
    hasData = true,
    hasCurrentCycle = hasCurrentCycle,
    cycleLength = 28,
    periodLength = 5,
    daysUntilNextPhase = 3,
    nextPhase = CyclePhase.OVULATION,
    ovulationDate = LocalDate.now().plusDays(9),
    overdueDays = overdueDays,
    hasTodayRecord = hasTodayRecord,
    confidence = Prediction.ConfidenceLevel.MEDIUM,
    confidenceSampleCount = 8,
    suggestEndPeriod = suggestEndPeriod
)

@Preview(showBackground = true, name = "首页 M3E · 经期")
@Composable
private fun HomeExpressivePreview_Menstruation() {
    PeriodVibeTheme {
        HomeDataBody(
            state = previewSuccess(4, 24, CyclePhase.MENSTRATION, hasTodayRecord = true),
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            today = LocalDate.now(),
            isSaving = false,
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onOpenCalendar = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 M3E · 黄体期")
@Composable
private fun HomeExpressivePreview_Luteal() {
    PeriodVibeTheme {
        HomeDataBody(
            state = previewSuccess(23, 5, CyclePhase.LUTEAL),
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            today = LocalDate.now(),
            isSaving = false,
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onOpenCalendar = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 M3E · 推迟")
@Composable
private fun HomeExpressivePreview_Overdue() {
    PeriodVibeTheme {
        HomeDataBody(
            state = previewSuccess(
                cycleDay = 28,
                daysUntilPeriod = 0,
                phase = CyclePhase.LUTEAL,
                overdueDays = 3,
                hasCurrentCycle = false
            ),
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            today = LocalDate.now(),
            isSaving = false,
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onOpenCalendar = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 M3E · 空状态")
@Composable
private fun HomeExpressivePreview_Empty() {
    PeriodVibeTheme {
        HomeEmptyBody(
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            onStartClick = {}
        )
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=1180dp,height=820dp,dpi=280",
    name = "首页 M3E · 平板双列"
)
@Composable
private fun HomeExpressivePreview_Tablet() {
    PeriodVibeTheme {
        HomeDataBody(
            state = previewSuccess(23, 5, CyclePhase.LUTEAL),
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            today = LocalDate.now(),
            isSaving = false,
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onOpenCalendar = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 M3E · 加载")
@Composable
private fun HomeExpressivePreview_Loading() {
    PeriodVibeTheme {
        HomeLoading(topInset = 0.dp, bottomInset = 0.dp)
    }
}

@Preview(showBackground = true, name = "首页 M3E · 读取失败")
@Composable
private fun HomeExpressivePreview_Error() {
    PeriodVibeTheme {
        HomeErrorBody(
            message = "读取周期数据失败",
            topInset = 0.dp,
            bottomInset = 0.dp,
            onRetry = {},
            onOpenCalendar = {}
        )
    }
}

// 今日贴士：按阶段取 string-array 的资源 ID
fun getTodayTipResArray(phase: CyclePhase): Int {
    return when (phase) {
        CyclePhase.MENSTRATION -> R.array.home_tips_menstruation
        CyclePhase.FOLLICULAR -> R.array.home_tips_follicular
        CyclePhase.OVULATION -> R.array.home_tips_ovulation
        CyclePhase.FERTILE -> R.array.home_tips_fertile
        CyclePhase.LUTEAL -> R.array.home_tips_luteal
        CyclePhase.SAFE -> R.array.home_tips_safe
    }
}
