package com.example.periodvibe.ui.calendar

import com.example.periodvibe.domain.usecase.CycleWithRecords
import java.time.YearMonth

// ============================================================================
// 日历页：这个月有记录的周期（顺序沿用历史页数据源，新周期在前）。
//
// 判定口径：周期的**每日记录**里有一天落在 month 内。刻意不看周期的起止日期——
// 卡片只在"这个月确实记过东西"时出现（周期跨月时，两个月都会看到同一张卡，
// 因为那张卡展示的是**整个周期**的记录）。
// ============================================================================

fun cyclesWithRecordsInMonth(
    cycles: List<CycleWithRecords>,
    month: YearMonth
): List<CycleWithRecords> = cycles.filter { cycleWithRecords ->
    cycleWithRecords.records.any { YearMonth.from(it.date) == month }
}
