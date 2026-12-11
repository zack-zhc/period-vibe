package com.example.periodvibe.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Immutable
data class HomeWeekBar(
    val date: LocalDate,
    val phase: CyclePhase,
    val flowLevel: FlowLevel? = null,
    val isRecorded: Boolean = false,
    val isPredictedPeriod: Boolean = false,
    val isToday: Boolean = false,
    val cycleDay: Int = 1,
    val cycleLength: Int = 28,
    val phaseDayIndex: Int = 1,
    val phaseLength: Int = 1,
    val canRecord: Boolean = true
) {
    val hasFlow: Boolean get() = flowLevel != null
}

const val HOME_WEEK_BAR_PAST_DAYS = 3
const val HOME_WEEK_BAR_FUTURE_DAYS = 3

const val HOME_CHART_SCROLL_PAST_DAYS = 90
const val HOME_CHART_SCROLL_FUTURE_DAYS = 45

const val HOME_CHART_VISIBLE_BARS = 7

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
            canRecord = !date.isAfter(today) && !date.isBefore(firstCycleStart)
        )
    }
}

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
