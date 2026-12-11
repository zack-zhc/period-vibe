package com.example.periodvibe.ui.statistics

import com.example.periodvibe.domain.usecase.CycleWithRecords
import java.time.LocalDate

enum class CycleLengthCategory {
    SHORT,
    NORMAL,
    LONG
}

fun classifyCycleLength(days: Int): CycleLengthCategory = when {
    days < NORMAL_RANGE_START -> CycleLengthCategory.SHORT
    days > NORMAL_RANGE_END -> CycleLengthCategory.LONG
    else -> CycleLengthCategory.NORMAL
}

const val NORMAL_RANGE_START = 21
const val NORMAL_RANGE_END = 35

data class CycleTrendPoint(
    val startDate: LocalDate,
    val cycleLength: Int,
    val category: CycleLengthCategory
)

fun List<CycleWithRecords>.toTrendPoints(): List<CycleTrendPoint> {
    return this
        .mapNotNull { item ->
            item.cycleLengthDays?.let { length ->
                CycleTrendPoint(
                    startDate = item.cycle.startDate,
                    cycleLength = length,
                    category = classifyCycleLength(length)
                )
            }
        }
        .sortedBy { it.startDate }
}
