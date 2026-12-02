package com.example.periodvibe.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.components.BackfillPeriodDialog
import com.example.periodvibe.ui.components.ContentWidthPolicy
import com.example.periodvibe.ui.components.EndPeriodDialog
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.bottomSheetSpecMaxWidth
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.components.sheetContentWindowInsets
import com.example.periodvibe.ui.components.sheetTopGap
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.BottomSheetTopShape
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// ============================================================================
// 日历页（整页日历版）
//
// - 页面本身只有：相位天幕顶栏（左：年月+相位；右：今天/溢出）+ 周一开头的星期行
//   + 占满剩余高度的月网格；没有常驻的选中日操作卡片。
// - 点日期 → 底部操作抽屉；图例 / 本月记录在顶栏溢出菜单里按需打开。
// - 翻月只靠横向滑动（不放 ‹ › 按钮）。
// ============================================================================

private val CalendarContentMaxWidth = ContentWidthPolicy.CalendarMaxWidth

@OptIn(ExperimentalMaterial3Api::class)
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

    val today = remember { LocalDate.now() }
    val reducedMotion = rememberReducedMotion()
    val bottomInset = LocalBottomBarInset.current
    val scope = rememberCoroutineScope()

    var overflowExpanded by remember { mutableStateOf(false) }
    var showDaySheet by rememberSaveable { mutableStateOf(false) }
    var legendVisible by rememberSaveable { mutableStateOf(false) }
    var monthRecordsVisible by rememberSaveable { mutableStateOf(false) }
    var showRecordSheet by rememberSaveable { mutableStateOf(false) }
    var recordDate by rememberSaveable { mutableStateOf(today) }
    var recordMode by rememberSaveable { mutableStateOf(RecordMode.AUTO) }

    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    LifecycleResumeEffect(Unit) {
        viewModel.refreshAllCachedMonths()
        onPauseOrDispose { }
    }

    // Pager：前后各 10 年
    val startMonth = remember { YearMonth.now().minusMonths(120) }
    val endMonth = remember { YearMonth.now().plusMonths(120) }
    val totalMonths = remember(startMonth, endMonth) {
        val years = endMonth.year - startMonth.year
        years * 12 + (endMonth.monthValue - startMonth.monthValue + 1)
    }
    val initialPage = remember(startMonth) {
        val now = YearMonth.now()
        (now.year - startMonth.year) * 12 + (now.monthValue - startMonth.monthValue)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        initialPageOffsetFraction = 0f,
        pageCount = { totalMonths }
    )
    val currentPageYearMonth by remember(startMonth) {
        derivedStateOf { startMonth.plusMonths(pagerState.currentPage.toLong()) }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, isScrolling) ->
                if (!isScrolling) {
                    viewModel.onPageChanged(startMonth.plusMonths(page.toLong()))
                }
            }
    }
    LaunchedEffect(currentYearMonth) {
        val targetPage = (currentYearMonth.year - startMonth.year) * 12 +
            (currentYearMonth.monthValue - startMonth.monthValue)
        if (targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    val currentUiState = calendarPages[currentPageYearMonth]
    val currentDays = (currentUiState as? CalendarUiState.Success)?.days.orEmpty()
    val selectedDay = remember(currentDays, selectedDate) {
        if (selectedDate == null) {
            null
        } else {
            currentDays.filterIsInstance<CalendarDay.Data>()
                .firstOrNull { it.date == selectedDate }
        }
    }
    val latestCycleStart = remember(historyCycles) {
        historyCycles.maxByOrNull { it.cycle.startDate }?.cycle?.startDate
    }
    val periodRanges = remember(historyCycles) {
        historyCycles.map {
            it.cycle.startDate..(it.cycle.endDate ?: today)
        }
    }
    val actions = remember(selectedDay, activeCycle, latestCycleStart, periodRanges) {
        val day = selectedDay
        if (day == null) {
            emptySet()
        } else {
            calendarTopActions(
                day = day,
                activeCycle = activeCycle,
                latestCycleStart = latestCycleStart,
                today = today,
                coveredByPeriod = periodRanges.any { day.date in it }
            )
        }
    }
    val selectedCycleDay = remember(selectedDate, historyCycles, today) {
        val date = selectedDate
        if (date == null || date.isAfter(today)) {
            null
        } else {
            val cycle = historyCycles.filter { it.cycle.startDate <= date }
                .maxByOrNull { it.cycle.startDate }?.cycle
            cycle?.let {
                (ChronoUnit.DAYS.between(it.startDate, date).toInt() + 1)
            }
        }
    }
    val todayDay = remember(calendarPages) {
        calendarPages[YearMonth.from(today)]
            ?.let { it as? CalendarUiState.Success }
            ?.days
            ?.filterIsInstance<CalendarDay.Data>()
            ?.firstOrNull { it.isToday }
    }
    val hasData = remember(historyCycles) { historyCycles.isNotEmpty() }
    val pagePhase = if (hasData) selectedDay?.phase ?: todayDay?.phase else null
    val monthRecords = remember(historyCycles, currentPageYearMonth) {
        cyclesWithRecordsInMonth(historyCycles, currentPageYearMonth)
    }
    val predictedPeriodStart = (currentUiState as? CalendarUiState.Success)
        ?.prediction
        ?.nextPeriodStart
    val currentMonthLoading = currentUiState !is CalendarUiState.Success

    // 翻月时选中被清空：抽屉同步关闭
    LaunchedEffect(selectedDay) {
        if (showDaySheet && selectedDay == null) showDaySheet = false
    }

    val closeSheetThen: (() -> Unit) -> Unit = { action ->
        showDaySheet = false
        action()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 500.dp
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalCutoutInsets(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CalendarPageHeader(
                    yearMonth = currentPageYearMonth,
                    phase = pagePhase,
                    isCurrentMonth = currentPageYearMonth == YearMonth.from(today),
                    reducedMotion = reducedMotion,
                    onToday = { viewModel.navigateToToday() },
                    overflowExpanded = overflowExpanded,
                    onOverflowChange = { overflowExpanded = it },
                    onLegendClick = { legendVisible = true },
                    onMonthRecordsClick = { monthRecordsVisible = true },
                    onHistoryClick = onNavigateToHistory,
                    onSettingsClick = onNavigateToSettings,
                    modifier = Modifier
                        .widthIn(max = CalendarContentMaxWidth)
                        .fillMaxWidth()
                )
                FullMonthCalendar(
                    pagerState = pagerState,
                    startMonth = startMonth,
                    currentMonth = currentPageYearMonth,
                    calendarPages = calendarPages,
                    selectedDate = selectedDate,
                    compactHeight = compactHeight,
                    onDateClick = { date ->
                        viewModel.selectDate(date)
                        onDateClick(date)
                        showDaySheet = true
                    },
                    modifier = Modifier
                        .widthIn(max = CalendarContentMaxWidth)
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = bottomInset)
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomInset + 16.dp)
            )
        }
    }

    if (showDaySheet && selectedDay != null) {
        val day = selectedDay
        ModalBottomSheet(
            onDismissRequest = { showDaySheet = false },
            modifier = Modifier.padding(top = sheetTopGap()),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = bottomSheetSpecMaxWidth(),
            shape = BottomSheetTopShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentWindowInsets = { sheetContentWindowInsets() }
        ) {
            DayDetailsSheetContent(
                day = day,
                actions = actions,
                cycleDay = selectedCycleDay,
                predictedPeriodStart = predictedPeriodStart,
                compactHeight = false,
                hasData = hasData,
                loading = currentMonthLoading,
                onRecord = { date ->
                    closeSheetThen {
                        recordDate = date
                        recordMode = RecordMode.AUTO
                        showRecordSheet = true
                    }
                },
                onEdit = { date ->
                    closeSheetThen {
                        recordDate = date
                        recordMode = RecordMode.EDIT
                        showRecordSheet = true
                    }
                },
                onNewCycle = { date ->
                    closeSheetThen {
                        recordDate = date
                        recordMode = RecordMode.NEW_CYCLE
                        showRecordSheet = true
                    }
                },
                onBackfill = { date ->
                    closeSheetThen { viewModel.showBackfillDialog(date) }
                },
                onEndCycle = {
                    closeSheetThen { viewModel.showEndCycleDialog() }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            )
        }
    }

    if (legendVisible) {
        AlertDialog(
            onDismissRequest = { legendVisible = false },
            title = { Text(stringResource(R.string.cal_legend_title)) },
            text = { CalendarLegend(compactHeight = false, showTitle = false) },
            confirmButton = {
                TextButton(onClick = { legendVisible = false }) {
                    Text(stringResource(R.string.record_close))
                }
            }
        )
    }

    if (monthRecordsVisible) {
        ModalBottomSheet(
            onDismissRequest = { monthRecordsVisible = false },
            modifier = Modifier.padding(top = sheetTopGap()),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = bottomSheetSpecMaxWidth(),
            shape = BottomSheetTopShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentWindowInsets = { sheetContentWindowInsets() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = stringResource(R.string.cal_month_records),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                MonthRecordsSheetContent(
                    records = monthRecords,
                    compactHeight = false
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showRecordSheet) {
        RecordSheetM3(
            initialDate = recordDate,
            today = today,
            hasCurrentCycle = activeCycle?.isCurrentCycle == true,
            existingRecord = selectedDay?.record,
            onDismiss = { showRecordSheet = false },
            onSave = { date, flowLevel, symptoms, mood, note ->
                viewModel.saveRecord(
                    date = date,
                    mode = recordMode,
                    flowLevel = flowLevel,
                    existingRecord = selectedDay?.record,
                    symptoms = symptoms,
                    mood = mood,
                    note = note
                )
                showRecordSheet = false
            }
        )
    }

    if (endPeriodInfo != null) {
        EndPeriodDialog(
            info = endPeriodInfo!!,
            onConfirm = { endDate -> viewModel.endCycle(endDate) },
            onDismiss = { viewModel.hideEndCycleDialog() }
        )
    } else if (backfillDate != null) {
        BackfillPeriodDialog(
            initialDate = backfillDate!!,
            occupiedRanges = historyCycles.map {
                com.example.periodvibe.ui.components.OccupiedPeriodRange(
                    start = it.cycle.startDate,
                    end = it.cycle.endDate ?: today
                )
            },
            onConfirm = { start, end -> viewModel.backfillPeriod(start, end) },
            onDismiss = { viewModel.hideBackfillDialog() }
        )
    }

    if (showNewCycleConfirmation) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelNewCycle() },
            title = { Text(stringResource(R.string.home_new_cycle_title)) },
            text = { Text(stringResource(R.string.home_new_cycle_message)) },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = null
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmNewCycle() }) {
                    Text(stringResource(R.string.home_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelNewCycle() }) {
                    Text(stringResource(R.string.home_cancel))
                }
            }
        )
    }
}
