package com.example.periodvibe.ui.statistics

import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SymptomMoodStatsTest {

    private val base = LocalDate.of(2026, 1, 1)

    private fun record(
        day: Long,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null
    ) = DailyRecord(
        date = base.plusDays(day),
        cycleId = null,
        isPeriod = false,
        symptoms = symptoms,
        mood = mood
    )

    // ---------- toSymptomStats ----------

    @Test
    fun `toSymptomStats 多选展开计数、降序排列、ratio 分母为记录天数`() {
        val records = listOf(
            record(day = 0, symptoms = setOf(Symptom.CRAMPS, Symptom.HEADACHE)),
            record(day = 1, symptoms = setOf(Symptom.CRAMPS)),
            record(day = 2, mood = Mood.HAPPY)   // 无症状但有记录，计入分母
        )

        val stats = records.toSymptomStats()

        assertEquals(2, stats.size)
        assertEquals(Symptom.CRAMPS, stats[0].symptom)
        assertEquals(2, stats[0].count)
        assertEquals(2f / 3f, stats[0].ratio, 0.0001f)
        assertEquals(Symptom.HEADACHE, stats[1].symptom)
        assertEquals(1, stats[1].count)
        assertEquals(1f / 3f, stats[1].ratio, 0.0001f)
    }

    @Test
    fun `toSymptomStats 空输入或全部无记录症状时返回空列表`() {
        assertTrue(emptyList<DailyRecord>().toSymptomStats().isEmpty())
        assertTrue(
            listOf(record(day = 0), record(day = 1, mood = Mood.SAD)).toSymptomStats().isEmpty()
        )
    }

    @Test
    fun `toSymptomStats 同频时按枚举自然序保证顺序确定`() {
        val records = listOf(
            record(day = 0, symptoms = setOf(Symptom.NAUSEA)),
            record(day = 1, symptoms = setOf(Symptom.FATIGUE))
        )

        val stats = records.toSymptomStats()

        assertEquals(2, stats.size)
        // FATIGUE 在枚举中的序号小于 NAUSEA，同频时排前
        assertEquals(Symptom.FATIGUE, stats[0].symptom)
        assertEquals(Symptom.NAUSEA, stats[1].symptom)
    }

    // ---------- toMoodStats ----------

    @Test
    fun `toMoodStats 剔除未记录情绪的天数、占比合计为百分之百`() {
        val records = listOf(
            record(day = 0, mood = Mood.HAPPY),
            record(day = 1, mood = Mood.HAPPY),
            record(day = 2, mood = Mood.CALM),
            record(day = 3),                    // 未记录情绪，不计入分母
            record(day = 4, symptoms = setOf(Symptom.CRAMPS))
        )

        val stats = records.toMoodStats()

        assertEquals(2, stats.size)
        assertEquals(Mood.HAPPY, stats[0].mood)
        assertEquals(2, stats[0].count)
        assertEquals(2f / 3f, stats[0].ratio, 0.0001f)
        assertEquals(Mood.CALM, stats[1].mood)
        assertEquals(1, stats[1].count)
        val ratioSum = stats.sumOf { it.ratio.toDouble() }
        assertEquals(1.0, ratioSum, 0.0001)
    }

    @Test
    fun `toMoodStats 空输入或无情绪记录时返回空列表`() {
        assertTrue(emptyList<DailyRecord>().toMoodStats().isEmpty())
        assertTrue(
            listOf(record(day = 0, symptoms = setOf(Symptom.HEADACHE))).toMoodStats().isEmpty()
        )
    }

    // ---------- symptomRangeStartDate ----------

    private fun points(count: Int): List<CycleTrendPoint> =
        (0 until count).map { i ->
            CycleTrendPoint(
                startDate = base.plusDays(i * 28L),
                cycleLength = 28,
                category = CycleLengthCategory.NORMAL
            )
        }

    @Test
    fun `symptomRangeStartDate 全部或点数不足 N 个时返回 null`() {
        assertNull(points(20).symptomRangeStartDate(TrendRange.ALL))
        assertNull(points(3).symptomRangeStartDate(TrendRange.LAST_6))
        assertNull(emptyList<CycleTrendPoint>().symptomRangeStartDate(TrendRange.LAST_6))
    }

    @Test
    fun `symptomRangeStartDate 点数达 N 时取第 N 新周期的起始日`() {
        // 8 个升序点，LAST_6 取第 6 新 = 索引 2（第 3 老的周期）
        assertEquals(
            base.plusDays(2 * 28L),
            points(8).symptomRangeStartDate(TrendRange.LAST_6)
        )
        // 恰好 6 个点时下限即最早点
        assertEquals(
            base,
            points(6).symptomRangeStartDate(TrendRange.LAST_6)
        )
    }

    @Test
    fun `symptomRangeStartDate 配合日期过滤包含进行中周期的近期记录`() {
        val cutoff = points(8).symptomRangeStartDate(TrendRange.LAST_6)
        // 8 个点取 LAST_6 的下限为第 3 老周期起始日：base + 56
        assertEquals(base.plusDays(56), cutoff)
        val records = listOf(
            record(day = -100),   // 早于下限，排除
            record(day = 56),     // 下限当天，含
            record(day = 61)      // 近期，含
        )
        val visible = records.filter { !it.date.isBefore(cutoff!!) }
        assertEquals(
            listOf(base.plusDays(56), base.plusDays(61)),
            visible.map { it.date }
        )
    }
}
