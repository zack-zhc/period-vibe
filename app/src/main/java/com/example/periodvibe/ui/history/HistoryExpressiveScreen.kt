package com.example.periodvibe.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.rememberTopAppBarState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.components.EmptyStateLabel
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalTopBarInset
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.isCompactHeightWindow
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale



// ============================================================================
// 历史记录页 · 列表版（M3）
//
// 信息架构：列表负责"扫描与定位"，单次经期的每日记录 / 编辑 / 删除交给详情页
// （Screen.HistoryDetail，宽屏 Tablet 档为 list/detail 双栏，见 HistoryListDetailMetadata）。
//
// 1. 顶栏：浏览态 = LargeFlexibleTopAppBar（大标题 + 记录跨度副标题，随滚动收起）；
//    矮窗降级为单行 TopAppBar；多选编辑态换成 M3 上下文顶栏（关闭 + "已选择 N 个" + 删除）。
//    宽屏 list/detail 的列表栏里不出返回钮——返回语义交给详情栏与系统返回（与设置页一致）。
// 2. 列表行：日期区间（主）/ 经量点带 + "经期 N 天 · 量中等"（次）/ 周期长度或"进行中"（右）
//    + 进入详情箭头。行不再单独包卡片：同构、按年重复的记录用列表（M3 list）比 29 张
//    同构卡片更轻，也把"日期 / 读数 / 次操作"三层关系压到一行内。
// 3. 概览卡（primaryContainer）仍是列表头与全页唯一的高饱和容器：大号平均周期 +
//    一行摘要 + 迷你节奏柱状图；不足两个完整周期时换成"还差一次记录"说明卡。
// 4. 年份分组头：年份 + 次数两行成组（M3 list section header 的层级），不用贯穿分隔线。
// 5. 多选编辑态：行转 M3 选择行（Checkbox + secondaryContainer 选中底），年份分组让位、
//    概览收成一行摘要；批量删除走 M3 AlertDialog（填充式 error 按钮 + 中性取消）。
//    宽屏下进入编辑态先退出详情栏，避免"左边在批量选、右边还开着一张详情"。
// 6. 状态：加载 / 空（时间轴 + 叠页：今天锚点、虚线未来、主 CTA + 次文字按钮）/ 错误（重试 + 补记出口）/
//    有数据 / 数据不足 / 删除中。空态"记录今天"就地弹记录抽屉，页面顶部铺一层品牌色洗光。
// 7. 无障碍：行是按钮语义并带"查看详情"动作标签；年份是 heading；多选行是 Checkbox 语义；
//    当前打开详情的行带 selected 状态；点带合并成读屏摘要；字号/动效走主题令牌。
// 8. 自适应宽度：内容列与详情页共用 ContentWidthPolicy.ReadingMaxWidth（640dp）——竖屏
//    （<640dp）两页都自然全宽，横屏单栏两页都限宽居中，宽度再够（Tablet 档）交给
//    list/detail 双栏。
// ============================================================================

