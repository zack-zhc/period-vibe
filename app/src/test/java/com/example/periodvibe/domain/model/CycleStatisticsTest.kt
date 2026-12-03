package com.example.periodvibe.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CycleStatisticsTest {

    @Test
    fun `空序列时均值为 0 且规律性为非常规律`() {
        val stats = CycleStatistics.fromCycleLengths(emptyList(), emptyList())

        assertEquals(0, stats.totalCycles)
        assertEquals(0.0, stats.averageCycleLength, 0.001)
        assertEquals(0.0, stats.averagePeriodLength, 0.001)
        assertEquals(0, stats.shortestCycle)
        assertEquals(0, stats.longestCycle)
        assertEquals(0, stats.shortestPeriod)
        assertEquals(0, stats.longestPeriod)
        assertEquals(CycleStatistics.RegularityScore.VERY_REGULAR, stats.regularityScore)
        assertEquals(0.0, stats.cycleLengthVariance, 0.001)
        assertEquals(0.0, stats.cycleLengthStandardDeviation, 0.001)
    }

    @Test
    fun `均值 最值与方差按序列计算`() {
        val stats = CycleStatistics.fromCycleLengths(
            cycleLengths = listOf(26, 30, 34, 22),
            periodLengths = listOf(4, 5, 6)
        )

        assertEquals(4, stats.totalCycles)
        assertEquals(28.0, stats.averageCycleLength, 0.001)
        assertEquals(5.0, stats.averagePeriodLength, 0.001)
        assertEquals(22, stats.shortestCycle)
        assertEquals(34, stats.longestCycle)
        assertEquals(4, stats.shortestPeriod)
        assertEquals(6, stats.longestPeriod)
        assertEquals(20.0, stats.cycleLengthVariance, 0.001)
        assertEquals(4.4721, stats.cycleLengthStandardDeviation, 0.001)
        assertEquals(listOf(26, 30, 34, 22), stats.cycleLengths)
        assertEquals(listOf(4, 5, 6), stats.periodLengths)
    }

    @Test
    fun `规律性按周期长度变异系数分档`() {
        fun score(vararg lengths: Int) = CycleStatistics.fromCycleLengths(lengths.toList(), emptyList())

        assertEquals(CycleStatistics.RegularityScore.VERY_REGULAR, score(28, 28, 28).regularityScore)
        assertEquals(CycleStatistics.RegularityScore.REGULAR, score(24, 28, 32).regularityScore)
        assertEquals(CycleStatistics.RegularityScore.SOMEWHAT_REGULAR, score(21, 28, 35).regularityScore)
        assertEquals(CycleStatistics.RegularityScore.IRREGULAR, score(17, 28, 39).regularityScore)
        assertEquals(CycleStatistics.RegularityScore.VERY_IRREGULAR, score(14, 28, 42).regularityScore)
    }

    @Test
    fun `只有一条周期时变异系数按 0 处理 规律性为非常规律`() {
        val stats = CycleStatistics.fromCycleLengths(listOf(45), listOf(8))

        assertEquals(45.0, stats.averageCycleLength, 0.001)
        assertEquals(CycleStatistics.RegularityScore.VERY_REGULAR, stats.regularityScore)
        assertEquals(0.0, stats.cycleLengthVariance, 0.001)
    }

    @Test
    fun `规律性档位的边界值`() {
        fun scoreOf(cv: Double) = CycleStatistics.RegularityScore.fromCoefficientOfVariation(cv)

        assertEquals(CycleStatistics.RegularityScore.VERY_REGULAR, scoreOf(0.099))
        assertEquals(CycleStatistics.RegularityScore.REGULAR, scoreOf(0.10))
        assertEquals(CycleStatistics.RegularityScore.SOMEWHAT_REGULAR, scoreOf(0.20))
        assertEquals(CycleStatistics.RegularityScore.IRREGULAR, scoreOf(0.30))
        assertEquals(CycleStatistics.RegularityScore.VERY_IRREGULAR, scoreOf(0.40))
    }
}
