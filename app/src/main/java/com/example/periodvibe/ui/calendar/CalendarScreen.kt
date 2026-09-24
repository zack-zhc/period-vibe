package com.example.periodvibe.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.periodvibe.R
import com.example.periodvibe.LocalizedAppContent
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.ui.components.FrostedBackdropBand
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.frostedBackdropSource
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberFrostedBackdrop
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.home.NewCycleConfirmationDialog
import com.example.periodvibe.ui.home.RecordBottomSheetContent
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
                // edge-to-edge：底部 inset 挂进滚动体之后的 padding，视口延伸到屏幕底边；
                // 悬浮头部紧贴状态栏 inset，滚动内容从头部材质层下起滚
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (twoPane) if (compactTwoPane) 16.dp else 24.dp else 0.dp,
                        end = if (twoPane) if (compactTwoPane) 16.dp else 24.dp else 0.dp
                    ),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = if (twoPane) Alignment.CenterHorizontally else Alignment.Start
            ) {
                CalendarContent(
                    twoPane = twoPane,
                    compactTwoPane = compactTwoPane,
                    topInset = contentPadding.calculateTopPadding(),
                    pagerState = pagerState,
                    startMonth = startMonth,
                    currentPageYearMonth = currentPageYearMonth,
                    calendarPages = calendarPages,
                    selectedDate = selectedDate,
                    activeCycle = activeCycle,
                    showTodayButton = !isCurrentMonth,
                    onTodayClick = { viewModel.navigateToToday() },
                    onNavigateToHistory = onNavigateToHistory,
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
                    },
                    contentBottomInset = contentPadding.calculateBottomPadding()
                )
            }
        }

        // 操作失败的 Snackbar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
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
    topInset: Dp = 0.dp,
    pagerState: androidx.compose.foundation.pager.PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: java.time.LocalDate?,
    activeCycle: com.example.periodvibe.domain.model.Cycle?,
    showTodayButton: Boolean,
    onTodayClick: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onDateClick: (java.time.LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRecordClick: (java.time.LocalDate) -> Unit,
    onEndCycleClick: () -> Unit,
    onNewCycleClick: (java.time.LocalDate) -> Unit,
    onEditClick: (java.time.LocalDate) -> Unit,
    contentBottomInset: androidx.compose.ui.unit.Dp = 0.dp
) {
    val currentUiState = calendarPages[currentPageYearMonth]
    val hasData = (currentUiState as? CalendarUiState.Success)?.hasData ?: true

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
            val twoPaneScroll = rememberScrollState()
            val twoPaneBackdrop = rememberFrostedBackdrop()
            val twoPaneBand = rememberIosRubberBand(twoPaneScroll)
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    // 双栏：撑满视口（空白区也可拖拽）；高度不足时可滚动兜底；内容从悬浮头部下起滚
                    modifier = Modifier
                        .fillMaxSize()
                        .frostedBackdropSource(twoPaneBackdrop)
                        .iosRubberBandSource(twoPaneBand)
                        .verticalScroll(twoPaneScroll)
                        .padding(top = topInset + CALENDAR_HEADER_HEIGHT + CALENDAR_HEADER_FADE_HEIGHT)
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp + 24.dp + sidePanelWidth)
                        .padding(bottom = 16.dp + contentBottomInset),
                    horizontalArrangement = Arrangement.spacedBy(if (compactTwoPane) 16.dp else 24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    CalendarPagerArea(
                        pagerState = pagerState,
                        startMonth = startMonth,
                        currentPageYearMonth = currentPageYearMonth,
                        calendarPages = calendarPages,
                        selectedDate = selectedDate,
                        onDateClick = onDateClick,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 560.dp)
                    )
                    Column(
                        modifier = Modifier.width(sidePanelWidth),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CalendarLegend()
                        CalendarDetailCard(
                            day = selectedDayInMonth,
                            hasData = hasData,
                            activeCycle = activeCycle,
                            onRecordClick = { selectedDayInMonth?.let { onRecordClick(it.date) } },
                            onEndCycleClick = onEndCycleClick,
                            onNewCycleClick = { selectedDayInMonth?.let { onNewCycleClick(it.date) } },
                            onEditClick = { selectedDayInMonth?.let { onEditClick(it.date) } }
                        )
                    }
                }
                }
                FloatingMonthHeader(
                    yearMonth = currentPageYearMonth,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    showTodayButton = showTodayButton,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onTodayClick = onTodayClick,
                    onHistoryClick = onNavigateToHistory,
                    topInset = topInset,
                    backdrop = twoPaneBackdrop,
                    rubberBand = twoPaneBand,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        } else {
            // 手机单栏：滚动视口铺满（含空白区，任意位置可拖拽/橡皮筋），
            // 录制画面供悬浮头部磨砂；内容从头部下滚过
            val phoneScroll = rememberScrollState()
            val phoneBackdrop = rememberFrostedBackdrop()
            val phoneBand = rememberIosRubberBand(phoneScroll)
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .frostedBackdropSource(phoneBackdrop)
                        .iosRubberBandSource(phoneBand)
                        .verticalScroll(phoneScroll)
                        .padding(
                            top = topInset + CALENDAR_HEADER_HEIGHT + CALENDAR_HEADER_FADE_HEIGHT,
                            bottom = 16.dp + contentBottomInset
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CalendarPagerArea(
                        pagerState = pagerState,
                        startMonth = startMonth,
                        currentPageYearMonth = currentPageYearMonth,
                        calendarPages = calendarPages,
                        selectedDate = selectedDate,
                        onDateClick = onDateClick
                    )
                    CalendarLegend(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 0.dp)
                    )
                    CalendarDetailCard(
                        day = selectedDayInMonth,
                        hasData = hasData,
                        activeCycle = activeCycle,
                        onRecordClick = { selectedDayInMonth?.let { onRecordClick(it.date) } },
                        onEndCycleClick = onEndCycleClick,
                        onNewCycleClick = { selectedDayInMonth?.let { onNewCycleClick(it.date) } },
                        onEditClick = { selectedDayInMonth?.let { onEditClick(it.date) } },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                FloatingMonthHeader(
                    yearMonth = currentPageYearMonth,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    showTodayButton = showTodayButton,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onTodayClick = onTodayClick,
                    onHistoryClick = onNavigateToHistory,
                    topInset = topInset,
                    backdrop = phoneBackdrop,
                    rubberBand = phoneBand,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

// 悬浮月份头部：半透明材质层 + 底缘渐隐（内容从其下滚过；预览 .cal-header）
@Composable
private fun FloatingMonthHeader(
    yearMonth: YearMonth,
    pageOffsetFraction: Float,
    showTodayButton: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onTodayClick: () -> Unit,
    onHistoryClick: () -> Unit,
    topInset: Dp = 0.dp,
    backdrop: GraphicsLayer? = null,
    rubberBand: IosRubberBandState? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // 磨砂带自屏幕顶边起（含状态栏区），与 FrostedTopBar 同构：
        // 录制层按屏幕坐标重绘才对齐；头部行内容下移 topInset 落在带内
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset + CALENDAR_HEADER_HEIGHT)
        ) {
            if (backdrop != null) {
                FrostedBackdropBand(
                    backdrop = backdrop,
                    height = topInset + CALENDAR_HEADER_HEIGHT
                )
            }
            // 材质色覆盖整条带（状态栏区 + 月份行），两段同色融为一体
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(calendarHeaderBackground())
            )
            CalendarMonthHeader(
                yearMonth = yearMonth,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                pageOffsetFraction = pageOffsetFraction,
                showTodayButton = showTodayButton,
                onTodayClick = onTodayClick,
                onHistoryClick = onHistoryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = topInset)
                    .height(CALENDAR_HEADER_HEIGHT)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CALENDAR_HEADER_FADE_HEIGHT)
                .background(
                    Brush.verticalGradient(
                        listOf(calendarHeaderFadeColor(), Color.Transparent)
                    )
                )
        )
    }
}

// 日历 Pager：月份网格滑动区域（头部已上移固定）
@Composable
private fun CalendarPagerArea(
    pagerState: androidx.compose.foundation.pager.PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: java.time.LocalDate?,
    onDateClick: (java.time.LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxWidth(),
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
