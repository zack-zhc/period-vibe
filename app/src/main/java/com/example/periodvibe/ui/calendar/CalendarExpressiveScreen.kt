package com.example.periodvibe.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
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
import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.historyDisplayNameRes
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.AppType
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
// 2. 网格：M3 日历语义——已记录经期 = 相位色实底；预测经期 = 预测色浅底 + 虚线描边
//    （"还没发生"的线型通道）；今天 = 主色小圆点 + 粗体数字；选中 = 压在日期圆内的
//    2dp 实心环（颜色取当前填充的 content 色，任何底色上 ≥6:1）；
//    已记录 = 数字下方小对勾；排卵/易孕、黄体 = 数字下方相位点。
//    行数按真实月历（5 或 6 行），翻月时以弹簧过渡。
// 3. 选中日面板：网格下方一张 M3 卡片，日期 + 相位/今天/已记录状态 +
//    主操作（记录/编辑/开始周期）与次级操作（结束周期）。
// 4. 宽窗（窗口类非 Portrait 且日历列 ≥336dp）：左网格 + 右栏（选中日面板 / 图例 /
//    本月记录）；窄窗按顺序纵向排列，"本月记录"默认收起。
// 5. "回到今天"：顶栏里的文字按钮（参考 Google 日历的放置），不是 FAB——
//    它是导航捷径而非本页主操作；字号 ≥150% 时收成图标钮。
// 6. 弹窗全部换 M3：确认框 = AlertDialog，记录 = M3 底部弹窗（RecordSheetM3）。
// ============================================================================

/** 日历列的最小可用宽度：7 列 × 48dp 触摸目标 */
private val CalendarMinColumnWidth = 336.dp
private val WideContentMaxWidth = 900.dp
private val WideSideColumnWidth = 320.dp
private val CalendarColumnMaxWidth = 560.dp

/**
 * 日历尺寸把手的**命中区**高度：48dp（M3 最小触摸目标）。
 * 视觉上仍是一条 32×4 的胶囊，多出来的 16dp 是留白，不是可见形体。
 */
