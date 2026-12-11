package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CycleInfo
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.HOME_CHART_SCROLL_FUTURE_DAYS
import com.example.periodvibe.domain.model.HOME_CHART_SCROLL_PAST_DAYS
import com.example.periodvibe.domain.model.HomeWeekBar
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.buildHomeWeekBars
import com.example.periodvibe.domain.model.clampLutealPhase
import com.example.periodvibe.domain.model.phaseWindowForDay
import com.example.periodvibe.domain.prediction.CyclePredictionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.Period
import javax.inject.Inject

class GetHomeDataUseCase @Inject constructor(
    private val cycleRepository: CycleRepository,
    private val settingsRepository: SettingsRepository,
    private val predictionEngine: CyclePredictionEngine
) {

    operator fun invoke(): Flow<HomeData> {
        return combine(
            cycleRepository.getAllCycles(),
            cycleRepository.getAllDailyRecords(),
            settingsRepository.getSettings()
        ) { cycles, records, settings ->
            val today = LocalDate.now()
            val lutealPhase = clampLutealPhase(settings?.lutealPhaseDefault)

            val activeCycle = cycles.firstOrNull { it.isCurrentCycle }
            val latestCycle = cycles.maxByOrNull { it.startDate }
            val prediction: Prediction? =
                if (cycles.isEmpty()) null else predictionEngine.predict(cycles, records, settings)

            val cycleLength = when {
                activeCycle != null -> predictionEngine.predictCycleLength(cycles, settings)
                cycles.isEmpty() -> predictionEngine.predictCycleLength(emptyList(), settings)
                else -> prediction?.predictedCycleLength
                    ?: predictionEngine.predictCycleLength(cycles, settings)
            }

            val periodLength = when {
                cycles.isEmpty() -> predictionEngine.predictPeriodLength(emptyList(), emptyList(), settings)
                activeCycle == null -> prediction?.predictedPeriodLength
                    ?: predictionEngine.predictPeriodLength(cycles, records, settings)
                else -> predictionEngine.predictPeriodLength(cycles, records, settings)
            }

            val dayInCycle = activeCycle?.let { Period.between(it.startDate, today).days + 1 }

            val currentPhaseBounds: PhaseBounds? = when {
                activeCycle != null && dayInCycle != null -> phaseBoundsForCycle(
                    dayInCycle = dayInCycle,
                    cycleLength = cycleLength,
                    periodLength = periodLength,
                    lutealPhase = lutealPhase
                )
                prediction != null && latestCycle != null ->
                    phaseBoundsForPrediction(prediction, latestCycle.startDate, today, lutealPhase)
                else -> null
            }

            val cycleInfo: CycleInfo? = when {
                activeCycle != null && dayInCycle != null -> CycleInfo(
                    cycle = activeCycle,
                    phase = currentPhaseBounds?.phase ?: CyclePhase.LUTEAL,
                    dayInCycle = dayInCycle,
                    daysUntilNextPeriod = (cycleLength - dayInCycle).takeIf { it > 0 },
                    prediction = null
                )
                latestCycle != null -> createPredictionBasedInfo(latestCycle, prediction, today, lutealPhase)
                else -> null
            }

            val overdueDays = if (cycleInfo == null) {
                null
            } else {
                predictionEngine.overdueDays(
                    cycles = cycles,
                    records = records,
                    settings = settings,
                    today = today,
                    hasCurrentCycle = cycleInfo.cycle.isCurrentCycle
                )
            }

            val ovulationDate = when {
                activeCycle != null -> activeCycle.startDate.plusDays((cycleLength - lutealPhase).toLong())
                cycles.isEmpty() -> null
                else -> prediction?.ovulationDate
            }

            val confidenceSampleCount = if (cycles.isEmpty()) {
                0
            } else {
                predictionEngine.buildCycleLengthSeries(cycles).size
            }
            val confidence = if (confidenceSampleCount >= 2) prediction?.confidenceLevel else null

            val weekBars = buildHomeWeekBars(
                today = today,
                cycles = cycles,
                records = records,
                cycleLength = cycleLength,
                periodLength = periodLength,
                lutealPhase = lutealPhase,
                pastDays = HOME_CHART_SCROLL_PAST_DAYS,
                futureDays = HOME_CHART_SCROLL_FUTURE_DAYS
            )
            val weekDates = weekBars.mapTo(HashSet()) { it.date }

            HomeData(
                today = today,
                cycleInfo = cycleInfo,
                cycleLength = cycleLength,
                periodLength = periodLength,
                phaseStartDay = currentPhaseBounds?.startDay ?: 1,
                phaseEndDay = currentPhaseBounds?.endDay ?: cycleLength,
                lutealPhase = lutealPhase,
                ovulationDate = ovulationDate,
                overdueDays = overdueDays,
                hasTodayRecord = records.any { it.date == today },
                weekBars = weekBars,
                weekRecords = records.filter { it.date in weekDates }.associateBy { it.date },
                confidence = confidence,
                confidenceSampleCount = confidenceSampleCount,
                suggestEndPeriod = cycleInfo != null &&
                    cycleInfo.cycle.isCurrentCycle &&
                    cycleInfo.dayInCycle > periodLength + 2
            )
        }
    }

    private data class PhaseBounds(
        val phase: CyclePhase,
        val startDay: Int,
        val endDay: Int
    )

    private fun phaseBoundsForCycle(
        dayInCycle: Int,
        cycleLength: Int,
        periodLength: Int,
        lutealPhase: Int
    ): PhaseBounds? = phaseWindowForDay(
        day = dayInCycle,
        cycleLength = cycleLength,
        periodLength = periodLength,
        lutealPhase = lutealPhase
    )?.let { window -> PhaseBounds(window.phase, window.startDay, window.endDay) }

    private fun phaseBoundsForPrediction(
        prediction: Prediction,
        latestCycleStart: LocalDate,
        today: LocalDate,
        lutealPhase: Int
    ): PhaseBounds {
        val cycleLength = prediction.predictedCycleLength
        val periodLength = prediction.predictedPeriodLength

        fun dayOf(date: LocalDate): Int = Period.between(latestCycleStart, date).days + 1

        val dayInCycle = dayOf(today)
        val fertileStartDay = dayOf(prediction.fertileWindow.start).coerceAtLeast(1)
        val fertileEndDay = dayOf(prediction.fertileWindow.endInclusive)
            .coerceAtLeast(fertileStartDay)
            .coerceAtMost(cycleLength.coerceAtLeast(fertileStartDay))

        return when {
            today in prediction.ovulationWindow -> PhaseBounds(
                phase = CyclePhase.OVULATION,
                startDay = dayOf(prediction.ovulationWindow.start),
                endDay = dayOf(prediction.ovulationWindow.endInclusive)
            )
            today in prediction.fertileWindow -> PhaseBounds(
                phase = CyclePhase.FERTILE,
                startDay = fertileStartDay,
                endDay = fertileEndDay
            )
            today in prediction.nextPeriodStart..prediction.nextPeriodEnd -> PhaseBounds(
                phase = CyclePhase.MENSTRATION,
                startDay = cycleLength + 1,
                endDay = cycleLength + periodLength
            )
            else -> {
                val window = phaseWindowForDay(dayInCycle, cycleLength, periodLength, lutealPhase)
                PhaseBounds(
                    phase = CyclePhase.SAFE,
                    startDay = window?.startDay ?: 1,
                    endDay = window?.endDay ?: cycleLength
                )
            }
        }
    }

    private fun createPredictionBasedInfo(
        latestCycle: Cycle,
        prediction: Prediction?,
        today: LocalDate,
        lutealPhase: Int
    ): CycleInfo {
        val daysUntilNextPeriod = prediction?.let { Period.between(today, it.nextPeriodStart).days }

        val phase = prediction?.let {
            CyclePhase.fromDate(today, it, null, lutealPhase = lutealPhase)
        } ?: CyclePhase.SAFE
        val dayInCycle = Period.between(latestCycle.startDate, today).days + 1

        return CycleInfo(
            cycle = latestCycle,
            phase = phase,
            dayInCycle = dayInCycle,
            daysUntilNextPeriod = if (daysUntilNextPeriod != null && daysUntilNextPeriod > 0) {
                daysUntilNextPeriod
            } else {
                null
            },
            prediction = prediction
        )
    }

    data class HomeData(
        val today: LocalDate,
        val cycleInfo: CycleInfo?,
        val cycleLength: Int,
        val periodLength: Int,
        val phaseStartDay: Int,
        val phaseEndDay: Int,
        val lutealPhase: Int,
        val ovulationDate: LocalDate?,
        val overdueDays: Int? = null,
        val hasTodayRecord: Boolean = false,
        val weekBars: List<HomeWeekBar> = emptyList(),
        val weekRecords: Map<LocalDate, DailyRecord> = emptyMap(),
        val confidence: Prediction.ConfidenceLevel? = null,
        val confidenceSampleCount: Int = 0,
        val suggestEndPeriod: Boolean = false
    )
}
