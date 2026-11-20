package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CycleInfo
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.prediction.CyclePredictionEngine
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import java.time.LocalDate
import java.time.Period

class GetHomeDataUseCase @Inject constructor(
    private val cycleRepository: CycleRepository,
    private val settingsRepository: com.example.periodvibe.data.repository.SettingsRepository,
    private val predictionEngine: CyclePredictionEngine
) {

    operator fun invoke(): Flow<HomeData> {
        return kotlinx.coroutines.flow.combine(
            cycleRepository.getAllCycles(),
            cycleRepository.getAllDailyRecords(),
            settingsRepository.getSettings()
        ) { cycles, records, settings ->
            val cycleInfo = if (cycles.isEmpty()) {
                null
            } else {
                val currentCycle = cycles.firstOrNull { it.isCurrentCycle }

                if (currentCycle != null) {
                    createCurrentCycleInfo(currentCycle, cycles, records, settings)
                } else {
                    val latestCycle = cycles.maxByOrNull { it.startDate }
                    if (latestCycle != null) {
                        createPredictionBasedInfo(latestCycle, cycles, records, settings)
                    } else {
                        null
                    }
                }
            }

            val today = LocalDate.now()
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

            val (cycleLength, phaseInfo, ovulationDate) = if (cycles.isEmpty()) {
                Triple(predictionEngine.predictCycleLength(emptyList(), settings), null, null)
            } else {
                val currentCycle = cycles.firstOrNull { it.isCurrentCycle }
                val lutealPhase = effectiveLutealPhase(settings)
                val today = LocalDate.now()
                if (currentCycle != null) {
                    val dayInCycle = Period.between(currentCycle.startDate, today).days + 1
                    val cycleLength = predictionEngine.predictCycleLength(cycles, settings)
                    val phaseInfo = getPhaseInfo(currentCycle, dayInCycle, cycleLength, lutealPhase)
                    val ovulationDate = currentCycle.startDate.plusDays((cycleLength - lutealPhase).toLong())
                    Triple(cycleLength, phaseInfo, ovulationDate)
                } else {
                    val latestCycle = cycles.maxByOrNull { it.startDate }
                    if (latestCycle != null) {
                        val prediction = predictionEngine.predict(cycles, records, settings)
                        val today2 = LocalDate.now()
                        val dayInCycle = Period.between(latestCycle.startDate, today2).days + 1
                        val phaseInfo = prediction?.let { getPhaseInfoForPrediction(it, latestCycle.startDate, dayInCycle) }
                        Triple(
                            prediction?.predictedCycleLength ?: predictionEngine.predictCycleLength(cycles, settings),
                            phaseInfo,
                            prediction?.ovulationDate
                        )
                    } else {
                        Triple(predictionEngine.predictCycleLength(emptyList(), settings), null, null)
                    }
                }
            }

            val periodLength = if (cycles.isEmpty()) {
                predictionEngine.predictPeriodLength(emptyList(), emptyList(), settings)
            } else {
                val currentCycle = cycles.firstOrNull { it.isCurrentCycle }
                if (currentCycle != null) {
                    predictionEngine.predictPeriodLength(cycles, records, settings)
                } else {
                    val latestCycle = cycles.maxByOrNull { it.startDate }
                    if (latestCycle != null) {
                        predictionEngine.predict(cycles, records, settings)?.predictedPeriodLength
                            ?: predictionEngine.predictPeriodLength(cycles, records, settings)
                    } else {
                        5
                    }
                }
            }

            HomeData(
                cycleInfo = cycleInfo,
                totalCycles = cycles.size,
                hasData = cycles.isNotEmpty(),
                cycleLength = cycleLength,
                periodLength = periodLength,
                currentPhaseStartDay = phaseInfo?.startDay ?: 1,
                currentPhaseEndDay = phaseInfo?.endDay ?: 28,
                nextPhase = phaseInfo?.nextPhase,
                daysUntilNextPhase = phaseInfo?.let { it.endDay - (cycleInfo?.dayInCycle ?: 1) + 1 } ?: 0,
                ovulationDate = ovulationDate,
                overdueDays = overdueDays,
                // 今天是否已有记录：首页悬浮记录钮据此在 +（新建）/ 铅笔（编辑）之间换形
                hasTodayRecord = records.any { it.date == today },
                // 预测可信度（置信度 + 参与计算的周期长度样本数）：首页"下次经期"下方一句说明
                confidence = if (cycles.isEmpty()) null else {
                    predictionEngine.predict(cycles, records, settings)?.confidenceLevel
                },
                confidenceSampleCount = if (cycles.isEmpty()) 0 else {
                    predictionEngine.buildCycleLengthSeries(cycles).size
                },
                // 经期进行中且已超过"预测经期长度 + 2 天"：提示用户是否已经结束（带结束日选择）
                suggestEndPeriod = cycleInfo != null &&
                    cycleInfo.cycle.isCurrentCycle &&
                    cycleInfo.dayInCycle > periodLength + 2
            )
        }
    }

    private fun createCurrentCycleInfo(
        cycle: Cycle,
        cycles: List<Cycle>,
        records: List<com.example.periodvibe.domain.model.DailyRecord>,
        settings: com.example.periodvibe.domain.model.Settings?
    ): CycleInfo {
        val today = LocalDate.now()
        val dayInCycle = Period.between(cycle.startDate, today).days + 1
        val cycleLength = predictionEngine.predictCycleLength(cycles, settings)
        val lutealPhase = effectiveLutealPhase(settings)
        val phase = determinePhase(cycle, dayInCycle, cycleLength, lutealPhase)
        val daysUntilNextPeriod = cycleLength - dayInCycle

        return CycleInfo(
            cycle = cycle,
            phase = phase,
            dayInCycle = dayInCycle,
            daysUntilNextPeriod = if (daysUntilNextPeriod > 0) daysUntilNextPeriod else null,
            prediction = null
        )
    }

    private fun createPredictionBasedInfo(
        latestCycle: Cycle,
        cycles: List<Cycle>,
        records: List<com.example.periodvibe.domain.model.DailyRecord>,
        settings: com.example.periodvibe.domain.model.Settings?
    ): CycleInfo {
        val today = LocalDate.now()
        val prediction = predictionEngine.predict(cycles, records, settings)
        val daysUntilNextPeriod = prediction?.let { Period.between(today, it.nextPeriodStart).days }

        val phase = prediction?.let { CyclePhase.fromDate(today, it, null, lutealPhase = effectiveLutealPhase(settings)) } ?: CyclePhase.SAFE
        val dayInCycle = Period.between(latestCycle.startDate, today).days + 1

        return CycleInfo(
            cycle = latestCycle,
            phase = phase,
            dayInCycle = dayInCycle,
            daysUntilNextPeriod = if (daysUntilNextPeriod != null && daysUntilNextPeriod > 0) daysUntilNextPeriod else null,
            prediction = prediction
        )
    }

    private fun determinePhase(
        cycle: Cycle,
        dayInCycle: Int,
        cycleLength: Int,
        lutealPhase: Int
    ): CyclePhase {
        val periodLength = cycle.periodLength ?: 5

        return when {
            dayInCycle <= periodLength -> CyclePhase.MENSTRATION
            dayInCycle <= cycleLength - lutealPhase - 3 -> CyclePhase.FOLLICULAR
            dayInCycle <= cycleLength - lutealPhase + 3 -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }
    }

    private data class PhaseInfo(
        val phase: CyclePhase,
        val startDay: Int,
        val endDay: Int,
        val nextPhase: CyclePhase
    )

    private fun getPhaseInfo(
        cycle: Cycle,
        dayInCycle: Int,
        cycleLength: Int,
        lutealPhase: Int
    ): PhaseInfo {
        val periodLength = cycle.periodLength ?: 5

        return when {
            dayInCycle <= periodLength -> PhaseInfo(
                phase = CyclePhase.MENSTRATION,
                startDay = 1,
                endDay = periodLength,
                nextPhase = CyclePhase.FOLLICULAR
            )
            dayInCycle <= cycleLength - lutealPhase - 3 -> PhaseInfo(
                phase = CyclePhase.FOLLICULAR,
                startDay = periodLength + 1,
                endDay = cycleLength - lutealPhase - 3,
                nextPhase = CyclePhase.OVULATION
            )
            dayInCycle <= cycleLength - lutealPhase + 3 -> PhaseInfo(
                phase = CyclePhase.OVULATION,
                startDay = cycleLength - lutealPhase - 2,
                endDay = cycleLength - lutealPhase + 3,
                nextPhase = CyclePhase.LUTEAL
            )
            else -> PhaseInfo(
                phase = CyclePhase.LUTEAL,
                startDay = cycleLength - lutealPhase + 4,
                endDay = cycleLength,
                nextPhase = CyclePhase.MENSTRATION
            )
        }
    }

    private fun getPhaseInfoForPrediction(
        prediction: Prediction,
        latestCycleStart: LocalDate,
        dayInCycle: Int
    ): PhaseInfo {
        val cycleLength = prediction.predictedCycleLength
        val periodLength = prediction.predictedPeriodLength
        val today = LocalDate.now()

        // 把排卵窗口的起止日期换算成周期第几天（用于展示每个阶段的起止天数）
        fun dayOf(date: LocalDate): Int =
            Period.between(latestCycleStart, date).days + 1

        val ovulationStartDay = dayOf(prediction.ovulationWindow.start)
        val ovulationEndDay = dayOf(prediction.ovulationWindow.endInclusive)
        val fertileEndDay = dayOf(prediction.fertileWindow.endInclusive)

        return when {
            today in prediction.nextPeriodStart..prediction.nextPeriodEnd -> PhaseInfo(
                phase = CyclePhase.MENSTRATION,
                startDay = 1,
                endDay = periodLength,
                nextPhase = CyclePhase.FOLLICULAR
            )
            today in prediction.fertileWindow && today !in prediction.ovulationWindow -> PhaseInfo(
                phase = CyclePhase.FERTILE,
                startDay = periodLength + 1,
                endDay = (ovulationStartDay - 1).coerceAtLeast(periodLength + 1),
                nextPhase = CyclePhase.OVULATION
            )
            today in prediction.ovulationWindow -> PhaseInfo(
                phase = CyclePhase.OVULATION,
                startDay = ovulationStartDay,
                endDay = ovulationEndDay,
                nextPhase = CyclePhase.LUTEAL
            )
            else -> PhaseInfo(
                phase = CyclePhase.LUTEAL,
                startDay = (fertileEndDay + 1).coerceAtMost(cycleLength),
                endDay = cycleLength,
                nextPhase = CyclePhase.MENSTRATION
            )
        }
    }

    /** 从设置中读取黄体期天数并钳制在合理范围（10~16），防止脏数据破坏相位计算。 */
    private fun effectiveLutealPhase(settings: com.example.periodvibe.domain.model.Settings?): Int {
        return (settings?.lutealPhaseDefault ?: 14).coerceIn(10, 16)
    }

    data class HomeData(
        val cycleInfo: CycleInfo?,
        val totalCycles: Int,
        val hasData: Boolean,
        val cycleLength: Int,
        val periodLength: Int,
        val currentPhaseStartDay: Int,
        val currentPhaseEndDay: Int,
        val nextPhase: CyclePhase?,
        val daysUntilNextPhase: Int,
        val ovulationDate: LocalDate?,
        // 预测已过经期开始日但仍未记录新周期的推迟天数（>0 有效，null 表示未推迟）
        val overdueDays: Int? = null,
        // 今天是否已有日常记录（首页记录入口的图标状态用）
        val hasTodayRecord: Boolean = false,
        // 预测可信度（由样本量与周期长度变异系数决定）；样本不足时为 null
        val confidence: Prediction.ConfidenceLevel? = null,
        // 参与可信度计算的周期长度样本数（< 2 时不在首页展示）
        val confidenceSampleCount: Int = 0,
        // 经期已超过预测长度 +2 天：首页提示"是否已结束"
        val suggestEndPeriod: Boolean = false
    )
}