private const val LoadingIndicatorDelayMillis = 200L

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun HistoryExpressiveScreen(
    onNavigateBack: () -> Unit,
    /** 浏览态点一行：宿主负责压入详情页（宽屏 list/detail 为详情栏） */
    onCycleClick: (Long) -> Unit,
    /** 多选编辑态变化上报：宿主据此把底栏下滑收起，批量选择时保专注 */
    onEditModeChange: (Boolean) -> Unit = {},
    /** 进入多选前先关掉宽屏详情栏：批量选择与单条详情不同时出现 */
    onRequestExitDetail: () -> Unit = {},
    /** 宽屏 list/detail 的列表栏（隐藏返回钮） */
    listDetailPane: Boolean = false,
    /** 宽屏详情栏当前打开的经期：列表行据此画选中底 */
    selectedCycleId: Long? = null,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val historyData by viewModel.historyData.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val selectedCycles by viewModel.selectedCycles.collectAsStateWithLifecycle()
    val showDeleteSelectedDialog by viewModel.showDeleteSelectedDialog.collectAsStateWithLifecycle()
    val showBackfillDialog by viewModel.showBackfillDialog.collectAsStateWithLifecycle()
    val showRecordSheet by viewModel.showRecordSheet.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val deleteErrorRes by viewModel.deleteError.collectAsStateWithLifecycle()
    val isDeleting by viewModel.isDeleting.collectAsStateWithLifecycle()

    // 多选编辑态：宿主底栏下滑让位，退出编辑后恢复
    LaunchedEffect(isEditMode) { onEditModeChange(isEditMode) }
    // 编辑态系统返回 = 退出编辑，而不是离开历史页
    BackHandler(enabled = isEditMode) { viewModel.toggleEditMode() }

    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    val historyState = historyData as? HistoryUiState.Success
    val hasData = historyState?.hasData == true
    val compactHeight = isCompactHeightWindow()
    // 大标题栏只在"浏览态 + 非矮窗 + 单栏"使用；形态不依赖 hasData，避免数据到达时闪一下。
    // 双栏列表栏用单行顶栏：与详情栏的 TopAppBar 同高，两栏页头对齐（大标题只留给整页形态）。
    val useLargeTopBar = !isEditMode && !compactHeight && !listDetailPane
    val largeScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    val pinnedScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val activeScrollBehavior: TopAppBarScrollBehavior =
        if (useLargeTopBar) largeScrollBehavior else pinnedScrollBehavior

    // 宽屏 list/detail 的列表栏不出返回钮（与设置页一致）；窄窗/单栏保留返回
    val showBackAction = !listDetailPane

    // 空态才铺的暖色洗光：从状态栏一直铺到页面中段。顶栏容器随之透明，
    // 否则洗光会在标题栏下缘切出一条硬边。非空态时 alpha = 0，页面仍是纯 surface。
    val emptyWash = animateFloatAsState(
        targetValue = if (historyState?.hasData == false) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "historyEmptyWash"
    )
    val washColor = MaterialTheme.colorScheme.primary
    val pageSurfaceColor = MaterialTheme.colorScheme.surface

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(activeScrollBehavior.nestedScrollConnection)
            .drawBehind {
                drawRect(pageSurfaceColor)
                if (emptyWash.value > 0f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                washColor.copy(alpha = 0.11f * emptyWash.value),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, 0f),
                            radius = size.width * 1.05f
                        )
                    )
                }
            },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = bottomBarContentWindowInsets(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val topBarExtraTop = historyTopBarExtraTop()
            val appBarColors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            val topBarFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = useLargeTopBar,
                transitionSpec = {
                    // transitionSpec 不是 @Composable 上下文，spec 必须在组合期取好再捕获
                    fadeIn(topBarFadeSpec) togetherWith fadeOut(topBarFadeSpec)
                },
                label = "historyTopBar"
            ) { large ->
                if (large) {
                    LargeFlexibleTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.history_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                        },
                        subtitle = {
                            Text(
                                text = historySubtitle(historyState),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            if (showBackAction) {
                                BackIconButton(onClick = onNavigateBack)
                            }
                        },
                        actions = {
                            BackfillAction(onClick = { viewModel.showBackfillDialog() })
                            if (hasData) {
                                SelectionAction(
                                    onClick = {
                                        onRequestExitDetail()
                                        viewModel.toggleEditMode()
                                    }
                                )
                            }
                        },
                        colors = appBarColors,
                        scrollBehavior = largeScrollBehavior,
                        modifier = Modifier.padding(top = topBarExtraTop)
                    )
                } else {
                    TopAppBar(
                        title = {
                            when {
                                isEditMode -> Text(
                                    text = stringResource(
                                        R.string.history_selected_count,
                                        selectedCycles.size
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                else -> Text(
                                    text = stringResource(R.string.history_title),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.semantics { heading() }
                                )
                            }
                        },
                        navigationIcon = {
                            if (isEditMode) {
                                IconButton(onClick = { viewModel.toggleEditMode() }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.history_cancel),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else if (showBackAction) {
                                BackIconButton(onClick = onNavigateBack)
                            }
                        },
                        actions = {
                            if (isEditMode) {
                                DeleteSelectionAction(
                                    enabled = selectedCycles.isNotEmpty(),
                                    onClick = { viewModel.showDeleteSelectedDialog() }
                                )
                            } else {
                                BackfillAction(onClick = { viewModel.showBackfillDialog() })
                                if (hasData) {
                                    SelectionAction(
                                        onClick = {
                                            onRequestExitDetail()
                                            viewModel.toggleEditMode()
                                        }
                                    )
                                }
                            }
                        },
                        colors = appBarColors,
                        scrollBehavior = pinnedScrollBehavior,
                        modifier = Modifier.padding(top = topBarExtraTop)
                    )
                }
            }
        }
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = historyData) {
                is HistoryUiState.Loading -> HistoryLoading(
                    topInset = topInset,
                    modifier = Modifier.fillMaxSize()
                )

                is HistoryUiState.Error -> HistoryErrorState(
                    message = stringResource(state.messageRes),
                    topInset = topInset,
                    bottomInset = bottomInset,
                    onRetry = { viewModel.retry() },
                    onBackfillClick = { viewModel.showBackfillDialog() }
                )

                is HistoryUiState.Success -> {
                    // 空 ⇄ 有数据：同一处 Crossfade
                    Crossfade(
                        targetState = state.hasData,
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>(),
                        label = "historyBody"
                    ) { hasDataNow ->
                        if (hasDataNow) {
                            HistoryListBody(
                                state = state,
                                isEditMode = isEditMode,
                                selectedPaneCycleId = selectedCycleId,
                                selectedCycles = selectedCycles,
                                compactHeight = compactHeight,
                                topInset = topInset,
                                bottomInset = bottomInset,
                                onRowClick = { cycleId ->
                                    if (isEditMode) {
                                        viewModel.toggleCycleSelection(cycleId)
                                    } else {
                                        onCycleClick(cycleId)
                                    }
                                },
                                onRowLongClick = { cycleId ->
                                    if (!isEditMode) {
                                        // 宽屏下先关掉详情栏：批量选择与单条详情不同时出现
                                        onRequestExitDetail()
                                        viewModel.enterEditModeWithSelection(cycleId)
                                    }
                                }
                            )
                        } else {
                            HistoryEmptyState(
                                topInset = topInset,
                                bottomInset = bottomInset,
                                onRecordClick = { viewModel.showRecordSheet() },
                                onBackfillClick = { viewModel.showBackfillDialog() }
                            )
                        }
                    }
                }
            }
        }
    }

    // ---------------- M3 确认弹窗 ----------------
    val deleteErrorText = deleteErrorRes?.let { stringResource(it) }
    if (showDeleteSelectedDialog) {
        HistoryDeleteDialog(
            // 标题带数量：只写"删除经期记录"时，选 2 条和 1 条读起来没区别
            title = pluralStringResource(
                R.plurals.history_delete_selected_title,
                selectedCycles.size,
                selectedCycles.size
            ),
            message = stringResource(
                R.string.history_delete_selected_message,
                selectedCycles.size
            ),
            errorMessage = deleteErrorText,
            confirming = isDeleting,
            onConfirm = { viewModel.deleteSelectedCycles() },
            onDismiss = { viewModel.hideDeleteSelectedDialog() }
        )
    }

    // ---------------- 空态"记录今天" ----------------
    if (showRecordSheet) {
        RecordSheetM3(
            hasCurrentCycle = false,
            onDismiss = { viewModel.hideRecordSheet() },
            onSave = { date, flowLevel, symptoms, mood, note ->
                viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
            }
        )
    }

    // ---------------- 补记经期（独立入口） ----------------
    if (showBackfillDialog) {
        val occupiedRanges = remember(historyState) {
            historyState?.cycles.orEmpty().map {
                com.example.periodvibe.ui.components.OccupiedPeriodRange(
                    start = it.cycle.startDate,
                    end = it.cycle.endDate ?: java.time.LocalDate.now()
                )
            }
        }
        com.example.periodvibe.ui.components.BackfillPeriodDialog(
            initialDate = viewModel.defaultBackfillStartDate(),
            occupiedRanges = occupiedRanges,
            onConfirm = { start, end -> viewModel.backfillPeriod(start, end) },
            onDismiss = { viewModel.hideBackfillDialog() }
        )
    }
}

