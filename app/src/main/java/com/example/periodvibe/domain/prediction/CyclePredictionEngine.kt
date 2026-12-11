package com.example.periodvibe.domain.prediction

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.domain.model.clampLutealPhase
import kotlin.math.pow
import javax.inject.Inject
import java.time.LocalDate

class CyclePredictionEngine @Inject constructor() {

    fun predictCycleLength(
        cycles: List<Cycle>,
        settings: Settings?
    ): Int {
        val inferredRange = settings?.cycleLengthRange
            ?: (MIN_PLAUSIBLE_CYCLE..MAX_PLAUSIBLE_CYCLE)
        if (settings?.autoCalculateCycle == false) {
            return (settings.cycleLengthDefault).coerceIn(inferredRange)
        }
        val default = settings?.cycleLengthDefault ?: DEFAULT_CYCLE_LENGTH
        val lengths = buildCycleLengthSeries(cycles)
        if (lengths.isEmpty()) return default.coerceIn(inferredRange)
        val filtered = filterOutliers(lengths)
        if (filtered.isEmpty()) return default.coerceIn(inferredRange)
        return weightedPredict(filtered, default).roundToInt().coerceIn(inferredRange)
    }

    fun predictPeriodLength(
        cycles: List<Cycle>,
        records: List<DailyRecord>,
        settings: Settings?
    ): Int {
        val inferredRange = settings?.periodLengthRange
            ?: (1..MAX_PLAUSIBLE_PERIOD_LENGTH)
        if (settings?.autoCalculateCycle == false) {
            return (settings.periodLengthDefault).coerceIn(inferredRange)
        }
        val default = settings?.periodLengthDefault ?: DEFAULT_PERIOD_LENGTH
        val lengths = buildPeriodLengthSeries(cycles, records)
        if (lengths.isEmpty()) return default.coerceIn(inferredRange)
        val filtered = filterOutliers(lengths)
        if (filtered.isEmpty()) return default.coerceIn(inferredRange)
        return weightedPredict(filtered, default).roundToInt().coerceIn(inferredRange)
    }

    fun predict(
        cycles: List<Cycle>,
        records: List<DailyRecord>,
        settings: Settings?,
        today: LocalDate = LocalDate.now()
    ): Prediction? {
        val latestCycle = cycles.maxByOrNull { it.startDate } ?: return null
        val cycleLength = predictCycleLength(cycles, settings).coerceAtLeast(1)
        val periodLength = predictPeriodLength(cycles, records, settings).coerceAtLeast(1)

        val nextPeriodStart = latestCycle.startDate.plusDays(cycleLength.toLong())
        val lutealPhase = clampLutealPhase(settings?.lutealPhaseDefault)

        val confidence = computeConfidence(
            cycleLengths = buildCycleLengthSeries(cycles),
            periodLengths = buildPeriodLengthSeries(cycles, records),
            predictedCycleLength = cycleLength
        )

        return Prediction(
            nextPeriodStart = nextPeriodStart,
            nextPeriodEnd = nextPeriodStart.plusDays((periodLength - 1).toLong()),
            ovulationDate = nextPeriodStart.minusDays(lutealPhase.toLong()),
            ovulationWindow = nextPeriodStart.minusDays((lutealPhase + 3).toLong())..nextPeriodStart.minusDays((lutealPhase - 3).toLong()),
            fertileWindow = nextPeriodStart.minusDays((lutealPhase + 5).toLong())..nextPeriodStart.minusDays((lutealPhase - 5).toLong()),
            confidence = confidence,
            predictedCycleLength = cycleLength,
            predictedPeriodLength = periodLength
        )
    }

    fun overdueDays(
        cycles: List<Cycle>,
        records: List<DailyRecord>,
        settings: Settings?,
        today: LocalDate = LocalDate.now(),
        hasCurrentCycle: Boolean
    ): Int? {
        if (records.any { it.date == today && it.isPeriod }) return null

        if (hasCurrentCycle) {
            val currentCycle = cycles.firstOrNull { it.isCurrentCycle } ?: return null
            val dayInCycle = java.time.temporal.ChronoUnit.DAYS
                .between(currentCycle.startDate, today) + 1
            val cycleLength = predictCycleLength(cycles, settings)
            val overdue = dayInCycle.toInt() - cycleLength
            return if (overdue > 0) overdue else null
        }

        val prediction = predict(cycles, records, settings) ?: return null
        val overdue = java.time.temporal.ChronoUnit.DAYS
            .between(prediction.nextPeriodStart, today)
        return if (overdue > 0) overdue.toInt() else null
    }

