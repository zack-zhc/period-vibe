package com.example.periodvibe.ui.home

import com.example.periodvibe.domain.model.CyclePhase

// ============================================================================
// 周期相位分段：纯区间/几何计算，无 Compose 依赖
// ----------------------------------------------------------------------------
// 从原 CyclePhaseWheel.kt 拆分而来。首页改版（Phase Sky）之后，四段相位环组件
// 已不再使用，但**分段口径**必须继续与日历、预测保持一致，因此把这部分留在这里：
//   · buildPhaseSegments：把周期切成 经期 / 卵泡 / 排卵 / 黄体 四段（天为单位）
//   · segmentArcs：四段对应的圆弧角度（-90° 起顺时针，段间留隙）
//   · phaseForDay：某一天属于哪一段
//   · emphasisPhaseFor：预测模式下把"易孕/安全"落到对应的四段之一
// 首页的倒计时环、28 天时间线都从这里取数据。
// ============================================================================

/** 段与段之间的角度缺口（度）。两端各收一半，超短段会按比例缩小缺口 */
private const val SEGMENT_GAP_DEGREES = 4f

internal data class PhaseSegment(
    val phase: CyclePhase,
    val startDay: Int,
    val endDay: Int
)

/**
 * 四段相位分界（与 `GetHomeDataUseCase.determinePhase` 口径一致）。
 *
 * clamp 保证四段各至少 1 天（周期够长时），避免极端经期设置把某段挤成 0 天：
 * 例如 45 天周期 + 1 天经期，或 15 天周期 + 14 天经期。
 */
internal fun buildPhaseSegments(cycleLength: Int, periodLength: Int): List<PhaseSegment> {
    val c = cycleLength.coerceAtLeast(2)
    val p = periodLength.coerceIn(1, c - 1)
    val mEnd = p.coerceAtMost((c - 3).coerceAtLeast(1))
    val fEnd = (c - 17).coerceAtLeast(mEnd + 1).coerceAtMost((c - 2).coerceAtLeast(mEnd + 1))
    val oEnd = (c - 11).coerceAtLeast(fEnd + 1).coerceAtMost((c - 1).coerceAtLeast(fEnd + 1))
    val lEnd = c
    return listOf(
        PhaseSegment(CyclePhase.MENSTRATION, 1, mEnd),
        PhaseSegment(CyclePhase.FOLLICULAR, mEnd + 1, fEnd),
        PhaseSegment(CyclePhase.OVULATION, fEnd + 1, oEnd),
        PhaseSegment(CyclePhase.LUTEAL, oEnd + 1, lEnd)
    )
}

internal data class SegmentArc(
    val phase: CyclePhase,
    val startAngle: Float,
    val sweep: Float
)

/**
 * 各段圆弧：-90°（12 点）起顺时针；段两端留隙随弧段角宽自适应收缩，
 * 保证超短段（长周期下 1 天经期）扣隙后仍有可见 sweep，不会整段消失。
 */
internal fun segmentArcs(cycleLength: Int, periodLength: Int): List<SegmentArc> {
    val length = cycleLength.coerceAtLeast(1).toFloat()
    return buildPhaseSegments(cycleLength, periodLength).map { segment ->
        val segDegrees = (segment.endDay - segment.startDay + 1).toFloat() / length * 360f
        val gap = SEGMENT_GAP_DEGREES.coerceAtMost(segDegrees * 0.25f)
        SegmentArc(
            phase = segment.phase,
            startAngle = (segment.startDay - 1).toFloat() / length * 360f - 90f + gap,
            sweep = segDegrees - gap * 2f
        )
    }
}

/** 某一天所属的相位段（与轮盘/时间线一致） */
internal fun phaseForDay(day: Int, cycleLength: Int, periodLength: Int): CyclePhase =
    buildPhaseSegments(cycleLength, periodLength)
        .firstOrNull { day in it.startDay..it.endDay }?.phase ?: CyclePhase.LUTEAL

/**
 * 预测模式下易孕/安全期没有独立弧段：按当日在周期中的位置落到对应四段之一。
 * （首页不在环上画四段了，但时间线与文案仍需要这个映射。）
 */
internal fun emphasisPhaseFor(
    cycleDay: Int,
    cycleLength: Int,
    periodLength: Int,
    currentPhase: CyclePhase
): CyclePhase = when (currentPhase) {
    CyclePhase.FERTILE, CyclePhase.SAFE -> buildPhaseSegments(cycleLength, periodLength)
        .firstOrNull { cycleDay in it.startDay..it.endDay }
        ?.phase ?: emphasisFallback(currentPhase)

    else -> currentPhase
}

/** cycleDay 越界（如推迟超过预测周期）时回退到语义相位 */
private fun emphasisFallback(phase: CyclePhase): CyclePhase = when (phase) {
    CyclePhase.FERTILE -> CyclePhase.OVULATION
    else -> CyclePhase.LUTEAL
}
