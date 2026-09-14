package com.example.periodvibe.domain.prediction

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.Settings
import kotlin.math.pow
import javax.inject.Inject
import java.time.LocalDate

/**
 * 多周期自适应预测引擎（纯函数，无 Android 依赖）。
 *
 * 相比旧逻辑（只看最新一个周期长度、写死 confidence、三处重复且基准不一致）：
 * 1. 周期长度序列来自相邻周期 startDate 的差值（与 GetHistoryDataUseCase 语义一致），
 *    而非依赖可能为 null 的周期存储值（Cycle.complete 会把 cycleLength 置空）。
 * 2. 对序列做 IQR 离群值过滤，防止误记污染。
 * 3. 指数加权平均突出近期趋势；样本不足时向默认值收缩（保守估计）。
 * 4. confidence 由样本数 + 周期长度变异系数共同决定，替代写死常量。
 * 5. 统一以最新周期的 startDate 作为预测基准，保证首页 / 日历 / 通知结果一致。
 */
class CyclePredictionEngine @Inject constructor() {

    /**
     * 预测周期长度（两次经期开始日的间隔天数）。
     * - `autoCalculateCycle == false` 时直接用设置默认值（尊重手动覆盖）。
     * - 无有效历史长度时回退默认值。
     */
    fun predictCycleLength(
        cycles: List<Cycle>,
        settings: Settings?
    ): Int {
        val inferredRange = settings?.cycleLengthRange
            ?: (MIN_PLAUSIBLE_CYCLE..MAX_PLAUSIBLE_CYCLE)
        // 尊重手动覆盖：关闭自动计算时直接使用用户设置的默认值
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

    /**
     * 预测经期长度（天数）。
     * 序列来源：优先周期的 periodLength 存储值，否则用该周期 isPeriod 记录数。
     */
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

    /**
     * 生成完整预测。无周期数据时返回 null。
     * 统一基准：latestCycle.startDate + predictedCycleLength。
     */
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
        // 黄体期天数（排卵到下次经期的固定间隔），取决定位排卵日/窗口的基准
        val lutealPhase = (settings?.lutealPhaseDefault ?: DEFAULT_LUTEAL_PHASE)
            .coerceIn(MIN_LUTEAL_PHASE, MAX_LUTEAL_PHASE)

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

    /**
     * 预测"随时间消散"降级：已过预测经期开始日但仍未记录新周期的推迟天数。
     *
     * - [hasCurrentCycle] 为 true：当前进行中周期已超过预测周期长度 → dayInCycle - cycleLength。
     * - [hasCurrentCycle] 为 false（全部周期已完成，预测模式）：今天晚于 predictedNextPeriodStart。
     * - 今天已有经期记录（用户已来月经）不视为推迟，返回 null。
     */
    fun overdueDays(
        cycles: List<Cycle>,
        records: List<DailyRecord>,
        settings: Settings?,
        today: LocalDate = LocalDate.now(),
        hasCurrentCycle: Boolean
    ): Int? {
        // 今天已有经期记录：用户已开始经期，不视为推迟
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

    /**
     * 相邻周期 startDate 差值构成的周期长度序列（按时间升序；最后一个周期无后继不产生长度）。
     * 返回前用合理绝对范围做第一道过滤，防止极端误记扭曲后续 IQR。
     */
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

    /** 经期长度序列：周期 periodLength 存储值或 isPeriod 记录数。 */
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

    /**
     * IQR 离群值过滤。样本 < 4 时不做过滤（避免误删真实长/短周期用户的少量数据）。
     */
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

    /**
     * 指数加权平均（近期权重最高）+ 样本不足时向默认值收缩。
     * 权重 w_i = 0.5^(n-1-i)，i 为距今序号（i=0 最早）。
     */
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
        // 样本越少就越向默认值收缩，避免少数样本过度主导
        val shrinkWeight = when {
            n >= 5 -> 1.0
            n == 4 -> 0.85
            n == 3 -> 0.7
            n == 2 -> 0.55
            else -> 0.4
        }
        return weightedAvg * shrinkWeight + default * (1 - shrinkWeight)
    }

    /** 由样本数与周期长度变异系数决定 confidence（数据量越大、越规律 → 越高）。 */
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
        // 样本饱和因子 n/(n+1)：4~5 个样本即可到 0.8/0.83，样本太少自动压低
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
        const val DEFAULT_LUTEAL_PHASE = 14
        const val MIN_LUTEAL_PHASE = 10
        const val MAX_LUTEAL_PHASE = 16
        const val MIN_PLAUSIBLE_CYCLE = 15
        const val MAX_PLAUSIBLE_CYCLE = 60
        const val MAX_PLAUSIBLE_PERIOD_LENGTH = 15
        // confidence 参数
        const val CONFIDENCE_HALF_SATURATION = 1.0
        const val CONFIDENCE_CV_CAP = 0.5
        const val MIN_CONFIDENCE = 0.1f
        const val MAX_CONFIDENCE = 0.95f
        const val MIN_CONFIDENCE_LOW = 0.5f
    }
}