// ============================================================================
// 顶栏动作
// ============================================================================

@Composable
private fun BackIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.history_back),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 大标题栏的副标题：记录跨度（"2024年9月–2026年11月"）。
 * 次数与平均值留给列表头概览卡，副标题不复述读数；没有数据时退回一句中性说明。
 */
@Composable
private fun historySubtitle(state: HistoryUiState.Success?): String {
    val cycles = state?.cycles.orEmpty()
    if (cycles.isEmpty()) return stringResource(R.string.history_large_sub)
    val locale = LocalConfiguration.current.locales[0]
    val formatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.yearMonthFormatter(locale) }
    val first = cycles.minOf { it.cycle.startDate }
    val last = cycles.maxOf { it.cycle.startDate }
    val firstText = first.format(formatter)
    val lastText = last.format(formatter)
    if (firstText == lastText) return firstText
    return stringResource(R.string.history_span_format, firstText, lastText)
}

@Composable
private fun SelectionAction(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Rounded.Checklist,
            contentDescription = stringResource(R.string.history_select),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 补记一次已经结束的历史经期（开始日 + 结束日），独立于"开始新经期"。
 * 图标不用 `History`（在一个叫"历史记录"的页面上，History 图标读作"历史分组"），
 * 包一层 M3 plain tooltip：`IconButton` 默认不显示名称。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackfillAction(onClick: () -> Unit) {
    val label = stringResource(R.string.history_backfill_action)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            TooltipAnchorPosition.Above
        ),
        tooltip = { PlainTooltip { Text(text = label) } },
        state = rememberTooltipState()
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Rounded.EditCalendar,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DeleteSelectionAction(enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = stringResource(R.string.history_delete),
            tint = if (enabled) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            }
        )
    }
}

