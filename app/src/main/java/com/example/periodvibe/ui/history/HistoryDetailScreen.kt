package com.example.periodvibe.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.ConfirmDialog
import com.example.periodvibe.ui.components.EditPeriodDialog
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.isCompactHeightWindow
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.util.Locale

// ============================================================================
// 经期详情页
//
// 列表负责"扫描与定位"，这一页负责"看每日记录 / 编辑 / 删除"：
// - 顶栏：返回（双栏详情栏里隐藏）+ 日期区间 + 溢出菜单（调整起止日 / 删除这次经期）；
// - 概览卡（primaryContainer，与列表页概览同族）：本次的周期长度 / 经期天数 / 经量；
// - 每日记录：整行点按编辑，左滑露出「编辑 / 删除」动作按钮（滑到底直接触发删除），
//   行尾溢出菜单是等价的非手势入口；
// - 状态：加载 / 读取失败（可重试）/ 已被删除（给返回出口）/ 正常。
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryExpressiveDetailScreen(
    cycleId: Long,
    listDetailPane: Boolean,
    onNavigateBack: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(cycleId) { viewModel.bind(cycleId) }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val deleteErrorRes by viewModel.deleteError.collectAsStateWithLifecycle()

    // 删除成功后回列表 / 回到详情栏占位：由导航层决定具体去向
    LaunchedEffect(screenState.isDeleted) { if (screenState.isDeleted) onDeleted() }

    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    val locale = LocalConfiguration.current.locales[0]
    val title = when (val s = state) {
        is HistoryDetailUiState.Success -> s.cycle.dateRangeFormatted(locale)
        else -> stringResource(R.string.history_detail_title)
    }
    val deleteErrorText = deleteErrorRes?.let { stringResource(it) }
    var menuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = bottomBarContentWindowInsets(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                },
                navigationIcon = {
                    // 双栏详情栏不出返回箭头：返回语义交给列表栏与系统返回
                    if (!listDetailPane) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.history_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                actions = {
                    if (state is HistoryDetailUiState.Success) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.history_detail_actions),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AppMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                AppMenuItem(
                                    text = stringResource(R.string.history_edit_period_action),
                                    leadingIcon = Icons.Rounded.Edit,
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.requestEditPeriod()
                                    }
                                )
                                AppMenuItem(
                                    text = stringResource(R.string.history_detail_delete_cycle),
                                    leadingIcon = Icons.Rounded.Delete,
                                    destructive = true,
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.requestDeleteCycle()
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { innerPadding ->
        when (val current = state) {
            is HistoryDetailUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            is HistoryDetailUiState.Error -> HistoryDetailStatus(
                title = stringResource(R.string.history_error_title),
                message = stringResource(current.messageRes),
                actionLabel = stringResource(R.string.history_retry),
                onAction = { viewModel.retry() },
                modifier = Modifier.padding(innerPadding)
            )

            is HistoryDetailUiState.NotFound -> HistoryDetailStatus(
                title = stringResource(R.string.history_detail_not_found),
                message = null,
                actionLabel = stringResource(R.string.history_detail_back_to_list),
                onAction = onNavigateBack,
                icon = Icons.Rounded.History,
                modifier = Modifier.padding(innerPadding)
            )

            is HistoryDetailUiState.Success -> HistoryDetailContent(
                state = current,
                topInset = innerPadding.calculateTopPadding(),
                bottomInset = innerPadding.calculateBottomPadding(),
                onRecordEdit = viewModel::requestEditRecord,
                onRecordDelete = viewModel::requestDeleteRecord,
                // 双栏详情栏：列表栏已有 primaryContainer 概览卡，详情这里改中性卡，
                // 避免两栏各有一块高饱和 hero 互相抢焦点；单栏整页仍用品牌 hero
                useTonalHero = listDetailPane
            )
        }
    }

    // ---------------- 确认弹窗 ----------------
    val deleteErrorContent: (@Composable ColumnScope.() -> Unit)? = if (deleteErrorText != null) {
        {
            Text(
                text = deleteErrorText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    } else {
        null
    }
    if (screenState.showDeleteCycleDialog) {
        ConfirmDialog(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(R.string.history_delete_cycle_message),
            confirmText = stringResource(R.string.history_delete),
            cancelText = stringResource(R.string.history_cancel),
            onConfirm = viewModel::confirmDeleteCycle,
            onDismiss = {
                if (!screenState.isDeleting) viewModel.hideDeleteCycleDialog()
            },
            destructive = true,
            content = deleteErrorContent
        )
    }
    screenState.showDeleteRecordDialog?.let { recordId ->
        ConfirmDialog(
            title = stringResource(R.string.history_delete_record_title),
            message = stringResource(R.string.history_delete_record_message),
            confirmText = stringResource(R.string.history_delete),
            cancelText = stringResource(R.string.history_cancel),
            onConfirm = { viewModel.confirmDeleteRecord(recordId) },
            onDismiss = {
                if (!screenState.isDeleting) viewModel.hideDeleteRecordDialog()
            },
            destructive = true,
            content = deleteErrorContent
        )
    }

    // ---------------- 编辑记录 / 调整起止日 ----------------
    screenState.editRecord?.let { record ->
        RecordSheetM3(
            initialDate = record.date,
            initialFlowLevel = record.flowLevel,
            hasCurrentCycle = true,
            existingRecord = record,
            onDismiss = viewModel::hideEditRecord,
            onSave = { date, flowLevel, symptoms, mood, note ->
                viewModel.saveEditedRecord(record, date, flowLevel, symptoms, mood, note)
            }
        )
    }
    val success = state as? HistoryDetailUiState.Success
    if (screenState.showEditPeriod && success != null) {
        EditPeriodDialog(
            cycle = success.cycle.cycle,
            records = success.cycle.records,
            occupiedRanges = success.occupiedRanges,
            onConfirm = { start, end -> viewModel.confirmEditPeriod(start, end) },
            onDismiss = viewModel::hideEditPeriod
        )
    }
}

@Composable
private fun HistoryDetailStatus(
    title: String,
    message: String?,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
            }
            Text(
                text = title,
                style = AppType.cardTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

// ============================================================================
// 详情内容（独立出来供预览复用）
// ============================================================================

@Composable
internal fun HistoryDetailContent(
    state: HistoryDetailUiState.Success,
    topInset: Dp,
    bottomInset: Dp,
    onRecordEdit: (DailyRecord) -> Unit,
    onRecordDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
    useTonalHero: Boolean = false
) {
    val compactHeight = isCompactHeightWindow()
    // 同一分组里只留一行滑开：动作按钮是原地露出的，多行同时开着会互相打架
    var revealedRecordId by remember { mutableStateOf<Long?>(null) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = HistoryContentMaxWidth)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(
                    // 与历史列表同一套 M3 list 边距：列表组容器 16dp，行内再按 16/24 取值
                    start = 16.dp,
                    end = 16.dp,
                    top = topInset + 8.dp,
                    bottom = bottomInset + 32.dp
                )
        ) {
            HistoryDetailSummaryCard(
                cycle = state.cycle,
                compactHeight = compactHeight,
                useTonalHero = useTonalHero,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_daily_records),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.history_record_count_format,
                        state.cycle.records.size,
                        state.cycle.records.size
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (state.cycle.records.isEmpty()) {
                HistoryDetailNoRecords()
            } else {
                // 每日记录也是一个 M3 Expressive 分段组：2dp gap + 16/4dp 分段圆角，不用 divider
                Column(verticalArrangement = Arrangement.spacedBy(HistorySegmentGap)) {
                    state.cycle.records.forEachIndexed { index, record ->
                        // 按记录 id 固定每行身份：删除一行后，滑动手势/分片形状不会串到下一行
                        key(record.id) {
                            HistoryRecordRow(
                                record = record,
                                shape = historySegmentShape(
                                    index = index,
                                    lastIndex = state.cycle.records.lastIndex,
                                    selected = false
                                ),
                                revealed = revealedRecordId == record.id,
                                onRevealedChange = { isRevealed ->
                                    revealedRecordId = when {
                                        isRevealed -> record.id
                                        revealedRecordId == record.id -> null
                                        else -> revealedRecordId
                                    }
                                },
                                onEditClick = {
                                    revealedRecordId = null
                                    onRecordEdit(record)
                                },
                                onDeleteClick = {
                                    revealedRecordId = null
                                    onRecordDelete(record.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryDetailNoRecords() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.history_detail_records_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.history_detail_records_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * 详情概览卡：本次经期的核心读数。
 *
 * 三种形态都有内容、没有破折号占位：
 * - 已完结且有下一次：周期长度；
 * - 进行中：本次经期已记录的天数（"本次经期"）；
 * - 已完结但还没有下一次：经期长度 + "记录下一次后计算周期长度"。
 */
@Composable
private fun HistoryDetailSummaryCard(
    cycle: CycleWithRecords,
    compactHeight: Boolean,
    useTonalHero: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val contentColor = if (useTonalHero) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val supportingColor = if (useTonalHero) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        extendedColors.onPrimaryContainerSupporting
    }
    val cycleLength = cycle.cycleLengthDays
    val periodDays = cycle.periodDaysCount
    val inProgress = cycle.cycle.endDate == null
    val flowText = when (cycle.averageFlowLevel) {
        FlowLevel.LIGHT -> stringResource(R.string.history_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.history_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.history_flow_heavy)
        null -> ""
    }
    val periodChip = if (periodDays > 0) {
        pluralStringResource(R.plurals.history_period_days_chip, periodDays, periodDays)
    } else {
        null
    }

    val value: Int
    val label: String
    val digest: String
    when {
        cycleLength != null -> {
            value = cycleLength
            label = stringResource(R.string.history_cycle_length_label)
            digest = listOfNotNull(periodChip, flowText.takeIf { it.isNotEmpty() })
                .joinToString(" · ")
        }

        inProgress -> {
            value = cycle.durationDays
            label = stringResource(R.string.history_detail_current_period)
            digest = listOfNotNull(
                periodChip,
                flowText.takeIf { it.isNotEmpty() },
                stringResource(R.string.history_cycle_in_progress)
            ).joinToString(" · ")
        }

        else -> {
            value = periodDays
            label = stringResource(R.string.history_detail_period_length)
            digest = stringResource(R.string.history_detail_cycle_length_pending)
        }
    }

    Surface(
        shape = CardShape,
        color = if (useTonalHero) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        // 中性卡面与页面只有 1.13:1 的明度差，补 1dp 描边保证边界可辨
        border = if (useTonalHero) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compactHeight) 20.dp else 24.dp,
                vertical = if (compactHeight) 16.dp else 20.dp
            )
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = localizedNumber(value, locale),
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
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = supportingColor
            )
            if (digest.isNotEmpty()) {
                Text(
                    text = digest,
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

// ============================================================================
// 预览
// ============================================================================

@Composable
private fun HistoryDetailPreviewContent(state: HistoryDetailUiState.Success) {
    Scaffold(
        contentWindowInsets = bottomBarContentWindowInsets(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.cycle.dateRangeFormatted(LocalConfiguration.current.locales[0])
                    )
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.history_detail_actions)
                        )
                    }
                }
            )
        }
    ) { inner ->
        HistoryDetailContent(
            state = state,
            topInset = inner.calculateTopPadding(),
            bottomInset = inner.calculateBottomPadding(),
            onRecordEdit = {},
            onRecordDelete = {}
        )
    }
}

@Preview(showBackground = true, name = "经期详情")
@Composable
private fun HistoryDetailPreview() {
    PeriodVibeTheme {
        HistoryDetailPreviewContent(previewDetailState())
    }
}

@Preview(
    showBackground = true,
    name = "经期详情 · 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HistoryDetailDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryDetailPreviewContent(previewDetailState())
    }
}

@Preview(
    showBackground = true,
    name = "经期详情 · 宽栏",
    widthDp = 700,
    heightDp = 820
)
@Composable
private fun HistoryDetailWidePreview() {
    PeriodVibeTheme {
        HistoryDetailPreviewContent(previewDetailState())
    }
}

@Preview(showBackground = true, name = "经期详情 · 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun HistoryDetailLandscapePreview() {
    PeriodVibeTheme {
        HistoryDetailPreviewContent(previewDetailState())
    }
}
