package com.example.periodvibe.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 相位窗口是全 App 唯一的相位切分口径：
 * 首页环/阶段详情/时间线、GetHomeDataUseCase、日历都消费它。
 */
class PhaseWindowTest {

    @Test
    fun `四段覆盖完整周期且首尾相接`() {
        val windows = buildPhaseWindows(cycleLength = 34, periodLength = 5, lutealPhase = 14)

        assertEquals(
            listOf(
                CyclePhase.MENSTRATION,
                CyclePhase.FOLLICULAR,
                CyclePhase.OVULATION,
                CyclePhase.LUTEAL
            ),
            windows.map { it.phase }
        )
        assertEquals(1, windows.first().startDay)
        assertEquals(34, windows.last().endDay)
        windows.zipWithNext().forEach { (current, next) ->
            assertEquals(current.endDay + 1, next.startDay)
        }
        assertEquals(34, windows.sumOf { it.length })
    }

    @Test
    fun `黄体期设置变化会移动排卵与黄体边界`() {
        // 旧实现把黄体期硬编码 14 天，设置改成 12 后首页仍按 14 算，
        // 会出现"阶段名是排卵期、环心却按黄体期算天数"
        val luteal14 = buildPhaseWindows(cycleLength = 28, periodLength = 5, lutealPhase = 14)
        val luteal12 = buildPhaseWindows(cycleLength = 28, periodLength = 5, lutealPhase = 12)

        assertEquals(17, luteal14.first { it.phase == CyclePhase.OVULATION }.endDay)
        assertEquals(19, luteal12.first { it.phase == CyclePhase.OVULATION }.endDay)
        assertEquals(18, luteal14.first { it.phase == CyclePhase.LUTEAL }.startDay)
        assertEquals(20, luteal12.first { it.phase == CyclePhase.LUTEAL }.startDay)
    }

    @Test
    fun `黄体期缺省值与越界值都会被钳制`() {
        assertEquals(14, clampLutealPhase(null))
        assertEquals(10, clampLutealPhase(3))
        assertEquals(16, clampLutealPhase(30))
        assertEquals(buildPhaseWindows(28, 5, 16), buildPhaseWindows(28, 5, 40))
    }

    @Test
    fun `phaseWindowForDay 落在对应段，越界返回 null`() {
        assertEquals(CyclePhase.MENSTRATION, phaseWindowForDay(1, 28, 5, 14)?.phase)
        assertEquals(CyclePhase.MENSTRATION, phaseWindowForDay(5, 28, 5, 14)?.phase)
        assertEquals(CyclePhase.FOLLICULAR, phaseWindowForDay(6, 28, 5, 14)?.phase)
        assertEquals(CyclePhase.OVULATION, phaseWindowForDay(17, 28, 5, 14)?.phase)
        assertEquals(CyclePhase.LUTEAL, phaseWindowForDay(18, 28, 5, 14)?.phase)
        assertEquals(CyclePhase.LUTEAL, phaseWindowForDay(28, 28, 5, 14)?.phase)
        assertNull(phaseWindowForDay(29, 28, 5, 14))
        assertNull(phaseWindowForDay(0, 28, 5, 14))
    }

    @Test
    fun `极端周期设置下四段仍各至少一天`() {
        // 长周期 + 1 天经期、短周期 + 长经期（周期仅比经期多一天）、最短可切分周期
        val cases = listOf(45 to 1, 60 to 1, 21 to 10, 15 to 14, 4 to 1, 4 to 3)
        for ((cycleLength, periodLength) in cases) {
            val windows = buildPhaseWindows(cycleLength, periodLength, lutealPhase = 14)
            windows.forEach { window ->
                assertTrue(
                    "c=$cycleLength p=$periodLength ${window.phase} 天数应>=1",
                    window.endDay >= window.startDay
                )
            }
            assertEquals(1, windows.first().startDay)
            assertEquals(cycleLength, windows.last().endDay)
        }
    }
}
