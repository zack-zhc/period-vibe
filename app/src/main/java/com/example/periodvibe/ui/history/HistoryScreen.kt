package com.example.periodvibe.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.LocalizedAppContent
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.components.StatCard
import com.example.periodvibe.ui.history.components.DailyRecordRow
import com.example.periodvibe.ui.history.components.EditModeBottomBar
import com.example.periodvibe.ui.home.RecordBottomSheetContent
import com.example.periodvibe.ui.theme.CalendarOvulationDark
import com.example.periodvibe.ui.theme.CalendarOvulationLight
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import com.example.periodvibe.ui.theme.OnCalendarPeriodDark
import com.example.periodvibe.ui.theme.OnCalendarPeriodLight
import com.example.periodvibe.ui.theme.PhaseFollicularDark
import com.example.periodvibe.ui.theme.PhaseFollicularLight
import com.example.periodvibe.ui.theme.PhaseLutealDark
import com.example.periodvibe.ui.theme.PhaseLutealLight
import com.example.periodvibe.ui.theme.PhaseMenstrualDark
import com.example.periodvibe.ui.theme.PhaseMenstrualLight
import com.example.periodvibe.ui.theme.PhaseOvulationDark
import com.example.periodvibe.ui.theme.PhaseOvulationLight
import com.example.periodvibe.ui.theme.PillShape
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

// 历史页卡片圆角 token：周期卡 32dp 统一圆角；编辑模式行沿用 48dp 大圆角
private val CycleCardShape = RoundedCornerShape(32.dp)
private val HistoryCardShape = RoundedCornerShape(48.dp)

// 统计四卡统一 28dp 大圆角（同族同形）
private val StatCutA = RoundedCornerShape(28.dp)
private val StatCutB = RoundedCornerShape(28.dp)
private val StatCutC = RoundedCornerShape(28.dp)
private val StatCutD = RoundedCornerShape(28.dp)

// 统计卡统一行高：四卡等高（与预览稿一致），内容顶部对齐
private val StatCardHeight = 124.dp

// 空状态"未点亮的周期环"四段弧：与首页圆环同构（经/卵泡/排卵/黄体），
// 段间留 16° 隙，低透明表示尚无数据
private class EmptyRingSegment(
    val startAngle: Float,
    val sweep: Float,
    val lightColor: Color,
    val lightAlpha: Float,
    val darkColor: Color,
    val darkAlpha: Float
)

private val EmptyRingSegments = listOf(
    EmptyRingSegment(-82f, 56f, PhaseMenstrualLight, 0.30f, PhaseMenstrualDark, 0.62f),
    EmptyRingSegment(-10f, 92f, PhaseFollicularLight, 0.60f, PhaseFollicularDark, 0.42f),
    EmptyRingSegment(98f, 56f, PhaseOvulationLight, 0.48f, PhaseOvulationDark, 0.42f),
    EmptyRingSegment(170f, 92f, PhaseLutealLight, 0.48f, PhaseLutealDark, 0.36f)
)

// 编辑模式显隐统计卡/年份分组头的 spring 过渡（已降低弹性，临界阻尼不反弹）
private val editModeEnter = expandVertically(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
) + fadeIn(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
)

