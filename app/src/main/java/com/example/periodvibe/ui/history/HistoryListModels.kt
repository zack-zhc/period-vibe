package com.example.periodvibe.ui.history

import androidx.compose.runtime.Immutable
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.utils.AppDateFormats
import java.util.Locale

@Immutable
internal data class HistoryCycleRowModel(
    val cycleId: Long,
    val dateRange: String,
    val cycleLengthText: String?,
    val periodDaysCount: Int,
    val averageFlowLevel: FlowLevel?,
    val isInProgress: Boolean,
    val positionInGroup: Int,
    val lastPositionInGroup: Int
)

internal sealed interface HistoryListEntry {
    val key: Any
    val contentType: String

    @Immutable
    data class YearHeader(val year: Int, val cycleCount: Int) : HistoryListEntry {
        override val key: Any get() = "year-$year"
        override val contentType: String get() = "year"
    }

    @Immutable
    data class Cycle(val row: HistoryCycleRowModel) : HistoryListEntry {
        override val key: Any get() = row.cycleId
        override val contentType: String get() = "cycle"
    }
}

internal fun buildHistoryListEntries(
    cycles: List<CycleWithRecords>,
    locale: Locale
): List<HistoryListEntry> {
    val monthDayFormatter = AppDateFormats.monthDayFormatter(locale)
    val yearFormatter = AppDateFormats.yearFormatter(locale)
    val entries = ArrayList<HistoryListEntry>(cycles.size + 4)
    cycles.groupBy { it.year }.toSortedMap(reverseOrder()).forEach { (year, yearCycles) ->
        entries.add(HistoryListEntry.YearHeader(year = year, cycleCount = yearCycles.size))
        yearCycles.forEachIndexed { index, item ->
            entries.add(
                HistoryListEntry.Cycle(
                    HistoryCycleRowModel(
                        cycleId = item.cycle.id,
                        dateRange = item.dateRangeWithoutYear(
                            locale = locale,
                            monthDayFormatter = monthDayFormatter,
                            yearFormatter = yearFormatter
                        ),
                        cycleLengthText = item.cycleLengthDays?.let { localizedNumber(it, locale) },
                        periodDaysCount = item.periodDaysCount,
                        averageFlowLevel = item.averageFlowLevel,
                        isInProgress = item.cycle.endDate == null,
                        positionInGroup = index,
                        lastPositionInGroup = yearCycles.lastIndex
                    )
                )
            )
        }
    }
    return entries
}
