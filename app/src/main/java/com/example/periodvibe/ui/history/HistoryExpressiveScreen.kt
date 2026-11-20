package com.example.periodvibe.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalTopBarInset
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.historyDisplayNameRes
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

// ============================================================================
// 历史记录页 · Material 3 Expressive 版
// （旧 iOS 版 HistoryScreen.kt 保留可回滚；PeriodVibeNavHost 只切换入口）
//
// 设计要点（信息结构 + 组件语义 + 自适应，而不是换一层圆角）：
// 1. 顶栏：浏览态 = LargeFlexibleTopAppBar（大标题 + 副标题随滚动收起）；
//    矮窗（横屏 / 分屏）降级为单行 TopAppBar；多选编辑态换成 M3 上下文顶栏
//    （关闭 + "已选择 N 个" + 删除），高度变化由 AnimatedContent 过渡。
// 2. 概览卡（primaryContainer）是全页唯一的高饱和容器：大字号平均周期 +
//    总周期 / 平均经期 / 区间三栏 + "最近 N 个周期"迷你柱状节奏条（仅双栏左栏）。
// 3. 列表 = 年份分组头（大字号年份 + 分隔线 + 周期数）+ 周期卡；
//    周期卡把"周期长度"提到卡面（旧版只看得到经期天数），并用 M3 标签胶囊
//    呈现经期/经量，经期节奏点带作为数据指纹。
// 4. 展开的每日记录用 M3 行式布局：日期 / 经量 / 症状 / 情绪 / 备注，
//    行尾一枚 48dp 溢出菜单（编辑 / 删除），整行点按也可进入编辑。
// 5. 多选编辑态：卡片转为 M3 选择行（Checkbox + secondaryContainer 选中底），
//    年份分组与概览让位；批量删除走 M3 AlertDialog（destructive 文字按钮）。
// 6. 自适应：≥720dp 双栏——左栏概览常驻、右栏列表独立滚动；窄窗单列，
//    概览作为列表头随列表滚动；空态/加载/编辑态在各档位一致。
// 7. 无障碍：可点区 ≥48dp；卡片可读"展开/收起"动作与状态；年份是 heading；
//    装饰性节奏点/迷你柱状图不进读屏；深浅色全部走语义色角色。
// ============================================================================

private val OverviewCardWidth = 340.dp
private val WideContentMaxWidth = 1100.dp
private val EditListMaxWidth = 640.dp
private const val LoadingIndicatorDelayMillis = 200L

