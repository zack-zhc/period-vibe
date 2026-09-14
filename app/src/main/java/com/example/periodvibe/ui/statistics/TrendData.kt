package com.example.periodvibe.ui.statistics

import com.example.periodvibe.domain.usecase.CycleWithRecords
import java.time.LocalDate

/**
 * 周期长度健康度分类，与 Settings.cycleLengthRange（21..35）一致：
 * 偏短 < 21 天、正常 21-35 天、偏长 > 35 天。
 */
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

/** 趋势图数据点：一个已完结周期换算出的长度值 */
data class CycleTrendPoint(
    val startDate: LocalDate,
    val cycleLength: Int,
    val category: CycleLengthCategory
)

/**
 * 历史周期列表 → 趋势点序列（按起始日期升序）。
 * 进行中的最后一个周期无后续周期可推算长度（cycleLengthDays == null），不参与趋势。
 */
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