/** 顶部 chrome 占位：宽屏为左侧导航轨，顶部不再有悬浮胶囊（恒为 0）。 */
@Composable
private fun historyTopBarExtraTop(): Dp = LocalTopBarInset.current

// ============================================================================
// 列表主体：概览头 + 年份分组（M3 Expressive segmented list）
// ============================================================================

/** 列表页左右留白：分段列表的容器边距（16dp），行内 label / trailing 再按规格取值 */
private val ListHorizontalPadding = 16.dp

@Composable
internal fun HistoryListBody(
    state: HistoryUiState.Success,
    isEditMode: Boolean,
    selectedPaneCycleId: Long?,
    selectedCycles: Set<Long>,
    compactHeight: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onRowClick: (Long) -> Unit,
    onRowLongClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val cyclesByYear = remember(state.cycles) {
        state.cycles.groupBy { it.year }.toSortedMap(reverseOrder())
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // 横向挖孔在滚动体消费：顶栏材质通栏贴齐屏边
            .horizontalCutoutInsets(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            // 内容列与详情页共用同一列宽：竖屏自然全宽，横屏单栏两页同为限宽居中
            modifier = Modifier
                .widthIn(max = HistoryContentMaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = ListHorizontalPadding,
                end = ListHorizontalPadding,
                top = topInset + 8.dp,
                bottom = bottomInset + 24.dp
            )
        ) {
            item(key = "overview") {
                Box(modifier = Modifier.animateContentSize()) {
                    if (isEditMode) {
                        OverviewSummaryRow(
                            state = state,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        HistoryOverviewCard(
                            state = state,
                            compactHeight = compactHeight,
                            showRhythm = !compactHeight,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            cyclesByYear.forEach { (year, yearCycles) ->
                item(key = "year-$year") {
                    YearGroupHeader(
                        year = year,
                        cycleCount = yearCycles.size,
                        compactHeight = compactHeight
                    )
                }
                item(key = "group-$year") {
                    // 一个年份 = 一个分段组：行间 2dp gap（不用 divider），
                    // 首/中/末行按 16dp 外角、4dp 内角出形；选中行 16dp 全圆。
                    Column(verticalArrangement = Arrangement.spacedBy(HistorySegmentGap)) {
                        yearCycles.forEachIndexed { index, item ->
                            val cycleId = item.cycle.id
                            val isSelected = if (isEditMode) {
                                selectedCycles.contains(cycleId)
                            } else {
                                selectedPaneCycleId == cycleId
                            }
                            HistoryRow(
                                cycleWithRecords = item,
                                isEditMode = isEditMode,
                                isSelected = isSelected,
                                shape = historySegmentShape(index, yearCycles.lastIndex, isSelected),
                                compactHeight = compactHeight,
                                onClick = { onRowClick(cycleId) },
                                onLongClick = { onRowLongClick(cycleId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// 列表行（M3 list item：label + supporting + trailing text + trailing icon）
// ============================================================================

@Composable
private fun HistoryRow(
    cycleWithRecords: CycleWithRecords,
    isEditMode: Boolean,
    isSelected: Boolean,
    shape: Shape,
    compactHeight: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthYearFormatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.yearMonthFormatter(locale) }
    val monthYear = remember(locale, cycleWithRecords.cycle.startDate) {
        cycleWithRecords.cycle.startDate.format(monthYearFormatter)
    }
    val dateRange = cycleWithRecords.dateRangeWithoutYear(locale)
    val cycleLength = cycleWithRecords.cycleLengthDays
    val periodDays = cycleWithRecords.periodDaysCount
    val isInProgress = cycleWithRecords.cycle.endDate == null
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val flowText = when (cycleWithRecords.averageFlowLevel) {
        FlowLevel.LIGHT -> stringResource(R.string.history_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.history_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.history_flow_heavy)
        null -> ""
    }
    // 浏览态：supporting = 经期天数 · 经量；多选态（年份分组让位）把年月与状态并进 supporting，
    // 仍保持 M3 的双行结构，不额外加第三行
    val supporting = if (isEditMode) {
        listOfNotNull(
            monthYear,
            if (periodDays > 0) {
                pluralStringResource(R.plurals.history_period_days_chip, periodDays, periodDays)
            } else {
                null
            },
            flowText.takeIf { it.isNotEmpty() },
            stringResource(R.string.history_cycle_in_progress).takeIf { isInProgress }
        ).joinToString(" · ")
    } else {
        listOfNotNull(
            if (periodDays > 0) {
                pluralStringResource(R.plurals.history_period_days_chip, periodDays, periodDays)
            } else {
                null
            },
            flowText.takeIf { it.isNotEmpty() }
        ).joinToString(" · ")
    }

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>(),
        label = "historyRowColor"
    )

    val rowModifier = if (isEditMode) {
        Modifier.toggleable(
            value = isSelected,
            role = Role.Checkbox,
            onValueChange = { onClick() }
        )
    } else {
        Modifier.combinedClickable(
            role = Role.Button,
            onClickLabel = stringResource(R.string.history_view_detail),
            onLongClickLabel = stringResource(R.string.history_enter_multiselect),
            onClick = onClick,
            onLongClick = onLongClick
        )
    }

    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        // M3 双行度量：高 72dp；label 左 16dp；trailing 右 24dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .then(rowModifier)
                .semantics(mergeDescendants = true) {
                    // 宽屏 list/detail：当前打开详情的行要有"已选中"状态（不只是颜色）
                    if (!isEditMode && isSelected) selected = true
                }
                .padding(
                    start = 16.dp,
                    end = 24.dp,
                    top = if (compactHeight) 8.dp else 10.dp,
                    bottom = if (compactHeight) 8.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEditMode) {
                // M3 选择列表：选择控件在 leading，且一项只有一种选择交互（checkbox + 整行 toggle）
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.secondary,
                        checkmarkColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.clearAndSetSemantics {}
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dateRange,
                    style = AppType.historyRowLabel(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (supporting.isNotEmpty()) {
                    Text(
                        text = supporting,
                        style = AppType.historyRowSupporting(),
                        color = supportingColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            // trailing text：周期长度（多选态保留，作为"leading checkbox + trailing text"配置）
            if (cycleLength != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = localizedNumber(cycleLength, locale),
                            style = AppType.historyRowTrailing(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.history_unit_days),
                            style = MaterialTheme.typography.labelSmall,
                            color = supportingColor,
                            modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.history_cycle_length_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = supportingColor
                    )
                }
            } else if (!isEditMode && isInProgress) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = stringResource(R.string.history_cycle_in_progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (!isEditMode) {
                // trailing icon：M3 的 24dp 图标，视觉右缘落在 24dp 内边距上
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = supportingColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// ============================================================================
// 概览卡：列表头，全页唯一的高饱和容器
// ============================================================================

/**
 * 概览摘要（次数 / 平均经期 / 区间）。
 * 单行文本而不是三栏数字块：三栏在 200% 字号下必然截断，而且四宫格数字块与
 * 分析 tab 的指标卡撞型——历史页的职责是"看明细"，趋势归分析 tab。
 */
@Composable
private fun overviewDigest(state: HistoryUiState.Success): String {
    val locale = LocalConfiguration.current.locales[0]
    val parts = mutableListOf<String>()
    parts += pluralStringResource(
        R.plurals.history_cycles_count,
        state.totalCycles,
        state.totalCycles
    )
    state.avgPeriodLength?.let {
        parts += pluralStringResource(R.plurals.history_avg_period_value_format, it, it)
    }
    val shortest = state.shortestCycle
    val longest = state.longestCycle
    if (shortest != null && longest != null) {
        parts += stringResource(
            R.string.history_range_value_format,
            "${localizedNumber(shortest, locale)}–${localizedNumber(longest, locale)}"
        )
    }
    return parts.joinToString(" · ")
}

@Composable
private fun HistoryOverviewCard(
    state: HistoryUiState.Success,
    compactHeight: Boolean,
    showRhythm: Boolean,
    modifier: Modifier = Modifier
) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val supportingColor = extendedColors.onPrimaryContainerSupporting
    val locale = LocalConfiguration.current.locales[0]
    val recentLengths = remember(state.cycles) {
        state.cycles
            .sortedBy { it.cycle.startDate }
            .mapNotNull { item -> item.cycleLengthDays }
            .takeLast(8)
    }
    val avgText = state.avgCycleLength?.let { localizedNumber(it, locale) }

    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compactHeight) 20.dp else 24.dp,
                vertical = if (compactHeight) 14.dp else 20.dp
            )
        ) {
            if (avgText == null) {
                // 不足两个完整周期：不把破折号放在页首最大字号上（读作"读取失败"），
                // 改成说明"还差什么"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = supportingColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.history_need_more_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor
                    )
                }
                Text(
                    text = stringResource(R.string.history_need_more_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 6.dp)
                )
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = avgText,
                        style = AppType.historyAverageValue(if (compactHeight) 38.sp else 46.sp),
                        color = contentColor
                    )
                    Text(
                        text = stringResource(R.string.history_unit_days),
                        style = MaterialTheme.typography.titleMedium,
                        color = supportingColor,
                        modifier = Modifier.padding(
                            start = 4.dp,
                            bottom = if (compactHeight) 6.dp else 8.dp
                        )
                    )
                }
                Text(
                    text = stringResource(R.string.history_avg_cycle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor
                )
                Text(
                    text = overviewDigest(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 8.dp)
                )
                if (showRhythm && recentLengths.size >= 3) {
                    Text(
                        text = stringResource(
                            R.string.history_rhythm_recent_format,
                            recentLengths.size
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = supportingColor,
                        modifier = Modifier.padding(top = if (compactHeight) 12.dp else 18.dp)
                    )
                    CycleRhythmBars(
                        lengths = recentLengths,
                        color = contentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compactHeight) 34.dp else 48.dp)
                            .padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

/** 多选编辑态下替代概览卡的一行摘要：保留"我在哪一批记录里"的上下文，又不占一屏 */
@Composable
private fun OverviewSummaryRow(
    state: HistoryUiState.Success,
    modifier: Modifier = Modifier
) {
    Text(
        text = overviewDigest(state),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
    )
}

// ============================================================================
// 年份分组头
// ============================================================================

/**
 * 年份分组头：年份 + 次数两行成组（M3 list section header 的层级），
 * 与分段组之间留 8dp，与上一组之间留 24dp（compact 矮窗收紧）。
 */
@Composable
private fun YearGroupHeader(
    year: Int,
    cycleCount: Int,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (compactHeight) 16.dp else 24.dp, bottom = 8.dp)
    ) {
        Text(
            text = localizedNumber(year, locale),
            style = AppType.historyYearHeader(if (compactHeight) 22.sp else 26.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = pluralStringResource(R.plurals.history_cycles_count, cycleCount, cycleCount),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ============================================================================
// 空态 / 加载 / 错误
// ============================================================================

/**
 * 空态（A+：时间轴 + 叠页）。双动作：主「记录今天」，次「补记过去的经期」。
 *
 * 为什么不用插画：空态要回答的是"这里将来会长出什么"，一朵与页面无关的花只能填空。
 * 时间轴把列表将来的形态先画出来——今天 = 实心锚点（已发生/正在发生），下面两行 =
 * 虚线节点（记录之后才会出现）；垫在卡片下的两页相位淡色纸页给"记录册"的质感，
 * 入场时从叠放展开（整页唯一的表达时刻）。
 *
 * 动作不能只剩"从今天开始记"：空态也是迁移/换机用户唯一能发现"可以补记"的场景。
 */
@Composable
private fun HistoryEmptyState(
    topInset: Dp,
    bottomInset: Dp,
    onRecordClick: () -> Unit,
    onBackfillClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enter = rememberEmptyStateEnter()
    val sizing = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]
    val monthDayFormatter = AppDateFormats.rememberMonthDayFormatter()
    val todayLabel = stringResource(R.string.history_empty_today, today.format(monthDayFormatter))
    val dayNumber = localizedNumber(today.dayOfMonth, locale)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = topInset + 20.dp,
                    bottom = bottomInset + 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = EmptyStateContentMaxWidth)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EmptyStateLabel(text = stringResource(R.string.history_empty_status))
                Spacer(modifier = Modifier.height(12.dp))
                EmptyHeadline()
                Spacer(modifier = Modifier.height(30.dp))
                HistoryEmptyLedger(
                    enter = enter,
                    sizing = sizing,
                    todayLabel = todayLabel,
                    dayNumber = dayNumber
                )
                Spacer(modifier = Modifier.height(26.dp))
                Button(
                    onClick = onRecordClick,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_cta_record),
                        style = AppType.flowCta()
                    )
                }
                TextButton(
                    onClick = onBackfillClick,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditCalendar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.history_backfill_empty_action))
                }
            }
        }
    }
}

private val EmptyStateContentMaxWidth = 480.dp
private val EmptyNodeColumnWidth = 56.dp
private val EmptyAnchorNodeSize = 56.dp
private val EmptyGhostNodeSize = 38.dp
private val EmptyRailWidth = 3.dp
private val EmptyLedgerShapeRadius = 32.dp

@Composable
private fun EmptyHeadline() {
    val firstLine = stringResource(R.string.history_empty_headline)
    val accentLine = stringResource(R.string.history_empty_headline_accent)
    val accentColor = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            append(firstLine)
            append('\n')
            withStyle(SpanStyle(color = accentColor)) { append(accentLine) }
        },
        style = AppType.historyPageTitle(34.sp),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun HistoryEmptyLedger(
    enter: Animatable<Float, *>,
    sizing: Float,
    todayLabel: String,
    dayNumber: String,
    modifier: Modifier = Modifier
) {
    val luteal = phaseData(CyclePhase.LUTEAL)
    val ovulation = phaseData(CyclePhase.OVULATION)
    val accent = MaterialTheme.colorScheme.primary
    val connector = MaterialTheme.colorScheme.outlineVariant
    val anchorSize = EmptyAnchorNodeSize * sizing
    val anchorInnerSize = (EmptyAnchorNodeSize - 12.dp) * sizing
    val ghostSize = EmptyGhostNodeSize * sizing
    val nodeColumnWidth = EmptyNodeColumnWidth * sizing
    val ledgerShape = RoundedCornerShape(EmptyLedgerShapeRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    rotationZ = -2.4f * enter.value
                    translationY = 10.dp.toPx() * enter.value
                }
                .clip(ledgerShape)
                .background(luteal.container)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    rotationZ = 1.3f * enter.value
                    translationY = 5.dp.toPx() * enter.value
                }
                .clip(ledgerShape)
                .background(ovulation.container)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = enter.value
                    translationY = (1f - enter.value) * 24.dp.toPx()
                },
            shape = ledgerShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)
            ) {
                EmptyAnchorRow(
                    todayLabel = todayLabel,
                    dayNumber = dayNumber,
                    accent = accent,
                    connector = connector,
                    anchorSize = anchorSize,
                    anchorInnerSize = anchorInnerSize,
                    nodeColumnWidth = nodeColumnWidth
                )
                EmptyGhostRow(
                    title = stringResource(R.string.history_empty_next_period),
                    supporting = stringResource(R.string.history_empty_next_period_supporting),
                    icon = Icons.Rounded.CalendarMonth,
                    showConnector = true,
                    ghostSize = ghostSize,
                    nodeColumnWidth = nodeColumnWidth,
                    sizing = sizing
                )
                EmptyGhostRow(
                    title = stringResource(R.string.history_empty_cycle_length),
                    supporting = stringResource(R.string.history_empty_cycle_length_supporting),
                    icon = Icons.Rounded.Insights,
                    showConnector = false,
                    ghostSize = ghostSize,
                    nodeColumnWidth = nodeColumnWidth,
                    sizing = sizing
                )
            }
        }
    }
}

@Composable
private fun EmptyAnchorRow(
    todayLabel: String,
    dayNumber: String,
    accent: Color,
    connector: Color,
    anchorSize: Dp,
    anchorInnerSize: Dp,
    nodeColumnWidth: Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(nodeColumnWidth)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(anchorSize)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.24f),
                                    accent.copy(alpha = 0f)
                                ),
                                center = center,
                                radius = size.minDimension / 2f
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(anchorInnerSize),
                    shape = CircleShape,
                    color = accent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = dayNumber,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .width(EmptyRailWidth)
                    .weight(1f)
                    .padding(top = 4.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.55f), connector)
                        ),
                        shape = CircleShape
                    )
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 10.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = todayLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.history_empty_day_one),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.history_empty_today_supporting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun EmptyGhostRow(
    title: String,
    supporting: String,
    icon: ImageVector,
    showConnector: Boolean,
    ghostSize: Dp,
    nodeColumnWidth: Dp,
    sizing: Float,
    modifier: Modifier = Modifier
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(nodeColumnWidth)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(ghostSize)
                    .drawBehind {
                        drawCircle(
                            color = outline,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(5.dp.toPx(), 4.dp.toPx())
                                )
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp * sizing)
                )
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(top = 4.dp)
                        .drawBehind {
                            drawLine(
                                color = outline,
                                start = Offset(size.width / 2f, 0f),
                                end = Offset(size.width / 2f, size.height),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(5.dp.toPx(), 6.dp.toPx())
                                )
                            )
                        }
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = if (showConnector) 20.dp else 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun rememberEmptyStateEnter(): Animatable<Float, *> {
    val reducedMotion = rememberReducedMotion()
    val enter = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            enter.snapTo(1f)
        } else {
            enter.animateTo(1f, spatialSpec)
        }
    }
    return enter
}
@Composable
private fun HistoryLoading(
    topInset: Dp,
    modifier: Modifier = Modifier
) {
    // 首帧快照通常几十毫秒就到：先铺底色，真的慢才出 M3 形变加载指示器
    var showIndicator by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(LoadingIndicatorDelayMillis)
        showIndicator = true
    }
    Box(
        modifier = modifier
            .horizontalCutoutInsets()
            .padding(top = topInset),
        contentAlignment = Alignment.Center
    ) {
        if (showIndicator) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LoadingIndicator(
                    modifier = Modifier.size(48.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.history_loading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 错误态：一句原因 + 「重试」+ 备用出口。
 * 备用出口是「补记过去的经期」而不是跳分析页/日历页：补记才是这条页面上
 * "就算读不到数据也能推进"的动作。
 */
@Composable
private fun HistoryErrorState(
    message: String,
    topInset: Dp,
    bottomInset: Dp,
    onRetry: () -> Unit,
    onBackfillClick: () -> Unit,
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
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = stringResource(R.string.history_error_title),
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
                shape = CircleShape,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.history_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            TextButton(onClick = onBackfillClick) {
                Text(text = stringResource(R.string.history_backfill_empty_action))
            }
        }
    }
}

// ============================================================================
// 预览
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryListPreviewContent(
    state: HistoryUiState.Success,
    isEditMode: Boolean = false,
    selectedCycles: Set<Long> = emptySet(),
    compactHeight: Boolean = false
) {
    Scaffold(
        contentWindowInsets = bottomBarContentWindowInsets(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.history_title)) },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.history_back)
                        )
                    }
                }
            )
        }
    ) { inner ->
        HistoryListBody(
            state = state,
            isEditMode = isEditMode,
            selectedPaneCycleId = null,
            selectedCycles = selectedCycles,
            compactHeight = compactHeight,
            topInset = inner.calculateTopPadding(),
            bottomInset = inner.calculateBottomPadding(),
            onRowClick = {},
            onRowLongClick = {}
        )
    }
}

