package com.example.periodvibe.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomeWeekBarTest {

    private val cycleLength = 28
    private val periodLength = 4
    private val lutealPhase = 14

    private fun cycle(start: String, completed: Boolean = true) = Cycle(
        id = start.hashCode().toLong(),
        startDate = LocalDate.parse(start),
        endDate = null,
        cycleLength = cycleLength.takeIf { completed },
        periodLength = periodLength.takeIf { completed },
        isCompleted = completed
    )

    private fun record(date: String, flow: FlowLevel?, isPeriod: Boolean = flow != null) = DailyRecord(
        date = LocalDate.parse(date),
        cycleId = null,
        isPeriod = isPeriod,
        flowLevel = flow
    )

    private fun bars(
        today: String,
        cycles: List<Cycle>,
        records: List<DailyRecord> = emptyList()
    ) = buildHomeWeekBars(
        today = LocalDate.parse(today),
        cycles = cycles,
        records = records,
        cycleLength = cycleLength,
        periodLength = periodLength,
        lutealPhase = lutealPhase
    )

    @Test
    fun `always builds seven bars centered on today`() {
        val result = bars("2026-12-01", listOf(cycle("2026-11-28", completed = false)))

        assertEquals(7, result.size)
        assertEquals(LocalDate.parse("2026-11-28"), result.first().date)
        assertEquals(LocalDate.parse("2026-12-04"), result.last().date)
        assertEquals(1, result.count { it.isToday })
        assertTrue(result[3].isToday)
    }

    @Test
    fun `custom range widens the scrollable window`() {
        val result = buildHomeWeekBars(
            today = LocalDate.parse("2026-12-01"),
            cycles = listOf(cycle("2026-11-28", completed = false)),
            records = emptyList(),
            cycleLength = cycleLength,
            periodLength = periodLength,
            lutealPhase = lutealPhase,
            pastDays = 90,
            futureDays = 45
        )

        assertEquals(90 + 45 + 1, result.size)
        assertEquals(LocalDate.parse("2026-09-02"), result.first().date)
        assertEquals(LocalDate.parse("2027-01-15"), result.last().date)
        assertEquals(1, result.count { it.isToday })
    }

    @Test
    fun `returns empty when no cycle exists`() {
        assertTrue(bars("2026-12-01", emptyList()).isEmpty())
    }

    @Test
    fun `recorded flow days keep their own flow level`() {
        val records = listOf(
            record("2026-11-28", FlowLevel.LIGHT),
            record("2026-11-29", FlowLevel.MEDIUM),
            record("2026-11-30", FlowLevel.HEAVY)
        )
        val result = bars(
            today = "2026-12-01",
            cycles = listOf(cycle("2026-11-28", completed = false)),
            records = records
        )

        val byDate = result.associateBy { it.date }
        assertEquals(FlowLevel.LIGHT, byDate.getValue(LocalDate.parse("2026-11-28")).flowLevel)
        assertEquals(FlowLevel.MEDIUM, byDate.getValue(LocalDate.parse("2026-11-29")).flowLevel)
        assertEquals(FlowLevel.HEAVY, byDate.getValue(LocalDate.parse("2026-11-30")).flowLevel)
        assertEquals(CyclePhase.MENSTRATION, byDate.getValue(LocalDate.parse("2026-11-30")).phase)
        assertTrue(byDate.getValue(LocalDate.parse("2026-11-30")).isRecorded)
        // 相位进度：周期第 3 天 = 经期第 3 天（periodLength = 4）
        val third = byDate.getValue(LocalDate.parse("2026-11-30"))
        assertEquals(3, third.cycleDay)
        assertEquals(3, third.phaseDayIndex)
        assertEquals(4, third.phaseLength)
        assertTrue(third.canRecord)
    }

    @Test
    fun `period day without explicit flow falls back to light`() {
        val result = bars(
            today = "2026-12-01",
            cycles = listOf(cycle("2026-11-28", completed = false)),
            records = listOf(record("2026-11-28", null, isPeriod = true))
        )

        assertEquals(FlowLevel.LIGHT, result.associateBy { it.date }.getValue(LocalDate.parse("2026-11-28")).flowLevel)
    }

    @Test
    fun `symptom-only record marks day recorded without flow`() {
        val result = bars(
            today = "2026-12-01",
            cycles = listOf(cycle("2026-11-28", completed = false)),
            records = listOf(record("2026-12-01", null, isPeriod = false))
        )

        val bar = result.associateBy { it.date }.getValue(LocalDate.parse("2026-12-01"))
        assertTrue(bar.isRecorded)
        assertFalse(bar.hasFlow)
        assertNull(bar.flowLevel)
    }

    @Test
    fun `history before current cycle uses the previous cycle's day count`() {
        // 今天 11-29 在周期第 2 天，往前 3 天里 11-26 / 11-27 属于上一个周期
        val result = bars(
            today = "2026-11-29",
            cycles = listOf(
                cycle("2026-10-31"),
                cycle("2026-11-28", completed = false)
            )
        )

        val bar = result.associateBy { it.date }.getValue(LocalDate.parse("2026-11-26"))
        // 10-31 起的第 27 天，落在黄体期
        assertEquals(CyclePhase.LUTEAL, bar.phase)
    }

    @Test
    fun `future days beyond predicted cycle wrap into next predicted period`() {
        // 周期第 26 天：再 3 天就跨到下一周期的预测经期
        val result = bars("2026-12-23", listOf(cycle("2026-11-28", completed = false)))

        val firstPredicted = result.firstOrNull { it.isPredictedPeriod }
        assertEquals(LocalDate.parse("2026-12-26"), firstPredicted?.date)
        assertEquals(CyclePhase.MENSTRATION, firstPredicted?.phase)
        assertFalse(firstPredicted!!.hasFlow)
        // 未来日不可补记
        assertFalse(firstPredicted.canRecord)
    }

    @Test
    fun `past days before the first recorded cycle are projected backwards`() {
        // 今天 11-30，往前 3 天里 11-27 早于第一次经期记录
        val result = bars("2026-11-30", listOf(cycle("2026-11-28", completed = false)))

        val bar = result.associateBy { it.date }.getValue(LocalDate.parse("2026-11-27"))
        // 从 11-28 往前 1 天 = 上一周期的第 28 天
        assertEquals(CyclePhase.LUTEAL, bar.phase)
    }

    @Test
    fun `future period day that already has a record is not predicted`() {
        // 记录日期在未来不合常理，但数据可能来自导入：有记录就不该标成"预测"
        val result = bars(
            today = "2026-12-23",
            cycles = listOf(cycle("2026-11-28", completed = false)),
            records = listOf(record("2026-12-26", FlowLevel.MEDIUM))
        )

        val bar = result.associateBy { it.date }.getValue(LocalDate.parse("2026-12-26"))
        assertFalse(bar.isPredictedPeriod)
        assertEquals(FlowLevel.MEDIUM, bar.flowLevel)
    }
}
