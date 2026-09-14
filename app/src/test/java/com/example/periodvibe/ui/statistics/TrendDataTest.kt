package com.example.periodvibe.ui.statistics

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.usecase.CycleWithRecords
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TrendDataTest {

    private fun cycle(
        id: Long,
        startDate: LocalDate,
        calculatedCycleLength: Int? = null,
        storedCycleLength: Int? = null
    ) = CycleWithRecords(
        cycle = Cycle(
            id = id,
            startDate = startDate,
            endDate = null,
            cycleLength = storedCycleLength,
            periodLength = 5
        ),
        records = emptyList(),
        calculatedCycleLength = calculatedCycleLength
    )

    @Test
    fun `classifyCycleLength 边界值 21 和 35 属于正常`() {
        assertEquals(CycleLengthCategory.SHORT, classifyCycleLength(20))
        assertEquals(CycleLengthCategory.NORMAL, classifyCycleLength(21))
        assertEquals(CycleLengthCategory.NORMAL, classifyCycleLength(28))
        assertEquals(CycleLengthCategory.NORMAL, classifyCycleLength(35))
        assertEquals(CycleLengthCategory.LONG, classifyCycleLength(36))
    }

    @Test
    fun `toTrendPoints 剔除无长度的进行中周期`() {
        val points = listOf(
            cycle(id = 1, startDate = LocalDate.of(2026, 6, 2), calculatedCycleLength = null),
            cycle(id = 2, startDate = LocalDate.of(2026, 5, 7), calculatedCycleLength = 26)
        ).toTrendPoints()

        assertEquals(1, points.size)
        assertEquals(LocalDate.of(2026, 5, 7), points[0].startDate)
        assertEquals(26, points[0].cycleLength)
    }

    @Test
    fun `toTrendPoints 回退到存量字段并按日期升序`() {
        // 传入故意乱序（历史页实际是降序），验证输出按日期升序
        val points = listOf(
            cycle(id = 3, startDate = LocalDate.of(2026, 6, 1), calculatedCycleLength = 30),
            cycle(id = 1, startDate = LocalDate.of(2026, 4, 1), calculatedCycleLength = 20),
            cycle(id = 2, startDate = LocalDate.of(2026, 5, 1), storedCycleLength = 36)
        ).toTrendPoints()

        assertEquals(3, points.size)
        assertEquals(LocalDate.of(2026, 4, 1), points[0].startDate)
        assertEquals(LocalDate.of(2026, 5, 1), points[1].startDate)
        assertEquals(LocalDate.of(2026, 6, 1), points[2].startDate)
        assertEquals(CycleLengthCategory.SHORT, points[0].category)
        assertEquals(CycleLengthCategory.LONG, points[1].category)
        assertEquals(CycleLengthCategory.NORMAL, points[2].category)
    }

    @Test
    fun `toTrendPoints 空列表返回空`() {
        assertEquals(0, emptyList<CycleWithRecords>().toTrendPoints().size)
    }
}