private val editModeExit = shrinkVertically(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
) + fadeOut(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onNavigateBack: () -> Unit,
    onNavigateHomeToRecord: () -> Unit,
    onNavigateToStatistics: () -> Unit = {},
    darkTheme: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val historyData by viewModel.historyData.collectAsStateWithLifecycle()
    val selectedCycleId by viewModel.selectedCycleId.collectAsStateWithLifecycle()
    val showDeleteDialog by viewModel.showDeleteDialog.collectAsStateWithLifecycle()
    val showDeleteRecordDialog by viewModel.showDeleteRecordDialog.collectAsStateWithLifecycle()
    val showEditDialog by viewModel.showEditDialog.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val selectedCycles by viewModel.selectedCycles.collectAsStateWithLifecycle()
    val showDeleteSelectedDialog by viewModel.showDeleteSelectedDialog.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val isDark = darkTheme

    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessageText = errorMessageRes?.let { stringResource(it) }

    // 删除/编辑失败时通过 Snackbar 反馈
    LaunchedEffect(errorMessageText) {
        errorMessageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeError()
        }
    }

    // 检查是否有数据
    val hasData = when (val state = historyData) {
        is HistoryUiState.Success -> state.hasData
        else -> false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = stringResource(R.string.history_back))
                    }
                },
                actions = {
                    if (hasData) {
                        // 编辑模式下隐藏统计入口，避免批量操作时误触
                        if (!isEditMode) {
                            IconButton(onClick = onNavigateToStatistics) {
                                Icon(
                                    Icons.Rounded.BarChart,
                                    contentDescription = stringResource(R.string.stat_title)
                                )
                            }
                        }
                        TextButton(
                            onClick = { viewModel.toggleEditMode() },
                            shape = PillShape,
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                // onSecondaryContainer 在浅粉容器上对比仅约 4.5:1，小字号发糊；改用 onSurface 保证可读性
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.padding(end = 16.dp)
                        ) {
                            Text(
                                text = if (isEditMode) stringResource(R.string.history_cancel) else stringResource(R.string.history_edit),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            EditModeBottomBar(
                visible = isEditMode,
                selectedCount = selectedCycles.size,
                onDeleteClick = { viewModel.showDeleteSelectedDialog() }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        Box(
            // edge-to-edge：底部 inset 交给 LazyColumn contentPadding；横向挖孔在滚动体外消费
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(top = paddingValues.calculateTopPadding())
        ) {
            when (val state = historyData) {
                is HistoryUiState.Loading -> {
                    LoadingState(modifier = Modifier.fillMaxSize())
                }
                is HistoryUiState.Success -> {
                    if (state.hasData) {
                        HistoryContent(
                            cycles = state.cycles,
                            selectedCycleId = selectedCycleId,
                            isEditMode = isEditMode,
                            selectedCycles = selectedCycles,
                            onCycleClick = { cycleId ->
                                if (isEditMode) {
                                    viewModel.toggleCycleSelection(cycleId)
                                } else {
                                    if (selectedCycleId == cycleId) {
                                        viewModel.deselectCycle()
                                    } else {
                                        viewModel.selectCycle(cycleId)
                                    }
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
                            avgCycleLength = state.avgCycleLength,
                            longestCycle = state.longestCycle,
                            shortestCycle = state.shortestCycle,
                            avgPeriodLength = state.avgPeriodLength,
                            isDark = isDark,
                            // edge-to-edge：底部 inset 进 LazyColumn contentPadding，列表可滑到屏幕底边
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        EmptyState(
                            onNavigateHomeToRecord = onNavigateHomeToRecord,
                            isDark = isDark,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    if (showDeleteDialog != null) {
        DeleteConfirmDialog(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(R.string.history_delete_cycle_message),
            onConfirm = {
                viewModel.deleteCycle(showDeleteDialog!!)
            },
            onDismiss = {
                viewModel.hideDeleteDialog()
            }
        )
    }

    if (showDeleteSelectedDialog) {
        DeleteConfirmDialog(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(R.string.history_delete_selected_message, selectedCycles.size),
            onConfirm = { viewModel.deleteSelectedCycles() },
            onDismiss = { viewModel.hideDeleteSelectedDialog() }
        )
    }

    if (showDeleteRecordDialog != null) {
        DeleteConfirmDialog(
            title = stringResource(R.string.history_delete_record_title),
            message = stringResource(R.string.history_delete_record_message),
            onConfirm = {
                viewModel.deleteDailyRecord(showDeleteRecordDialog!!)
            },
            onDismiss = {
                viewModel.hideDeleteRecordDialog()
            }
        )
    }

    if (showEditDialog != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.hideEditDialog() },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            LocalizedAppContent {
                RecordBottomSheetContent(
                    initialDate = showEditDialog!!.date,
                    initialFlowLevel = showEditDialog!!.flowLevel,
                    hasCurrentCycle = true,
                    existingRecord = showEditDialog,
                    onDismiss = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            viewModel.hideEditDialog()
                        }
                    },
                    onSave = { date, flowLevel, symptoms, mood, note ->
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            val updatedRecord = showEditDialog!!.copy(
                                date = date,
                                flowLevel = flowLevel,
                                symptoms = symptoms,
                                mood = mood,
                                note = note
                            )
                            viewModel.updateDailyRecord(updatedRecord)
                        }
                    }
                )
            }
        }
    }
}

@Composable
internal fun HistoryContent(
    cycles: List<CycleWithRecords>,
    selectedCycleId: Long?,
    isEditMode: Boolean,
    selectedCycles: Set<Long>,
    onCycleClick: (Long) -> Unit,
    onCycleLongClick: (Long) -> Unit,
    onRecordEditClick: (DailyRecord) -> Unit,
    onRecordDeleteClick: (Long) -> Unit,
    avgCycleLength: Int?,
    longestCycle: Int?,
    shortestCycle: Int?,
    avgPeriodLength: Int?,
    isDark: Boolean,
    contentBottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val cyclesByYear = remember(cycles) {
        cycles.groupBy { it.year }.toSortedMap(reverseOrder())
    }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = 16.dp + contentBottomInset + if (isEditMode) 100.dp else 0.dp
        )
    ) {
        // 统计卡：编辑模式隐藏，带弹性 spring 显隐动画
        item {
            AnimatedVisibility(
                visible = !isEditMode,
                enter = editModeEnter,
                exit = editModeExit
            ) {
                StatsCards(
                    totalCycles = cycles.size,
                    avgCycleLength = avgCycleLength,
                    longestCycle = longestCycle,
                    shortestCycle = shortestCycle,
                    avgPeriodLength = avgPeriodLength,
                    isDark = isDark,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        cyclesByYear.forEach { (year, yearCycles) ->
            // 年份分组头：编辑模式不显示（每个卡片自带"年月"标题）
            if (!isEditMode) {
                item {
                    YearGroupHeader(
                        year = year,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
            items(yearCycles, key = { it.cycle.id }) { cycleWithRecords ->
                CycleCard(
                    cycleWithRecords = cycleWithRecords,
                    isExpanded = selectedCycleId == cycleWithRecords.cycle.id,
                    isEditMode = isEditMode,
                    isSelected = selectedCycles.contains(cycleWithRecords.cycle.id),
                    onClick = { onCycleClick(cycleWithRecords.cycle.id) },
                    onLongClick = { onCycleLongClick(cycleWithRecords.cycle.id) },
                    onRecordEditClick = onRecordEditClick,
                    onRecordDeleteClick = onRecordDeleteClick,
                    isDark = isDark
                )
            }
        }
    }
}

@Composable
private fun StatsCards(
    totalCycles: Int,
    avgCycleLength: Int?,
    longestCycle: Int?,
    shortestCycle: Int?,
    avgPeriodLength: Int?,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val follicular = if (isDark) PhaseFollicularDark else PhaseFollicularLight
    val ovulatory = if (isDark) CalendarOvulationDark else CalendarOvulationLight
    val menstrual = if (isDark) CalendarPeriodDark else CalendarPeriodLight
    val unitDays = stringResource(R.string.history_unit_days)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 第一行：实色 hero 卡（Total cycles）+ follicular tonal 卡
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(StatCardHeight),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                icon = Icons.Filled.History,
                iconColor = MaterialTheme.colorScheme.onPrimary,
                label = stringResource(R.string.history_total_cycles),
                value = "$totalCycles",
                valueColor = MaterialTheme.colorScheme.onPrimary,
                valueStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                showBorder = false,
                showUnit = false,
                shape = StatCutA,
                labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                iconSize = 20.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatCard(
                icon = Icons.Rounded.Timelapse,
                iconColor = menstrual,
                label = stringResource(R.string.history_avg_cycle),
                value = avgCycleLength?.toString() ?: "--",
                valueColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                unit = unitDays,
                containerColor = follicular.copy(alpha = if (isDark) 0.20f else 0.30f),
                showBorder = false,
                shape = StatCutB,
                iconSize = 20.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        // 第二行：menstrual tonal 卡 + ovulation tonal 卡
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(StatCardHeight),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                icon = Icons.Filled.WaterDrop,
                iconColor = menstrual,
                label = stringResource(R.string.history_avg_period),
                value = avgPeriodLength?.toString() ?: "--",
                valueColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                unit = unitDays,
                containerColor = menstrual.copy(alpha = if (isDark) 0.25f else 0.10f),
                showBorder = false,
                shape = StatCutC,
                iconSize = 20.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatCard(
                icon = Icons.Rounded.AllInclusive,
                iconColor = ovulatory,
                label = stringResource(R.string.history_cycle_range),
                value = if (longestCycle != null && shortestCycle != null) {
                    "$shortestCycle - $longestCycle"
                } else {
                    "--"
                },
                valueColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                unit = unitDays,
                containerColor = ovulatory.copy(alpha = if (isDark) 0.20f else 0.26f),
                showBorder = false,
                shape = StatCutD,
                iconSize = 20.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun HistoryChip(text: String, container: Color, content: Color) {
    Surface(
        shape = PillShape,
        color = container,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

// 节奏点带：每个经期日一颗点，透明度 = 当日经量（light .40 / medium .70 / heavy 1.0）
private fun flowDotAlpha(level: FlowLevel?): Float = when (level) {
    FlowLevel.LIGHT -> 0.40f
    FlowLevel.MEDIUM -> 0.70f
    FlowLevel.HEAVY -> 1f
    null -> 0.40f
}

@Composable
private fun RhythmDotStrip(
    records: List<DailyRecord>,
    color: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = 10.dp,
    dotSpacing: Dp = 6.dp
) {
    val periodRecords = records.filter { it.isPeriod }
    if (periodRecords.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(dotSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        periodRecords.forEach { record ->
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(color.copy(alpha = flowDotAlpha(record.flowLevel)))
            )
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        BloomLoadingIndicator()
    }
}

@Composable
internal fun EmptyState(
    onNavigateHomeToRecord: () -> Unit,
    isDark: Boolean = false,
    modifier: Modifier = Modifier
) {
    val entered = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered.value = true }

    // 入场动线：四弧顺时针依次 draw-in，随后环心标题、文案、CTA 依次上浮
    val drawEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val arcProgress = EmptyRingSegments.indices.map { index ->
        animateFloatAsState(
            targetValue = if (entered.value) 1f else 0f,
            animationSpec = tween(
                durationMillis = 850,
                delayMillis = 100 + index * 120,
                easing = drawEasing
            ),
            label = "emptyRingArc$index"
        )
    }
    val titleRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 550, drawEasing),
        label = "emptyTitleRise"
    )
    val messageRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 720, drawEasing),
        label = "emptyMessageRise"
    )
    val ctaRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 880, drawEasing),
        label = "emptyCtaRise"
    )

    // 环后同心涟漪："节奏"隐喻的背景层次
    val rippleInner = if (isDark) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)
    }
    val rippleOuter = if (isDark) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.07f)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 未点亮的周期环：四段低透明弧 + 同心涟漪，环心即标题画框
        Box(
            modifier = Modifier.size(372.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rippleStroke = 1.5.dp.toPx()
                drawCircle(
                    color = rippleInner,
                    radius = 150.dp.toPx(),
                    style = Stroke(rippleStroke)
                )
                drawCircle(
                    color = rippleOuter,
                    radius = size.minDimension / 2 - rippleStroke / 2,
                    style = Stroke(rippleStroke)
                )

                val ringDiameter = 214.dp.toPx()
                val ringTopLeft = Offset(
                    x = center.x - ringDiameter / 2,
                    y = center.y - ringDiameter / 2
                )
                val ringSize = Size(ringDiameter, ringDiameter)
                EmptyRingSegments.forEachIndexed { index, segment ->
                    val progress = arcProgress[index].value
                    if (progress > 0.01f) {
                        drawArc(
                            color = if (isDark) {
                                segment.darkColor.copy(alpha = segment.darkAlpha)
                            } else {
                                segment.lightColor.copy(alpha = segment.lightAlpha)
                            },
                            startAngle = segment.startAngle,
                            sweepAngle = segment.sweep * progress,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.history_empty_title),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .alpha(titleRise)
                    .offset(y = 16.dp * (1f - titleRise))
            )
        }

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = stringResource(R.string.history_empty_message),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(max = 260.dp)
                .alpha(messageRise)
                .offset(y = 16.dp * (1f - messageRise))
        )

        Spacer(modifier = Modifier.height(34.dp))

        Button(
            onClick = onNavigateHomeToRecord,
            shape = PillShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 2.dp,
                pressedElevation = 0.dp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .height(60.dp)
                .alpha(ctaRise)
                .offset(y = 16.dp * (1f - ctaRise))
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.history_go_record),
                style = MaterialTheme.typography.labelMediumEmphasized.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun YearGroupHeader(
    year: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
            color = MaterialTheme.colorScheme.onSurface
        )
        // 经期色短棒：分组语义的第二视觉锚点
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
        )
        Spacer(
            modifier = Modifier
                .height(1.dp)
                .weight(1f)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CycleCard(
    cycleWithRecords: CycleWithRecords,
    isExpanded: Boolean,
    isEditMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRecordEditClick: (DailyRecord) -> Unit,
    onRecordDeleteClick: (Long) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    if (isEditMode) {
        EditModeCycleRow(
            cycleWithRecords = cycleWithRecords,
            isSelected = isSelected,
            onClick = onClick,
            isDark = isDark,
            modifier = modifier
        )
        return
    }

    val periodColor = if (isDark) CalendarPeriodDark else CalendarPeriodLight
    val locale = LocalConfiguration.current.locales[0]
    val iconContainerAlpha = when (cycleWithRecords.averageFlowLevel) {
        FlowLevel.LIGHT -> 0.6f
        FlowLevel.MEDIUM -> 0.8f
        FlowLevel.HEAVY -> 1f
        null -> 0.6f
    }
    val flowDisplayText = when (cycleWithRecords.averageFlowLevel) {
        FlowLevel.LIGHT -> stringResource(R.string.history_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.history_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.history_flow_heavy)
        null -> ""
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "arrowRotation"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .then(
                if (!isEditMode) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            ),
        shape = CycleCardShape,
        color = if (isSelected) periodColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = if (isSelected) 2.dp else 0.dp,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isEditMode) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) periodColor else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(24.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (isDark) OnCalendarPeriodDark else OnCalendarPeriodLight,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 圆形图标容器：浅粉底（按经量深浅变化）+ 经期色水滴
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryFixed.copy(alpha = iconContainerAlpha)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = periodColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = cycleWithRecords.dateRangeWithoutYear(locale),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HistoryChip(
                            text = stringResource(R.string.history_period_days, cycleWithRecords.periodDaysCount),
                            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.10f),
                            content = if (isDark) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary
                        )
                        if (flowDisplayText.isNotEmpty()) {
                            HistoryChip(
                                text = flowDisplayText,
                                container = (if (isDark) PhaseFollicularDark else PhaseFollicularLight).copy(alpha = if (isDark) 0.30f else 0.45f),
                                content = if (isDark) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (!isEditMode) {
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(
                            if (isExpanded) R.string.history_collapse else R.string.history_expand
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(arrowRotation)
                    )
                }
            }

            // 节奏点带：卡片的数据指纹（点数 = 经期天数，透明度 = 当日经量）
            RhythmDotStrip(
                records = cycleWithRecords.records,
                color = periodColor,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            )

            AnimatedVisibility(
                visible = isExpanded && !isEditMode,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 顶部细分隔线
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    cycleWithRecords.records.forEach { record ->
                        DailyRecordRow(
                            record = record,
                            darkTheme = isDark,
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
private fun EditModeCycleRow(
    cycleWithRecords: CycleWithRecords,
    isSelected: Boolean,
    onClick: () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == Locale.CHINESE.language
    val monthYearFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(if (isChinese) "yyyy年M月" else "MMM yyyy", locale)
    }
    val monthYearText = cycleWithRecords.cycle.startDate.format(monthYearFormatter)
    val periodColor = if (isDark) CalendarPeriodDark else CalendarPeriodLight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SelectionCheckbox(isSelected = isSelected)

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (isSelected) {
                periodColor.copy(alpha = if (isDark) 0.22f else 0.10f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(
                width = 1.dp,
                color = if (isSelected) {
                    periodColor.copy(alpha = if (isDark) 0.70f else 0.55f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                }
            ),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = monthYearText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = cycleWithRecords.dateRangeWithoutYear(locale) + " · " +
                        stringResource(R.string.history_period_length, cycleWithRecords.periodDaysCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // 节奏点带（8dp 小点变体）：批量选择时快速识别周期
                RhythmDotStrip(
                    records = cycleWithRecords.records,
                    color = periodColor,
                    dotSize = 8.dp,
                    dotSpacing = 5.dp
                )
            }
        }
    }
}

@Composable
private fun SelectionCheckbox(isSelected: Boolean) {
    // 对勾 pop：overshoot spring 弹入
    val pop by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "selectionPop"
    )
    val fillColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(fillColor, CircleShape)
            .border(
                width = 2.dp,
                color = if (isSelected) fillColor else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(16.dp)
                    .scale(pop)
            )
        }
    }
}

@Composable
private fun DeleteConfirmDialog(
    title: String = stringResource(R.string.history_delete_cycle_title),
    message: String = stringResource(R.string.history_delete_cycle_message),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.history_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.history_cancel))
            }
        }
    )
}

