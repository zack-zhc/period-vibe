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
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.example.periodvibe.ui.components.FrostedTopBar
import com.example.periodvibe.ui.components.NavBarRoundButton
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.frostedBackdropSource
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.components.rememberFrostedBackdrop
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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

// 历史页卡片圆角 token：周期卡 22dp（预览 .cyc-card）；编辑行卡 20dp（.erow-card）
private val CycleCardShape = RoundedCornerShape(22.dp)
private val HistoryCardShape = RoundedCornerShape(20.dp)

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
    // 列表滚动状态：驱动悬浮导航的材质层/标题渐显与大标题视差（预览 chromeTick）
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // 滚动像素偏移（由大标题 onGloballyPositioned 实测，静止为 0）
    val scrollY = remember { mutableStateOf(0f) }
    // 磨砂顶栏的 backdrop 录制层 + iOS 橡皮筋过滚（共享组件）
    val backdrop = rememberFrostedBackdrop()
    val rubberBand = rememberIosRubberBand(listState)
    // 空状态滚动体：无数据时磨砂顶栏与橡皮筋仍接入（返回钮常在、页面可拖拽过滚回弹）
    val emptyScroll = rememberScrollState()
    val emptyBand = rememberIosRubberBand(emptyScroll)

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

    Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            EditModeBottomBar(
                visible = isEditMode,
                selectedCount = selectedCycles.size,
                onDeleteClick = { viewModel.showDeleteSelectedDialog() }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        Box(
            // edge-to-edge：底部 inset 交给 LazyColumn contentPadding；横向挖孔在滚动体外消费
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) {
            when (val state = historyData) {
                is HistoryUiState.Loading -> {
                    LoadingState(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = paddingValues.calculateTopPadding())
                    )
                }
                is HistoryUiState.Success -> {
                    if (state.hasData) {
                        HistoryContent(
                            listState = listState,
                            scrollYState = scrollY,
                            backdrop = backdrop,
                            rubberBand = rubberBand,
                            topInset = paddingValues.calculateTopPadding(),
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
                            scrollState = emptyScroll,
                            backdrop = backdrop,
                            band = emptyBand,
                            contentTopInset = paddingValues.calculateTopPadding(),
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // 磨砂顶栏（共享组件）：模糊带 + 材质 + 返回/统计圆钮 + 编辑胶囊 + 渐显标题；
            // 空状态换接空状态滚动体——返回钮常在，材质跟空状态滚动/过滚渐显
            FrostedTopBar(
                backdrop = backdrop,
                // 两种滚动体类型不同（LazyColumn / Column），走 scrollPx 基础重载统一驱动
                scrollPx = {
                    if (hasData) {
                        if (listState.firstVisibleItemIndex > 0) {
                            Float.POSITIVE_INFINITY
                        } else {
                            listState.firstVisibleItemScrollOffset.toFloat()
                        }
                    } else {
                        emptyScroll.value.toFloat()
                    }
                },
                topInset = paddingValues.calculateTopPadding(),
                rubberBand = if (hasData) rubberBand else emptyBand,
                leading = {
                    NavBarRoundButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBackIos,
                        iconSize = 20.dp,
                        contentDescription = stringResource(R.string.history_back),
                        onClick = onNavigateBack
                    )
                },
                trailing = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!isEditMode) {
                            NavBarRoundButton(
                                icon = Icons.Rounded.BarChart,
                                contentDescription = stringResource(R.string.stat_title),
                                onClick = onNavigateToStatistics
                            )
                        }
                        // 编辑/取消：iOS 导航栏文字动作（主色无底胶囊）；空状态无内容可编辑，隐藏
                        if (hasData) {
                            NavTextPill(
                                text = stringResource(
                                    if (isEditMode) R.string.history_cancel else R.string.history_edit
                                ),
                                onClick = { viewModel.toggleEditMode() }
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            letterSpacing = (-0.17).sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            )
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    if (showDeleteDialog != null) {
        IosAlertDialog(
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
        IosAlertDialog(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(R.string.history_delete_selected_message, selectedCycles.size),
            onConfirm = { viewModel.deleteSelectedCycles() },
            onDismiss = { viewModel.hideDeleteSelectedDialog() }
        )
    }

    if (showDeleteRecordDialog != null) {
        IosAlertDialog(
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
}

// 导航文字胶囊（编辑/取消）：主色文字，按压缩放 0.92 + tint 底（预览 .nav-pill）
@Composable
private fun NavTextPill(text: String, onClick: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(100),
        label = "navPillScale"
    )
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(PillShape)
            .background(
                if (pressed) {
                    // 导航动作色 = iOS systemBlue（色彩体系中的 secondary）
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 15.5.sp,
                letterSpacing = (-0.15).sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
internal fun HistoryContent(
    listState: androidx.compose.foundation.lazy.LazyListState,
    scrollYState: androidx.compose.runtime.MutableState<Float>,
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer,
    rubberBand: IosRubberBandState,
    topInset: Dp = 0.dp,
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
    // 大标题静止位置（首次布局记录），滚动偏移 = 静止位置 - 当前位置
    var restY by remember { mutableStateOf<Float?>(null) }

    LazyColumn(
        state = listState,
        // 录制屏幕空间画面供磨砂顶栏重绘模糊（须在滚动体修饰符之外）
        modifier = modifier
            .frostedBackdropSource(backdrop)
            .iosRubberBandSource(rubberBand),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(
            top = topInset + 68.dp,
            bottom = 16.dp + contentBottomInset + if (isEditMode) 100.dp else 0.dp
        )
    ) {
        // iOS 大标题 + 副标题（浏览态；编辑态收起）
        if (!isEditMode) {
            item {
                val y = scrollYState.value
                val density = LocalDensity.current
                val px64 = with(density) { 64.dp.toPx() }
                val px20 = with(density) { 20.dp.toPx() }
                val px52 = with(density) { 52.dp.toPx() }
                val t = (y / px64).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .onGloballyPositioned { coords ->
                            val y = coords.positionInRoot().y
                            val rest = restY ?: y.also { restY = it }
                            scrollYState.value = (rest - y).coerceAtLeast(0f)
                        }
                        .graphicsLayer {
                            translationY = y * 0.35f - y * t * 0.55f
                            scaleX = 1f - t * 0.22f
                            scaleY = 1f - t * 0.22f
                            alpha = 1f - ((y - px20) / px52).coerceIn(0f, 1f)
                        },
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 34.sp,
                            lineHeight = 37.sp,
                            letterSpacing = (-0.75).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.history_large_sub),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 14.sp,
                            letterSpacing = 0.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // 统计 2×2 瓷砖：编辑模式隐藏，带 spring 显隐动画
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

// ============================================================================
// 统计 2×2 瓷砖（预览 .stats-grid/.stat-tile）：白卡 20dp 圆角，
// 标签行 = 8dp 彩点 + 12sp SemiBold 浅色；数值 27sp Bold 负字距 tabular，单位 13sp 浅色
// ============================================================================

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
    val primary = MaterialTheme.colorScheme.primary
    val destructive = MaterialTheme.colorScheme.error
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val unitDays = stringResource(R.string.history_unit_days)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StatTile(
                label = stringResource(R.string.history_total_cycles),
                chipColor = primary,
                value = "$totalCycles",
                valueColor = primary,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.history_avg_cycle),
                chipColor = destructive,
                value = avgCycleLength?.toString() ?: "--",
                unit = unitDays,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StatTile(
                label = stringResource(R.string.history_avg_period),
                chipColor = primary,
                value = avgPeriodLength?.toString() ?: "--",
                unit = unitDays,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.history_cycle_range),
                chipColor = faint,
                value = if (longestCycle != null && shortestCycle != null) {
                    "$shortestCycle – $longestCycle"
                } else {
                    "--"
                },
                unit = unitDays,
                valueSize = 22.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    chipColor: Color,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    valueSize: androidx.compose.ui.unit.TextUnit = 27.sp
) {
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(chipColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = faint
                )
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = valueSize,
                        lineHeight = valueSize,
                        letterSpacing = (-0.55).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            letterSpacing = 0.sp
                        ),
                        fontWeight = FontWeight.Medium,
                        color = faint,
                        modifier = Modifier.padding(start = 3.dp, bottom = 1.dp)
                    )
                }
            }
        }
    }
}

// iOS 芯片（预览 .chip）：11.5sp SemiBold，tint-soft 底 + 主色文字；neutral 变体 track 底 + 二级文字
@Composable
private fun HistoryChip(text: String, neutral: Boolean = false) {
    Surface(
        shape = PillShape,
        color = if (neutral) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        },
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp
            ),
            color = if (neutral) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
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
    dotSize: Dp = 9.dp,
    dotSpacing: Dp = 5.dp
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
    scrollState: ScrollState = rememberScrollState(),
    backdrop: GraphicsLayer = rememberFrostedBackdrop(),
    band: IosRubberBandState = rememberIosRubberBand(scrollState),
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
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

    // 内容不足一屏时保持原设计的垂直居中，高于一屏自然滚动：
    // minHeight = 视口高 - 上下预留（磨砂顶栏高 + 原 24dp 边距 + 底部 inset）
    val density = LocalDensity.current
    var viewportHeight by remember { mutableStateOf(0.dp) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeight = with(density) { it.height.toDp() } }
            // 与有数据页同一套磨砂三件套：录制 backdrop、接橡皮筋，
            // 内容不足一屏时仍可拖拽过滚回弹
            .frostedBackdropSource(backdrop)
            .iosRubberBandSource(band)
            .verticalScroll(scrollState)
            // edge-to-edge：顶部预留磨砂顶栏高度（状态栏 + 46dp），环不钻到顶栏下；
            // 底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
            .padding(
                start = 32.dp,
                end = 32.dp,
                top = contentTopInset + 46.dp + 24.dp,
                bottom = 24.dp + contentBottomInset
            )
            .defaultMinSize(
                minHeight = (viewportHeight - contentTopInset - 46.dp - 48.dp - contentBottomInset)
                    .coerceAtLeast(0.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 未点亮的周期环：四段低透明弧 + 同心涟漪，环心即标题画框（预览 320px 画框）
        Box(
            modifier = Modifier.size(320.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rippleStroke = 1.5.dp.toPx()
                drawCircle(
                    color = rippleInner,
                    radius = 128.dp.toPx(),
                    style = Stroke(rippleStroke)
                )
                drawCircle(
                    color = rippleOuter,
                    radius = 152.dp.toPx(),
                    style = Stroke(rippleStroke)
                )

                val ringDiameter = 192.dp.toPx()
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
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.history_empty_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 25.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .alpha(titleRise)
                    .offset(y = 16.dp * (1f - titleRise))
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = stringResource(R.string.history_empty_message),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(max = 250.dp)
                .alpha(messageRise)
                .offset(y = 16.dp * (1f - messageRise))
        )

        Spacer(modifier = Modifier.height(30.dp))

        // CTA：260×54 主色胶囊 + 粉色光晕（预览 .empty-cta）
        val ctaInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val ctaPressed by ctaInteraction.collectIsPressedAsState()
        val ctaScale by animateFloatAsState(
            targetValue = if (ctaPressed) 0.96f else 1f,
            animationSpec = tween(100),
            label = "emptyCtaScale"
        )
        Button(
            onClick = onNavigateHomeToRecord,
            interactionSource = ctaInteraction,
            shape = PillShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp
            ),
            modifier = Modifier
                .width(260.dp)
                .graphicsLayer {
                    scaleX = ctaScale
                    scaleY = ctaScale
                }
                .shadow(
                    elevation = 6.dp,
                    shape = PillShape,
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                    clip = false
                )
                .height(54.dp)
                .alpha(ctaRise)
                .offset(y = 16.dp * (1f - ctaRise))
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.history_go_record),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.5.sp,
                    letterSpacing = (-0.15).sp
                ),
                fontWeight = FontWeight.Bold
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

    // 按压缩放 0.98（预览 .cyc-card:active）
    val cardInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val cardPressed by cardInteraction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (cardPressed) 0.98f else 1f,
        animationSpec = tween(120),
        label = "cycCardScale"
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .then(
                if (!isEditMode) {
                    Modifier.combinedClickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = cardInteraction,
                        indication = null,
                        onClick = onClick
                    )
                }
            ),
        // 预览 .cyc-card：白卡无描边无阴影
        shape = CycleCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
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

                // 预览 .cyc-icon：40dp tint-soft 圆 + 主色水滴
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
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
                            text = stringResource(R.string.history_period_days, cycleWithRecords.periodDaysCount)
                        )
                        if (flowDisplayText.isNotEmpty()) {
                            HistoryChip(text = flowDisplayText, neutral = true)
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

            // 节奏点带：卡片的数据指纹（点数 = 经期天数，透明度 = 当日经量；预览 9dp/5dp）
            RhythmDotStrip(
                records = cycleWithRecords.records,
                color = periodColor,
                dotSize = 9.dp,
                dotSpacing = 5.dp,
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
    // 按压缩放 0.98（预览 .erow:active .erow-card）
    val rowInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val rowPressed by rowInteraction.collectIsPressedAsState()
    val rowScale by animateFloatAsState(
        targetValue = if (rowPressed) 0.98f else 1f,
        animationSpec = tween(120),
        label = "erowScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = onClick
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SelectionCheckbox(isSelected = isSelected)

        // 预览 .erow-card：20dp 圆角、发丝描边；选中 = tint-soft 底 + 主色描边
        Surface(
            shape = HistoryCardShape,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(
                width = 1.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
                }
            ),
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    scaleX = rowScale
                    scaleY = rowScale
                }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = monthYearText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        letterSpacing = (-0.15).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = cycleWithRecords.dateRangeWithoutYear(locale) + " · " +
                        stringResource(R.string.history_period_length, cycleWithRecords.periodDaysCount),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // 节奏点带（8dp 小点变体）：批量选择时快速识别周期
                RhythmDotStrip(
                    records = cycleWithRecords.records,
                    color = periodColor,
                    dotSize = 8.dp,
                    dotSpacing = 5.dp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectionCheckbox(isSelected: Boolean) {
    // 对勾 pop：damping 0.55 弹簧弹入（预览 .chk svg pop）
    val pop by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "selectionPop"
    )
    // 预览 .chk：26dp 圆、2dp outline 描边；选中 = 主色实底 + 主色描边 + 白勾
    Box(
        modifier = Modifier
            .size(26.dp)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                CircleShape
            )
            .border(
                width = 2.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                },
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
                    .size(15.dp)
                    .scale(pop)
            )
        }
    }
}

// ============================================================================
// iOS 风格警示框（预览 .alert）：暗 scrim 聚焦 + 居中 272dp 半透明卡（14dp 圆角），
// 标题 17sp Bold / 正文 13sp 二级 / 发丝分割的横向按钮行（取消常规主色 | 删除 destructive 加粗）；
// 弹簧 0.86→1 缩放进出（§7 空间一致：中心缩放）
// ============================================================================

@Composable
private fun IosAlertDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val hairline = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.14f)
    // 全屏覆盖层（非独立窗口）：叠在 Scaffold 之上，scrim 聚焦 + 居中警示卡
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(10f)
    ) {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }
        val progress by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "alertProgress"
        )
        val scrimInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        val blockInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    MaterialTheme.colorScheme.scrim.copy(
                        alpha = (if (isDark) 0.55f else 0.32f) * progress
                    )
                )
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(272.dp)
                    .graphicsLayer {
                        scaleX = 0.86f + 0.14f * progress
                        scaleY = 0.86f + 0.14f * progress
                        alpha = progress
                    }
                    .clip(RoundedCornerShape(14.dp))
                    // 设计稿为 blur(20px)+0.86 毛玻璃；Android 无背景模糊，提高不透明度补偿，避免透出底色发灰
                    .background(
                        if (isDark) {
                            Color(0xFF1E1E20).copy(alpha = 0.95f)
                        } else {
                            Color.White.copy(alpha = 0.93f)
                        }
                    )
                    // 卡片自身消费点击，避免穿透到 scrim
                    .clickable(
                        interactionSource = blockInteraction,
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            letterSpacing = (-0.17).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            letterSpacing = 0.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(hairline)
                )
                Row(modifier = Modifier.fillMaxWidth().height(44.dp)) {
                    AlertButton(
                        text = stringResource(R.string.history_cancel),
                        destructive = false,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(hairline)
                    )
                    AlertButton(
                        text = stringResource(R.string.history_delete),
                        destructive = true,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertButton(
    text: String,
    destructive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            // Row 默认顶端对齐，不撑满行高按钮文字会贴顶而非垂直居中
            .fillMaxHeight()
            .background(
                if (pressed) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.5.sp,
                letterSpacing = (-0.16).sp
            ),
            fontWeight = if (destructive) FontWeight.SemiBold else FontWeight.Normal,
            color = if (destructive) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            }
        )
    }
}