private val CalendarHandleHeight = 48.dp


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
    // 字号 ≥150%：标题独占一行（MediumTopAppBar），否则 40sp 的"2026年11月"
    // 与两枚翻月箭头、溢出菜单挤在同一行里会被省略号吃掉。
    val largeText = LocalDensity.current.fontScale >= 1.5f
    val appBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface
    )
    val prevPage: () -> Unit = {
        coroutineScope.launch {
            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
        }
    }
    val nextPage: () -> Unit = {
        coroutineScope.launch {
            pagerState.animateScrollToPage(
                (pagerState.currentPage + 1).coerceAtMost(totalMonths - 1)
            )
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = bottomBarContentWindowInsets(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            // 翻月是"一组"控件：两枚箭头夹住月份标题（`‹ 2026年11月 ›`）。
            // 之前一枚在 navigationIcon、一枚在 actions，横屏时相距 ~670dp，读不出是一组。
            val titleSlot: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = prevPage,
                        enabled = pagerState.currentPage > 0
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = stringResource(R.string.cal_prev_month)
                        )
                    }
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
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    IconButton(
                        onClick = nextPage,
                        enabled = pagerState.currentPage < totalMonths - 1
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.cal_next_month)
                        )
                    }
                }
            }
            val actionSlot: @Composable RowScope.() -> Unit = {
                // 「回到今天」：导航捷径而不是本页主操作，所以常驻但不抢焦点。
                // 常规字号给文字（可读、可点），大字号收成图标把宽度让给月份标题。
                val todayLabel = stringResource(R.string.cal_today)
                if (largeText) {
                    IconButton(onClick = { viewModel.navigateToToday() }) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = todayLabel
                        )
                    }
                } else {
                    TextButton(
                        onClick = { viewModel.navigateToToday() },
                        // 顶栏横向预算紧：收窄左右内边距，把宽度让给月份标题
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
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
            }
            if (largeText) {
                MediumTopAppBar(
                    title = titleSlot,
                    actions = actionSlot,
                    colors = appBarColors
                )
            } else {
                TopAppBar(
                    title = titleSlot,
                    actions = actionSlot,
                    colors = appBarColors
                )
            }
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

// ============================================================================
// 页面主体：手机单列 / 宽窗双栏（左日历 + 右「选中日面板 / 图例 / 本月记录」）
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
        // 「宽窗形态」由窗口类决定（AppFormFactor / WindowSizeClass）：
        // Portrait = 单列；Wide / WideCompact / Tablet = 宽窗形态。
        val formFactor = LocalAppFormFactorMetrics.current.factor
        val wideForm = formFactor != AppFormFactor.Portrait
        // 矮窗（手机横屏）也由窗口类直接给出，不再另算一遍高度断点。
        val compactHeight = formFactor == AppFormFactor.WideCompact
        val density = LocalDensity.current
        val fontScale = density.fontScale

        // 宽窗形态下再确认"日历列放得下"：7 列 × 48dp 触摸目标 = 336dp，
        // 加左右 48dp 边距、栏间距 24dp、右栏 320dp。窗口 600–799dp 时导航轨吃掉 80dp，
        // 内容宽只剩 520–719dp——强行并排会把日期格压到 36dp 以下（低于触摸目标）。
        // 这是"最小可用列宽"兜底，不是第二套断点。
        val sideColumnWidth = WideSideColumnWidth
        val twoPane = wideForm &&
            (maxWidth - 48.dp - 24.dp - sideColumnWidth) >= CalendarMinColumnWidth

        // 日期圆随系统字号长大（最多 1.45×），再用格子宽兜底：
        // 2× 字号时数字不能顶出圆，也不能压到相邻格。
        val calendarWidth = if (twoPane) {
            minOf(maxWidth, WideContentMaxWidth) - 48.dp - 24.dp - sideColumnWidth
        } else {
            maxWidth - 32.dp
        }
        val maxBubble = (calendarWidth / 7) - 6.dp
        val baseBubble = when {
            compactHeight -> 30.dp
            LocalConfiguration.current.screenWidthDp >= 1000 -> 44.dp
            else -> 38.dp
        }
        // 日期圆也跟着**可用格宽**长：单列被限宽到 560dp 时，格子约 80dp，
        // 仍用手机档的 38dp 圆会让整张网格显得空。上限 56dp，再乘系统字号，
        // 最后按格子宽封顶（保证 2× 字号也不顶到相邻格）。
        val cellWidth = calendarWidth / 7
        val naturalBubble = maxOf(baseBubble, minOf(cellWidth * 0.66f, 56.dp))
        val bubble = minOf(naturalBubble * fontScale.coerceIn(1f, 1.45f), maxBubble)
        val expandedBubble = minOf(bubble * 46f / 38f, maxBubble)
        val cellH = bubble + 20.dp
        val baseNumberSize = when {
            compactHeight -> 14.sp
            LocalConfiguration.current.screenWidthDp >= 1000 -> 18.sp
            else -> 16.sp
        }
        // 字号上限按"渲染后不超出圆"反推：dp→sp 的换算本身已除掉 fontScale，
        // 所以这里得到的是"最终渲染尺寸不超过圆径"的 sp。
        val numberCap = with(density) { (maxBubble - 8.dp).toSp() }
        // TextUnit 不实现 Comparable，按 .value 比（两者都是 sp）
        val numberSize = if (baseNumberSize.value <= numberCap.value) baseNumberSize else numberCap

        // 选中日面板的动作组：栏宽不足以并排时改为上下排。
        // 并排时右侧按钮组会吃掉整行宽度（FlowRow 曾 fillMaxWidth），把左侧日期文字
        // 挤成一字一行的竖排——这是横屏窄栏下实际出现的排版事故。
        val panelActionsStacked = run {
            val panelWidth = if (twoPane) sideColumnWidth else maxWidth - 32.dp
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
                        // 左栏只放网格：矮窗（横屏 443dp 高）下"网格 + 面板"会把
                        // 唯一的主操作挤出首屏，面板改到右栏顶部。
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = CalendarColumnMaxWidth)
                        ) {
                            CalendarPager(
                                pagerState = pagerState,
                                startMonth = startMonth,
                                currentPageYearMonth = currentPageYearMonth,
                                calendarPages = calendarPages,
                                selectedDate = selectedDate,
                                compactHeight = compactHeight,
                                bubbleSize = bubble,
                                expandedBubbleSize = expandedBubble,
                                cellHeight = cellH,
                                numberSize = numberSize,
                                onDateClick = onDateClick
                            )
                        }
                        Column(
                            modifier = Modifier.width(WideSideColumnWidth),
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
                                compactHeight = compactHeight,
                                collapsible = false
                            )
                        }
                    }
                }
            }
        } else {
            // 三档尺寸只在单列（手机）生效：宽屏是「日历 + 右侧面板/图例/记录」双栏，把日历拉满会挤掉右栏。
            //
            // 交互模型：日历高度是一个**连续量**（liveHeight），拖动时 1:1 跟手变化；
            // 松手后按最近档位弹簧吸附。内容不是三套分支，而是「同一张月网格 + 上下裁切」：
            // 收起来时把网格上移，只露当前这一周；展开时网格行按可用高度均分。
            val motion = MaterialTheme.motionScheme
            val heightSpring = motion.defaultSpatialSpec<Float>()
            val sizeSpring = motion.defaultSpatialSpec<IntSize>()
            val resizeFx = motion.defaultEffectsSpec<Float>()
            val scope = rememberCoroutineScope()

            // 目标高度的三个锚点：一周 / 整月（随行数变）/ 整屏
            val monthDays = (calendarPages[currentPageYearMonth] as? CalendarUiState.Success)
                ?.days.orEmpty()
            // 数据未到时按真实月历行数撑高（与 MonthGridPlaceholder 同一算法）：
            // 若先按 1 行占位、等数据到了再弹到整月，进场时下方内容会整体往下滑一段。
            val rowCount = remember(monthDays, currentPageYearMonth) {
                if (monthDays.isNotEmpty()) {
                    (monthDays.size + 6) / 7
                } else {
                    val leading = currentPageYearMonth.atDay(1).dayOfWeek.value % 7
                    (leading + currentPageYearMonth.lengthOfMonth() + 6) / 7
                }
            }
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
            // 入场落位：月份数据与星期行高度都到位之前不做高度动画——进入页面时高度直接落到
            // 最终值，日历（以及它下方的选中日面板）不会再有"往下滑"的弹性生长。
            var layoutSettled by remember { mutableStateOf(false) }
            val monthDataReady = calendarPages[currentPageYearMonth] is CalendarUiState.Success
            val headerMeasured = headerH > 0.dp

            // 点击把手 / 松手吸附 / 翻月（行数变化）→ 弹簧到当前档位的目标高度
            LaunchedEffect(
                calendarSize,
                weekTarget,
                monthTarget,
                expandedTarget,
                settleRequest,
                monthDataReady,
                headerMeasured
            ) {
                if (dragging) return@LaunchedEffect
                val target = when (calendarSize) {
                    CalendarSize.WEEK -> weekTarget
                    CalendarSize.MONTH -> monthTarget
                    CalendarSize.EXPANDED -> expandedTarget
                }
                if (!layoutSettled || liveHeight.value < 1f) {
                    liveHeight.snapTo(target)
                    layoutSettled = monthDataReady && headerMeasured
                    return@LaunchedEffect
                }
                if (abs(liveHeight.value - target) < 1f) return@LaunchedEffect
                liveHeight.animateTo(target, heightSpring)
            }

            // 「铺满档」的判定：
            // - 拖动中：越过**整月与整屏的中点**才算铺满。用"刚过整月"当阈值会让手指在整月附近
            //   稍微冲过头就把面板收走，松手回弹时再淡入——表现为"下方内容闪一下"。
            //   中点也正是松手吸附时的分界（更近整月 → 回整月），于是拖动中看到的、
            //   和松手后落定的，永远是同一个判定。
            // - 非拖动：直接看**已提交的档位**。弹簧吸附本来就会过冲，用瞬时高度判定的话，
            //   回到整月的那次回弹会先越过阈值、再退回来，面板就会"消失 → 淡入"闪一次。
            val expandedMidpoint = (monthTarget + expandedTarget) / 2f
            val expandedIntent = dragging && liveHeight.value > expandedMidpoint
            val stretch = if (dragging) expandedIntent else calendarSize == CalendarSize.EXPANDED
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
            // 单列也要限宽居中：600–799dp 的窗口（还没宽到能并排）如果直接把单列拉满，
            // 就是"把手机版横过来"——7 列被摊到 600dp 以上、日期格之间空得能跑马。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalCutoutInsets(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = CalendarColumnMaxWidth + 32.dp)
                        .fillMaxSize()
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
                        bubbleSize = bubble,
                        expandedBubbleSize = expandedBubble,
                        cellHeight = cellH,
                        numberSize = numberSize,
                        stretch = stretch,
                        showRecordDetail = stretch,
                        expandProgress = expandProgress,
                        viewportPx = viewportPx,
                        anchorDate = anchorDateForGrid,
                        headerModifier = Modifier.onSizeChanged {
                            headerH = with(density) { it.height.toDp() }
                        },
                        // 整屏档没有动作面：点日期先收起日历，让选中日面板出现——
                        // 否则"点了日期什么都不发生"，主任务在这一档没有入口。
                        onDateClick = { date ->
                            if (calendarSize == CalendarSize.EXPANDED) {
                                onCalendarSizeChange(CalendarSize.MONTH)
                                scope.launch { pageScroll.animateScrollTo(0) }
                            }
                            onDateClick(date)
                        },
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
                        // 单列时"本月记录"默认收起：网格已经画了同一批事实，
                        // 常驻展开会把页面拖到第二屏。
                        MonthRecordsSection(
                            records = monthRecords,
                            compactHeight = compactHeight,
                            collapsible = true
                        )
                    }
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

