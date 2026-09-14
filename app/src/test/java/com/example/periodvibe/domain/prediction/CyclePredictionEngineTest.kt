package com.example.periodvibe.domain.prediction

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CyclePredictionEngineTest {

    private val engine = CyclePredictionEngine()

    private fun cycle(
        id: Long,
        start: LocalDate,
        end: LocalDate? = null,
        periodLength: Int? = null,
        isCompleted: Boolean = true
    ) = Cycle(
        id = id,
        startDate = start,
        endDate = end,
        cycleLength = null,
        periodLength = periodLength,
        isCompleted = isCompleted
    )

    private fun settings() = Settings()

    // ---------- predict() 基础 ----------

    @Test
    fun `predict returns null when no cycles`() {
        assertNull(engine.predict(emptyList(), emptyList(), settings()))
    }

    @Test
    fun `predict falls back to default cycle length when no history`() {
        val one = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        val p = engine.predict(listOf(one), emptyList(), settings())!!

        assertEquals(28, p.predictedCycleLength)
        assertEquals(5, p.predictedPeriodLength)
        assertEquals(0.5f, p.confidence, 0.001f)
        assertEquals(LocalDate.of(2024, 1, 1).plusDays(28), p.nextPeriodStart)
    }

    // ---------- 周期长度预测 ----------

    @Test
    fun `regular series predicts average 28 and high confidence`() {
        // 5 个周期，相邻间隔均为 28 天
        val c1 = cycle(1, LocalDate.of(2024, 1, 1))
        val c2 = cycle(2, LocalDate.of(2024, 1, 29))
        val c3 = cycle(3, LocalDate.of(2024, 2, 26))
        val c4 = cycle(4, LocalDate.of(2024, 3, 25))
        val c5 = cycle(5, LocalDate.of(2024, 4, 22))
        val cycles = listOf(c1, c2, c3, c4, c5)

        assertEquals(28, engine.predictCycleLength(cycles, settings()))
        val p = engine.predict(cycles, emptyList(), settings())!!
        assertTrue("confidence should be high for regular: ${p.confidence}", p.confidence > 0.7f)
    }

    @Test
    fun `irregular series predicts lower confidence than regular`() {
        val irregular = listOf(
            cycle(1, LocalDate.of(2024, 1, 1)),
            cycle(2, LocalDate.of(2024, 1, 26)),
            cycle(3, LocalDate.of(2024, 2, 20)),
            cycle(4, LocalDate.of(2024, 3, 26)),
            cycle(5, LocalDate.of(2024, 4, 18))
        )
        val regular = listOf(
            cycle(1, LocalDate.of(2024, 1, 1)),
            cycle(2, LocalDate.of(2024, 1, 29)),
            cycle(3, LocalDate.of(2024, 2, 26)),
            cycle(4, LocalDate.of(2024, 3, 25)),
            cycle(5, LocalDate.of(2024, 4, 22))
        )
        val irregularConf = engine.predict(irregular, emptyList(), settings())!!.confidence
        val regularConf = engine.predict(regular, emptyList(), settings())!!.confidence
        assertTrue(irregularConf < regularConf)
    }

    @Test
    fun `outliers greater than 60 days are filtered before prediction`() {
        // 一组 28 附近的值 + 一个 90 天的异常（应被绝对范围过滤）
        val cycles = listOf(
            cycle(1, LocalDate.of(2024, 1, 1)),
            cycle(2, LocalDate.of(2024, 1, 29)),
            cycle(3, LocalDate.of(2024, 2, 26)),
            cycle(4, LocalDate.of(2024, 3, 25)),
            cycle(5, LocalDate.of(2024, 4, 22)),
            cycle(6, LocalDate.of(2024, 7, 21)) // +90 天，异常
        )
        // 有效的相邻间隔 [28,28,28,28]，90 天被 MIN..MAX 过滤
        assertEquals(28, engine.predictCycleLength(cycles, settings()))
    }

    @Test
    fun `recent cycles weights higher than old`() {
        // 序列相邻间隔：[28, 28, 28, 40]，最近变大 → 预测偏向 >28
        val cycles = listOf(
            cycle(1, LocalDate.of(2024, 1, 1)),
            cycle(2, LocalDate.of(2024, 1, 29)),
            cycle(3, LocalDate.of(2024, 2, 26)),
            cycle(4, LocalDate.of(2024, 3, 25)),
            cycle(5, LocalDate.of(2024, 4, 22)),
            cycle(6, LocalDate.of(2024, 6, 1)) // 上一间隔 40
        )
        val predicted = engine.predictCycleLength(cycles, settings())
        assertTrue("recent trend should pull above 28, got $predicted", predicted > 28)
    }

    @Test
    fun `autoCalculateCycle disabled uses manual default`() {
        val cycles = listOf(
            cycle(1, LocalDate.of(2024, 1, 1)),
            cycle(2, LocalDate.of(2024, 1, 29))
        )
        val s = Settings(
            autoCalculateCycle = false,
            cycleLengthDefault = 30,
            periodLengthDefault = 4
        )
        assertEquals(30, engine.predictCycleLength(cycles, s))
        assertEquals(4, engine.predictPeriodLength(cycles, emptyList(), s))
    }

    // ---------- 经期长度预测 ----------

    @Test
    fun `period length predicted from isPeriod record count`() {
        val base = LocalDate.of(2024, 1, 1)
        val c1 = cycle(1, base, base.plusDays(4), periodLength = 5)
        val c2 = cycle(2, base.plusDays(28), base.plusDays(31), periodLength = 4)
        val c3 = cycle(3, base.plusDays(56), base.plusDays(59), periodLength = 4)
        val cycles = listOf(c1, c2, c3)
        assertEquals(4, engine.predictPeriodLength(cycles, emptyList(), settings()))
    }

    // ---------- 排卵 / 易孕窗口 ----------

    @Test
    fun `ovulation and fertile windows derive from next period start`() {
        val one = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        val p = engine.predict(listOf(one), emptyList(), settings())!!
        val expectedStart = LocalDate.of(2024, 1, 1).plusDays(28)

        assertEquals(expectedStart.minusDays(14), p.ovulationDate)
        assertEquals(expectedStart.minusDays(17)..expectedStart.minusDays(11), p.ovulationWindow)
        assertEquals(expectedStart.minusDays(19)..expectedStart.minusDays(9), p.fertileWindow)
        assertEquals(expectedStart.plusDays(4), p.nextPeriodEnd) // start + (periodLength-1)
    }

    @Test
    fun `custom luteal phase shifts ovulation and windows`() {
        val one = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        // 黄体期 12 天：排卵日/窗口整体前移 2 天
        val p = engine.predict(
            listOf(one), emptyList(),
            settings().copy(lutealPhaseDefault = 12)
        )!!
        val expectedStart = LocalDate.of(2024, 1, 1).plusDays(28)

        assertEquals(expectedStart.minusDays(12), p.ovulationDate)
        assertEquals(expectedStart.minusDays(15)..expectedStart.minusDays(9), p.ovulationWindow)
        assertEquals(expectedStart.minusDays(17)..expectedStart.minusDays(7), p.fertileWindow)
    }

    @Test
    fun `luteal phase is clamped to 10-16 range`() {
        val one = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        // 越界值应被钳制，不产生非法窗口
        val outOfRange = engine.predict(
            listOf(one), emptyList(),
            settings().copy(lutealPhaseDefault = 99)
        )!!
        val expectedStart = LocalDate.of(2024, 1, 1).plusDays(28)
        assertEquals(expectedStart.minusDays(16), outOfRange.ovulationDate)
    }

    @Test
    fun `predictions from same data are consistent`() {
        // 两处调用引擎应得到一致的 nextPeriodStart（首页/日历一致性验证）
        val cycles = listOf(
            cycle(1, LocalDate.of(2024, 1, 1)),
            cycle(2, LocalDate.of(2024, 1, 29)),
            cycle(3, LocalDate.of(2024, 2, 26))
        )
        val a = engine.predict(cycles, emptyList(), settings())!!
        val b = engine.predict(cycles.map { it }, emptyList(), settings())!!
        assertEquals(a.nextPeriodStart, b.nextPeriodStart)
        assertEquals(a.ovulationDate, b.ovulationDate)
    }

    // ---------- confidenceLevel 映射 ----------

    @Test
    fun `confidenceLevel maps HIGH MEDIUM LOW`() {
        // 无历史 → 0.5 → MEDIUM
        val lone = cycle(1, LocalDate.of(2024, 1, 1))
        assertEquals(
            Prediction.ConfidenceLevel.MEDIUM,
            engine.predict(listOf(lone), emptyList(), settings())!!.confidenceLevel
        )

        // 高confidence 案例
        val regular = listOf(
            cycle(1, LocalDate.of(2024, 1, 1)),
            cycle(2, LocalDate.of(2024, 1, 29)),
            cycle(3, LocalDate.of(2024, 2, 26)),
            cycle(4, LocalDate.of(2024, 3, 25)),
            cycle(5, LocalDate.of(2024, 4, 22))
        )
        val high = engine.predict(regular, emptyList(), settings())!!
        assertEquals(Prediction.ConfidenceLevel.HIGH, high.confidenceLevel)
    }

    // ---------- overdueDays（预测随时间消散降级） ----------

    @Test
    fun `overdueDays returns null when records exist today`() {
        val cycle1 = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        val cycle2 = cycle(2, LocalDate.of(2024, 2, 1), null, isCompleted = false)
        val today = LocalDate.of(2024, 2, 5)
        val records = listOf(
            DailyRecord(id = 1, date = today, cycleId = 2, isPeriod = true)
        )
        // 即使已过预测日，但今天有经期记录 → 不视为推迟
        assertNull(engine.overdueDays(listOf(cycle1, cycle2), records, settings(), today, hasCurrentCycle = true))
    }

    @Test
    fun `overdueDays returns null when still within predicted cycle`() {
        val cycle1 = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        val cycle2 = cycle(2, LocalDate.of(2024, 2, 1), null, isCompleted = false)
        val today = LocalDate.of(2024, 2, 10) // 周期第 10 天，未超 28
        assertNull(engine.overdueDays(listOf(cycle1, cycle2), emptyList(), settings(), today, hasCurrentCycle = true))
    }

    @Test
    fun `overdueDays counts days past predicted start for active cycle`() {
        // cycle1 与 cycle2 间隔 28 天 → 预测周期长度 28；cycle2 从 2/1 起，3/1 是第 30 天 → 推迟 2 天
        val cycle1 = cycle(1, LocalDate.of(2024, 1, 4), LocalDate.of(2024, 1, 8))
        val cycle2 = cycle(2, LocalDate.of(2024, 2, 1), null, isCompleted = false)
        val today = LocalDate.of(2024, 3, 1)
        val overdue = engine.overdueDays(listOf(cycle1, cycle2), emptyList(), settings(), today, hasCurrentCycle = true)
        assertEquals(2, overdue) // dayInCycle=30, cycleLength=28 → 30-28=2
    }

    @Test
    fun `overdueDays counts days past predicted start for prediction mode`() {
        // 单周期已完成，预测 nextPeriodStart = 1/1 + 28 = 1/29；today 2/5 → 推迟 7 天
        val one = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        val today = LocalDate.of(2024, 2, 5)
        val overdue = engine.overdueDays(listOf(one), emptyList(), settings(), today, hasCurrentCycle = false)
        assertEquals(7, overdue)
    }
}