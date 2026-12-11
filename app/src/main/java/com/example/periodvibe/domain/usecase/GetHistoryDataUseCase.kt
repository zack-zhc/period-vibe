package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.utils.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import com.example.periodvibe.utils.AppDateFormats

class GetHistoryDataUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {

    operator fun invoke(): Flow<HistoryData> {
        return combine(
            cycleRepository.getAllCycles(),
            cycleRepository.getAllDailyRecords()
        ) { cycles, records ->
            val sortedCycles = cycles.sortedBy { it.startDate }
            val recordsByCycle = records.groupBy { it.cycleId }

            val cycleWithRecords = sortedCycles.mapIndexed { index, cycle ->
                val cycleRecords = recordsByCycle[cycle.id] ?: emptyList()
                val calculatedCycleLength = if (index < sortedCycles.size - 1) {
                    val nextCycle = sortedCycles[index + 1]
                    DateUtils.daysBetween(cycle.startDate, nextCycle.startDate)
                } else {
                    null
                }
                CycleWithRecords(
                    cycle = cycle,
                    records = cycleRecords.sortedBy { it.date },
                    calculatedCycleLength = calculatedCycleLength
                )
            }.sortedByDescending { it.cycle.startDate }

            val validCycles = cycleWithRecords.mapNotNull { it.cycleLengthDays }
            val avgCycleLength = if (validCycles.isNotEmpty()) validCycles.average().toInt() else null
            val longestCycle = validCycles.maxOrNull()
            val shortestCycle = validCycles.minOrNull()

            val allPeriodDays = cycleWithRecords.map { it.periodDaysCount }.filter { it > 0 }
            val avgPeriodLength = if (allPeriodDays.isNotEmpty()) allPeriodDays.average().toInt() else null

            HistoryData(
                cycles = cycleWithRecords,
                dailyRecords = records.sortedBy { it.date },
                totalCycles = cycles.size,
                hasData = cycles.isNotEmpty(),
                avgCycleLength = avgCycleLength,
                longestCycle = longestCycle,
                shortestCycle = shortestCycle,
                avgPeriodLength = avgPeriodLength
            )
        }
    }

    suspend fun deleteCycle(cycleId: Long) {
        val cycle = cycleRepository.getCycleById(cycleId) ?: return
        cycleRepository.deleteCycle(cycle)
    }

    suspend fun deleteDailyRecord(recordId: Long) {
        val record = cycleRepository.getDailyRecordById(recordId) ?: return
        cycleRepository.deleteDailyRecord(record)
    }

    suspend fun deleteCycles(cycleIds: List<Long>) {
        val cycles = cycleIds.mapNotNull { cycleRepository.getCycleById(it) }
        if (cycles.isNotEmpty()) {
            cycleRepository.deleteCycles(cycles)
        }
    }

    suspend fun updateDailyRecord(record: DailyRecord) {
        cycleRepository.updateDailyRecord(cycleRepository.reassignCycleForDate(record))
    }
}

data class HistoryData(
    val cycles: List<CycleWithRecords>,
    val totalCycles: Int,
    val hasData: Boolean,
    val avgCycleLength: Int? = null,
    val longestCycle: Int? = null,
    val shortestCycle: Int? = null,
    val avgPeriodLength: Int? = null,
    val dailyRecords: List<DailyRecord> = emptyList()
)

data class CycleWithRecords(
    val cycle: Cycle,
    val records: List<DailyRecord>,
    val calculatedCycleLength: Int? = null
) {
    private fun isChinese(locale: Locale): Boolean = AppDateFormats.isChinese(locale)

    fun startDateFormatted(locale: Locale): String =
        cycle.startDate.format(AppDateFormats.fullDateFormatter(locale))

    fun dateRangeFormatted(locale: Locale): String {
        val monthDayFormatter = AppDateFormats.monthDayFormatter(locale)
        val yearFormatter = AppDateFormats.yearFormatter(locale)

        val periodRecords = records.filter { it.isPeriod }.sortedBy { it.date }
        val startDisplay = periodRecords.firstOrNull()?.date ?: cycle.startDate
        val endDisplay = if (cycle.endDate != null) {
            cycle.endDate
        } else {
            periodRecords.lastOrNull()?.date ?: cycle.startDate
        }

        val startMonthDay = startDisplay.format(monthDayFormatter)
        val endMonthDay = endDisplay.format(monthDayFormatter)
        val year = startDisplay.format(yearFormatter)

        return if (isChinese(locale)) {
            "${startMonthDay}-${endMonthDay}，${year}"
        } else {
            "${startMonthDay} - ${endMonthDay}, ${year}"
        }
    }

    val durationDays: Int
        get() = cycle.duration

    val cycleLengthDays: Int?
        get() = calculatedCycleLength ?: cycle.cycleLength

    val periodDaysCount: Int = records.count { it.isPeriod }

    val averageFlowLevel: FlowLevel? = records
        .mapNotNull { it.flowLevel }
        .takeIf { it.isNotEmpty() }
        ?.groupingBy { it }
        ?.eachCount()
        ?.maxByOrNull { it.value }
        ?.key

    val year: Int
        get() = cycle.startDate.year

    fun dateRangeWithoutYear(locale: Locale): String = dateRangeWithoutYear(
        locale = locale,
        monthDayFormatter = AppDateFormats.monthDayFormatter(locale),
        yearFormatter = AppDateFormats.yearFormatter(locale)
    )

    fun dateRangeWithoutYear(
        locale: Locale,
        monthDayFormatter: DateTimeFormatter,
        yearFormatter: DateTimeFormatter
    ): String {
        val periodRecords = records.filter { it.isPeriod }.sortedBy { it.date }
        val startDisplay = periodRecords.firstOrNull()?.date ?: cycle.startDate
        val endDisplay = if (cycle.endDate != null) {
            cycle.endDate
        } else {
            periodRecords.lastOrNull()?.date ?: cycle.startDate
        }
        val startMonthDay = startDisplay.format(monthDayFormatter)
        val endMonthDay = endDisplay.format(monthDayFormatter)
        if (startDisplay == endDisplay) return startMonthDay
        val endWithYear = if (startDisplay.year != endDisplay.year) {
            if (isChinese(locale)) {
                "${endMonthDay}（${endDisplay.format(yearFormatter)}）"
            } else {
                "${endMonthDay} (${endDisplay.format(yearFormatter)})"
            }
        } else {
            endMonthDay
        }
        return "${startMonthDay} - ${endWithYear}"
    }
}
