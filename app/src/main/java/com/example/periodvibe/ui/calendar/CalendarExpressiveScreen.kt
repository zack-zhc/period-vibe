package com.example.periodvibe.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalTopBarInset
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.historyDisplayNameRes
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

// ============================================================================
// 日历页 · Material 3 Expressive 版
// （旧 iOS 版 CalendarScreen.kt 保留可回滚；PeriodVibeNavHost 只切换入口）
//
// 设计要点：
// 1. 顶栏：小号 TopAppBar（月名 + 年份一行），左/右翻月，右端溢出菜单（历史/设置）。
//    月份仍可横向滑动（HorizontalPager）；翻月箭头只是把同一条手势显式化，
//    读屏与键盘用户不必依赖滑动。
// 2. 网格：M3 日历语义——实际经期 = 主色实底；预测经期 = 日历预测色实底；
//    今天 = 主色小圆点 + 粗体数字；选中 = 主色 2dp 外环 + 轻染底；
//    已记录 = 数字下方小对勾；排卵/易孕、黄体 = 数字下方相位点。
//    格子固定 6 行高（5 行月份补空行），翻月时页面高度不跳。
// 3. 选中日面板：网格下方一张 M3 卡片，日期 + 相位/今天/已记录状态 +
//    主操作（记录/编辑/开始周期）与次级操作（结束周期）。
// 4. 右栏（≥720dp）：图例 + "本月记录"只读周期卡（复用历史的卡片语汇，
//    默认折叠、可展开看每日记录）；窄窗按顺序纵向排列。
// 5. "回到今天"：顶栏里的文字按钮（参考 Google 日历的放置），不是 FAB——
//    它是导航捷径而非本页主操作。
// 6. 弹窗全部换 M3：确认框 = AlertDialog，记录 = M3 底部弹窗（RecordSheetM3）。
// ============================================================================

private val WideBreakpoint = 720.dp
private val WideContentMaxWidth = 900.dp
private val WideSideColumnWidth = 320.dp
private val CalendarColumnMaxWidth = 560.dp

/** 日历尺寸把手的触摸/布局高度（M3 抽屉把手区） */
private val CalendarHandleHeight = 32.dp


/**
 * 把手的三个档位。拖动本身不改它——拖动时高度是连续量（见 CalendarBody），
 * 只有松手吸附、点击循环、读屏状态才需要这个离散档位。
 */
private enum class CalendarSize { WEEK, MONTH, EXPANDED }