@Preview(showBackground = true, name = "历史列表")
@Composable
private fun HistoryListPreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(previewHistoryState())
    }
}

@Preview(
    showBackground = true,
    name = "历史列表 · 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HistoryListDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryListPreviewContent(previewHistoryState())
    }
}

@Preview(showBackground = true, name = "历史列表 · 多选")
@Composable
private fun HistoryListEditPreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(
            state = previewHistoryState(),
            isEditMode = true,
            selectedCycles = setOf(1L, 3L)
        )
    }
}

@Preview(showBackground = true, name = "历史列表 · 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun HistoryListLandscapePreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(
            state = previewHistoryState(),
            compactHeight = true
        )
    }
}

@Preview(showBackground = true, name = "历史列表 · 折叠/宽屏", widthDp = 773, heightDp = 820)
@Composable
private fun HistoryListWidePreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(state = previewHistoryState())
    }
}

@Preview(showBackground = true, name = "历史列表 · 数据不足")
@Composable
private fun HistoryListNeedMorePreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(
            state = HistoryUiState.Success(
                cycles = previewCycles().take(1),
                totalCycles = 1,
                hasData = true
            )
        )
    }
}

@Preview(showBackground = true, name = "历史列表 · 空态")
@Composable
private fun HistoryListEmptyPreview() {
    PeriodVibeTheme {
        Scaffold(
            contentWindowInsets = bottomBarContentWindowInsets()
        ) { inner ->
            HistoryEmptyState(
                topInset = inner.calculateTopPadding(),
                bottomInset = inner.calculateBottomPadding(),
                onRecordClick = {},
                onBackfillClick = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
