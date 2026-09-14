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
            // 优先看当天是否有经期记录
            if (dailyRecord?.isPeriod == true) {
                return MENSTRATION
            }

            if (currentCycle != null && currentCycle.isCurrentCycle) {
                val cycleDay = Period.between(currentCycle.startDate, date).days
                val periodLength = currentCycle.periodLength ?: 5
                val cycleLength = currentCycle.cycleLength ?: 28
                val effLuteal = lutealPhase.coerceIn(10, 16)

                return when {
                    cycleDay < periodLength -> MENSTRATION
                    cycleDay < cycleLength - effLuteal - 3 -> FOLLICULAR
                    cycleDay < cycleLength - effLuteal + 3 -> OVULATION
                    else -> LUTEAL
                }
            }

            prediction?.let {
                return when {
                    date in it.fertileWindow -> FERTILE
                    date in it.ovulationWindow -> OVULATION
                    date in it.nextPeriodStart..it.nextPeriodEnd -> MENSTRATION
                    else -> SAFE
                }
            }

            return SAFE
        }
    }
}
