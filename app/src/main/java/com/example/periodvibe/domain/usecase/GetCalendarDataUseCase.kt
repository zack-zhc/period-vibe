package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.clampLutealPhase
import com.example.periodvibe.domain.prediction.CyclePredictionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

class GetCalendarDataUseCase @Inject constructor(
    private val cycleRepository: CycleRepository,
    private val settingsRepository: SettingsRepository,
    private val predictionEngine: CyclePredictionEngine
) {

    operator fun invoke(yearMonth: YearMonth): Flow<CalendarData> {
        return combine(
            cycleRepository.getAllCycles(),
            cycleRepository.getAllDailyRecords(),
            settingsRepository.getSettings()
        ) { cycles, records, settings ->
            val monthStart = yearMonth.atDay(1)
            val monthEnd = yearMonth.atEndOfMonth()

            val prediction = predictionEngine.predict(cycles, records, settings)
            val calendarDays = generateCalendarDays(yearMonth, cycles, records, settings, prediction)

            CalendarData(
                yearMonth = yearMonth,
                days = calendarDays,
                prediction = prediction,
                hasData = cycles.isNotEmpty()
            )
        }
    }

    private fun generateCalendarDays(
        yearMonth: YearMonth,
        cycles: List<Cycle>,
        records: List<DailyRecord>,
        settings: com.example.periodvibe.domain.model.Settings?,
        prediction: Prediction?
    ): List<CalendarDay> {
        val days = mutableListOf<CalendarDay>()
        val monthStart = yearMonth.atDay(1)
        val monthEnd = yearMonth.atEndOfMonth()
        val firstDayOfWeek = monthStart.dayOfWeek.value % 7
        val recordsByDate = records.associateBy { it.date }

        val currentCycle = cycles.firstOrNull { it.isCurrentCycle }
        val lutealPhase = clampLutealPhase(settings?.lutealPhaseDefault)

        for (i in 0 until firstDayOfWeek) {
            days.add(CalendarDay.Empty)
        }

        for (day in 1..monthEnd.dayOfMonth) {
            val date = monthStart.withDayOfMonth(day)
            val record = recordsByDate[date]
            val phase = CyclePhase.fromDate(date, prediction, currentCycle, record, lutealPhase)
            val isToday = date == LocalDate.now()

            val dayType = determineDayType(date, record, cycles, prediction)
            val isPredictedPeriod = prediction != null && date in prediction.nextPeriodStart..prediction.nextPeriodEnd
            val isPredictedOvulation = prediction != null && date in prediction.ovulationWindow
            val isPredictedFertile = prediction != null && date in prediction.fertileWindow

            days.add(
                CalendarDay.Data(
                    date = date,
                    dayOfMonth = day,
                    record = record,
                    phase = phase,
                    dayType = dayType,
                    isToday = isToday,
                    isPredictedPeriod = isPredictedPeriod,
                    isPredictedOvulation = isPredictedOvulation,
                    isPredictedFertile = isPredictedFertile
                )
            )
        }

        val remainingDays = 7 - (days.size % 7)
        if (remainingDays < 7) {
            for (i in 0 until remainingDays) {
                days.add(CalendarDay.Empty)
            }
        }

        return days
    }

    private fun determineDayType(
        date: LocalDate,
        record: DailyRecord?,
        cycles: List<Cycle>,
        prediction: Prediction?
    ): CalendarDayType {
        if (record != null && record.isPeriod) {
            return CalendarDayType.PERIOD
        }

        if (prediction != null && date in prediction.nextPeriodStart..prediction.nextPeriodEnd) {
            return CalendarDayType.PREDICTED_PERIOD
        }

        if (prediction != null && date in prediction.ovulationWindow) {
            return CalendarDayType.OVULATION
        }

        if (prediction != null && date in prediction.fertileWindow) {
            return CalendarDayType.FERTILE
        }

        // 黄体期：排卵/易孕窗口之后、下次月经开始之前的日期
        if (prediction != null) {
            val lutealStart = prediction.fertileWindow.endInclusive.plusDays(1)
            val lutealEnd = prediction.nextPeriodStart.minusDays(1)
            if (date in lutealStart..lutealEnd) {
                return CalendarDayType.LUTEAL
            }
        }

        return CalendarDayType.NORMAL
    }

    data class CalendarData(
        val yearMonth: YearMonth,
        val days: List<CalendarDay>,
        val prediction: Prediction?,
        val hasData: Boolean
    )
}

sealed class CalendarDay {
    data object Empty : CalendarDay()

    data class Data(
        val date: LocalDate,
        val dayOfMonth: Int,
        val record: com.example.periodvibe.domain.model.DailyRecord?,
        val phase: com.example.periodvibe.domain.model.CyclePhase,
        val dayType: CalendarDayType,
        val isToday: Boolean,
        val isPredictedPeriod: Boolean,
        val isPredictedOvulation: Boolean,
        val isPredictedFertile: Boolean
    ) : CalendarDay()
}

enum class CalendarDayType {
    NORMAL,
    PERIOD,
    PREDICTED_PERIOD,
    OVULATION,
    FERTILE,
    LUTEAL
}
