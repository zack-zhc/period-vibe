package com.example.periodvibe.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.Period

@Immutable
enum class CyclePhase(
    val color: String
) {
    MENSTRATION("#FF6B6B"),
    FOLLICULAR("#95E1D3"),
    OVULATION("#4ECDC4"),
    LUTEAL("#FFB6C1"),
    FERTILE("#FFB6C1"),
    SAFE("#95E1D3");

    companion object {
        fun fromDate(
            date: LocalDate,
            prediction: Prediction?,
            currentCycle: Cycle?,
            dailyRecord: DailyRecord? = null,
            lutealPhase: Int = 14
        ): CyclePhase {
            if (dailyRecord?.isPeriod == true) {
                return MENSTRATION
            }

            if (currentCycle != null && currentCycle.isCurrentCycle) {
                val cycleDay = Period.between(currentCycle.startDate, date).days + 1
                val periodLength = prediction?.predictedPeriodLength ?: currentCycle.periodLength ?: 5
                val cycleLength = prediction?.predictedCycleLength ?: currentCycle.cycleLength ?: 28
                return phaseWindowForDay(cycleDay, cycleLength, periodLength, lutealPhase)?.phase
                    ?: if (cycleDay <= 0) MENSTRATION else LUTEAL
            }

            prediction?.let {
                return when {
                    date in it.ovulationWindow -> OVULATION
                    date in it.fertileWindow -> FERTILE
                    date in it.nextPeriodStart..it.nextPeriodEnd -> MENSTRATION
                    else -> SAFE
                }
            }

            return SAFE
        }
    }
}