    fun buildCycleLengthSeries(cycles: List<Cycle>): List<Int> {
        val sorted = cycles.sortedBy { it.startDate }
        if (sorted.size < 2) return emptyList()
        return buildList {
            for (i in 0 until sorted.size - 1) {
                val length = java.time.temporal.ChronoUnit.DAYS
                    .between(sorted[i].startDate, sorted[i + 1].startDate)
                    .toInt()
                if (length in MIN_PLAUSIBLE_CYCLE..MAX_PLAUSIBLE_CYCLE) add(length)
            }
        }
    }

    fun buildPeriodLengthSeries(
        cycles: List<Cycle>,
        records: List<DailyRecord>
    ): List<Int> {
        val recordsByCycle = records.filter { it.isPeriod }.groupBy { it.cycleId }
        return buildList {
            for (cycle in cycles.sortedBy { it.startDate }) {
                val length = cycle.periodLength
                    ?: recordsByCycle[cycle.id]?.size
                if (length != null && length in 1..MAX_PLAUSIBLE_PERIOD_LENGTH) add(length)
            }
        }
    }

    internal fun filterOutliers(values: List<Int>): List<Int> {
        if (values.size < 4) return values
        val sorted = values.sorted()
        val q1 = percentile(sorted, 0.25)
        val q3 = percentile(sorted, 0.75)
        val iqr = q3 - q1
        if (iqr <= 0.0) return values
        val lower = q1 - 1.5 * iqr
        val upper = q3 + 1.5 * iqr
        return values.filter { it >= lower && it <= upper }
    }

    internal fun weightedPredict(values: List<Int>, default: Int): Double {
        val n = values.size
        var totalWeight = 0.0
        var weightedSum = 0.0
        for (i in 0 until n) {
            val w = 0.5.pow((n - 1 - i).toDouble())
            weightedSum += values[i] * w
            totalWeight += w
        }
        val weightedAvg = weightedSum / totalWeight
        val shrinkWeight = when {
            n >= 5 -> 1.0
            n == 4 -> 0.85
            n == 3 -> 0.7
            n == 2 -> 0.55
            else -> 0.4
        }
        return weightedAvg * shrinkWeight + default * (1 - shrinkWeight)
    }

    internal fun computeConfidence(
        cycleLengths: List<Int>,
        periodLengths: List<Int>,
        predictedCycleLength: Int
    ): Float {
        if (cycleLengths.size < 2) return MIN_CONFIDENCE_LOW
        val stats = CycleStatistics.fromCycleLengths(cycleLengths, periodLengths)
        val mean = stats.averageCycleLength
        val sd = stats.cycleLengthStandardDeviation
        if (mean <= 0.0) return MIN_CONFIDENCE_LOW
        val cv = sd / mean
        val sampleFactor = cycleLengths.size.toDouble() / (cycleLengths.size + CONFIDENCE_HALF_SATURATION)
        val base = sampleFactor *
            (1.0 - cv.coerceAtMost(CONFIDENCE_CV_CAP))
        return base.toFloat().coerceIn(MIN_CONFIDENCE, MAX_CONFIDENCE)
    }

    private fun percentile(sorted: List<Int>, p: Double): Double {
        if (sorted.isEmpty()) return 0.0
        val rank = p * (sorted.size - 1)
        val lower = kotlin.math.floor(rank).toInt()
        val upper = kotlin.math.ceil(rank).toInt()
        if (lower == upper) return sorted[lower].toDouble()
        val frac = rank - lower
        return sorted[lower] * (1 - frac) + sorted[upper] * frac
    }

    private fun Double.roundToInt(): Int = kotlin.math.round(this).toInt()

    private companion object {
        const val DEFAULT_CYCLE_LENGTH = 28
        const val DEFAULT_PERIOD_LENGTH = 5
        const val MIN_PLAUSIBLE_CYCLE = 15
        const val MAX_PLAUSIBLE_CYCLE = 60
        const val MAX_PLAUSIBLE_PERIOD_LENGTH = 15
        const val CONFIDENCE_HALF_SATURATION = 1.0
        const val CONFIDENCE_CV_CAP = 0.5
        const val MIN_CONFIDENCE = 0.1f
        const val MAX_CONFIDENCE = 0.95f
        const val MIN_CONFIDENCE_LOW = 0.5f
    }
}