/**
 * 虚线圆环：预测经期的"还没发生"通道。
 *
 * 预测色对页面底只有 1.46:1（浅）/ 1.99:1（深），单靠浅底看不见；线型是与颜色无关的
 * 第二通道，且在 3:1 对比度要求上用的是深色 ink（`onPredictedPeriod`，≥10:1）。
 * [inset] 让它落在选中环（贴边实线）内侧，两个状态同时出现时也不会互相覆盖。
 */
private fun Modifier.dashedCircle(
    color: Color,
    strokeWidth: Dp,
    inset: Dp = 0.dp
): Modifier = this.drawBehind {
    val stroke = strokeWidth.toPx()
    val radius = (size.minDimension - stroke) / 2f - inset.toPx()
    if (radius <= 0f) return@drawBehind
    drawCircle(
        color = color,
        radius = radius,
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(3.5.dp.toPx(), 2.5.dp.toPx()),
                0f
            )
        )
    )
}

@Composable
private fun CalendarPager(
    pagerState: PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: LocalDate?,
    compactHeight: Boolean,
    bubbleSize: Dp,
    expandedBubbleSize: Dp,
    cellHeight: Dp,
    numberSize: TextUnit,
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
        modifier = modifier.fillMaxWidth()
    ) {
        WeekdayHeader(compactHeight = compactHeight, modifier = headerModifier)
        // 网格保持自然高度（不缩放、不压扁），由外层视口 clipToBounds 盖住"窗扇"外的部分。
        // pager 本身只占视口高度，页内网格用 naturalHeightFromTop() 按自然高度往下画——
        // 若改成把 pager 撑到自然高度、让它溢出这个 Box，溢出的内容会被父级垂直居中
        // （实测位移 = (视口高 − 内容高) / 2），网格自身的位移再叠一次就锚错周了。
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
                        modifier = Modifier.naturalHeightFromTop(),
                        days = uiState.days,
                        selectedDate = if (yearMonth == currentPageYearMonth) selectedDate else null,
                        compactHeight = compactHeight,
                        bubbleSize = bubbleSize,
                        expandedBubbleSize = expandedBubbleSize,
                        cellHeight = cellHeight,
                        numberSize = numberSize,
                        showRecordDetail = showRecordDetail,
                        expandProgress = expandProgress,
                        viewportPx = viewportPx,
                        anchorDate = anchorDate,
                        onDateClick = onDateClick
                    )

                    else -> MonthGridPlaceholder(
                        yearMonth = yearMonth,
                        cellHeight = cellHeight,
                        showIndicator = yearMonth == currentPageYearMonth
                    )
                }
            }
        }
    }
}