/** 点击把手时循环：周 → 月 → 整屏 → 周（手势的等价替代入口） */
private fun CalendarSize.next(): CalendarSize = when (this) {
    CalendarSize.WEEK -> CalendarSize.MONTH
    CalendarSize.MONTH -> CalendarSize.EXPANDED
    CalendarSize.EXPANDED -> CalendarSize.WEEK
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun CalendarExpressiveScreen(
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onDateClick: (LocalDate) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val calendarPages by viewModel.calendarPages.collectAsStateWithLifecycle()
    val currentYearMonth by viewModel.currentYearMonth.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val activeCycle by viewModel.activeCycle.collectAsStateWithLifecycle()
    val endPeriodInfo by viewModel.endPeriodInfo.collectAsStateWithLifecycle()
    val backfillDate by viewModel.backfillDate.collectAsStateWithLifecycle()
    val showNewCycleConfirmation by viewModel.showNewCycleConfirmation.collectAsStateWithLifecycle()
    val historyCycles by viewModel.historyCycles.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()

    var showRecordSheet by rememberSaveable { mutableStateOf(false) }
    var recordDate by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var recordMode by rememberSaveable { mutableStateOf(RecordMode.AUTO) }

    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    // 回到前台时刷新缓存月份（其他页面可能已经改过记录）
    LifecycleResumeEffect(Unit) {
        viewModel.refreshAllCachedMonths()
        onPauseOrDispose { }
    }

    // Pager：前后各 10 年（与旧页同一范围）
    val startMonth = remember { YearMonth.now().minusMonths(120) }
    val endMonth = remember { YearMonth.now().plusMonths(120) }
    val totalMonths = remember(startMonth, endMonth) {
        val years = endMonth.year - startMonth.year
        years * 12 + (endMonth.monthValue - startMonth.monthValue + 1)
    }
    val initialPage = remember(startMonth) {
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
    val currentPageYearMonth by remember(startMonth) {
        derivedStateOf { startMonth.plusMonths(pagerState.currentPage.toLong()) }
    }

    // 停稳后回灌 ViewModel（预加载/缓存窗口跟随）
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, isScrolling) ->
                if (!isScrolling) {
                    viewModel.onPageChanged(startMonth.plusMonths(page.toLong()))
                }
            }
    }
    // "回到今天" / 外部驱动：ViewModel 的月份变化时同步 Pager
    LaunchedEffect(currentYearMonth) {
        val targetPage = (currentYearMonth.year - startMonth.year) * 12 +
            (currentYearMonth.monthValue - startMonth.monthValue)
        if (targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val monthRecords = remember(historyCycles, currentPageYearMonth) {
        cyclesWithRecordsInMonth(historyCycles, currentPageYearMonth)
    }
    // 最近一次经期的开始日：选中日早于它时只能"补记"，不能"开始新经期"
    val latestCycleStart = remember(historyCycles) {
        historyCycles.maxByOrNull { it.cycle.startDate }?.cycle?.startDate
    }
    // 补记对话框的本地重叠校验（领域层仍会二次校验）
    val occupiedRanges = remember(historyCycles) {
        historyCycles.map {
            com.example.periodvibe.ui.components.OccupiedPeriodRange(
                start = it.cycle.startDate,
                end = it.cycle.endDate ?: LocalDate.now()
            )
        }
    }
    // 已记录经期的日期区间：用来判断"这天落在某次经期里但没记录"（应补这一天，而不是补一整段）
    val periodRanges = remember(historyCycles) {
        historyCycles.map {
            it.cycle.startDate..(it.cycle.endDate ?: LocalDate.now())
        }
    }
    val selectedDateRecord = remember(selectedDate, currentPageYearMonth, calendarPages) {
        selectedDate?.let { date ->
            val uiState = calendarPages[YearMonth.from(date)]
            if (uiState is CalendarUiState.Success) {
                uiState.days.filterIsInstance<CalendarDay.Data>()
                    .find { it.date == date }
                    ?.record
            } else {
                null
            }
        }
    }
    val hasCurrentCycle = activeCycle?.isCurrentCycle == true
    val locale = LocalConfiguration.current.locales[0]
    val monthTitleFormatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.fullMonthYearFormatter(locale) }
    val monthTitle = remember(currentPageYearMonth, monthTitleFormatter) {
        currentPageYearMonth.format(monthTitleFormatter)
    }
    val todayYearMonth = remember(currentPageYearMonth) { YearMonth.now() }
    val isCurrentMonth = currentPageYearMonth == todayYearMonth

    var overflowExpanded by remember { mutableStateOf(false) }
    // 日历区尺寸：默认整月（现在这样），把手可上滑收成一周、下滑铺满整屏
    var calendarSize by rememberSaveable { mutableStateOf(CalendarSize.MONTH) }
    val appBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
    )

    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = bottomBarContentWindowInsets(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        AnimatedContent(
                            targetState = monthTitle,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                            },
                            label = "calendarMonthTitle"
                        ) { title ->
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage - 1).coerceAtLeast(0)
                                    )
                                }
                            },
                            enabled = pagerState.currentPage > 0
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = stringResource(R.string.cal_prev_month),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage + 1)
                                            .coerceAtMost(totalMonths - 1)
                                    )
                                }
                            },
                            enabled = pagerState.currentPage < totalMonths - 1
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.cal_next_month),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        // 「回到今天」：放在顶栏（参考 Google 日历），而不是 FAB。
                        // 它是导航捷径、不是本页主操作；FAB 的语义留给"记一笔"这类主动作。
                        // 常驻显示：即使已在本月，它也会把选中日拉回今天（不是空操作）。
                        TextButton(
                            onClick = { viewModel.navigateToToday() },
                            // 顶栏横向预算紧：收窄左右内边距，把宽度让给月份标题
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.cal_today),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Box {
                            IconButton(onClick = { overflowExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.home_more),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AppMenu(
                                expanded = overflowExpanded,
                                onDismissRequest = { overflowExpanded = false }
                            ) {
                                AppMenuItem(
                                    text = stringResource(R.string.history_title),
                                    leadingIcon = Icons.Rounded.History,
                                    onClick = {
                                        overflowExpanded = false
                                        onNavigateToHistory()
                                    }
                                )
                                AppMenuItem(
                                    text = stringResource(R.string.set_title),
                                    leadingIcon = Icons.Rounded.Settings,
                                    onClick = {
                                        overflowExpanded = false
                                        onNavigateToSettings()
                                    }
                                )
                            }
                        }
                    },
                    colors = appBarColors,
                    modifier = Modifier.padding(top = calendarTopBarExtraTop())
                )
            }
        ) { innerPadding ->
            val topInset = innerPadding.calculateTopPadding()
            val bottomInset = innerPadding.calculateBottomPadding()
            Box(modifier = Modifier.fillMaxSize()) {
                CalendarBody(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topInset),
                    pagerState = pagerState,
                    startMonth = startMonth,
                    currentPageYearMonth = currentPageYearMonth,
                    calendarPages = calendarPages,
                    selectedDate = selectedDate,
                    activeCycle = activeCycle,
                    latestCycleStart = latestCycleStart,
                    periodRanges = periodRanges,
                    monthRecords = monthRecords,
                    bottomInset = bottomInset,
                    calendarSize = calendarSize,
                    onCalendarSizeChange = { calendarSize = it },
                    onDateClick = { date ->
                        viewModel.selectDate(date)
                        onDateClick(date)
                    },
                    onRecordClick = { date ->
                        recordDate = date
                        recordMode = RecordMode.AUTO
                        showRecordSheet = true
                    },
                    onEditClick = { date ->
                        recordDate = date
                        recordMode = RecordMode.EDIT
                        showRecordSheet = true
                    },
                    onNewCycleClick = { date ->
                        recordDate = date
                        recordMode = RecordMode.NEW_CYCLE
                        showRecordSheet = true
                    },
                    onBackfillClick = { date -> viewModel.showBackfillDialog(date) },
                    onEndCycleClick = { viewModel.showEndCycleDialog() }
                )
            }
        }
    }

    // ---------------- 抽屉与弹窗 ----------------
    if (showRecordSheet) {
        RecordSheetM3(
            initialDate = recordDate,
            hasCurrentCycle = hasCurrentCycle,
            existingRecord = selectedDateRecord,
            onDismiss = { showRecordSheet = false },
            onSave = { date, flowLevel, symptoms, mood, note ->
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
        )
    }

    if (endPeriodInfo != null) {
        com.example.periodvibe.ui.components.EndPeriodDialog(
            info = endPeriodInfo!!,
            onConfirm = { endDate -> viewModel.endCycle(endDate) },
            onDismiss = { viewModel.hideEndCycleDialog() }
        )
    } else if (backfillDate != null) {
        com.example.periodvibe.ui.components.BackfillPeriodDialog(
            initialDate = backfillDate!!,
            occupiedRanges = occupiedRanges,
            onConfirm = { start, end -> viewModel.backfillPeriod(start, end) },
            onDismiss = { viewModel.hideBackfillDialog() }
        )
    }

    if (showNewCycleConfirmation) {
        CalendarConfirmDialog(
            title = stringResource(R.string.home_new_cycle_title),
            message = stringResource(R.string.home_new_cycle_message),
            confirmText = stringResource(R.string.home_confirm),
            dismissText = stringResource(R.string.home_cancel),
            onConfirm = { viewModel.confirmNewCycle() },
            onDismiss = { viewModel.cancelNewCycle() }
        )
    }
}

/** 顶部 chrome 占位：宽屏已改为左侧导航轨，顶部不再有悬浮胶囊（恒为 0） */
@Composable
private fun calendarTopBarExtraTop(): Dp = LocalTopBarInset.current

// ============================================================================
// 页面主体：手机单列 / ≥720dp 双栏（左日历 + 右图例与本月记录）
// ============================================================================

