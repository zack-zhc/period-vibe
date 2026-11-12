package com.example.periodvibe.ui.calendar

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 日历页顶栏记录动作的判定（撤掉底部操作卡后，创建/修改/结束的唯一入口）。
 * 断言与撤卡前那张卡的分支逐条对齐——入口换了，行为不许变。
 */
class CalendarTopActionsTest {

    private val today = LocalDate.of(2026, 11, 12)

    private fun day(date: LocalDate, record: DailyRecord? = null) = CalendarDay.Data(
        date = date,
        dayOfMonth = date.dayOfMonth,
        record = record,
        phase = CyclePhase.SAFE,
        dayType = CalendarDayType.NORMAL,
        isToday = date == today,
        isPredictedPeriod = false,
        isPredictedOvulation = false,
        isPredictedFertile = false
    )

    private fun record(
        date: LocalDate,
        isPeriod: Boolean = true,
        flowLevel: FlowLevel? = FlowLevel.MEDIUM
    ) = DailyRecord(
        date = date,
        cycleId = 1,
        isPeriod = isPeriod,
        flowLevel = flowLevel
    )

    private fun cycle(startDate: LocalDate, isCompleted: Boolean = false) = Cycle(
        startDate = startDate,
        endDate = if (isCompleted) startDate.plusDays(4) else null,
        cycleLength = null,
        periodLength = 5,
        isCompleted = isCompleted
    )

    @Test
    fun `未选中日期时不出任何动作`() {
        assertTrue(calendarTopActions(day = null, activeCycle = null).isEmpty())
        assertTrue(calendarTopActions(day = null, activeCycle = cycle(today.minusDays(3))).isEmpty())
    }

    @Test
    fun `周期外且无记录时只出开始周期`() {
        val actions = calendarTopActions(day = day(today), activeCycle = null)

        assertEquals(setOf(CalendarTopAction.NEW_CYCLE), actions)
    }

    @Test
    fun `只有症状或备注的记录不算进入周期`() {
        // 无 flowLevel 的记录（原卡 hasDataBranch 口径）仍读作"周期外"
        val actions = calendarTopActions(
            day = day(today, record = record(today, isPeriod = true, flowLevel = null)),
            activeCycle = null
        )

        assertEquals(setOf(CalendarTopAction.NEW_CYCLE), actions)
    }

    @Test
    fun `活动周期内已有经期记录时出编辑与结束`() {
        val activeCycle = cycle(today.minusDays(10))

        val actions = calendarTopActions(
            day = day(today, record = record(today)),
            activeCycle = activeCycle
        )

        assertEquals(setOf(CalendarTopAction.EDIT, CalendarTopAction.STOP), actions)
    }

    @Test
    fun `活动周期内还没有记录时出创建与结束`() {
        val activeCycle = cycle(today.minusDays(10))

        val actions = calendarTopActions(day = day(today), activeCycle = activeCycle)

        assertEquals(setOf(CalendarTopAction.RECORD, CalendarTopAction.STOP), actions)
    }

    @Test
    fun `活动周期开始之前的日子不提供结束周期`() {
        val activeCycle = cycle(today)

        val actions = calendarTopActions(
            day = day(today.minusDays(3), record = record(today.minusDays(3))),
            activeCycle = activeCycle
        )

        assertEquals(setOf(CalendarTopAction.EDIT), actions)
        assertFalse(CalendarTopAction.STOP in actions)
    }

    @Test
    fun `已完成周期里的旧记录只出编辑`() {
        val completed = cycle(today.minusDays(40), isCompleted = true)
        val oldDate = completed.startDate

        val actions = calendarTopActions(
            day = day(oldDate, record = record(oldDate)),
            activeCycle = completed
        )

        assertEquals(setOf(CalendarTopAction.EDIT), actions)
        assertFalse(CalendarTopAction.STOP in actions)
    }

    @Test
    fun `周期外已有流量记录时出记录而不是开始周期`() {
        // 有周期上下文（已结束周期）但当天不是经期记录：原卡是"记录"分支
        val completed = cycle(today.minusDays(40), isCompleted = true)
        val oldDate = completed.startDate.plusDays(10)

        val actions = calendarTopActions(
            day = day(
                oldDate,
                record = record(oldDate, isPeriod = false, flowLevel = FlowLevel.LIGHT)
            ),
            activeCycle = completed
        )

        assertEquals(setOf(CalendarTopAction.RECORD), actions)
    }

    @Test
    fun `完全没有周期上下文但当天有流量记录时不出开始周期`() {
        val actions = calendarTopActions(
            day = day(today, record = record(today)),
            activeCycle = null
        )

        assertEquals(setOf(CalendarTopAction.EDIT), actions)
    }
}
