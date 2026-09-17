package com.example.periodvibe.ui.home

import com.example.periodvibe.domain.model.CyclePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CyclePhaseWheelTest {

    // 截图回归场景：预测模式、周期第 14 天（排卵前的安全期），
    // 高亮弧必须落在当日所在的卵泡期弧，而不是黄体期弧
    @Test
    fun `emphasisPhaseFor 排卵前安全期高亮卵泡期弧`() {
        assertEquals(
            CyclePhase.FOLLICULAR,
            emphasisPhaseFor(
                cycleDay = 14,
                cycleLength = 34,
                periodLength = 5,
                currentPhase = CyclePhase.SAFE
            )
        )
    }

    @Test
    fun `emphasisPhaseFor 排卵后安全期高亮黄体期弧`() {
        assertEquals(
            CyclePhase.LUTEAL,
            emphasisPhaseFor(
                cycleDay = 25,
                cycleLength = 34,
                periodLength = 5,
                currentPhase = CyclePhase.SAFE
            )
        )
    }

    @Test
    fun `emphasisPhaseFor 易孕期高亮排卵弧`() {
        assertEquals(
            CyclePhase.OVULATION,
            emphasisPhaseFor(
                cycleDay = 18,
                cycleLength = 34,
                periodLength = 5,
                currentPhase = CyclePhase.FERTILE
            )
        )
    }

    @Test
    fun `emphasisPhaseFor 经期内安全期标记映射到经期弧`() {
        assertEquals(
            CyclePhase.MENSTRATION,
            emphasisPhaseFor(
                cycleDay = 3,
                cycleLength = 34,
                periodLength = 5,
                currentPhase = CyclePhase.SAFE
            )
        )
    }

    @Test
    fun `emphasisPhaseFor 四相位阶段原样映射`() {
        for (phase in listOf(
            CyclePhase.MENSTRATION,
            CyclePhase.FOLLICULAR,
            CyclePhase.OVULATION,
            CyclePhase.LUTEAL
        )) {
            assertEquals(
                phase,
                emphasisPhaseFor(
                    cycleDay = 20,
                    cycleLength = 28,
                    periodLength = 5,
                    currentPhase = phase
                )
            )
        }
    }

    @Test
    fun `emphasisPhaseFor 当日越界时回退语义相位弧`() {
        assertEquals(
            CyclePhase.OVULATION,
            emphasisPhaseFor(
                cycleDay = 40,
                cycleLength = 34,
                periodLength = 5,
                currentPhase = CyclePhase.FERTILE
            )
        )
        assertEquals(
            CyclePhase.LUTEAL,
            emphasisPhaseFor(
                cycleDay = 40,
                cycleLength = 34,
                periodLength = 5,
                currentPhase = CyclePhase.SAFE
            )
        )
    }

    @Test
    fun `buildPhaseSegments 分段覆盖完整周期且互不重叠`() {
        val segments = buildPhaseSegments(cycleLength = 34, periodLength = 5)
        assertEquals(1, segments.first().startDay)
        assertEquals(34, segments.last().endDay)
        segments.zipWithNext().forEach { (a, b) ->
            assertEquals(a.endDay + 1, b.startDay)
        }
    }

    @Test
    fun `buildPhaseSegments 极端经期设置下四段仍各至少一天`() {
        val cases = listOf(
            45 to 1,   // 长周期 + 1 天经期：旧实现经期段 8° 会被留隙吃光
            60 to 1,
            21 to 10,  // 短周期 + 长经期
            15 to 14   // 周期仅比经期多一天
        )
        for ((c, p) in cases) {
            val segments = buildPhaseSegments(c, p)
            segments.forEach { seg ->
                assertTrue("c=$c p=$p 段 ${seg.phase} 天数应>=1", seg.endDay >= seg.startDay)
            }
            assertEquals(1, segments.first().startDay)
            assertEquals(c, segments.last().endDay)
        }
    }

    @Test
    fun `segmentArcs 任意参数下每段 sweep 均为正`() {
        for (c in 15..60) {
            for (p in 1..10) {
                if (p >= c) continue
                segmentArcs(c, p).forEach { arc ->
                    assertTrue("c=$c p=$p 段 ${arc.phase} sweep 应>0，实际 ${arc.sweep}", arc.sweep > 0f)
                }
            }
        }
    }

    @Test
    fun `segmentArcs 各段角度首尾相接覆盖整环`() {
        val arcs = segmentArcs(cycleLength = 28, periodLength = 5)
        // 每段起点+扫过角+段间留隙 = 下一段起点；末段结束回到 -90°+360°
        val total = arcs.sumOf { it.sweep.toDouble() }
        val gaps = 360.0 - total
        assertTrue(gaps > 0.0 && gaps < 8.0 * 4)
        arcs.zipWithNext().forEach { (a, b) ->
            assertTrue(b.startAngle > a.startAngle + a.sweep)
        }
    }

    @Test
    fun `emphasisPhaseFor 极端配置经期边界日高亮经期弧`() {
        assertEquals(
            CyclePhase.MENSTRATION,
            emphasisPhaseFor(
                cycleDay = 1,
                cycleLength = 45,
                periodLength = 1,
                currentPhase = CyclePhase.MENSTRATION
            )
        )
    }
}
