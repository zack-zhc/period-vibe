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
                val cycleDay = Period.between(currentCycle.startDate, date).days + 1
                // 优先用预测值：进行中周期的 periodLength 要到结束经期才写入（常为 null），
                // 若退回 5 天，会和首页/时间线的预测口径分叉
                val periodLength = prediction?.predictedPeriodLength ?: currentCycle.periodLength ?: 5
                val cycleLength = prediction?.predictedCycleLength ?: currentCycle.cycleLength ?: 28
                // 与首页环 / 28 天时间线共用 domain 的相位窗口，避免同一天在两处得到不同阶段
                return phaseWindowForDay(cycleDay, cycleLength, periodLength, lutealPhase)?.phase
                    ?: if (cycleDay <= 0) MENSTRATION else LUTEAL
            }

            prediction?.let {
                return when {
                    // 易孕窗口包含排卵窗口，必须先判排卵，否则 OVULATION 永远不可达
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
