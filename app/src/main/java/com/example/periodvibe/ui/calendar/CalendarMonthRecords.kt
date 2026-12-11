package com.example.periodvibe.ui.calendar

import com.example.periodvibe.domain.usecase.CycleWithRecords
import java.time.YearMonth

fun cyclesWithRecordsInMonth(
    cycles: List<CycleWithRecords>,
    month: YearMonth
): List<CycleWithRecords> = cycles.filter { cycleWithRecords ->
    cycleWithRecords.records.any { YearMonth.from(it.date) == month }
}