/** 占位块按**真实行数**撑高（5 周月份不再占 6 行），数据到达时高度不跳。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MonthGridPlaceholder(
    yearMonth: YearMonth,
    cellHeight: Dp,
    showIndicator: Boolean
) {
    val rows = remember(yearMonth) {
        val leading = yearMonth.atDay(1).dayOfWeek.value % 7
        (leading + yearMonth.lengthOfMonth() + 6) / 7
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cellHeight * rows),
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
                style = AppType.calendarWeekday(if (compactHeight) 10.sp else 11.sp),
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
    bubbleSize: Dp,
    expandedBubbleSize: Dp,
    cellHeight: Dp,
    numberSize: TextUnit,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    showRecordDetail: Boolean = false,
    expandProgress: Float = 0f,
    viewportPx: Float = 0f,
    anchorDate: LocalDate? = null
) {
    val rows = remember(days) { days.chunked(7) }
    // 铺满档的日期圆跟着进度长大；上下限由父层按系统字号与格子宽算好，
    // 所以这里只负责"在上下限之间插值"，2× 字号时不会再顶出格子。
    val bubble = if (compactHeight) {
        bubbleSize
    } else {
        lerp(bubbleSize, expandedBubbleSize, expandProgress)
    }
    // 数字跟着圆长一点（16→18 的比例），同样受父层给出的上限约束
    val number = numberSize * (1f + 0.125f * expandProgress)
    val gridDensity = LocalDensity.current
    // 行高**连续**跟随视口，而不是跨阈值才切换成"均分"：
    // 视口比自然高度高多少，就由这几行平均分掉多少（每行至少是自然行高）。
    // 于是从整月往下拖时，日历是逐帧长大的；不会到某个点才突然铺满。
    val rowHeight = with(gridDensity) {
        val naturalPx = cellHeight.toPx()
        val perRowPx = viewportPx / rows.size.coerceAtLeast(1)
        maxOf(naturalPx, perRowPx).toDp()
    }
    // 偏移在**这一层**算：行号、行高、总高都来自同一份 days，不会和父层错位。
    // 锚点行居中 → 收起时视口只有一行高，它就正好铺满视口（当前周）。
    val anchorRow = remember(rows, anchorDate) {
        rows.indexOfFirst { row ->
            row.any { it is CalendarDay.Data && it.date == anchorDate }
        }.coerceAtLeast(0)
    }
    val contentOffsetPx = remember(rows, anchorDate, viewportPx, rowHeight, anchorRow) {
        if (viewportPx <= 0f || rows.isEmpty()) {
            0f
        } else {
            val rowPx = with(gridDensity) { rowHeight.toPx() }
            val totalPx = rows.size * rowPx
            val raw = viewportPx / 2f - (anchorRow * rowPx + rowPx / 2f)
            if (totalPx > viewportPx + 0.5f) raw.coerceIn(viewportPx - totalPx, 0f) else 0f
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(0, contentOffsetPx.roundToInt()) }
            // 读屏要知道"这是一张 5 行 7 列的月历"，否则只能一个格子一个格子地听
            .semantics {
                collectionInfo = CollectionInfo(rowCount = rows.size, columnCount = 7)
            }
    ) {
        rows.forEachIndexed { rowIndex, rowDays ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowDays.forEachIndexed { columnIndex, day ->
                    DayCell(
                        day = day,
                        isSelected = day is CalendarDay.Data && day.date == selectedDate,
                        bubbleSize = bubble,
                        cellHeight = rowHeight,
                        numberSize = number,
                        compactHeight = compactHeight,
                        rowIndex = rowIndex,
                        columnIndex = columnIndex,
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
    numberSize: TextUnit,
    compactHeight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rowIndex: Int = 0,
    columnIndex: Int = 0,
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
    val isPredicted = day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD
    val isPeriod = day.dayType == CalendarDayType.PERIOD

    // 填充只用来表达"这天的周期事实"（已记录经期 / 预测经期）。
    // 选中是**交互状态**，不再占用 primaryContainer —— 那个色与预测经期同色，
    // 会把"我选中了"读成"这天预计来经期"。
    val fill = when {
        isPeriod -> calendarColors.period
        isPredicted -> calendarColors.predictedPeriod
        else -> Color.Transparent
    }
    // 选中环画在圆内、用填充的 content 色：经期日 1.00:1 的同色环问题就此消失。
    // 预测日例外：它已经有一条"虚线"（见下），选中环改用主色实线——线型与颜色都不同，
    // 两个状态不会互相吞掉。
    val ringColor = when {
        isPeriod -> calendarColors.onPeriod
        isPredicted -> primary
        else -> primary
    }
    val textColor = when {
        isPeriod -> calendarColors.onPeriod
        isPredicted -> calendarColors.onPredictedPeriod
        day.date.dayOfWeek == java.time.DayOfWeek.SUNDAY -> calendarColors.sundayInk
        else -> onSurface
    }
    val phaseDotColor: Color? = if (isPredicted) {
        // 预测经期已经是"下一段经期"的语义，不再叠一个黄体/卵泡相位点
        null
    } else {
        when (day.dayType) {
            CalendarDayType.OVULATION, CalendarDayType.FERTILE -> calendarColors.ovulation
            CalendarDayType.LUTEAL -> calendarColors.luteal
            else -> null
        }
    }
    // 记录状态把流量一起念出来："已记录 · 量少"，与格子里的文字摘要一致
    val recordedText = day.record?.let { record ->
        val flow = record.flowLevel
        if (flow != null) {
            stringResource(
                R.string.cal_recorded_flow,
                stringResource(flow.historyDisplayNameRes())
            )
        } else {
            stringResource(R.string.cal_recorded)
        }
    }
    val stateText = listOfNotNull(
        if (day.isToday) stringResource(R.string.cal_today) else null,
        recordedText,
        when (day.dayType) {
            CalendarDayType.PERIOD -> stringResource(R.string.cal_period)
            CalendarDayType.PREDICTED_PERIOD -> stringResource(R.string.cal_predicted_period)
            CalendarDayType.OVULATION -> stringResource(R.string.cal_ovulation_short)
            CalendarDayType.FERTILE -> stringResource(R.string.cal_fertile_short)
            CalendarDayType.LUTEAL -> stringResource(R.string.cal_luteal_short)
            CalendarDayType.NORMAL -> null
        }
    ).joinToString(" · ")
    // 读屏名称：只有"23"是听不出是哪个月的；补完整日期 + 星期 + 网格位置
    val locale = LocalConfiguration.current.locales[0]
    val dateLabel = remember(day.date, locale) {
        val full = AppDateFormats.fullDateFormatter(locale).format(day.date)
        val weekday = AppDateFormats.weekdayFormatter(locale).format(day.date)
        "$full $weekday"
    }
    val openDayLabel = stringResource(R.string.cal_open_day)
    val numberWeight = when {
        day.isToday -> FontWeight.Bold
        isPeriod -> FontWeight.SemiBold
        else -> FontWeight.Medium
    }

    Box(
        modifier = modifier
            .height(cellHeight)
            // 用 clearAndSetSemantics 把这一格压成**一个**节点：
            // 直接叠 semantics + clickable 会在无障碍树里留下三个同尺寸节点
            // （可点节点 / 名称节点 / 按钮节点），读屏会先念一个没有名称的按钮。
            // 点击仍由 clickable 负责（触摸 + 涟漪），语义动作由下面的 onClick 提供。
            .clearAndSetSemantics {
                contentDescription = dateLabel
                selected = isSelected
                stateDescription = stateText
                role = Role.Button
                onClick(label = openDayLabel) {
                    onClick()
                    true
                }
                collectionItemInfo = CollectionItemInfo(
                    rowIndex = rowIndex,
                    rowSpan = 1,
                    columnIndex = columnIndex,
                    columnSpan = 1
                )
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(bubbleSize)
                    .clip(CircleShape)
                    .background(fill)
                    // 预测经期：除了浅底，再加一条**虚线**——线型是与颜色无关的第二通道，
                    // "还没发生"的语义不依赖那块 1.46:1 的浅粉。虚线内缩 3dp，
                    // 与选中环（实线、贴边）不会重叠。
                    .then(
                        if (isPredicted) {
                            Modifier.dashedCircle(
                                color = calendarColors.onPredictedPeriod,
                                strokeWidth = 1.5.dp,
                                inset = 3.dp
                            )
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (isSelected) {
                            Modifier.border(2.dp, ringColor, CircleShape)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = day.dayOfMonth.toString(),
                    style = AppType.calendarDayNumber(numberSize, numberWeight),
                    color = textColor
                )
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
            // 整屏档：格子变高后把记录摘要画在日期下面——流量**写成文字**（量少/量中等/量多），
            // 不再用 1–3 个小点：点没有语义，用户读不出来（"我都不知道是什么意思"）。
            // "有备注"仍用一枚 8dp 小图标（不随字号放大，宽度可控）。
            // 高度和透明度都跟着铺满进度长出来：二值出现会让整格内容在跨档瞬间多出一行、
            // 把日期圆顶出去（那一帧行高才 58dp，内容却有 73dp）。
            if (showRecordDetail && detailProgress > 0f) {
                val flow = day.record?.flowLevel
                val hasNote = !day.record?.note.isNullOrBlank()
                if (flow != null || hasNote) {
                    // 格子宽固定（屏宽的 1/7），这行小字把字号钳在 1.3×：
                    // 系统 2× 时"量中等"三个字也不会顶到相邻格。
                    val density = LocalDensity.current
                    CompositionLocalProvider(
                        LocalDensity provides Density(
                            density = density.density,
                            fontScale = minOf(density.fontScale, 1.3f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .height(16.dp * detailProgress)
                                .graphicsLayer { alpha = detailProgress }
                                .padding(horizontal = 1.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (flow != null) {
                                Text(
                                    text = stringResource(flow.historyDisplayNameRes()),
                                    style = AppType.calendarCellMeta(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (hasNote) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Notes,
                                    contentDescription = stringResource(R.string.record_note_label),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(8.dp)
                                )
                            }
                        }
                    }
                }
            }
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
    // 这一天的周期事实：今天 / 预测经期或相位 / 已记录。
    // 未来日也要给——用户点未来某天，多半就是想问"那天大概会怎样"。
    val statusText = listOfNotNull(
        if (day.isToday) stringResource(R.string.cal_today) else null,
        if (day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD) {
            stringResource(R.string.cal_predicted_period)
        } else {
            stringResource(day.phase.displayNameRes())
        },
        if (day.record != null) stringResource(R.string.cal_recorded) else null
    ).joinToString(" · ")
    // 卡面与页面底只差 1.13:1 且没有投影：给"选中日面板"这一张加 1dp 描边，
    // 让它从底色里立起来（只描这一张，避免"每个区块都套一个框"）。
    val panelBorder = androidx.compose.foundation.BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant
    )

    // 未来日期：只给日期、阶段与一句说明，不提供任何写入动作
    if (actions.isEmpty()) {
        Surface(
            shape = ListCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = panelBorder,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(
                    text = day.date.format(dateFormatter),
                    style = AppType.calendarPanelDate(),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = stringResource(R.string.cal_future_date),
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 4.dp)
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

    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = panelBorder,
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
                        style = AppType.calendarPanelDate(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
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
                    style = AppType.calendarPanelDate(),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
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
                // 44dp < M3 的 48dp 最小触摸目标：矮窗也保持 48dp
                modifier = Modifier.heightIn(min = 48.dp)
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
            modifier = Modifier.heightIn(min = 48.dp)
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
            // 预测经期=浅底 + 虚线：线型是"还没发生"的第二通道，把 1.46:1 的浅底
            // 从"看不见"变成"看得出是一个空心的预测圈"。
            LegendDot(
                color = calendarColors.predictedPeriod,
                label = stringResource(R.string.cal_predicted_period),
                compactHeight = compactHeight,
                borderColor = calendarColors.onPredictedPeriod,
                dashed = true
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
            // 今天与已选中是两个语义，图元必须和网格一致：
            // 今天是数字下方的实心点，已选中是压在日期上的 2dp 环。
            LegendDot(
                color = primary,
                label = stringResource(R.string.cal_today),
                compactHeight = compactHeight
            )
            LegendRing(
                color = primary,
                label = stringResource(R.string.cal_legend_selected),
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
    compactHeight: Boolean,
    borderColor: Color? = null,
    dashed: Boolean = false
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
                .then(
                    when {
                        borderColor == null -> Modifier
                        dashed -> Modifier.dashedCircle(borderColor, 1.2.dp, 1.dp)
                        else -> Modifier.border(1.dp, borderColor, CircleShape)
                    }
                )
        )
        LegendText(label = label, compactHeight = compactHeight)
    }
}

/** 已选中：与网格里的选中环同形（2dp 环），不是"今天"的空心圈 */
@Composable
private fun LegendRing(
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
                .size(if (compactHeight) 10.dp else 12.dp)
                .border(2.dp, color, CircleShape)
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
        style = AppType.calendarLegendLabel(if (compactHeight) 11.sp else 12.sp),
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
    modifier: Modifier = Modifier,
    collapsible: Boolean = false
) {
    // 单列时默认收起：网格已经画了同一批事实，常驻展开会把页面拖到第二屏；
    // 双栏时右栏有空间，常驻展开。
    var expanded by rememberSaveable { mutableStateOf(!collapsible) }
    val expandLabel = stringResource(
        if (expanded) R.string.history_collapse else R.string.history_expand
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "monthRecordsChevron"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (collapsible) {
                        Modifier
                            .clickable(role = Role.Button, onClickLabel = expandLabel) {
                                expanded = !expanded
                            }
                            .semantics { stateDescription = expandLabel }
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.cal_month_records),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            if (collapsible) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }
        if (records.isEmpty()) {
            // 空态也要有话说：这里以前是整块 return，新用户看不到"怎么开始"
            Text(
                text = stringResource(R.string.cal_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        } else {
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    records.forEach { record ->
                        MonthRecordCard(
                            cycleWithRecords = record,
                            compactHeight = compactHeight
                        )
                    }
                }
            }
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
                                    text = pluralStringResource(
                                        R.plurals.history_period_days_chip,
                                        periodDays,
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
                            text = pluralStringResource(
                                R.plurals.history_record_count_format,
                                cycleWithRecords.records.size,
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
                                    style = AppType.calendarMetricValue(),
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
        // 经期日标记：完整色，不透明度不再承载"流量档"（那只有颜色一个通道，
        // 0.4 alpha 压在深色卡面上不足 2:1）。档位由右侧的文字承担。
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                    if (record.isPeriod) {
                        MaterialThemeCalendarColors.period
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
                        imageVector = Icons.AutoMirrored.Rounded.Notes,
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
                bubbleSize = 38.dp,
                expandedBubbleSize = 46.dp,
                cellHeight = 58.dp,
                numberSize = 16.sp,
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
