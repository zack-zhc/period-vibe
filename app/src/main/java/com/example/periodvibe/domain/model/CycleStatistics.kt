package com.example.periodvibe.domain.model

import kotlin.math.pow

data class CycleStatistics(
    val totalCycles: Int,
    val averageCycleLength: Double,
    val averagePeriodLength: Double,
    val shortestCycle: Int,
    val longestCycle: Int,
    val shortestPeriod: Int,
    val longestPeriod: Int,
    val regularityScore: RegularityScore,
    val totalRecordDays: Int,
    val cycleLengths: List<Int>,
    val periodLengths: List<Int>
) {
    val cycleLengthVariance: Double
        get() = calculateVariance(cycleLengths)

    val periodLengthVariance: Double
        get() = calculateVariance(periodLengths)

    val cycleLengthStandardDeviation: Double
        get() = kotlin.math.sqrt(cycleLengthVariance)

    val periodLengthStandardDeviation: Double
        get() = kotlin.math.sqrt(periodLengthVariance)

    private fun calculateVariance(values: List<Int>): Double {
        if (values.isEmpty()) return 0.0
        val mean = values.average()
        return values.map { (it - mean).pow(2.0) }.average()
    }

    enum class RegularityScore {
        VERY_REGULAR,
        REGULAR,
        SOMEWHAT_REGULAR,
        IRREGULAR,
        VERY_IRREGULAR;

        companion object {
            fun fromCoefficientOfVariation(cv: Double): RegularityScore {
                return when {
                    cv < 0.10 -> VERY_REGULAR
                    cv < 0.20 -> REGULAR
                    cv < 0.30 -> SOMEWHAT_REGULAR
                    cv < 0.40 -> IRREGULAR
                    else -> VERY_IRREGULAR
                }
            }
        }
    }

    companion object {
        /**
         * 从周期长度 / 经期长度序列构造统计。
         *
         * 供预测引擎（confidence 计算）与历史页统计复用；
         * 空序列的均值/最值回退为 0，regularity 依据周期长度变异系数。
         */
        fun fromCycleLengths(
            cycleLengths: List<Int>,
            periodLengths: List<Int>
        ): CycleStatistics {
            val avgCycle = cycleLengths.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            val avgPeriod = periodLengths.takeIf { it.isNotEmpty() }?.average() ?: 0.0
            val cv = if (avgCycle > 0 && cycleLengths.size > 1) {
                val variance = cycleLengths.map { (it - avgCycle).pow(2.0) }.average()
                kotlin.math.sqrt(variance) / avgCycle
            } else {
                0.0
            }
            return CycleStatistics(
                totalCycles = cycleLengths.size,
                averageCycleLength = avgCycle,
                averagePeriodLength = avgPeriod,
                shortestCycle = cycleLengths.minOrNull() ?: 0,
                longestCycle = cycleLengths.maxOrNull() ?: 0,
                shortestPeriod = periodLengths.minOrNull() ?: 0,
                longestPeriod = periodLengths.maxOrNull() ?: 0,
                regularityScore = RegularityScore.fromCoefficientOfVariation(cv),
                totalRecordDays = 0,
                cycleLengths = cycleLengths,
                periodLengths = periodLengths
            )
        }
    }
}
