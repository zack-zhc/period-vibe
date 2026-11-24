package com.example.periodvibe.domain.usecase

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `dateRangeWithoutYear` 的区间文案：单日不能写成「11月23日 - 11月23日」。
 *
 * 日历页的「本月记录」与历史页共用这段文案；只记了一天的经期（或在经期第一天看）
 * 时，重复起止日会白占一行、也读不出重点。
 */
class DateRangeWithoutYearTest {

    private fun cycleWith(
        start: LocalDate,
        end: LocalDate?
    ): CycleWithRecords {
        val days = if (end == null) listOf(start) else {
            generateSequence(start) { it.plusDays(1) }
                .takeWhile { !it.isAfter(end) }
                .toList()
        }
        val records = days.mapIndexed { index, date ->
            DailyRecord(
                id = index.toLong() + 1,
                date = date,
                cycleId = 1,
                isPeriod = true,
                flowLevel = FlowLevel.LIGHT,
                symptoms = emptySet(),
                mood = null,
                note = null
            )
        }
        return CycleWithRecords(
            cycle = Cycle(
                id = 1,
                startDate = start,
                endDate = end,
                cycleLength = null,
                periodLength = records.size,
                averageFlowLevel = FlowLevel.LIGHT,
                isCompleted = end != null
            ),
            records = records,
            calculatedCycleLength = null
        )
    }

    @Test
    fun `single day range shows one date without dash`() {
        val day = LocalDate.of(2026, 11, 23)
        val text = cycleWith(day, day).dateRangeWithoutYear(Locale.SIMPLIFIED_CHINESE)

        assertTrue(text, text.contains("11月23日"))
        assertFalse("单日不应出现区间连接符：$text", text.contains("-"))
    }

    @Test
    fun `multi day range keeps the dash`() {
        val text = cycleWith(
            LocalDate.of(2026, 11, 11),
            LocalDate.of(2026, 11, 18)
        ).dateRangeWithoutYear(Locale.SIMPLIFIED_CHINESE)

        assertTrue(text, text.contains("11月11日"))
        assertTrue(text, text.contains("11月18日"))
        assertTrue("多日应保留区间连接符：$text", text.contains(" - "))
    }
}
