package com.example.periodvibe.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 首页柱状图的单日事实：日期、当天相位、记录到的经量，以及"预测经期"标记。
 *
 * 这里只给事实，不给高度/颜色——柱高与配色属于 UI 决策（见 ui/home/HomeWeekChart.kt）。
 */
@Immutable
data class HomeWeekBar(
    val date: LocalDate,
    /** 当天所属相位：历史日按所在周期的实际天数推、未来日按预测周期推 */
    val phase: CyclePhase,
    /** 已记录经量；null = 当天没有经期记录 */
    val flowLevel: FlowLevel? = null,
    /** 当天是否已有任何日常记录（经量 / 症状 / 情绪 / 备注） */
    val isRecorded: Boolean = false,
    /** 预测经期但还没有记录（仅未来日成立） */
    val isPredictedPeriod: Boolean = false,
    val isToday: Boolean = false,
    /** 当天是所在周期的第几天（从 1 起；未来日按预测周期投影） */
    val cycleDay: Int = 1,
    /** 预测周期长度（相位进度、倒计时用） */
    val cycleLength: Int = 28,
    /** 当天是所属相位的第几天（从 1 起） */
    val phaseDayIndex: Int = 1,
    /** 所属相位的总天数 */
    val phaseLength: Int = 1,
    /** 这一天现在能否补记：未来日、早于第一次经期记录的日期都不行 */
    val canRecord: Boolean = true
) {
    val hasFlow: Boolean get() = flowLevel != null
}

/** 柱状图默认向过去 / 未来各展开的天数（居中聚焦时的左右各 3 天，共 7 根） */
const val HOME_WEEK_BAR_PAST_DAYS = 3
const val HOME_WEEK_BAR_FUTURE_DAYS = 3

/** 首页柱状图可滚动范围：UI 一次只露 7 根，滚轮可以前后拨动到这些天 */
const val HOME_CHART_SCROLL_PAST_DAYS = 90
const val HOME_CHART_SCROLL_FUTURE_DAYS = 45

/** 首页柱状图一次显示的柱子数量（正中 = 聚焦日，左右各 3 天） */
const val HOME_CHART_VISIBLE_BARS = 7

/**
 * 构建「以今天为中心」的每日事实。
 *
 * 默认只取左右各 3 天（共 7 根，供居中聚焦窗口用）；首页滚轮会传更大的
 * [pastDays] / [futureDays]，让用户可以左右拨动浏览更远的日期。
 *
 * 口径与首页时间线一致：历史日落在哪个已存在的周期，就用那个周期把日期折算成
 * 「周期第几天」再走 [phaseWindowForDay]；未来日越出当前周期的预测长度时取模，
 * 落到下一周期的预测窗口里（因此"未来三天"能提前看到预测经期的淡色柱）。
 */
fun buildHomeWeekBars(
    today: LocalDate,
    cycles: List<Cycle>,
    records: List<DailyRecord>,
    cycleLength: Int,
    periodLength: Int,
    lutealPhase: Int,
    pastDays: Int = HOME_WEEK_BAR_PAST_DAYS,
    futureDays: Int = HOME_WEEK_BAR_FUTURE_DAYS
): List<HomeWeekBar> {
    if (cycles.isEmpty()) return emptyList()

    val recordsByDate = records.groupBy { it.date }
    val orderedCycles = cycles.sortedBy { it.startDate }
    val firstCycleStart = orderedCycles.first().startDate
    val start = today.minusDays(pastDays.toLong())
    val days = pastDays + futureDays + 1

    return List(days) { offset ->
        val date = start.plusDays(offset.toLong())
        val dayInCycle = dayInCycleFor(
            date = date,
            orderedCycles = orderedCycles,
            fallbackCycleLength = cycleLength
        )
        val window = phaseWindowForDay(
            day = dayInCycle,
            cycleLength = cycleLength,
            periodLength = periodLength,
            lutealPhase = lutealPhase
        )
        val phase = window?.phase ?: CyclePhase.LUTEAL
        val phaseStartDay = window?.startDay ?: 1
        val phaseLength = window?.length ?: cycleLength
        val phaseDayIndex = (dayInCycle - phaseStartDay + 1).coerceIn(1, phaseLength)

        val dayRecords = recordsByDate[date].orEmpty()
        val periodRecord = dayRecords.firstOrNull { it.isPeriod }
        val flowLevel = periodRecord?.let { it.flowLevel ?: FlowLevel.LIGHT }

        HomeWeekBar(
            date = date,
            phase = phase,
            flowLevel = flowLevel,
            isRecorded = dayRecords.isNotEmpty(),
            isPredictedPeriod = flowLevel == null &&
                date.isAfter(today) &&
                phase == CyclePhase.MENSTRATION,
            isToday = date == today,
            cycleDay = dayInCycle,
            cycleLength = cycleLength,
            phaseDayIndex = phaseDayIndex,
            phaseLength = phaseLength,
            // 补记范围：不晚于今天，且不早于第一次经期记录（更早的日期无法归属周期）
            canRecord = !date.isAfter(today) && !date.isBefore(firstCycleStart)
        )
    }
}

/**
 * 日期折算成周期第几天：
 * - 落在某个已存在的周期内（或之后）→ 用该周期起的第几天；
 * - 超出所在周期的长度（未来预测段）→ 按预测周期长度取模，投影到下一周期；
 * - 早于第一次经期记录 → 从第一次经期起反向取模，避免负数天数。
 */
private fun dayInCycleFor(
    date: LocalDate,
    orderedCycles: List<Cycle>,
    fallbackCycleLength: Int
): Int {
    val firstCycleStart = orderedCycles.first().startDate
    val containing = orderedCycles.lastOrNull { !it.startDate.isAfter(date) }
        ?: return floorMod(ChronoUnit.DAYS.between(firstCycleStart, date), fallbackCycleLength) + 1

    val rawDay = ChronoUnit.DAYS.between(containing.startDate, date).toInt() + 1
    if (rawDay <= 0) return 1

    val containingLength = orderedCycles
        .firstOrNull { it.startDate.isAfter(containing.startDate) }
        ?.let { ChronoUnit.DAYS.between(containing.startDate, it.startDate).toInt() }
        ?.takeIf { it > 0 }
        ?: containing.cycleLength?.takeIf { it > 0 }
        ?: fallbackCycleLength

    return if (rawDay <= containingLength) {
        rawDay
    } else {
        floorMod(rawDay - 1L, fallbackCycleLength) + 1
    }
}

private fun floorMod(days: Long, cycleLength: Int): Int {
    val length = cycleLength.coerceAtLeast(1).toLong()
    return Math.floorMod(days, length).toInt()
}
