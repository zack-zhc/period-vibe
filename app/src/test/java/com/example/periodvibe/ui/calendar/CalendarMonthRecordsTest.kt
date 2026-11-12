package com.example.periodvibe.ui.calendar

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CycleWithRecords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * 日历页底部"本月记录"卡的取数口径：这个月**记过东西**的周期才会出卡。
 * 一条周期一张卡，跨月周期两个月都能看到（卡片展示的是整个周期，与历史页一致）。
 */
class CalendarMonthRecordsTest {

    private val november = YearMonth.of(2026, 11)

    private fun cycle(id: Long, startDate: LocalDate, endDate: LocalDate? = null) = Cycle(
        id = id,
        startDate = startDate,
        endDate = endDate,
        cycleLength = null,
        periodLength = 5
    )

    private fun record(date: LocalDate, cycleId: Long, isPeriod: Boolean = true) = DailyRecord(
        date = date,
        cycleId = cycleId,
        isPeriod = isPeriod,
        flowLevel = if (isPeriod) FlowLevel.MEDIUM else null
    )

    private fun cycleWith(
        id: Long,
        startDate: LocalDate,
        vararg recordDates: LocalDate,
        endDate: LocalDate? = null
    ) = CycleWithRecords(
        cycle = cycle(id, startDate, endDate),
        records = recordDates.map { record(it, id) }.sortedBy { it.date }
    )

    @Test
    fun `本月有记录的周期出卡`() {
        val cycles = listOf(
            cycleWith(1, LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 3), LocalDate.of(2026, 11, 6))
        )

        assertEquals(cycles, cyclesWithRecordsInMonth(cycles, november))
    }

    @Test
    fun `只有别的月份有记录的周期不出卡`() {
        val cycles = listOf(
            cycleWith(1, LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 6))
        )

        assertTrue(cyclesWithRecordsInMonth(cycles, november).isEmpty())
    }

    @Test
    fun `跨月周期在两个月都出卡`() {
        val crossing = cycleWith(
            1,
            LocalDate.of(2026, 10, 30),
            LocalDate.of(2026, 10, 30),
            LocalDate.of(2026, 10, 31),
            LocalDate.of(2026, 11, 2),
            endDate = LocalDate.of(2026, 11, 3)
        )

        assertEquals(listOf(crossing), cyclesWithRecordsInMonth(listOf(crossing), YearMonth.of(2026, 10)))
        assertEquals(listOf(crossing), cyclesWithRecordsInMonth(listOf(crossing), november))
    }

    @Test
    fun `没有记录的空周期不出卡`() {
        val cycles = listOf(CycleWithRecords(cycle = cycle(1, LocalDate.of(2026, 11, 3)), records = emptyList()))

        assertTrue(cyclesWithRecordsInMonth(cycles, november).isEmpty())
    }

    @Test
    fun `一条记录也没有时整体为空`() {
        assertTrue(cyclesWithRecordsInMonth(emptyList(), november).isEmpty())
    }

    @Test
    fun `本月任意一天的记录都算（非经期记录同样出卡）`() {
        val onlyNote = CycleWithRecords(
            cycle = cycle(1, LocalDate.of(2026, 11, 3)),
            records = listOf(record(LocalDate.of(2026, 11, 20), cycleId = 1, isPeriod = false))
        )

        assertEquals(listOf(onlyNote), cyclesWithRecordsInMonth(listOf(onlyNote), november))
    }

    @Test
    fun `同年同月但日期落在别的年份的同一月号不算`() {
        val lastYear = cycleWith(1, LocalDate.of(2025, 11, 10), LocalDate.of(2025, 11, 10))

        assertTrue(cyclesWithRecordsInMonth(listOf(lastYear), november).isEmpty())
    }
}
