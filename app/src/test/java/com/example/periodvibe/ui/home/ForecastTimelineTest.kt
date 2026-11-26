package com.example.periodvibe.ui.home

import com.example.periodvibe.domain.model.CyclePhase
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 首页 28 天时间线的相位投影：必须与 domain 的相位窗口同源，
 * 且黄体期取设置值（不能像旧实现那样硬编码 14 天）。
 */
class ForecastTimelineTest {

    @Test
    fun `时间线第一条是今天的相位`() {
        assertEquals(
            CyclePhase.MENSTRATION,
            forecastPhases(cycleDay = 1, cycleLength = 28, periodLength = 5, lutealPhase = 14).first()
        )
    }

    @Test
    fun `时间线相位随设置里的黄体期移动`() {
        val withLuteal14 = forecastPhases(
            cycleDay = 18, cycleLength = 28, periodLength = 5, lutealPhase = 14
        )
        val withLuteal12 = forecastPhases(
            cycleDay = 18, cycleLength = 28, periodLength = 5, lutealPhase = 12
        )

        assertEquals(CyclePhase.LUTEAL, withLuteal14.first())
        assertEquals(CyclePhase.OVULATION, withLuteal12.first())
    }

    @Test
    fun `时间线在周期末尾回绕到下一周期的经期`() {
        val phases = forecastPhases(
            cycleDay = 26, cycleLength = 28, periodLength = 5, lutealPhase = 14, days = 7
        )

        assertEquals(7, phases.size)
        assertEquals(CyclePhase.LUTEAL, phases[0])
        assertEquals(CyclePhase.LUTEAL, phases[2])
        assertEquals(CyclePhase.MENSTRATION, phases[3]) // 第 29 天 = 下一周期第 1 天
    }
}
