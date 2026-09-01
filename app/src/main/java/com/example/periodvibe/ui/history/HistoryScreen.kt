package com.example.periodvibe.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CycleWithRecords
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
import com.example.periodvibe.ui.theme.PillShape
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

// 历史页卡片统一圆角：与设计稿 rounded-xl (3rem = 48dp) 一致
private val HistoryCardShape = RoundedCornerShape(48.dp)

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
    darkTheme: Boolean = isSystemInDarkTheme(),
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
                        TextButton(onClick = { viewModel.toggleEditMode() }) {
                            Text(
                                text = if (isEditMode) stringResource(R.string.history_cancel) else stringResource(R.string.history_edit),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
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
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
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
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        EmptyState(
                            onNavigateHomeToRecord = onNavigateHomeToRecord,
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
                onSave = { date, flowLevel ->
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        val updatedRecord = showEditDialog!!.copy(
                            date = date,
                            flowLevel = flowLevel
                        )
                        viewModel.updateDailyRecord(updatedRecord)
                    }
                }
            )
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
    modifier: Modifier = Modifier
) {
    val cyclesByYear = remember(cycles) {
        cycles.groupBy { it.year }.toSortedMap(reverseOrder())
    }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 第一行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatCard(
                icon = Icons.Filled.History,
                iconColor = MaterialTheme.colorScheme.primary,
                label = stringResource(R.string.history_total_cycles),
                value = "$totalCycles",
                valueColor = MaterialTheme.colorScheme.primary,
                valueStyle = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = Icons.Rounded.Timelapse,
                iconColor = follicular,
                label = stringResource(R.string.history_avg_cycle),
                value = avgCycleLength?.toString() ?: "--",
                valueColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.headlineSmallEmphasized,
                unit = stringResource(R.string.history_unit_days),
                modifier = Modifier.weight(1f)
            )
        }

        // 第二行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatCard(
                icon = Icons.Filled.WaterDrop,
                iconColor = if (isDark) CalendarPeriodDark else CalendarPeriodLight,
                label = stringResource(R.string.history_avg_period),
                value = avgPeriodLength?.toString() ?: "--",
                valueColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.headlineSmallEmphasized,
                unit = stringResource(R.string.history_unit_days),
                modifier = Modifier.weight(1f)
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
                valueStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                unit = stringResource(R.string.history_unit_days),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    valueColor: Color,
    valueStyle: TextStyle,
    unit: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = HistoryCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = value,
                    style = valueStyle,
                    color = valueColor
                )
                if (unit != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryChip(text: String) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        // 无数据态欢迎卡：白色圆角大卡，靠上对齐，内容窄栏
        Surface(
            shape = HistoryCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // 大圆形主色图标容器（淡主色底 + 主色 filled 图标）
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(R.string.history_empty_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.history_empty_message),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 260.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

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
                    modifier = Modifier.fillMaxWidth()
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
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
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
        shape = HistoryCardShape,
        color = if (isSelected) periodColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = if (isSelected) 2.dp else 0.dp,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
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
                        text = cycleWithRecords.dateRangeWithoutYear,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HistoryChip(text = stringResource(R.string.history_period_days, cycleWithRecords.periodDaysCount))
                        if (flowDisplayText.isNotEmpty()) {
                            HistoryChip(text = flowDisplayText)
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
    val periodColor = if (isDark) CalendarPeriodDark else CalendarPeriodLight
    val locale = LocalLocale.current.platformLocale
    val isChinese = locale.language == Locale.CHINESE.language
    val monthYearFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(if (isChinese) "yyyy年M月" else "MMM yyyy", locale)
    }
    val monthYearText = cycleWithRecords.cycle.startDate.format(monthYearFormatter)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SelectionCheckbox(isSelected = isSelected)

        Surface(
            shape = HistoryCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp,
            shadowElevation = 1.dp,
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = monthYearText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CycleLengthPill(
                        cycleLengthDays = cycleWithRecords.cycleLengthDays,
                        periodColor = periodColor
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = cycleWithRecords.dateRangeWithoutYear,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.history_period_length, cycleWithRecords.periodDaysCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionCheckbox(isSelected: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        border = BorderStroke(
            width = 2.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.size(24.dp)
    ) {
        if (isSelected) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CycleLengthPill(
    cycleLengthDays: Int?,
    periodColor: Color
) {
    Surface(
        shape = PillShape,
        color = periodColor.copy(alpha = 0.2f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(periodColor)
            )
            Text(
                text = stringResource(R.string.history_period_days, cycleLengthDays ?: 0),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = periodColor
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
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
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

