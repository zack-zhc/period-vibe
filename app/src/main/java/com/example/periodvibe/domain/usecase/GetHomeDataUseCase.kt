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

/**
 * 首页数据（逻辑层）。
 *
 * 只产出"事实 + 已算好的派生值"，不产出任何文案/颜色：
 *   · 相位天数由 domain 的 [phaseWindowForDay] 统一算出（与设置里的黄体期一致），
 *     UI 不再自己再切一遍，避免"阶段名和阶段天数各按一套口径"；
 *   · [today] 在这里定一次，UI 全屏共用（不再各自 `LocalDate.now()`）。
 */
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
            // 本次发射的唯一时钟：所有派生都基于它，跨零点由 HomeViewModel 重新取数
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
                    // 用预测经期长度而不是"周期存储值 ?: 5"：进行中周期的 periodLength 要到
                    // 结束经期才写入（常为 null），若按 5 天切相位，会和下方时间线（用预测值）
                    // 在同一天给出不同阶段。两者必须同源。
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
            // 样本不足 2 个周期时不给可信度：首页据此不展示
            // （这条判断原先写在 Composable 的 ConfidenceRow 里，属于领域约定）
            val confidence = if (confidenceSampleCount >= 2) prediction?.confidenceLevel else null

            // 首页 Hero 柱状图：可滚动的每日事实（UI 一次只露 7 根，滚轮前后拨动）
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
                // 点选柱状图某一天时，UI 直接读这一天的完整记录（症状/情绪/备注）
                weekRecords = records.filter { it.date in weekDates }.associateBy { it.date },
                confidence = confidence,
                confidenceSampleCount = confidenceSampleCount,
                // 经期进行中且已超过"预测经期长度 + 2 天"：首页提示用户是否已经结束
                suggestEndPeriod = cycleInfo != null &&
                    cycleInfo.cycle.isCurrentCycle &&
                    cycleInfo.dayInCycle > periodLength + 2
            )
        }
    }

    /** 相位窗口（周期第几天，闭区间）——首页环/详情/时间线共用的一份口径。 */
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

    /**
     * 没有进行中周期时：用预测窗口换算成"周期第几天"。
     *
     * 判定顺序必须与 [CyclePhase.fromDate] 的预测分支保持一致（排卵窗口包含于易孕窗口，
     * 先判排卵、再判易孕、再判下次经期，其余为安全期），否则会出现
     * "阶段名说易孕期、阶段天数却按排卵窗口算"的自我矛盾。
     */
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
                // 今天已经进入"下一周期"的预计经期：坐标要接着上一周期算（c+1 起），
                // 否则 UI 的 phaseDayIndex = cycleDay - startDay + 1 会恒等于最后一天
                startDay = cycleLength + 1,
                endDay = cycleLength + periodLength
            )
            else -> {
                // 安全期没有单一窗口：退回当日所属的四段相位窗口，只用于展示"第 X 天 / 共 Y 天"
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

        // 预测窗口能给出相位时以它为准；没有预测时退回 SAFE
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

    /**
     * 首页渲染所需的领域事实与派生值。
     *
     * 注意：这里刻意不包含文案、颜色或 Composable 专用结构；需要展示的
     * 派生值（阶段起止天、可信度、是否建议结束经期）都在领域层算好。
     */
    data class HomeData(
        /** 本次计算使用的"今天"（逻辑层唯一时钟来源） */
        val today: LocalDate,
        val cycleInfo: CycleInfo?,
        val cycleLength: Int,
        val periodLength: Int,
        /** 当前阶段的起止天（周期第几天，闭区间；无数据时为 1..cycleLength） */
        val phaseStartDay: Int,
        val phaseEndDay: Int,
        /** 设置里的黄体期天数（已钳制）：时间线做未来相位投影时用 */
        val lutealPhase: Int,
        val ovulationDate: LocalDate?,
        /** 预测已过经期开始日但仍未记录新周期的推迟天数（>0 有效） */
        val overdueDays: Int? = null,
        /** 今天是否已有日常记录（首页记录入口的图标状态用） */
        val hasTodayRecord: Boolean = false,
        /** 以今天为中心、前后各三天的每日事实（首页 Hero 柱状图） */
        val weekBars: List<HomeWeekBar> = emptyList(),
        /** 柱状图窗口内已有的完整日常记录（点选某天时展示详情） */
        val weekRecords: Map<LocalDate, DailyRecord> = emptyMap(),
        /** 预测可信度（样本不足 2 个周期时为 null） */
        val confidence: Prediction.ConfidenceLevel? = null,
        /** 参与可信度计算的周期长度样本数 */
        val confidenceSampleCount: Int = 0,
        /** 经期已超过预测长度 +2 天：首页提示"是否已结束" */
        val suggestEndPeriod: Boolean = false
    )
}
