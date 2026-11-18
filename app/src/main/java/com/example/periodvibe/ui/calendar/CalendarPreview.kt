package com.example.periodvibe.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.history.HistoryMetrics
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.isDarkTheme
import java.time.LocalDate
import java.time.YearMonth

// ============================================================================
// 日历页预览（2026-11 改版后）：底部操作卡已撤，创建 / 修改 / 结束周期都在月头部
// 右端的玻璃动作组里（单独一枚 + = 要记录；铅笔 + 停止方块 = 记录 + 结束周期）。
// 这里按选中日的四种上下文各出一帧，动作组走与生产完全同一支映射
// （calendarTopActions → calendarRecordActions），预览即真实行为。
// ============================================================================

// region Preview Data Helpers

private data class TestDayData(
    val dayType: CalendarDayType,
    val record: DailyRecord?,
    val phase: CyclePhase,
    val isPredictedPeriod: Boolean,
    val isPredictedOvulation: Boolean,
    val isPredictedFertile: Boolean
)

private fun generateTestCalendarDays(
    yearMonth: YearMonth,
    periodRecordWithoutFlowLevelDays: List<Int> = listOf(10, 11)
): List<CalendarDay> {
    val days = mutableListOf<CalendarDay>()
    val monthStart = yearMonth.atDay(1)
    val monthEnd = yearMonth.atEndOfMonth()
    val firstDayOfWeek = monthStart.dayOfWeek.value % 7
    val today = LocalDate.now()

    for (i in 0 until firstDayOfWeek) {
        days.add(CalendarDay.Empty)
    }

    for (day in 1..monthEnd.dayOfMonth) {
        val date = monthStart.withDayOfMonth(day)
        val isToday = date == today

        val dayData = when {
            day in 5..8 -> TestDayData(
                dayType = CalendarDayType.PERIOD,
                record = generateTestDailyRecord(date, FlowLevel.MEDIUM),
                phase = CyclePhase.MENSTRATION,
                isPredictedPeriod = false,
                isPredictedOvulation = false,
                isPredictedFertile = false
            )
            day in periodRecordWithoutFlowLevelDays -> TestDayData(
                dayType = CalendarDayType.PERIOD,
                record = generateTestDailyRecordWithoutFlowLevel(date),
                phase = CyclePhase.MENSTRATION,
                isPredictedPeriod = false,
                isPredictedOvulation = false,
                isPredictedFertile = false
            )
            day in 18..20 -> TestDayData(
                dayType = CalendarDayType.FERTILE,
                record = null,
                phase = CyclePhase.FERTILE,
                isPredictedPeriod = false,
                isPredictedOvulation = false,
                isPredictedFertile = false
            )
            day == 16 -> TestDayData(
                dayType = CalendarDayType.OVULATION,
                record = null,
                phase = CyclePhase.OVULATION,
                isPredictedPeriod = false,
                isPredictedOvulation = false,
                isPredictedFertile = false
            )
            day in 25..29 -> TestDayData(
                dayType = CalendarDayType.PREDICTED_PERIOD,
                record = null,
                phase = CyclePhase.MENSTRATION,
                isPredictedPeriod = true,
                isPredictedOvulation = false,
                isPredictedFertile = false
            )
            else -> TestDayData(
                dayType = CalendarDayType.NORMAL,
                record = null,
                phase = CyclePhase.SAFE,
                isPredictedPeriod = false,
                isPredictedOvulation = false,
                isPredictedFertile = false
            )
        }

        days.add(
            CalendarDay.Data(
                date = date,
                dayOfMonth = day,
                record = dayData.record,
                phase = dayData.phase,
                dayType = dayData.dayType,
                isToday = isToday,
                isPredictedPeriod = dayData.isPredictedPeriod,
                isPredictedOvulation = dayData.isPredictedOvulation,
                isPredictedFertile = dayData.isPredictedFertile
            )
        )
    }

    val remainingDays = 7 - (days.size % 7)
    if (remainingDays < 7) {
        for (i in 0 until remainingDays) {
            days.add(CalendarDay.Empty)
        }
    }

    return days
}

private fun generateTestDailyRecord(date: LocalDate, flowLevel: FlowLevel): DailyRecord {
    return DailyRecord(
        id = 1,
        date = date,
        cycleId = 1,
        isPeriod = true,
        flowLevel = flowLevel
    )
}

private fun generateTestDailyRecordWithoutFlowLevel(date: LocalDate): DailyRecord {
    return DailyRecord(
        id = 1,
        date = date,
        cycleId = 1,
        isPeriod = true,
        flowLevel = null
    )
}