@Composable
private fun CalendarBody(
    pagerState: PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: LocalDate?,
    activeCycle: Cycle?,
    latestCycleStart: LocalDate?,
    periodRanges: List<ClosedRange<LocalDate>>,
    monthRecords: List<CycleWithRecords>,
    bottomInset: Dp,
    calendarSize: CalendarSize,
    onCalendarSizeChange: (CalendarSize) -> Unit,
    onDateClick: (LocalDate) -> Unit,
    onRecordClick: (LocalDate) -> Unit,
    onEditClick: (LocalDate) -> Unit,
    onNewCycleClick: (LocalDate) -> Unit,
    onBackfillClick: (LocalDate) -> Unit,
    onEndCycleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUiState = calendarPages[currentPageYearMonth]
    val selectedDayInMonth = remember(currentUiState, selectedDate) {
        if (currentUiState is CalendarUiState.Success && selectedDate != null) {
            currentUiState.days.filterIsInstance<CalendarDay.Data>()
                .find { it.date == selectedDate }
        } else {
            null
        }
    }
    val today = remember { LocalDate.now() }
    val coveredByPeriod = remember(selectedDayInMonth, periodRanges) {
        val date = selectedDayInMonth?.date ?: return@remember false
        periodRanges.any { date in it }
    }
    val selectedActions = remember(
        selectedDayInMonth,
        activeCycle,
        latestCycleStart,
        today,
        coveredByPeriod
    ) {
        calendarTopActions(
            day = selectedDayInMonth,
            activeCycle = activeCycle,
            latestCycleStart = latestCycleStart,
            today = today,
            coveredByPeriod = coveredByPeriod
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val twoPane = maxWidth >= WideBreakpoint
        val compactHeight = LocalConfiguration.current.screenHeightDp < 520
        // 选中日面板的动作组：栏宽不足以并排时改为上下排。
        // 并排时右侧按钮组会吃掉整行宽度（FlowRow 曾 fillMaxWidth），把左侧日期文字
        // 挤成一字一行的竖排——这是横屏窄栏下实际出现的排版事故。
        val panelActionsStacked = run {
            val panelWidth = if (twoPane) {
                minOf(maxWidth, WideContentMaxWidth) - 48.dp - 24.dp - WideSideColumnWidth
            } else {
                maxWidth - 32.dp
            }
            panelWidth < 440.dp
        }
        if (twoPane) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalCutoutInsets(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = WideContentMaxWidth)
                            .fillMaxWidth()
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = 8.dp,
                                bottom = bottomInset + 24.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = CalendarColumnMaxWidth),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CalendarPager(
                                pagerState = pagerState,
                                startMonth = startMonth,
                                currentPageYearMonth = currentPageYearMonth,
                                calendarPages = calendarPages,
                                selectedDate = selectedDate,
                                compactHeight = compactHeight,
                                onDateClick = onDateClick
                            )
                            SelectedDayPanel(
                                day = selectedDayInMonth,
                                actions = selectedActions,
                                compactHeight = compactHeight,
                                stackActions = panelActionsStacked,
                                onRecordClick = onRecordClick,
                                onEditClick = onEditClick,
                                onNewCycleClick = onNewCycleClick,
                                onBackfillClick = onBackfillClick,
                                onEndCycleClick = onEndCycleClick
                            )
                        }
                        Column(
                            modifier = Modifier.width(WideSideColumnWidth),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CalendarLegend(compactHeight = compactHeight)
                            MonthRecordsSection(
                                records = monthRecords,
                                compactHeight = compactHeight
                            )
                        }
                    }
                }
            }
        } else {
            // 三档尺寸只在单列（手机）生效：宽屏是「日历 + 右侧图例/记录」双栏，把日历拉满会挤掉右栏。
            //
            // 交互模型：日历高度是一个**连续量**（liveHeight），拖动时 1:1 跟手变化；
            // 松手后按最近档位弹簧吸附。内容不是三套分支，而是「同一张月网格 + 上下裁切」：
            // 收起来时把网格上移，只露当前这一周；展开时网格行按可用高度均分。
            val motion = MaterialTheme.motionScheme
            val heightSpring = motion.defaultSpatialSpec<Float>()
            val sizeSpring = motion.defaultSpatialSpec<IntSize>()
            val resizeFx = motion.defaultEffectsSpec<Float>()
            val density = LocalDensity.current
            val scope = rememberCoroutineScope()

            // 目标高度的三个锚点：一周 / 整月（随行数变）/ 整屏
            val monthDays = (calendarPages[currentPageYearMonth] as? CalendarUiState.Success)
                ?.days.orEmpty()
            val rows = remember(monthDays) { monthDays.chunked(7) }
            val rowCount = rows.size.coerceAtLeast(1)
            val bubble = when {
                compactHeight -> 30.dp
                LocalConfiguration.current.screenWidthDp >= 1000 -> 44.dp
                else -> 38.dp
            }
            val cellH = bubble + 20.dp
            var headerH by remember { mutableStateOf(0.dp) }

            val weekTarget = with(density) { (headerH + cellH).toPx() }
            val monthTarget = with(density) { (headerH + cellH * rowCount).toPx() }
            val expandedTarget = with(density) {
                (maxHeight - 8.dp - (bottomInset + 8.dp) - CalendarHandleHeight)
                    .coerceAtLeast(headerH + cellH * rowCount)
                    .toPx()
            }

            val liveHeight = remember { Animatable(0f) }
            var dragging by remember { mutableStateOf(false) }
            // 松手吸附：与档位变化共用同一个 LaunchedEffect（避免两处动画抢同一个 Animatable）
            var settleRequest by remember { mutableStateOf(0) }

            // 点击把手 / 松手吸附 / 翻月（行数变化）→ 弹簧到当前档位的目标高度
            LaunchedEffect(calendarSize, weekTarget, monthTarget, expandedTarget, settleRequest) {
                if (dragging) return@LaunchedEffect
                val target = when (calendarSize) {
                    CalendarSize.WEEK -> weekTarget
                    CalendarSize.MONTH -> monthTarget
                    CalendarSize.EXPANDED -> expandedTarget
                }
                if (abs(liveHeight.value - target) < 1f) return@LaunchedEffect
                // 首帧还没有高度（也是 header 未测量的阶段）：直接落到目标，不做入场动画
                if (liveHeight.value < 1f) liveHeight.snapTo(target)
                else liveHeight.animateTo(target, heightSpring)
            }

            // 拖动到超过整月高度 → 行按可用高度均分（"铺满"）；
            // 其余情况：日历保持**自然尺寸**不动，靠上下两扇窗（星期行 / 把手）合拢把它盖住。
            // 视口中心始终对准"当前这一周"，所以当前周那一行永远不会被切——被盖住的只是相邻周。
            val stretch = liveHeight.value > monthTarget + 0.5f
            // 「铺满」进度：0 = 整月档，1 = 整屏档。
            // 凡是只属于整屏档的**视觉量**（行距、底部留白、日期圆直径、记录内容）都用它插值。
            // 之前这些量是二值切换，跨过整月高度那一帧会同时跳变（行距 16→0dp、日期圆 38→46dp、
            // 记录点突然出现），表现为「日历突然变大/变小一下」。
            val expandProgress = if (expandedTarget > monthTarget + 1f) {
                ((liveHeight.value - monthTarget) / (expandedTarget - monthTarget))
                    .coerceIn(0f, 1f)
            } else {
                0f
            }
            val headerPx = with(density) { headerH.toPx() }
            val viewportPx = (liveHeight.value - headerPx).coerceAtLeast(1f)
            // 锚点日期交给实际渲染网格的那一层去算行号：父层用的 calendarPages 可能
            // 和 pager 当前页不是同一份数据，行号一旦错位，收起后就会锚到别的周（实测锚到了月末）
            val anchorDateForGrid = selectedDate ?: today

            // 页面滚动状态单独持有：拖动把手时若页面被顺带滚了一段，
            // 会叠加到日历内容的位移上（表现为"收起后显示的是月末那几周"），
            // 所以松手吸附时把页面滚回顶部
            val pageScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalCutoutInsets()
                    .verticalScroll(pageScroll)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        // 铺满时收窄底部留白，同样按进度插值，避免跨档瞬间整页高度跳变
                        bottom = bottomInset + lerp(24.dp, 8.dp, expandProgress)
                    ),
                // 铺满时日历与把手贴齐：行距 16dp → 0dp 连续过渡（二值切换会让把手跳 16dp）
                verticalArrangement = Arrangement.spacedBy(lerp(16.dp, 0.dp, expandProgress))
            ) {
                // 高度由 liveHeight 驱动（拖动时逐帧变化），超出部分裁掉
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { liveHeight.value.toDp() })
                        .clipToBounds()
                ) {
                    CalendarPager(
                        pagerState = pagerState,
                        startMonth = startMonth,
                        currentPageYearMonth = currentPageYearMonth,
                        calendarPages = calendarPages,
                        selectedDate = selectedDate,
                        compactHeight = compactHeight,
                        stretch = stretch,
                        showRecordDetail = stretch,
                        expandProgress = expandProgress,
                        viewportPx = viewportPx,
                        anchorDate = anchorDateForGrid,
                        headerModifier = Modifier.onSizeChanged {
                            headerH = with(density) { it.height.toDp() }
                        },
                        onDateClick = onDateClick,
                        // 视口（上：星期行 / 下：把手）只负责裁切，日历本身保持自然尺寸。
                        // 关键：不能让 pager 以自然高度**溢出**视口——溢出的内容会被父级垂直居中
                        // （实测位移恰好是 (视口高 − 内容高) / 2），网格自身的位移再叠一次，
                        // 收起后就锚到月末那几周了（bug 根因）。自然高度的上报在 CalendarPager 里做。
                        modifier = Modifier.fillMaxSize()
                    )
                }
                CalendarSizeHandle(
                    size = calendarSize,
                    onSizeChange = onCalendarSizeChange,
                    onDragDelta = { dy ->
                        dragging = true
                        scope.launch {
                            liveHeight.snapTo(
                                (liveHeight.value + dy).coerceIn(weekTarget, expandedTarget)
                            )
                        }
                    },
                    onDragFinished = {
                        dragging = false
                        val candidates = listOf(
                            CalendarSize.WEEK to weekTarget,
                            CalendarSize.MONTH to monthTarget,
                            CalendarSize.EXPANDED to expandedTarget
                        )
                        val nearest = candidates.minBy { abs(it.second - liveHeight.value) }
                        onCalendarSizeChange(nearest.first)
                        settleRequest++
                        scope.launch { pageScroll.animateScrollTo(0) }
                    }
                )
                AnimatedVisibility(
                    visible = !stretch,
                    enter = fadeIn(resizeFx),
                    exit = fadeOut(resizeFx)
                ) {
                    Column(
                        modifier = Modifier.animateContentSize(animationSpec = sizeSpring),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SelectedDayPanel(
                            day = selectedDayInMonth,
                            actions = selectedActions,
                            compactHeight = compactHeight,
                            stackActions = panelActionsStacked,
                            onRecordClick = onRecordClick,
                            onEditClick = onEditClick,
                            onNewCycleClick = onNewCycleClick,
                            onBackfillClick = onBackfillClick,
                            onEndCycleClick = onEndCycleClick
                        )
                        CalendarLegend(compactHeight = compactHeight)
                        MonthRecordsSection(
                            records = monthRecords,
                            compactHeight = compactHeight
                        )
                    }
                }
            }
        }
    }
}

