package com.example.periodvibe.ui.statistics

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.usecase.CycleWithRecords
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendDataAdditionalTest {

    private fun item(
        start: LocalDate,
        calculated: Int?,
        stored: Int?
    ) = CycleWithRecords(
        cycle = Cycle(
            id = start.toEpochDay(),
            startDate = start,
            endDate = start.plusDays(4),
            cycleLength = stored,
            periodLength = 5,
            isCompleted = true
        ),
        records = emptyList(),
        calculatedCycleLength = calculated
    )

    @Test
    fun `趋势点优先使用相邻周期推算长度 而不是存量长度`() {
        val start = LocalDate.of(2024, 1, 1)
        val points = listOf(item(start, calculated = 26, stored = 40)).toTrendPoints()

        assertEquals(1, points.size)
        assertEquals(26, points.first().cycleLength)
    }

    @Test
    fun `趋势点按开始日升序排列 与输入顺序无关`() {
        val d1 = LocalDate.of(2024, 1, 1)
        val d2 = d1.plusDays(28)
        val d3 = d2.plusDays(30)
        val points = listOf(
            item(d3, calculated = null, stored = 34),
            item(d1, calculated = 28, stored = null),
            item(d2, calculated = 30, stored = null)
        ).toTrendPoints()

        assertEquals(listOf(d1, d2, d3), points.map { it.startDate })
        assertEquals(listOf(28, 30, 34), points.map { it.cycleLength })
    }

    @Test
    fun `只有进行中周期时没有趋势点`() {
        val onlyActive = CycleWithRecords(
            cycle = Cycle(
                id = 1,
                startDate = LocalDate.of(2024, 3, 1),
                endDate = null,
                cycleLength = null,
                periodLength = 5,
                isCompleted = false
            ),
            records = emptyList(),
            calculatedCycleLength = null
        )

        assertTrue(listOf(onlyActive).toTrendPoints().isEmpty())
    }

    @Test
    fun `趋势点类别按 21 到 35 天的正常区间划分`() {
        val start = LocalDate.of(2024, 1, 1)
        val points = listOf(
            item(start, calculated = 20, stored = null),
            item(start.plusDays(20), calculated = 21, stored = null),
            item(start.plusDays(50), calculated = 35, stored = null),
            item(start.plusDays(85), calculated = 36, stored = null)
        ).toTrendPoints()

        assertEquals(
            listOf(
                CycleLengthCategory.SHORT,
                CycleLengthCategory.NORMAL,
                CycleLengthCategory.NORMAL,
                CycleLengthCategory.LONG
            ),
            points.map { it.category }
        )
    }
}
