package com.example.periodvibe.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.periodvibe.R
import com.example.periodvibe.LocalizedAppContent
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.ui.home.NewCycleConfirmationDialog
import com.example.periodvibe.ui.home.RecordBottomSheetContent
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.PillShape
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onDateClick: (java.time.LocalDate) -> Unit,
    // edge-to-edge：Scaffold insets 交给滚动体 contentPadding 与 FAB 避让，不在外层裁剪视口
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val calendarPages by viewModel.calendarPages.collectAsStateWithLifecycle()
    val currentYearMonth by viewModel.currentYearMonth.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val activeCycle by viewModel.activeCycle.collectAsStateWithLifecycle()
    val showEndCycleDialog by viewModel.showEndCycleDialog.collectAsStateWithLifecycle()
    val showNewCycleConfirmation by viewModel.showNewCycleConfirmation.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    var showRecordSheet by remember { mutableStateOf(false) }
    var recordDate by remember { mutableStateOf(java.time.LocalDate.now()) }
    var recordMode by remember { mutableStateOf(RecordMode.AUTO) }

    val hasCurrentCycle = activeCycle?.isCurrentCycle == true

    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessageText = errorMessageRes?.let { stringResource(it) }

    // 保存/结束周期失败时通过 Snackbar 反馈
    LaunchedEffect(errorMessageText) {
        errorMessageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeError()
        }
    }

    // 回到前台时刷新缓存的月份数据，避免其他页面（如历史页）修改后被旧缓存覆盖
    LifecycleResumeEffect(Unit) {
        viewModel.refreshAllCachedMonths()
        onPauseOrDispose { }
    }

    // 生成一个足够大的月份范围作为 Pager 的页面
    val startMonth = remember { YearMonth.now().minusMonths(120) } // 10年前
    val endMonth = remember { YearMonth.now().plusMonths(120) }  // 10年后
    val totalMonths = remember {
        val years = endMonth.year - startMonth.year
        years * 12 + (endMonth.monthValue - startMonth.monthValue + 1)
    }
    val initialPage = remember {
        val now = YearMonth.now()
        val years = now.year - startMonth.year
        years * 12 + (now.monthValue - startMonth.monthValue)
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        initialPageOffsetFraction = 0f,
        pageCount = { totalMonths }
    )

    val coroutineScope = rememberCoroutineScope()

    // 当前页面显示的 YearMonth
    val currentPageYearMonth by remember {
        derivedStateOf {
            startMonth.plusMonths(pagerState.currentPage.toLong())
        }
    }

    // 当 Pager 页面停稳后通知 ViewModel，避免动画/快速滑动时逐页重复触发
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, isScrolling) ->
                if (!isScrolling) {
                    viewModel.onPageChanged(startMonth.plusMonths(page.toLong()))
                }
            }
    }

    // 当 ViewModel 的 currentYearMonth 变化时（比如点击"今天"按钮），同步 Pager
    LaunchedEffect(currentYearMonth) {
        val targetPage = (currentYearMonth.year - startMonth.year) * 12 +
            (currentYearMonth.monthValue - startMonth.monthValue)
        if (targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val todayYearMonth = remember { YearMonth.now() }
    val isCurrentMonth = currentPageYearMonth == todayYearMonth

    Box(
        // edge-to-edge：横向挖孔/系统栏为永久遮挡，在滚动体外消费（FAB 随之避开）；纵向 inset 交给滚动体
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        // 与 MainActivity 判定 rail 的方式一致：按内容区宽度切布局，不依赖 WindowSizeClass
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // rail 可见且内容区足够宽 → 双栏一屏布局；否则维持手机单栏。
            // 阈值 700dp 覆盖展开的折叠屏：Pixel 9 Pro Fold 展开后屏宽约 791dp，扣除 rail 约 80dp 后内容区约 711dp
            val twoPane = maxWidth >= 700.dp
            // 700~840dp 为紧凑双栏（展开折叠屏）：收窄页边距/栏间距与右栏宽度，避免日历格子被压得过小
            val compactTwoPane = twoPane && maxWidth < 840.dp

            Column(
                // edge-to-edge：底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
                modifier = if (twoPane) {
                    // 双栏：一屏放下，内容整体居中；高度不足时可滚动兜底
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = if (compactTwoPane) 16.dp else 24.dp,
                            top = contentPadding.calculateTopPadding() + 16.dp,
                            end = if (compactTwoPane) 16.dp else 24.dp,
                            bottom = 16.dp + contentPadding.calculateBottomPadding()
                        )
                } else {
                    Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 20.dp,
                            top = contentPadding.calculateTopPadding() + 16.dp,
                            end = 20.dp,
                            bottom = 16.dp + contentPadding.calculateBottomPadding()
                        )
                },
                verticalArrangement = if (twoPane) Arrangement.Top else Arrangement.spacedBy(16.dp),
                horizontalAlignment = if (twoPane) Alignment.CenterHorizontally else Alignment.Start
            ) {
                CalendarContent(
                    twoPane = twoPane,
                    compactTwoPane = compactTwoPane,
                    pagerState = pagerState,
                    startMonth = startMonth,
                    currentPageYearMonth = currentPageYearMonth,
                    calendarPages = calendarPages,
                    selectedDate = selectedDate,
                    activeCycle = activeCycle,
                    onDateClick = { date ->
                        viewModel.selectDate(date)
                        onDateClick(date)
                    },
                    onPreviousMonth = {
                        coroutineScope.launch {
                            if (pagerState.currentPage > 0) {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }
                    },
                    onNextMonth = {
                        coroutineScope.launch {
                            if (pagerState.currentPage < totalMonths - 1) {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    onRecordClick = { date ->
                        recordDate = date
                        recordMode = RecordMode.AUTO
                        showRecordSheet = true
                    },
                    onEndCycleClick = { viewModel.showEndCycleDialog() },
                    onNewCycleClick = { date ->
                        recordDate = date
                        recordMode = RecordMode.NEW_CYCLE
                        showRecordSheet = true
                    },
                    onEditClick = { date ->
                        recordDate = date
                        recordMode = RecordMode.EDIT
                        showRecordSheet = true
                    }
                )

                if (!twoPane) {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        // 今天按钮 ExtendedFAB - 仅在不在当前月份时显示
        if (!isCurrentMonth) {
            ExtendedFloatingActionButton(
                onClick = { viewModel.navigateToToday() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    // FAB 悬浮不随滚动：显式避开底部系统 inset，避免压在手势条上
                    .padding(
                        end = 20.dp,
                        bottom = 20.dp + contentPadding.calculateBottomPadding()
                    ),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = PillShape,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.cal_today_fab),
                        style = MaterialTheme.typography.labelLargeEmphasized
                    )
                }
            )
        }

        // 操作失败的 Snackbar - FAB 可见时抬高，避免重叠
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (!isCurrentMonth) 104.dp else 24.dp)
        )
    }

    if (showEndCycleDialog) {
        EndCycleConfirmationDialog(
            onDismiss = { viewModel.hideEndCycleDialog() },
            onConfirm = {
                selectedDate?.let { date ->
                    viewModel.endCycle(date)
                }
            }
        )
    }

    if (showNewCycleConfirmation) {
        NewCycleConfirmationDialog(
            onDismiss = { viewModel.cancelNewCycle() },
            onConfirm = { viewModel.confirmNewCycle() }
        )
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // 获取选中日期的记录
    val selectedDateRecord by remember(selectedDate, currentPageYearMonth, calendarPages) {
        derivedStateOf {
            selectedDate?.let { date ->
                val yearMonth = YearMonth.from(date)
                val uiState = calendarPages[yearMonth]
                if (uiState is CalendarUiState.Success) {
                    uiState.days
                        .filterIsInstance<CalendarDay.Data>()
                        .find { it.date == date }
                        ?.record
                } else {
                    null
                }
            }
        }
    }

    if (showRecordSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRecordSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            LocalizedAppContent {
                RecordBottomSheetContent(
                    initialDate = recordDate,
                    hasCurrentCycle = hasCurrentCycle,
                    existingRecord = selectedDateRecord,
                    onDismiss = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            showRecordSheet = false
                        }
                    },
                    onSave = { date, flowLevel, symptoms, mood, note ->
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            viewModel.saveRecord(
                                date = date,
                                mode = recordMode,
                                flowLevel = flowLevel,
                                existingRecord = selectedDateRecord,
                                symptoms = symptoms,
                                mood = mood,
                                note = note
                            )
                            showRecordSheet = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CalendarContent(
    twoPane: Boolean,
    compactTwoPane: Boolean,
    pagerState: androidx.compose.foundation.pager.PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: java.time.LocalDate?,
    activeCycle: com.example.periodvibe.domain.model.Cycle?,
    onDateClick: (java.time.LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRecordClick: (java.time.LocalDate) -> Unit,
    onEndCycleClick: () -> Unit,
    onNewCycleClick: (java.time.LocalDate) -> Unit,
    onEditClick: (java.time.LocalDate) -> Unit
) {
    val currentUiState = calendarPages[currentPageYearMonth]

    // 选中的日期在当前月才显示操作卡；否则显示空状态卡，避免翻页过渡时空白
    val selectedDayInMonth = if (currentUiState is CalendarUiState.Success && selectedDate != null) {
        currentUiState.days
            .filterIsInstance<CalendarDay.Data>()
            .find { it.date == selectedDate }
    } else {
        null
    }

    // 数据未就绪时整页留白（不再叠加 Bloom Loading），
    // 就绪后（双栏为两栏整体、单栏为整列）随过渡一起入场，避免下方卡片先于日历出现
    androidx.compose.animation.AnimatedContent(
        targetState = currentUiState is CalendarUiState.Success,
        transitionSpec = {
            val enter = fadeIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            val exit = fadeOut(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            enter togetherWith exit
        },
        contentKey = { it },
        label = "calendar_page"
    ) { isReady ->
        if (!isReady) {
            // 元素自带入场动画，加载期留白即可，不显示 spinner
            Box(Modifier.fillMaxWidth())
        } else if (twoPane) {
            // 大屏双栏：左栏月份+日历网格（随剩余宽度伸缩、封顶 560dp），右栏图例+详情卡固定宽度。
            // 紧凑双栏（展开折叠屏）收窄右栏到 300dp，把更多宽度留给日历
            val sidePanelWidth = if (compactTwoPane) 300.dp else 340.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp + 24.dp + sidePanelWidth),
                horizontalArrangement = Arrangement.spacedBy(if (compactTwoPane) 16.dp else 24.dp),
                verticalAlignment = Alignment.Top
            ) {
                CalendarMonthArea(
                    pagerState = pagerState,
                    startMonth = startMonth,
                    currentPageYearMonth = currentPageYearMonth,
                    calendarPages = calendarPages,
                    selectedDate = selectedDate,
                    onDateClick = onDateClick,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                )
                Column(
                    modifier = Modifier.width(sidePanelWidth),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CalendarSideArea(
                        selectedDayInMonth = selectedDayInMonth,
                        activeCycle = activeCycle,
                        onRecordClick = onRecordClick,
                        onEndCycleClick = onEndCycleClick,
                        onNewCycleClick = onNewCycleClick,
                        onEditClick = onEditClick
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CalendarMonthArea(
                    pagerState = pagerState,
                    startMonth = startMonth,
                    currentPageYearMonth = currentPageYearMonth,
                    calendarPages = calendarPages,
                    selectedDate = selectedDate,
                    onDateClick = onDateClick,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
                CalendarSideArea(
                    selectedDayInMonth = selectedDayInMonth,
                    activeCycle = activeCycle,
                    onRecordClick = onRecordClick,
                    onEndCycleClick = onEndCycleClick,
                    onNewCycleClick = onNewCycleClick,
                    onEditClick = onEditClick
                )
            }
        }
    }
}

// 月份头部 + 日历 Pager：单栏主列与双栏左栏共用
@Composable
private fun CalendarMonthArea(
    pagerState: androidx.compose.foundation.pager.PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: java.time.LocalDate?,
    onDateClick: (java.time.LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 月份头部 - 固定显示当前页面的月份
        CalendarMonthHeader(
            yearMonth = currentPageYearMonth,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth
        )

        // HorizontalPager - 日历内容滑动区域
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            key = { page -> startMonth.plusMonths(page.toLong()) }
        ) { page ->
            val yearMonth = startMonth.plusMonths(page.toLong())
            val uiState = calendarPages[yearMonth]

            // 相邻月未加载时留白占位，等数据流回填（不显示 spinner）
            when (uiState) {
                is CalendarUiState.Success -> {
                    CalendarGrid(
                        yearMonth = yearMonth,
                        days = uiState.days,
                        selectedDate = if (yearMonth == currentPageYearMonth) selectedDate else null,
                        onDateClick = onDateClick
                    )
                }
                else -> {
                    Box(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

// 图例 + 选中日操作卡：单栏下半部分与双栏右栏共用
@Composable
private fun CalendarSideArea(
    selectedDayInMonth: CalendarDay.Data?,
    activeCycle: com.example.periodvibe.domain.model.Cycle?,
    onRecordClick: (java.time.LocalDate) -> Unit,
    onEndCycleClick: () -> Unit,
    onNewCycleClick: (java.time.LocalDate) -> Unit,
    onEditClick: (java.time.LocalDate) -> Unit
) {
    CalendarLegend()

    if (selectedDayInMonth != null) {
        SmartActionCard(
            day = selectedDayInMonth,
            activeCycle = activeCycle,
            onRecordClick = { onRecordClick(selectedDayInMonth.date) },
            onEndCycleClick = onEndCycleClick,
            onNewCycleClick = { onNewCycleClick(selectedDayInMonth.date) },
            onEditClick = { onEditClick(selectedDayInMonth.date) }
        )
    } else {
        EmptySelectionCard()
    }
}

@Composable
fun LegendDialog(
    onDismiss: () -> Unit
) {
    val calendarColors = MaterialThemeCalendarColors
    val periodColor = calendarColors.period
    val ovulationColor = calendarColors.ovulation
    val lutealColor = calendarColors.luteal

    // Dialog 窗口会用自身 view context 覆盖本地化 LocalContext，窗口内 stringResource
    // 不跟随应用语言；文本在窗口外解析后再传入弹窗
    val title = stringResource(R.string.cal_legend_title)
    val todaySelectedLabel = stringResource(R.string.cal_legend_today_selected)
    val recordedPeriodLabel = stringResource(R.string.cal_legend_recorded_period)
    val predictedPeriodLabel = stringResource(R.string.cal_legend_predicted_period)
    val ovulationFertileLabel = stringResource(R.string.cal_legend_ovulation_fertile)
    val lutealLabel = stringResource(R.string.cal_legend_luteal)
    val hintText = stringResource(R.string.cal_legend_hint)
    val okText = stringResource(R.string.cal_legend_ok)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmallEmphasized
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LegendItem(
                    color = MaterialTheme.colorScheme.primary,
                    label = todaySelectedLabel,
                    isPredicted = false,
                    isTodayOrSelected = true
                )
                LegendItem(color = periodColor, label = recordedPeriodLabel, isPredicted = false)
                LegendItem(color = periodColor, label = predictedPeriodLabel, isPredicted = true)
                LegendItem(color = ovulationColor, label = ovulationFertileLabel, isPredicted = false)
                LegendItem(color = lutealColor, label = lutealLabel, isPredicted = false)
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodySmall,
                    // onSurfaceVariant 本身已是低强调色，不再叠加 alpha 以保证 WCAG 对比度
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(okText)
            }
        }
    )
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    isPredicted: Boolean,
    isTodayOrSelected: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .then(
                    if (isTodayOrSelected) {
                        Modifier.background(color)
                    } else {
                        Modifier.background(color.copy(alpha = if (isPredicted) 0.5f else 1f))
                    }
                )
                .then(
                    if (isPredicted) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = color,
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