/**
 * 让「比视口高」的内容保持自然高度、从视口顶部往下画（溢出部分由父级 clipToBounds 裁掉）。
 *
 * 为什么需要：内容以自然高度溢出父级时，父级会把溢出部分垂直居中
 * （实测位移恰好是 `(视口高 − 内容高) / 2`）。周网格收起时靠自身位移把锚点行
 * 移到视口中间，若再被父级居中一次，位移就叠加成两倍，收起来看到的是**月末那几周**。
 *
 * `wrapContentHeight(unbounded = true)` 让内容按自然高度测量、却只向父级上报视口高度，
 * 对齐方式固定为 Top，于是居中量恒为 0；内容既不被压缩，命中区也随位移一起走。
 */
private fun Modifier.naturalHeightFromTop(): Modifier =
    this.wrapContentHeight(align = Alignment.Top, unbounded = true)

@Composable
private fun CalendarPager(
    pagerState: PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: LocalDate?,
    compactHeight: Boolean,
    stretch: Boolean = false,
    showRecordDetail: Boolean = false,
    expandProgress: Float = 0f,
    viewportPx: Float = 0f,
    anchorDate: LocalDate? = null,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    headerModifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (stretch) Modifier.fillMaxHeight() else Modifier)
    ) {
        WeekdayHeader(compactHeight = compactHeight, modifier = headerModifier)
        // 网格保持自然高度（不缩放、不压扁），由外层视口 clipToBounds 盖住"窗扇"外的部分。
        // pager 本身只占视口高度，页内网格用 naturalHeightFromTop() 按自然高度往下画——
        // 若改成把 pager 撑到自然高度、让它溢出这个 Box，溢出的内容会被父级垂直居中
        // （实测位移 = (视口高 − 内容高) / 2），网格自身的位移再叠一次就锚错周了。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (stretch) Modifier.weight(1f) else Modifier)
                .clipToBounds()
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.Top,
                key = { page -> startMonth.plusMonths(page.toLong()) }
            ) { page ->
                val yearMonth = startMonth.plusMonths(page.toLong())
                when (val uiState = calendarPages[yearMonth]) {
                    is CalendarUiState.Success -> MonthGrid(
                        modifier = if (stretch) Modifier else Modifier.naturalHeightFromTop(),
                        days = uiState.days,
                        selectedDate = if (yearMonth == currentPageYearMonth) selectedDate else null,
                        compactHeight = compactHeight,
                        fillHeight = stretch,
                        showRecordDetail = showRecordDetail,
                        expandProgress = expandProgress,
                        viewportPx = viewportPx,
                        anchorDate = anchorDate,
                        onDateClick = onDateClick
                    )

                    else -> MonthGridPlaceholder(
                        compactHeight = compactHeight,
                        showIndicator = yearMonth == currentPageYearMonth
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MonthGridPlaceholder(
    compactHeight: Boolean,
    showIndicator: Boolean
) {
    val cellHeight = if (compactHeight) 50.dp else 58.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cellHeight * 6),
        contentAlignment = Alignment.Center
    ) {
        if (showIndicator) {
            LoadingIndicator(
                modifier = Modifier.size(32.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ============================================================================
// 星期行 + 月网格 + 日期格
// ============================================================================

@Composable
private fun WeekdayHeader(
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = AppDateFormats.isChinese(locale)
    val weekdays = if (isChinese) {
        stringArrayResource(R.array.cal_weekdays_cn).toList()
    } else {
        stringArrayResource(R.array.cal_weekdays_en).toList()
    }
    val sundayIndex = if (isChinese) 0 else weekdays.lastIndex
    val sundayColor = MaterialThemeCalendarColors.sundayInk
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            // 上窗扇必须是不透明的：否则被盖住的那一行会从星期字母之间透出来
            .background(MaterialTheme.colorScheme.surface)
            .zIndex(1f)
            .padding(vertical = 6.dp)
    ) {
        weekdays.forEachIndexed { index, label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = if (compactHeight) 10.sp else 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                ),
                color = if (index == sundayIndex) sundayColor else supportingColor,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * 日历尺寸把手：M3 抽屉把手的语汇（32×4 药丸），放在日历区正下方。
 *
 * 拖动时**逐帧**把位移交给 [onDragDelta]，日历高度因此 1:1 跟手；
 * 松手交给 [onDragFinished] 做最近档位吸附。同时可点击循环三档——
 * 手势必须有可点击的等价入口，否则读屏/键盘用户无法触发。
 */
@Composable
private fun CalendarSizeHandle(
    size: CalendarSize,
    onSizeChange: (CalendarSize) -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stateText = stringResource(
        when (size) {
            CalendarSize.WEEK -> R.string.cal_size_handle_state_week
            CalendarSize.MONTH -> R.string.cal_size_handle_state_month
            CalendarSize.EXPANDED -> R.string.cal_size_handle_state_expanded
        }
    )
    val handleText = stringResource(R.string.cal_size_handle)
    // 按压缩放：不用 clickable 的默认 ripple（它在整行宽的触摸区上会画出一条色带），
    // 改成把手本体拉长 25% 作为按压/拖动的确认反馈
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var dragging by remember { mutableStateOf(false) }
    val stretch by animateFloatAsState(
        targetValue = if (pressed || dragging) 1.25f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "handleStretch"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CalendarHandleHeight)
            .pointerInput(size) {
                detectVerticalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        onDragFinished()
                    },
                    onDragCancel = {
                        dragging = false
                        onDragFinished()
                    },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        onDragDelta(amount)
                    }
                )
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = { onSizeChange(size.next()) }
            )
            .semantics {
                contentDescription = handleText
                stateDescription = stateText
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(4.dp)
                .clip(PillShape)
                // 把手是可交互提示，用功能描边色（tone 50）而不是给 onSurface 叠透明度
                .background(MaterialTheme.colorScheme.outline)
                .graphicsLayer { scaleX = stretch }
        )
    }
}

@Composable
private fun MonthGrid(
    days: List<CalendarDay>,
    selectedDate: LocalDate?,
    compactHeight: Boolean,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
    showRecordDetail: Boolean = false,
    expandProgress: Float = 0f,
    viewportPx: Float = 0f,
    anchorDate: LocalDate? = null
) {
    val rows = remember(days) { days.chunked(7) }
    val naturalBubbleSize = when {
        compactHeight -> 30.dp
        LocalConfiguration.current.screenWidthDp >= 1000 -> 44.dp
        else -> 38.dp
    }
    // 铺满档的日期圆跟着进度长大，而不是跨过整月高度那一帧从 38dp 直接跳到 46dp
    val bubbleSize = if (compactHeight) {
        naturalBubbleSize
    } else {
        lerp(naturalBubbleSize, 46.dp, expandProgress)
    }
    val cellHeight = naturalBubbleSize + 20.dp
    // 偏移在**这一层**算：行号、行高、总高都来自同一份 days，不会和父层错位。
    // 锚点行居中 → 收起时视口只有一行高，它就正好铺满视口（当前周）。
    val gridDensity = LocalDensity.current
    val anchorRow = remember(rows, anchorDate) {
        rows.indexOfFirst { row ->
            row.any { it is CalendarDay.Data && it.date == anchorDate }
        }.coerceAtLeast(0)
    }
    val contentOffsetPx = remember(rows, anchorDate, viewportPx, cellHeight, fillHeight, anchorRow) {
        if (fillHeight || viewportPx <= 0f || rows.isEmpty()) {
            0f
        } else {
            val rowPx = with(gridDensity) { cellHeight.toPx() }
            val totalPx = rows.size * rowPx
            val raw = viewportPx / 2f - (anchorRow * rowPx + rowPx / 2f)
            if (totalPx > viewportPx) raw.coerceIn(viewportPx - totalPx, 0f) else 0f
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
            .offset { IntOffset(0, contentOffsetPx.roundToInt()) }
    ) {
        rows.forEach { rowDays ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // 整屏档：行按剩余高度均分，月份有几行就撑多高
                    .then(if (fillHeight) Modifier.weight(1f) else Modifier),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowDays.forEach { day ->
                    DayCell(
                        day = day,
                        isSelected = day is CalendarDay.Data && day.date == selectedDate,
                        bubbleSize = bubbleSize,
                        cellHeight = cellHeight,
                        compactHeight = compactHeight,
                        fillCell = fillHeight,
                        showRecordDetail = showRecordDetail,
                        detailProgress = expandProgress,
                        onClick = { if (day is CalendarDay.Data) onDateClick(day.date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    isSelected: Boolean,
    bubbleSize: Dp,
    cellHeight: Dp,
    compactHeight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillCell: Boolean = false,
    showRecordDetail: Boolean = false,
    detailProgress: Float = 0f
) {
    if (day is CalendarDay.Empty) {
        Box(modifier = modifier.height(cellHeight))
        return
    }
    day as CalendarDay.Data
    val calendarColors = MaterialThemeCalendarColors
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    val periodFill = calendarColors.period
    val predictedFill = calendarColors.predictedPeriod
    val fill = when {
        day.dayType == CalendarDayType.PERIOD -> periodFill
        day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD -> predictedFill
        // 选中态用 tonal 容器角色，不再手工把 primary 调成 8% 透明
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val textColor = when {
        day.dayType == CalendarDayType.PERIOD -> calendarColors.onPeriod
        day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD -> calendarColors.onPredictedPeriod
        day.date.dayOfWeek == java.time.DayOfWeek.SUNDAY -> calendarColors.sundayInk
        else -> onSurface
    }
    val phaseDotColor: Color? = if (
        day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD
    ) {
        // 预测经期已经是"下一段经期"的语义，不再叠一个黄体/卵泡相位点
        null
    } else {
        when (day.dayType) {
            CalendarDayType.OVULATION, CalendarDayType.FERTILE -> calendarColors.ovulation
            CalendarDayType.LUTEAL -> calendarColors.luteal
            else -> null
        }
    }
    val stateText = listOfNotNull(
        if (day.isToday) stringResource(R.string.cal_today) else null,
        if (day.record != null) stringResource(R.string.cal_recorded) else null,
        when (day.dayType) {
            CalendarDayType.PERIOD -> stringResource(R.string.cal_period)
            CalendarDayType.PREDICTED_PERIOD -> stringResource(R.string.cal_predicted_period)
            CalendarDayType.OVULATION -> stringResource(R.string.cal_ovulation_short)
            CalendarDayType.FERTILE -> stringResource(R.string.cal_fertile_short)
            CalendarDayType.LUTEAL -> stringResource(R.string.cal_luteal_short)
            CalendarDayType.NORMAL -> null
        }
    ).joinToString(" · ")

    Box(
        modifier = modifier
            .then(if (fillCell) Modifier.fillMaxHeight() else Modifier.height(cellHeight))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                selected = isSelected
                stateDescription = stateText
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // 选中环常驻同一尺寸容器：有无环都不改变格子的布局位置
            Box(
                modifier = Modifier.size(bubbleSize + 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(2.dp, primary, CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(bubbleSize)
                        .clip(CircleShape)
                        .background(fill),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            // 字号同样跟铺满进度插值：宽度 ≥1000dp 本来就是 18sp，不变
                            fontSize = when {
                                compactHeight -> 14.sp
                                LocalConfiguration.current.screenWidthDp >= 1000 -> 18.sp
                                else -> lerp(16.sp, 18.sp, detailProgress)
                            },
                            lineHeight = 20.sp,
                            letterSpacing = 0.sp
                        ),
                        fontWeight = when {
                            day.isToday -> FontWeight.Bold
                            day.dayType == CalendarDayType.PERIOD -> FontWeight.SemiBold
                            else -> FontWeight.Medium
                        },
                        color = textColor
                    )
                }
            }
            // 数字下方的事件点：今天（主色）/ 相位 / 已记录对勾
            Row(
                modifier = Modifier
                    .height(if (compactHeight) 10.dp else 12.dp)
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (day.isToday) {
                    Box(
                        modifier = Modifier
                            .size(if (compactHeight) 4.dp else 5.dp)
                            .clip(CircleShape)
                            .background(primary)
                    )
                }
                if (phaseDotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(if (compactHeight) 4.dp else 5.dp)
                            .clip(CircleShape)
                            .background(phaseDotColor)
                    )
                }
                if (day.record != null) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (compactHeight) 10.dp else 12.dp)
                    )
                }
            }
            // 整屏档：格子变高后把记录内容（流量 1–3 点）直接画在日期下面。
            // 高度和透明度都跟着铺满进度长出来：二值出现会让整格内容在跨档瞬间多出一行、
            // 把日期圆顶出去（那一帧行高才 58dp，内容却有 73dp）。
            if (showRecordDetail && detailProgress > 0f) {
                val flow = day.record?.flowLevel
                if (flow != null) {
                    Box(
                        modifier = Modifier
                            .height(7.dp * detailProgress)
                            .graphicsLayer { alpha = detailProgress },
                        contentAlignment = Alignment.Center
                    ) {
                        FlowDots(level = flow, color = textColor)
                    }
                }
            }
        }
    }
}

/** 记录内容标记：流量三档 = 1–3 个实心点（浅/中/多），不靠透明度表达档位 */
@Composable
private fun FlowDots(
    level: FlowLevel,
    color: Color,
    modifier: Modifier = Modifier
) {
    val count = when (level) {
        FlowLevel.LIGHT -> 1
        FlowLevel.MEDIUM -> 2
        FlowLevel.HEAVY -> 3
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) {
            Box(
                modifier = Modifier
                    .size(3.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

// ============================================================================
// 选中日面板
// ============================================================================

@Composable
private fun SelectedDayPanel(
    day: CalendarDay.Data?,
    actions: Set<CalendarTopAction>,
    compactHeight: Boolean,
    stackActions: Boolean,
    onRecordClick: (LocalDate) -> Unit,
    onEditClick: (LocalDate) -> Unit,
    onNewCycleClick: (LocalDate) -> Unit,
    onBackfillClick: (LocalDate) -> Unit,
    onEndCycleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (day == null) return
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.monthDayWeekdayFormatter(locale) }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant

    // 未来日期：只给日期与一句说明，不提供任何写入动作
    if (actions.isEmpty()) {
        Surface(
            shape = ListCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(
                    text = day.date.format(dateFormatter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.cal_future_date),
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        return
    }

    val hasStop = CalendarTopAction.STOP in actions
    val label: String
    val icon: ImageVector
    val onPrimaryClick: () -> Unit
    when {
        CalendarTopAction.NEW_CYCLE in actions -> {
            label = stringResource(R.string.cal_start_cycle)
            icon = Icons.Rounded.PlayArrow
            onPrimaryClick = { onNewCycleClick(day.date) }
        }

        CalendarTopAction.BACKFILL in actions -> {
            label = stringResource(R.string.cal_backfill_period)
            icon = Icons.Rounded.History
            onPrimaryClick = { onBackfillClick(day.date) }
        }

        CalendarTopAction.EDIT in actions -> {
            label = stringResource(R.string.cal_edit_record)
            icon = Icons.Rounded.Edit
            onPrimaryClick = { onEditClick(day.date) }
        }

        else -> {
            label = stringResource(R.string.cal_record_selected_day)
            icon = if (hasStop) Icons.Rounded.Edit else Icons.Rounded.Add
            onPrimaryClick = { onRecordClick(day.date) }
        }
    }
    val statusText = listOfNotNull(
        if (day.isToday) stringResource(R.string.cal_today) else null,
        if (day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD) {
            stringResource(R.string.cal_predicted_period)
        } else {
            stringResource(day.phase.displayNameRes())
        },
        if (day.record != null) stringResource(R.string.cal_recorded) else null
    ).joinToString(" · ")

    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        if (compactHeight && !stackActions) {
            // 矮而宽的栏：日期与动作同一行，把纵向空间还给网格（横屏仍能看到主操作）
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = day.date.format(dateFormatter),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = supportingColor
                    )
                }
                SelectedDayButtons(
                    hasStop = hasStop,
                    label = label,
                    icon = icon,
                    onPrimaryClick = onPrimaryClick,
                    onEndCycleClick = onEndCycleClick,
                    compact = true
                )
            }
        } else {
            // 常规栏（或矮窗窄栏）：日期在上、动作在下；窄栏里并排会把日期挤成竖排
            Column(
                modifier = Modifier.padding(
                    horizontal = if (compactHeight) 16.dp else 20.dp,
                    vertical = if (compactHeight) 12.dp else 16.dp
                )
            ) {
                Text(
                    text = day.date.format(dateFormatter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 2.dp)
                )
                SelectedDayButtons(
                    hasStop = hasStop,
                    label = label,
                    icon = icon,
                    onPrimaryClick = onPrimaryClick,
                    onEndCycleClick = onEndCycleClick,
                    compact = compactHeight,
                    modifier = Modifier
                        .padding(top = if (compactHeight) 10.dp else 12.dp)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedDayButtons(
    hasStop: Boolean,
    label: String,
    icon: ImageVector,
    onPrimaryClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    // FlowRow：大字号下两枚按钮各自换行（标签不折成两行），
    // 正常字号下仍同一行、右对齐。
    // 宽度由调用方决定：纵向栏传 fillMaxWidth；与日期同一行的窄栏里必须保持
    // wrap-content，否则会把带 weight 的日期文字挤成零宽（一字一行）。
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (hasStop) {
            OutlinedButton(
                onClick = onEndCycleClick,
                // 内容色走 M3 默认（primary），本主题 primary 是 tone 40，压在卡面上 6.3:1
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline
                ),
                contentPadding = if (compact) {
                    PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                } else {
                    ButtonDefaults.ContentPadding
                },
                modifier = Modifier.heightIn(min = if (compact) 44.dp else 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.cal_end_cycle), maxLines = 1)
            }
        }
        Button(
            onClick = onPrimaryClick,
            contentPadding = if (compact) {
                PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            } else {
                ButtonDefaults.ContentPadding
            },
            modifier = Modifier.heightIn(min = if (compact) 44.dp else 48.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, maxLines = 1)
        }
    }
}

// ============================================================================
// 图例
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend(
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val calendarColors = MaterialThemeCalendarColors
    val primary = MaterialTheme.colorScheme.primary
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.cal_legend_title),
            style = MaterialTheme.typography.titleSmall,
            color = supportingColor,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .semantics { heading() }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LegendDot(
                color = calendarColors.period,
                label = stringResource(R.string.cal_period),
                compactHeight = compactHeight
            )
            LegendDot(
                color = calendarColors.predictedPeriod,
                label = stringResource(R.string.cal_predicted_period),
                compactHeight = compactHeight
            )
            LegendDot(
                color = calendarColors.ovulation,
                label = stringResource(R.string.cal_legend_ovulation_fertile),
                compactHeight = compactHeight
            )
            LegendDot(
                color = calendarColors.luteal,
                label = stringResource(R.string.cal_legend_luteal),
                compactHeight = compactHeight
            )
            LegendOutlinedDot(
                color = primary,
                label = stringResource(R.string.cal_today),
                compactHeight = compactHeight
            )
            LegendCheck(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                label = stringResource(R.string.cal_recorded),
                compactHeight = compactHeight
            )
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    compactHeight: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compactHeight) 8.dp else 10.dp)
                .clip(CircleShape)
                .background(color)
        )
        LegendText(label = label, compactHeight = compactHeight)
    }
}

@Composable
private fun LegendOutlinedDot(
    color: Color,
    label: String,
    compactHeight: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compactHeight) 9.dp else 11.dp)
                .border(1.5.dp, color, CircleShape)
        )
        LegendText(label = label, compactHeight = compactHeight)
    }
}