/** 编辑态/浏览态顶栏切换的动效时长 */
private const val TopBarSwapMillis = 220

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun HistoryExpressiveScreen(
    onNavigateBack: () -> Unit,
    /** 多选编辑态变化上报：宿主据此把底栏下滑收起，批量选择时保专注 */
    onEditModeChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val historyData by viewModel.historyData.collectAsStateWithLifecycle()
    val selectedCycleId by viewModel.selectedCycleId.collectAsStateWithLifecycle()
    val showDeleteDialog by viewModel.showDeleteDialog.collectAsStateWithLifecycle()
    val showDeleteRecordDialog by viewModel.showDeleteRecordDialog.collectAsStateWithLifecycle()
    val showEditDialog by viewModel.showEditDialog.collectAsStateWithLifecycle()
    val showRecordSheet by viewModel.showRecordSheet.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val selectedCycles by viewModel.selectedCycles.collectAsStateWithLifecycle()
    val showDeleteSelectedDialog by viewModel.showDeleteSelectedDialog.collectAsStateWithLifecycle()
    val showBackfillDialog by viewModel.showBackfillDialog.collectAsStateWithLifecycle()
    val editPeriodTarget by viewModel.editPeriodTarget.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()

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

    val hasData = (historyData as? HistoryUiState.Success)?.hasData == true
    val historyState = historyData as? HistoryUiState.Success
    // 补记 / 编辑经期时的本地重叠校验（领域层仍会二次校验）
    val occupiedRanges = remember(historyState) {
        historyState?.cycles.orEmpty().map {
            com.example.periodvibe.ui.components.OccupiedPeriodRange(
                start = it.cycle.startDate,
                end = it.cycle.endDate ?: java.time.LocalDate.now()
            )
        }
    }
    // 编辑某次经期时，它自己的区间不算"重叠"
    val editOtherRanges = remember(occupiedRanges, editPeriodTarget) {
        val target = editPeriodTarget ?: return@remember emptyList()
        val today = java.time.LocalDate.now()
        occupiedRanges.filterNot {
            it.start == target.cycle.startDate &&
                it.end == (target.cycle.endDate ?: today)
        }
    }
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    // 双栏档（≥720dp）把页标题放进左栏内容里与列表同轴；
    // 顶栏只保留导航与动作，避免大标题贴在屏幕边缘、与居中内容错轴
    val wideLayout = LocalConfiguration.current.screenWidthDp >= 720
    // 大标题栏只在"浏览态 + 非矮窗 + 单列"使用；其余用单行顶栏
    val useLargeTopBar = hasData && !isEditMode && !compactHeight && !wideLayout
    val largeScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    val pinnedScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val activeScrollBehavior: TopAppBarScrollBehavior =
        if (useLargeTopBar) largeScrollBehavior else pinnedScrollBehavior

    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography
    ) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .nestedScroll(activeScrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surface,
            // 底部 inset 并进 Scaffold：列表让位，内容可滑到玻璃底栏上沿之下
            contentWindowInsets = bottomBarContentWindowInsets(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                val topBarExtraTop = historyTopBarExtraTop()
                val appBarColors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
                AnimatedContent(
                    targetState = useLargeTopBar,
                    transitionSpec = {
                        fadeIn(tween(TopBarSwapMillis)) togetherWith
                            fadeOut(tween(TopBarSwapMillis / 2))
                    },
                    label = "historyTopBar"
                ) { large ->
                    if (large) {
                        LargeFlexibleTopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.history_title),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            subtitle = {
                                Text(
                                    text = stringResource(R.string.history_large_sub),
                                    // 默认副标题走 onSurfaceVariant（本主题是 60% 标签色），
                                    // 压在 surface 上不足 4.5:1，这里收紧到 onSurface 透明度档
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                BackIconButton(onClick = onNavigateBack)
                            },
                            actions = {
                                BackfillAction(onClick = { viewModel.showBackfillDialog() })
                                if (hasData) {
                                    EditAction(onClick = { viewModel.toggleEditMode() })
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
                                    // 双栏有数据时标题在左栏内容里，顶栏留空；
                                    // 双栏空态没有左栏标题，顶栏仍要给出页名
                                    wideLayout && hasData -> Unit
                                    else -> Text(
                                        text = stringResource(R.string.history_title),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                                } else {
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
                                        EditAction(onClick = { viewModel.toggleEditMode() })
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

                    is HistoryUiState.Success -> {
                        // 空 ⇄ 有数据：同一处 Crossfade，不另做一整套"镜头交接"
                        Crossfade(
                            targetState = state.hasData,
                            animationSpec = tween(240),
                            label = "historyBody"
                        ) { hasDataNow ->
                            if (hasDataNow) {
                                HistoryDataBody(
                                    state = state,
                                    topInset = topInset,
                                    bottomInset = bottomInset,
                                    isEditMode = isEditMode,
                                    selectedCycleId = selectedCycleId,
                                    selectedCycles = selectedCycles,
                                    onCycleClick = { cycleId ->
                                        if (isEditMode) {
                                            viewModel.toggleCycleSelection(cycleId)
                                        } else if (selectedCycleId == cycleId) {
                                            viewModel.deselectCycle()
                                        } else {
                                            viewModel.selectCycle(cycleId)
                                        }
                                    },
                                    onCycleLongClick = { cycleId ->
                                        if (!isEditMode) {
                                            viewModel.enterEditModeWithSelection(cycleId)
                                        }
                                    },
                                    onRecordEditClick = { record ->
                                        viewModel.showEditDialog(record)
                                    },
                                    onRecordDeleteClick = { recordId ->
                                        viewModel.showDeleteRecordDialog(recordId)
                                    },
                                    onEditPeriodClick = { cycleId ->
                                        viewModel.showEditPeriod(cycleId)
                                    }
                                )
                            } else {
                                HistoryEmptyState(
                                    topInset = topInset,
                                    bottomInset = bottomInset,
                                    onRecordClick = { viewModel.showRecordSheet() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------------- M3 确认弹窗 ----------------
    if (showDeleteDialog != null) {
        HistoryDeleteDialog(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(R.string.history_delete_cycle_message),
            onConfirm = { viewModel.deleteCycle(showDeleteDialog!!) },
            onDismiss = { viewModel.hideDeleteDialog() }
        )
    }
    if (showDeleteSelectedDialog) {
        HistoryDeleteDialog(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(
                R.string.history_delete_selected_message,
                selectedCycles.size
            ),
            onConfirm = { viewModel.deleteSelectedCycles() },
            onDismiss = { viewModel.hideDeleteSelectedDialog() }
        )
    }
    if (showDeleteRecordDialog != null) {
        HistoryDeleteDialog(
            title = stringResource(R.string.history_delete_record_title),
            message = stringResource(R.string.history_delete_record_message),
            onConfirm = { viewModel.deleteDailyRecord(showDeleteRecordDialog!!) },
            onDismiss = { viewModel.hideDeleteRecordDialog() }
        )
    }

    // ---------------- 抽屉（编辑记录 / 空态新建） ----------------
    if (showEditDialog != null) {
        RecordSheetM3(
            initialDate = showEditDialog!!.date,
            initialFlowLevel = showEditDialog!!.flowLevel,
            hasCurrentCycle = true,
            existingRecord = showEditDialog,
            onDismiss = { viewModel.hideEditDialog() },
            onSave = { date, flowLevel, symptoms, mood, note ->
                val updatedRecord = showEditDialog!!.copy(
                    date = date,
                    flowLevel = flowLevel,
                    symptoms = symptoms,
                    mood = mood,
                    note = note
                )
                viewModel.updateDailyRecord(updatedRecord)
            }
        )
    }
    if (showRecordSheet) {
        RecordSheetM3(
            hasCurrentCycle = false,
            onDismiss = { viewModel.hideRecordSheet() },
            onSave = { date, flowLevel, symptoms, mood, note ->
                viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
            }
        )
    }

    // ---------------- 补记经期（独立入口）/ 调整经期起止日 ----------------
    if (showBackfillDialog) {
        com.example.periodvibe.ui.components.BackfillPeriodDialog(
            initialDate = java.time.LocalDate.now().minusDays(30),
            occupiedRanges = occupiedRanges,
            onConfirm = { start, end -> viewModel.backfillPeriod(start, end) },
            onDismiss = { viewModel.hideBackfillDialog() }
        )
    }
    editPeriodTarget?.let { target ->
        com.example.periodvibe.ui.components.EditPeriodDialog(
            cycle = target.cycle,
            records = target.records,
            occupiedRanges = editOtherRanges,
            onConfirm = { start, end ->
                viewModel.updatePeriodDates(target.cycle.id, start, end)
            },
            onDismiss = { viewModel.hideEditPeriod() }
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

@Composable
private fun EditAction(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = stringResource(R.string.history_edit),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 补记一次已经结束的历史经期（开始日 + 结束日），独立于"开始新经期" */
@Composable
private fun BackfillAction(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = stringResource(R.string.history_backfill_action),
            tint = MaterialTheme.colorScheme.onSurface
        )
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

/**
 * 顶部 chrome 占位：宽屏已改为左侧导航轨，顶部不再有悬浮胶囊（恒为 0）。
 * 与其它页一样读 [LocalTopBarInset]。
 */
@Composable
private fun historyTopBarExtraTop(): Dp = LocalTopBarInset.current

// ============================================================================
// 有数据：单列瀑布流 / 宽屏双栏（左概览常驻 + 右列表滚动）
// ============================================================================

@Composable
private fun HistoryDataBody(
    state: HistoryUiState.Success,
    topInset: Dp,
    bottomInset: Dp,
    isEditMode: Boolean,
    selectedCycleId: Long?,
    selectedCycles: Set<Long>,
    onCycleClick: (Long) -> Unit,
    onCycleLongClick: (Long) -> Unit,
    onRecordEditClick: (DailyRecord) -> Unit,
    onRecordDeleteClick: (Long) -> Unit,
    onEditPeriodClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val cyclesByYear = remember(state.cycles) {
        state.cycles.groupBy { it.year }.toSortedMap(reverseOrder())
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        val compactHeight = LocalConfiguration.current.screenHeightDp < 520
        val horizontalPadding = if (maxWidth >= 600.dp) 24.dp else 20.dp
        val itemSpacing = if (compactHeight) 10.dp else 12.dp

        if (wide) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalCutoutInsets(),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = WideContentMaxWidth)
                        .fillMaxSize()
                        .padding(horizontal = horizontalPadding)
                        .padding(top = topInset + 8.dp, bottom = bottomInset + 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // 概览常驻：翻列表时摘要不滚走；进入编辑态时横向让位给选择列表
                    AnimatedVisibility(
                        visible = !isEditMode,
                        enter = expandHorizontally(tween(240)) + fadeIn(tween(200)),
                        exit = shrinkHorizontally(tween(200)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier
                                .width(OverviewCardWidth)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        ) {
                            // 双栏档的页标题与列表同轴，顶栏不再重复大标题
                            HistoryPageHeader(
                                compactHeight = compactHeight,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                            HistoryOverviewCard(
                                state = state,
                                compactHeight = compactHeight,
                                // 迷你节奏条只在双栏左栏展示，把纵向空间用在"看趋势"上
                                showRhythm = !compactHeight,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .widthIn(
                                    max = if (isEditMode) EditListMaxWidth else Dp.Unspecified
                                )
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(itemSpacing),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            historyListItems(
                                cyclesByYear = cyclesByYear,
                                isEditMode = isEditMode,
                                selectedCycleId = selectedCycleId,
                                selectedCycles = selectedCycles,
                                onCycleClick = onCycleClick,
                                onCycleLongClick = onCycleLongClick,
                                onRecordEditClick = onRecordEditClick,
                                onRecordDeleteClick = onRecordDeleteClick,
                                onEditPeriodClick = onEditPeriodClick,
                                compactHeight = compactHeight
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = modifier
                    .fillMaxSize()
                    // 横向挖孔在滚动体消费：顶栏材质通栏贴齐屏边
                    .horizontalCutoutInsets(),
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = topInset + 8.dp,
                    bottom = bottomInset + 24.dp
                )
            ) {
                // 概览是列表头：进编辑态作为一整块收起（不是凭空消失）
                item(key = "overview") {
                    AnimatedVisibility(
                        visible = !isEditMode,
                        enter = expandVertically(tween(220)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(220)) + fadeOut(tween(120))
                    ) {
                        HistoryOverviewCard(
                            state = state,
                            compactHeight = compactHeight,
                            // 窄窗单列收掉迷你节奏条：让第一张周期卡尽量在首屏露出来
                            showRhythm = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                historyListItems(
                    cyclesByYear = cyclesByYear,
                    isEditMode = isEditMode,
                    selectedCycleId = selectedCycleId,
                    selectedCycles = selectedCycles,
                    onCycleClick = onCycleClick,
                    onCycleLongClick = onCycleLongClick,
                    onRecordEditClick = onRecordEditClick,
                    onRecordDeleteClick = onRecordDeleteClick,
                    onEditPeriodClick = onEditPeriodClick,
                    compactHeight = compactHeight
                )
            }
        }
    }
}

private fun LazyListScope.historyListItems(
    cyclesByYear: Map<Int, List<CycleWithRecords>>,
    isEditMode: Boolean,
    selectedCycleId: Long?,
    selectedCycles: Set<Long>,
    onCycleClick: (Long) -> Unit,
    onCycleLongClick: (Long) -> Unit,
    onRecordEditClick: (DailyRecord) -> Unit,
    onRecordDeleteClick: (Long) -> Unit,
    onEditPeriodClick: (Long) -> Unit,
    compactHeight: Boolean
) {
    cyclesByYear.forEach { (year, yearCycles) ->
        // 年份分组头：编辑态隐藏（卡片自带年月副标题，选择时不再需要分组）
        if (!isEditMode) {
            item(key = "year-$year") {
                YearGroupHeader(
                    year = year,
                    cycleCount = yearCycles.size,
                    compactHeight = compactHeight
                )
            }
        }
        items(yearCycles, key = { it.cycle.id }) { cycleWithRecords ->
            CycleExpressiveCard(
                cycleWithRecords = cycleWithRecords,
                isExpanded = selectedCycleId == cycleWithRecords.cycle.id,
                isEditMode = isEditMode,
                isSelected = selectedCycles.contains(cycleWithRecords.cycle.id),
                onClick = { onCycleClick(cycleWithRecords.cycle.id) },
                onLongClick = { onCycleLongClick(cycleWithRecords.cycle.id) },
                onRecordEditClick = onRecordEditClick,
                onRecordDeleteClick = onRecordDeleteClick,
                onEditPeriodClick = { onEditPeriodClick(cycleWithRecords.cycle.id) },
                compactHeight = compactHeight,
                modifier = Modifier.animateItem()
            )
        }
    }
}

// ============================================================================
// 概览卡：全页唯一的高饱和容器
// ============================================================================

/** 双栏档的页标题（与左栏卡片同轴）；单列档由顶栏大标题承担 */
@Composable
private fun HistoryPageHeader(
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.history_title),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = if (compactHeight) 26.sp else 34.sp,
                lineHeight = if (compactHeight) 30.sp else 38.sp,
                letterSpacing = (-0.7).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.history_large_sub),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun HistoryOverviewCard(
    state: HistoryUiState.Success,
    compactHeight: Boolean,
    showRhythm: Boolean,
    modifier: Modifier = Modifier
) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val supportingColor = contentColor.copy(alpha = 0.78f)
    val unitDays = stringResource(R.string.history_unit_days)
    // 迷你节奏条：只取有长度的周期（进行中的最后一个没有长度），按开始日期升序
    val recentLengths = remember(state.cycles) {
        state.cycles
            .sortedBy { it.cycle.startDate }
            .mapNotNull { item -> item.cycleLengthDays }
            .takeLast(8)
    }
    val rangeText = if (state.longestCycle != null && state.shortestCycle != null) {
        "${state.shortestCycle}–${state.longestCycle}"
    } else {
        "--"
    }

    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compactHeight) 20.dp else 24.dp,
                vertical = if (compactHeight) 18.dp else 24.dp
            )
        ) {
            Text(
                text = stringResource(R.string.history_overview_title),
                style = MaterialTheme.typography.titleSmall,
                color = supportingColor,
                modifier = Modifier.semantics { heading() }
            )

            // 大字号平均周期：整页最重要的数字
            Row(
                modifier = Modifier.padding(top = if (compactHeight) 6.dp else 10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = state.avgCycleLength?.toString() ?: "--",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = if (compactHeight) 38.sp else 46.sp,
                        lineHeight = if (compactHeight) 42.sp else 50.sp,
                        letterSpacing = (-1).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Text(
                    text = unitDays,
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

            Spacer(modifier = Modifier.height(if (compactHeight) 14.dp else 20.dp))

            // 三栏摘要：总周期 / 平均经期 / 区间。用间距分组而不是分隔线，
            // 在 340dp 左栏里给每个值留出足够宽度（分隔线会吃掉约 40dp）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewStat(
                    value = "${state.totalCycles}",
                    unit = null,
                    label = stringResource(R.string.history_total_cycles),
                    contentColor = contentColor,
                    supportingColor = supportingColor,
                    modifier = Modifier.weight(1f)
                )
                OverviewStat(
                    value = state.avgPeriodLength?.toString() ?: "--",
                    unit = unitDays,
                    label = stringResource(R.string.history_avg_period_short),
                    contentColor = contentColor,
                    supportingColor = supportingColor,
                    modifier = Modifier.weight(1f)
                )
                OverviewStat(
                    value = rangeText,
                    unit = unitDays,
                    label = stringResource(R.string.history_cycle_range),
                    contentColor = contentColor,
                    supportingColor = supportingColor,
                    modifier = Modifier.weight(1f)
                )
            }

            if (showRhythm && recentLengths.size >= 3) {
                Text(
                    text = stringResource(
                        R.string.history_rhythm_recent_format,
                        recentLengths.size
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 20.dp)
                )
                CycleRhythmBars(
                    lengths = recentLengths,
                    color = contentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun RowScope.OverviewStat(
    value: String,
    unit: String?,
    label: String,
    contentColor: Color,
    supportingColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {}
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    letterSpacing = (-0.3).sp
                ),
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
            if (unit != null) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = supportingColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = supportingColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 迷你周期节奏条：每根柱子 = 一个已完结周期的长度。
 * 纯视觉摘要（详细趋势在分析页），对读屏清空语义，数值由上方平均周期与卡片承担。
 */
@Composable
private fun CycleRhythmBars(
    lengths: List<Int>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.clearAndSetSemantics {}
    ) {
        if (lengths.isEmpty()) return@Canvas
        val minLength = lengths.min()
        val maxLength = lengths.max()
        val span = (maxLength - minLength).coerceAtLeast(6)
        val slot = size.width / lengths.size
        // 柱宽只占槽位的 56%：留白让柱条读作"柱状图"，而不是一排胶囊
        val barWidth = (slot * 0.56f).coerceAtLeast(3f)
        val corner = 4.dp.toPx().coerceAtMost(barWidth / 2f)
        lengths.forEachIndexed { index, length ->
            val fraction = ((length - minLength).toFloat() / span).coerceIn(0f, 1f)
            // 最低也有 22% 的高度，柱条不会因为"最小值"缩成一根线
            val barHeight = size.height * (0.22f + 0.78f * fraction)
            val left = index * slot + (slot - barWidth) / 2f
            val isLatest = index == lengths.lastIndex
            drawRoundRect(
                color = color.copy(alpha = if (isLatest) 0.95f else 0.42f),
                topLeft = androidx.compose.ui.geometry.Offset(left, size.height - barHeight),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
            )
        }
    }
}

// ============================================================================
// 年份分组头
// ============================================================================

@Composable
private fun YearGroupHeader(
    year: Int,
    cycleCount: Int,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (compactHeight) 8.dp else 12.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$year",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = if (compactHeight) 22.sp else 26.sp,
                lineHeight = if (compactHeight) 26.sp else 30.sp,
                letterSpacing = (-0.4).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        HorizontalDivider(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Text(
            text = stringResource(R.string.history_cycles_count_format, cycleCount),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ============================================================================
// 周期卡
// ============================================================================

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun CycleExpressiveCard(
    cycleWithRecords: CycleWithRecords,
    isExpanded: Boolean,
    isEditMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRecordEditClick: (DailyRecord) -> Unit,
    onRecordDeleteClick: (Long) -> Unit,
    onEditPeriodClick: () -> Unit,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val yearMonthFormatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.yearMonthFormatter(locale) }
    val monthYear = remember(locale, cycleWithRecords.cycle.startDate) {
        cycleWithRecords.cycle.startDate.format(yearMonthFormatter)
    }
    val dateRange = cycleWithRecords.dateRangeWithoutYear(locale)
    val cycleLength = cycleWithRecords.cycleLengthDays
    val periodDays = cycleWithRecords.periodDaysCount
    val flowText = when (cycleWithRecords.averageFlowLevel) {
        FlowLevel.LIGHT -> stringResource(R.string.history_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.history_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.history_flow_heavy)
        null -> ""
    }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val expandedDescription = stringResource(
        if (isExpanded) R.string.history_expanded_state else R.string.history_collapsed_state
    )
    val expandAction = stringResource(
        if (isExpanded) R.string.history_collapse else R.string.history_expand
    )
    val editAction = stringResource(R.string.history_edit)

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(200),
        label = "cycleCardColor"
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(220),
        label = "cycleCardArrow"
    )

    // 浏览态：点按展开 / 长按进多选；编辑态：点按勾选（整行即可点区）
    val headerModifier = if (isEditMode) {
        Modifier.toggleable(
            value = isSelected,
            role = Role.Checkbox,
            onValueChange = { onClick() }
        )
    } else {
        Modifier.combinedClickable(
            role = Role.Button,
            onClickLabel = expandAction,
            onLongClickLabel = editAction,
            onClick = onClick,
            onLongClick = onLongClick
        )
    }

    Surface(
        shape = ListCardShape,
        color = containerColor,
        border = if (isEditMode) {
            BorderStroke(
                1.dp,
                if (isSelected) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        } else {
            null
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(headerModifier)
                    .semantics(mergeDescendants = true) {
                        if (!isEditMode) stateDescription = expandedDescription
                    }
                    .padding(
                        horizontal = if (compactHeight) 16.dp else 20.dp,
                        vertical = if (compactHeight) 14.dp else 18.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEditMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = null,
                        // 选中态容器 / 描边走 secondary，勾选框也跟同一角色，
                        // 避免"蓝卡片里浮出一枚粉勾"的割裂
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.secondary,
                            checkmarkColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = monthYear,
                        style = MaterialTheme.typography.labelMedium,
                        color = supportingColor
                    )
                    Text(
                        text = dateRange,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (compactHeight) 17.sp else 19.sp,
                            lineHeight = if (compactHeight) 22.sp else 24.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (isEditMode) {
                        // 选择行收成"日期 + 一行副题"：不重复卡面的两枚标签胶囊，
                        // 选择时扫读更快，也避免粉色经期胶囊压在蓝色选中底上
                        val summary = listOfNotNull(
                            if (periodDays > 0) {
                                stringResource(R.string.history_period_days_chip, periodDays)
                            } else {
                                null
                            },
                            flowText.takeIf { it.isNotEmpty() }
                        ).joinToString(" · ")
                        if (summary.isNotEmpty()) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = supportingColor,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    } else if (periodDays > 0) {
                        // FlowRow：大字号下"经期 / 经量"两枚标签换行，而不是被裁掉
                        FlowRow(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HistoryLabelPill(
                                text = stringResource(
                                    R.string.history_period_days_chip,
                                    periodDays
                                ),
                                container = MaterialTheme.colorScheme.primaryContainer,
                                content = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (flowText.isNotEmpty()) {
                                HistoryLabelPill(
                                    text = flowText,
                                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    content = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                // 周期长度：旧版卡面没有这个数，历史读起来只能看到经期天数
                Column(horizontalAlignment = Alignment.End) {
                    if (cycleLength != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$cycleLength",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 24.sp,
                                    lineHeight = 28.sp,
                                    letterSpacing = (-0.4).sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.history_unit_days),
                                style = MaterialTheme.typography.labelMedium,
                                color = supportingColor,
                                modifier = Modifier.padding(start = 2.dp, bottom = 3.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.history_cycle_length_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = supportingColor
                        )
                    } else if (cycleWithRecords.cycle.endDate == null) {
                        // 只有"这次经期还没结束"才叫进行中；
                        // 已结束但还没有下一次经期的，只是周期长度推算不出来，不能标"进行中"
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = stringResource(R.string.history_cycle_in_progress),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                if (!isEditMode) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = supportingColor,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = arrowRotation }
                    )
                }
            }

            if (!isEditMode && periodDays > 0) {
                RhythmDotStrip(
                    records = cycleWithRecords.records,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(
                        start = if (compactHeight) 16.dp else 20.dp,
                        end = if (compactHeight) 16.dp else 20.dp,
                        bottom = if (compactHeight) 12.dp else 14.dp
                    )
                )
            }

            AnimatedVisibility(
                visible = isExpanded && !isEditMode,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (compactHeight) 16.dp else 20.dp,
                            end = if (compactHeight) 16.dp else 20.dp,
                            bottom = if (compactHeight) 12.dp else 16.dp
                        )
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    // 经期边界修正：开始日 / 结束日记错时在这里改，不必删掉整条记录
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onEditPeriodClick,
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.history_edit_period_action),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.history_daily_records),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                R.string.history_record_count_format,
                                cycleWithRecords.records.size
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = supportingColor
                        )
                    }
                    cycleWithRecords.records.forEach { record ->
                        ExpressiveRecordRow(
                            record = record,
                            onEditClick = { onRecordEditClick(record) },
                            onDeleteClick = { onRecordDeleteClick(record.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryLabelPill(
    text: String,
    container: Color,
    content: Color
) {
    Surface(
        shape = CircleShape,
        color = container
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** 节奏点带：每个经期日一颗点，透明度 = 当日经量（light .40 / medium .70 / heavy 1.0） */
@Composable
private fun RhythmDotStrip(
    records: List<DailyRecord>,
    color: Color,
    modifier: Modifier = Modifier
) {
    val periodRecords = remember(records) { records.filter { it.isPeriod } }
    if (periodRecords.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        periodRecords.forEach { record ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = flowDotAlpha(record.flowLevel)))
            )
        }
    }
}

private fun flowDotAlpha(level: FlowLevel?): Float = when (level) {
    FlowLevel.LIGHT -> 0.40f
    FlowLevel.MEDIUM -> 0.70f
    FlowLevel.HEAVY -> 1f
    null -> 0.40f
}

// ============================================================================
// 每日记录行（M3 行式 + 行尾溢出菜单）
// ============================================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveRecordRow(
    record: DailyRecord,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dayFormatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val symptomText = record.symptoms
        .map { stringResource(it.displayNameRes()) }
        .joinToString(" · ")
    val editLabel = stringResource(R.string.history_edit)
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .combinedClickable(
                role = Role.Button,
                onClickLabel = editLabel,
                onClick = onEditClick
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 经量点：非经期为 ghost 占位（保持日期列对齐）
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                    if (record.isPeriod) {
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = flowDotAlpha(record.flowLevel)
                        )
                    } else {
                        Color.Transparent
                    }
                )
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = record.date.format(dayFormatter),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.widthIn(min = 48.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record.isPeriod) {
                    record.flowLevel?.let { level ->
                        Text(
                            text = stringResource(level.historyDisplayNameRes()),
                            style = MaterialTheme.typography.bodySmall,
                            color = supportingColor
                        )
                    }
                }
                if (symptomText.isNotEmpty()) {
                    Text(
                        text = symptomText,
                        style = MaterialTheme.typography.bodySmall,
                        color = supportingColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                record.mood?.let { mood ->
                    Text(
                        text = mood.emoji(),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (!record.note.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Rounded.Notes,
                        contentDescription = stringResource(R.string.record_note_label),
                        tint = supportingColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            if (!record.note.isNullOrBlank()) {
                Text(
                    text = record.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.history_record_actions),
                    tint = supportingColor
                )
            }
            AppMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                AppMenuItem(
                    text = stringResource(R.string.history_edit),
                    leadingIcon = Icons.Rounded.Edit,
                    onClick = {
                        menuExpanded = false
                        onEditClick()
                    }
                )
                AppMenuItem(
                    text = stringResource(R.string.history_delete),
                    leadingIcon = Icons.Rounded.Delete,
                    destructive = true,
                    onClick = {
                        menuExpanded = false
                        onDeleteClick()
                    }
                )
            }
        }
    }
}

// ============================================================================
// 空态 / 加载 / 对话框
// ============================================================================

@Composable
private fun HistoryEmptyState(
    topInset: Dp,
    bottomInset: Dp,
    onRecordClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    top = topInset + 32.dp,
                    bottom = bottomInset + 32.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(96.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.history_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 24.dp)
            )
            Text(
                text = stringResource(R.string.history_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(top = 8.dp)
            )
            Button(
                onClick = onRecordClick,
                modifier = Modifier
                    .padding(top = 28.dp)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.home_cta_record))
            }
        }
    }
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
        modifier = modifier.padding(top = topInset),
        contentAlignment = Alignment.Center
    ) {
        if (showIndicator) {
            LoadingIndicator(
                modifier = Modifier.size(48.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun HistoryDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.history_delete),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.history_cancel))
            }
        }
    )
}

// ============================================================================
// 预览
// ============================================================================

private fun previewRecord(
    id: Long,
    date: LocalDate,
    cycleId: Long,
    isPeriod: Boolean,
    flow: FlowLevel?,
    symptoms: Set<Symptom>,
    mood: Mood?,
    note: String? = null
): DailyRecord = DailyRecord(
    id = id,
    date = date,
    cycleId = cycleId,
    isPeriod = isPeriod,
    flowLevel = flow,
    symptoms = symptoms,
    mood = mood,
    note = note
)

private fun previewCycles(): List<CycleWithRecords> {
    val lengths = listOf(29, 30, 26, 33, 28, 25, 27)
    val starts = mutableListOf(LocalDate.of(2026, 3, 12))
    lengths.dropLast(1).forEach { length ->
        starts.add(starts.last().plusDays(length.toLong()))
    }
    var recordId = 0L
    val moods = Mood.entries
    return starts.mapIndexed { index, start ->
        val cycleId = index + 1L
        val isLast = index == starts.lastIndex
        val records = (0 until if (isLast) 8 else lengths[index]).map { day ->
            val date = start.plusDays(day.toLong())
            val isPeriod = day < 5
            recordId += 1
            previewRecord(
                id = recordId,
                date = date,
                cycleId = cycleId,
                isPeriod = isPeriod,
                flow = if (isPeriod) {
                    when (day) {
                        0, 1 -> FlowLevel.MEDIUM
                        2 -> FlowLevel.HEAVY
                        else -> FlowLevel.LIGHT
                    }
                } else {
                    null
                },
                symptoms = if (day == 0 || day == 8 || day == 14) {
                    setOf(Symptom.CRAMPS, Symptom.FATIGUE)
                } else if (day == 2) {
                    setOf(Symptom.HEADACHE)
                } else {
                    emptySet()
                },
                mood = if (day % 3 == 0) moods[day % moods.size] else null,
                note = if (day == 1) "今天感觉还不错" else null
            )
        }
        CycleWithRecords(
            cycle = Cycle(
                id = cycleId,
                startDate = start,
                endDate = start.plusDays(4),
                cycleLength = null,
                periodLength = 5,
                averageFlowLevel = FlowLevel.MEDIUM,
                isCompleted = !isLast
            ),
            records = records,
            calculatedCycleLength = if (isLast) null else lengths[index]
        )
    }.reversed()
}

private fun previewHistoryState(): HistoryUiState.Success {
    val cycles = previewCycles()
    val lengths = cycles.mapNotNull { it.cycleLengthDays }
    return HistoryUiState.Success(
        cycles = cycles,
        totalCycles = cycles.size,
        hasData = true,
        avgCycleLength = lengths.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
        longestCycle = lengths.maxOrNull(),
        shortestCycle = lengths.minOrNull(),
        avgPeriodLength = 5
    )
}

@Preview(showBackground = true, name = "历史 · M3E")
@Composable
private fun HistoryExpressivePreview() {
    PeriodVibeTheme {
        HistoryExpressiveDataPreviewContent(state = previewHistoryState())
    }
}

@Preview(
    showBackground = true,
    name = "历史 · M3E 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HistoryExpressiveDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryExpressiveDataPreviewContent(state = previewHistoryState())
    }
}

@Preview(
    showBackground = true,
    name = "历史 · M3E 宽窗",
    widthDp = 1000,
    heightDp = 800
)
@Composable
private fun HistoryExpressiveWidePreview() {
    PeriodVibeTheme {
        HistoryExpressiveDataPreviewContent(state = previewHistoryState())
    }
}

@Preview(showBackground = true, name = "历史 · M3E 空态")
@Composable
private fun HistoryExpressiveEmptyPreview() {
    PeriodVibeTheme {
        Scaffold(
            contentWindowInsets = bottomBarContentWindowInsets()
        ) { inner ->
            HistoryEmptyState(
                topInset = inner.calculateTopPadding(),
                bottomInset = inner.calculateBottomPadding(),
                onRecordClick = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryExpressiveDataPreviewContent(state: HistoryUiState.Success) {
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
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.history_edit)
                        )
                    }
                }
            )
        }
    ) { inner ->
        HistoryDataBody(
            state = state,
            topInset = inner.calculateTopPadding(),
            bottomInset = inner.calculateBottomPadding(),
            isEditMode = false,
            selectedCycleId = null,
            selectedCycles = emptySet(),
            onCycleClick = {},
            onCycleLongClick = {},
            onRecordEditClick = {},
            onRecordDeleteClick = {},
            onEditPeriodClick = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