private fun generateTestCycle(): Cycle {
    return Cycle(
        id = 1,
        startDate = LocalDate.now().minusDays(10),
        endDate = null,
        cycleLength = null,
        periodLength = null,
        averageFlowLevel = FlowLevel.MEDIUM,
        isCompleted = false
    )
}

// endregion

// region Preview

/** 预览页面骨架：月头部（含记录动作组）+ 月历网格 + 图例 + 本月记录卡（= 改版后的整页内容） */
@Composable
private fun CalendarPreviewPage(
    yearMonth: YearMonth = YearMonth.now(),
    selectedDate: LocalDate?,
    activeCycle: Cycle?,
    // 离开当前月时，底部会浮起"回到今天"胶囊
    showTodayButton: Boolean = false,
    days: List<CalendarDay> = generateTestCalendarDays(yearMonth),
    // 本月记录卡：本周期的记录（为空 = 这个月没有记录，底部不出卡）
    monthRecords: List<CycleWithRecords> = emptyList()
) {
    // 顶栏记录动作 = 生产同一支映射（判定 + 图标语汇都与日历页一致）
    val selectedDay = selectedDate?.let { date ->
        days.filterIsInstance<CalendarDay.Data>().find { it.date == date }
    }
    Scaffold(modifier = Modifier.fillMaxSize()) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CalendarMonthHeader(
                    yearMonth = yearMonth
                )

                CalendarGrid(
                    yearMonth = yearMonth,
                    days = days,
                    selectedDate = selectedDate,
                    onDateClick = {}
                )

                // 选中日动作条（与页面同一件：网格下沿的一行周期动作）
                SelectedDayActions(
                    actions = calendarTopActions(selectedDay, activeCycle),
                    date = selectedDay?.date,
                    onNewCycleClick = {},
                    onRecordClick = {},
                    onEditClick = {},
                    onEndCycleClick = {}
                )

                CalendarLegend()

                // 本月记录卡（历史页同一张周期卡：默认展开、无编辑/删除圆钮）
                CalendarMonthRecordCards(
                    cycles = monthRecords,
                    isDark = isDarkTheme(),
                    historyMetrics = HistoryMetrics.Default
                )
            }

            // 离开当前月时浮在底部的"回到今天"胶囊（生产里浮在底栏之上）
            if (showTodayButton) {
                CalendarTodayButton(
                    onClick = {},
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "日历 - 本月有记录（底部记录卡，默认展开）")
@Composable
private fun CalendarScreenPreview_MonthRecords() {
    PeriodVibeTheme {
        val yearMonth = YearMonth.now()
        val days = generateTestCalendarDays(yearMonth)
        // 预览用周期 = 本月那批测试记录（与网格上打勾/实底的经期日一致）
        val sampleCycle = CycleWithRecords(
            cycle = generateTestCycle(),
            records = days
                .filterIsInstance<CalendarDay.Data>()
                .mapNotNull { it.record }
                .sortedBy { it.date }
        )

        CalendarPreviewPage(
            yearMonth = yearMonth,
            selectedDate = yearMonth.atDay(6),
            activeCycle = generateTestCycle(),
            days = days,
            monthRecords = listOf(sampleCycle)
        )
    }
}

@Preview(showBackground = true, name = "日历 - 选中经期日（编辑 + 结束周期）")
@Composable
private fun CalendarScreenPreview_InCycleWithRecord() {
    PeriodVibeTheme {
        CalendarPreviewPage(
            selectedDate = YearMonth.now().atDay(6),
            activeCycle = generateTestCycle()
        )
    }
}

@Preview(showBackground = true, name = "日历 - 选中周期内无记录日（铅笔 + 结束周期）")
@Composable
private fun CalendarScreenPreview_InCycleWithoutRecord() {
    PeriodVibeTheme {
        CalendarPreviewPage(
            selectedDate = YearMonth.now().atDay(13),
            activeCycle = generateTestCycle()
        )
    }
}

@Preview(showBackground = true, name = "日历 - 周期外无记录（开始周期 +）")
@Composable
private fun CalendarScreenPreview_OutOfCycle() {
    PeriodVibeTheme {
        CalendarPreviewPage(
            selectedDate = YearMonth.now().atDay(20),
            activeCycle = null
        )
    }
}

@Preview(showBackground = true, name = "日历 - 未选中日期（顶栏不出记录动作）")
@Composable
private fun CalendarScreenPreview_NoSelection() {
    PeriodVibeTheme {
        CalendarPreviewPage(
            yearMonth = YearMonth.now().plusMonths(1),
            selectedDate = null,
            activeCycle = null,
            showTodayButton = true
        )
    }
}

// endregion