@Composable
private fun LegendCheck(
    color: Color,
    label: String,
    compactHeight: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(if (compactHeight) 11.dp else 13.dp)
        )
        LegendText(label = label, compactHeight = compactHeight)
    }
}

@Composable
private fun LegendText(label: String, compactHeight: Boolean) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = if (compactHeight) 11.sp else 12.sp,
            fontWeight = FontWeight.Medium
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1
    )
}

// ============================================================================
// 本月记录（只读周期卡）
// ============================================================================

@Composable
private fun MonthRecordsSection(
    records: List<CycleWithRecords>,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.cal_month_records),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() }
        )
        records.forEach { record ->
            MonthRecordCard(
                cycleWithRecords = record,
                compactHeight = compactHeight
            )
        }
    }
}

@Composable
private fun MonthRecordCard(
    cycleWithRecords: CycleWithRecords,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(cycleWithRecords.cycle.id) { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val yearMonthFormatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.yearMonthFormatter(locale) }
    val monthYear = remember(locale, cycleWithRecords.cycle.startDate) {
        cycleWithRecords.cycle.startDate.format(yearMonthFormatter)
    }
    val dateRange = cycleWithRecords.dateRangeWithoutYear(locale)
    val periodDays = cycleWithRecords.periodDaysCount
    val cycleLength = cycleWithRecords.cycleLengthDays
    val flowText = when (cycleWithRecords.averageFlowLevel) {
        FlowLevel.LIGHT -> stringResource(R.string.history_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.history_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.history_flow_heavy)
        null -> ""
    }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val expandLabel = stringResource(
        if (expanded) R.string.history_collapse else R.string.history_expand
    )
    val expandedState = stringResource(
        if (expanded) R.string.history_expanded_state else R.string.history_collapsed_state
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "monthRecordChevron"
    )

    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClickLabel = expandLabel) {
                        expanded = !expanded
                    }
                    .semantics(mergeDescendants = true) {
                        stateDescription = expandedState
                    }
                    .padding(
                        horizontal = if (compactHeight) 14.dp else 16.dp,
                        vertical = if (compactHeight) 12.dp else 14.dp
                    )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = monthYear,
                            style = MaterialTheme.typography.labelMedium,
                            color = supportingColor
                        )
                        Text(
                            text = dateRange,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        if (periodDays > 0) {
                            Row(
                                modifier = Modifier.padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HistoryPill(
                                    text = stringResource(
                                        R.string.history_period_days_chip,
                                        periodDays
                                    ),
                                    container = MaterialTheme.colorScheme.primaryContainer,
                                    content = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (flowText.isNotEmpty()) {
                                    HistoryPill(
                                        text = flowText,
                                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        content = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(
                                R.string.history_record_count_format,
                                cycleWithRecords.records.size
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = supportingColor,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        if (cycleLength != null) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$cycleLength",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 20.sp,
                                        lineHeight = 24.sp,
                                        letterSpacing = (-0.3).sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.history_unit_days),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = supportingColor,
                                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                                )
                            }
                        } else if (cycleWithRecords.cycle.endDate == null) {
                            // 只有"这次经期还没结束"才叫进行中；
                            // 已结束但还没有下一次经期的，只是周期长度推算不出来
                            Text(
                                text = stringResource(R.string.history_cycle_in_progress),
                                style = MaterialTheme.typography.labelMedium,
                                color = supportingColor
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = supportingColor,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                                .graphicsLayer { rotationZ = chevronRotation }
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = androidx.compose.animation.expandVertically(tween(200)) +
                    fadeIn(tween(160)),
                exit = androidx.compose.animation.shrinkVertically(tween(180)) +
                    fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (compactHeight) 14.dp else 16.dp,
                            end = if (compactHeight) 14.dp else 16.dp,
                            bottom = if (compactHeight) 10.dp else 14.dp
                        )
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    cycleWithRecords.records.forEach { record ->
                        MonthRecordRow(
                            record = record,
                            compactHeight = compactHeight
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryPill(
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
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MonthRecordRow(
    record: DailyRecord,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dayFormatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val symptomText = record.symptoms
        .map { stringResource(it.displayNameRes()) }
        .joinToString(" · ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                    if (record.isPeriod) {
                        MaterialThemeCalendarColors.period.copy(
                            alpha = flowAlpha(record.flowLevel)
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
                        modifier = Modifier.size(13.dp)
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
    }
}

private fun flowAlpha(level: FlowLevel?): Float = when (level) {
    FlowLevel.LIGHT -> 0.40f
    FlowLevel.MEDIUM -> 0.70f
    FlowLevel.HEAVY -> 1f
    null -> 0.40f
}

// ============================================================================
// M3 确认弹窗
// ============================================================================

@Composable
private fun CalendarConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissText)
            }
        }
    )
}

// ============================================================================
// 预览
// ============================================================================

private fun previewMonthDays(yearMonth: YearMonth): List<CalendarDay> {
    val firstDay = yearMonth.atDay(1)
    val offset = firstDay.dayOfWeek.value % 7
    val days = mutableListOf<CalendarDay>()
    repeat(offset) { days.add(CalendarDay.Empty) }
    val today = LocalDate.of(yearMonth.year, yearMonth.monthValue, 19)
    var recordId = 0L
    for (dayOfMonth in 1..yearMonth.lengthOfMonth()) {
        val date = yearMonth.atDay(dayOfMonth)
        val isPeriod = dayOfMonth in 1..5
        val isPredicted = dayOfMonth in 24..28
        recordId += 1
        val record = if (isPeriod) {
            DailyRecord(
                id = recordId,
                date = date,
                cycleId = 1,
                isPeriod = true,
                flowLevel = if (dayOfMonth <= 2) FlowLevel.MEDIUM else FlowLevel.LIGHT,
                symptoms = if (dayOfMonth == 1) setOf(Symptom.CRAMPS) else emptySet(),
                mood = if (dayOfMonth == 1) Mood.CALM else null,
                note = null
            )
        } else {
            null
        }
        val dayType = when {
            isPeriod -> CalendarDayType.PERIOD
            isPredicted -> CalendarDayType.PREDICTED_PERIOD
            dayOfMonth in 12..16 -> CalendarDayType.OVULATION
            dayOfMonth in 17..23 -> CalendarDayType.LUTEAL
            else -> CalendarDayType.NORMAL
        }
        val phase = when (dayType) {
            CalendarDayType.PERIOD -> CyclePhase.MENSTRATION
            CalendarDayType.OVULATION, CalendarDayType.FERTILE -> CyclePhase.OVULATION
            CalendarDayType.LUTEAL -> CyclePhase.LUTEAL
            else -> CyclePhase.FOLLICULAR
        }
        days.add(
            CalendarDay.Data(
                date = date,
                dayOfMonth = dayOfMonth,
                record = record,
                phase = phase,
                dayType = dayType,
                isToday = date == today,
                isPredictedPeriod = isPredicted,
                isPredictedOvulation = dayType == CalendarDayType.OVULATION,
                isPredictedFertile = dayType == CalendarDayType.OVULATION
            )
        )
    }
    while (days.size % 7 != 0) days.add(CalendarDay.Empty)
    return days
}

private fun previewMonthRecord(): CycleWithRecords {
    val start = LocalDate.of(2026, 11, 1)
    val records = (0 until 5).map { day ->
        DailyRecord(
            id = day.toLong() + 1,
            date = start.plusDays(day.toLong()),
            cycleId = 1,
            isPeriod = true,
            flowLevel = when (day) {
                0, 1 -> FlowLevel.MEDIUM
                2 -> FlowLevel.HEAVY
                else -> FlowLevel.LIGHT
            },
            symptoms = if (day == 0) setOf(Symptom.CRAMPS, Symptom.FATIGUE) else emptySet(),
            mood = if (day == 0) Mood.CALM else null,
            note = if (day == 0) "经期第一天，注意休息" else null
        )
    }
    return CycleWithRecords(
        cycle = Cycle(
            id = 1,
            startDate = start,
            endDate = start.plusDays(4),
            cycleLength = null,
            periodLength = 5,
            averageFlowLevel = FlowLevel.MEDIUM,
            isCompleted = false
        ),
        records = records,
        calculatedCycleLength = null
    )
}

@Preview(showBackground = true, name = "日历 · M3E 网格")
@Composable
private fun CalendarGridPreview() {
    PeriodVibeTheme {
        val yearMonth = YearMonth.of(2026, 11)
        val days = previewMonthDays(yearMonth)
        Column(modifier = Modifier.padding(16.dp)) {
            WeekdayHeader(compactHeight = false)
            MonthGrid(
                days = days,
                selectedDate = LocalDate.of(2026, 11, 19),
                compactHeight = false,
                onDateClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "日历 · M3E 选中面板 + 本月记录")
@Composable
private fun CalendarPanelPreview() {
    PeriodVibeTheme {
        val yearMonth = YearMonth.of(2026, 11)
        val days = previewMonthDays(yearMonth)
        val day = days.filterIsInstance<CalendarDay.Data>()
            .first { it.dayOfMonth == 19 }
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SelectedDayPanel(
                day = day,
                actions = setOf(CalendarTopAction.RECORD, CalendarTopAction.STOP),
                compactHeight = false,
                stackActions = false,
                onRecordClick = {},
                onEditClick = {},
                onNewCycleClick = {},
                onBackfillClick = {},
                onEndCycleClick = {}
            )
            CalendarLegend(compactHeight = false)
            MonthRecordCard(
                cycleWithRecords = previewMonthRecord(),
                compactHeight = false
            )
        }
    }
}
