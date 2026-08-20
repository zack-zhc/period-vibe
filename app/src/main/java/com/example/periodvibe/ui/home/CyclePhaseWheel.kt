package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.theme.CalendarFertileDark
import com.example.periodvibe.ui.theme.CalendarFertileLight
import com.example.periodvibe.ui.theme.CalendarLutealDark
import com.example.periodvibe.ui.theme.CalendarLutealLight
import com.example.periodvibe.ui.theme.CalendarOvulationDark
import com.example.periodvibe.ui.theme.CalendarOvulationLight
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Material 3 Expressive 分段圆环进度条
// 4 段相位弧按天数比例分配，每段两端圆角、段间留隙；
// 当前阶段以 Material Expressive 波浪进度条同款的流动波浪带填充（中心线正弦起伏，随相位沿弧流动），
// 当前日期处标注圆点。全部动效基于 spring 物理，深度用色调分层，不使用阴影。

private const val SEGMENT_GAP_DEGREES = 4f
private val RING_PADDING = 5.dp
private val MARKER_RING_RADIUS = 7.dp
private val MARKER_CORE_RADIUS = 5.5.dp
private const val WAVE_PERIOD_DEGREES = 26f
private val WAVE_AMPLITUDE = 2.5.dp
private const val WAVE_DURATION_MS = 1300
private val DEG_TO_RAD = PI.toFloat() / 180f

internal data class PhaseSegment(
    val phase: CyclePhase,
    val startDay: Int,
    val endDay: Int
)

// 与 GetHomeDataUseCase.determinePhase 保持一致的相位边界，带 clamp 保证每段至少 1 天
internal fun buildPhaseSegments(cycleLength: Int, periodLength: Int): List<PhaseSegment> {
    val c = cycleLength.coerceAtLeast(2)
    val p = periodLength.coerceIn(1, c - 1)
    val mEnd = p
    val fEnd = (c - 17).coerceAtLeast(p + 1)
    val oEnd = (c - 11).coerceAtLeast(fEnd + 1)
    val lEnd = c
    return listOf(
        PhaseSegment(CyclePhase.MENSTRATION, 1, mEnd),
        PhaseSegment(CyclePhase.FOLLICULAR, mEnd + 1, fEnd),
        PhaseSegment(CyclePhase.OVULATION, fEnd + 1, oEnd),
        PhaseSegment(CyclePhase.LUTEAL, oEnd + 1, lEnd)
    )
}

// 当前阶段已完成占比（0..1），供下一阶段卡的波浪进度条使用
internal fun phaseProgress(
    cycleDay: Int,
    cycleLength: Int,
    periodLength: Int,
    phase: CyclePhase
): Float {
    val segment = buildPhaseSegments(cycleLength, periodLength)
        .firstOrNull { it.phase == phase } ?: return 0f
    val day = cycleDay.coerceIn(segment.startDay, segment.endDay)
    val length = (segment.endDay - segment.startDay + 1).coerceAtLeast(1)
    return ((day - segment.startDay + 1).toFloat() / length).coerceIn(0f, 1f)
}

// 轮盘分段配色：复用日历相位配色，四个阶段色相充分分离，保证明暗主题下都能分辨
private fun accentColor(phase: CyclePhase, isDark: Boolean): Color = when (phase) {
    CyclePhase.MENSTRATION -> if (isDark) CalendarPeriodDark else CalendarPeriodLight
    CyclePhase.FOLLICULAR, CyclePhase.FERTILE -> if (isDark) CalendarFertileDark else CalendarFertileLight
    CyclePhase.OVULATION -> if (isDark) CalendarOvulationDark else CalendarOvulationLight
    CyclePhase.LUTEAL, CyclePhase.SAFE -> if (isDark) CalendarLutealDark else CalendarLutealLight
}

// 预测模式下易孕/安全期没有独立弧段，映射到对应相位弧高亮
private fun emphasisSegmentFor(currentPhase: CyclePhase): CyclePhase = when (currentPhase) {
    CyclePhase.FERTILE -> CyclePhase.FOLLICULAR
    CyclePhase.SAFE -> CyclePhase.LUTEAL
    else -> currentPhase
}

@Composable
fun CyclePhaseWheel(
    cycleDay: Int,
    cycleLength: Int,
    periodLength: Int,
    currentPhase: CyclePhase,
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 240.dp,
    strokeWidth: Dp = 18.dp,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    // 依据实际生效主题（含手动明暗/动态色覆盖）选择日历配色
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val emphasized = emphasisSegmentFor(currentPhase)
    val currentAccent by animateColorAsState(
        targetValue = accentColor(currentPhase, isDark),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "currentAccent"
    )
    val validLength = cycleLength.coerceAtLeast(1)
    val animatedFraction by animateFloatAsState(
        targetValue = ((cycleDay - 0.5f).coerceAtLeast(0.5f) / validLength.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dayMarker"
    )
    val segments = remember(cycleLength, periodLength) {
        buildPhaseSegments(cycleLength, periodLength)
    }

    // 阶段切换时强调弧弹性"膨胀"入场
    val emphasisGrow = remember(emphasized) { Animatable(0.7f) }
    LaunchedEffect(emphasized) {
        emphasisGrow.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // 波纹相位：沿弧持续平移，形成水波流动
    val waveTransition = rememberInfiniteTransition(label = "waveFlow")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = WAVE_DURATION_MS, easing = LinearEasing)
        ),
        label = "wavePhase"
    )

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidthPx = strokeWidth.toPx()
            val emphasizedWidthPx = strokeWidthPx + 4.dp.toPx() * emphasisGrow.value
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)

            val arcOuter = size.toPx() / 2f - RING_PADDING.toPx()
            val arcRadius = arcOuter - strokeWidthPx / 2f
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val markerAngleDeg = -90f + animatedFraction * 360f

            for (segment in segments) {
                val startAngle = (segment.startDay - 1).toFloat() / validLength.toFloat() * 360f - 90f + SEGMENT_GAP_DEGREES
                val sweep = (segment.endDay - segment.startDay + 1).toFloat() / validLength.toFloat() * 360f - SEGMENT_GAP_DEGREES * 2f
                if (sweep <= 0f) continue

                val isEmphasized = segment.phase == emphasized
                val segmentAccent = accentColor(segment.phase, isDark)
                val segmentWidthPx = if (isEmphasized) emphasizedWidthPx else strokeWidthPx
                val roundStyle = Stroke(width = segmentWidthPx, cap = StrokeCap.Round)

                // 底弧：两端圆角；非强调段以足够透明度保证色相可辨
                drawArc(
                    color = segmentAccent.copy(alpha = if (isEmphasized) 0.30f else 0.50f),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = roundStyle,
                    size = arcSize,
                    topLeft = arcTopLeft
                )

                if (isEmphasized) {
                    val segmentEndAngle = startAngle + sweep
                    val filledEndAngle = markerAngleDeg.coerceIn(startAngle, segmentEndAngle)
                    val filledSweep = (filledEndAngle - startAngle).coerceAtLeast(0f)

                    // 波纹填充带：中心线随正弦起伏（包络两端归零、中间最大），Stroke 圆角渲染成
                    // 流动的波浪带，等效 Material Expressive 波浪进度条效果
                    if (filledSweep > 0f) {
                        val amp = WAVE_AMPLITUDE.toPx()
                        val waveK = 360f / WAVE_PERIOD_DEGREES
                        val centerline = Path()
                        var deg = startAngle
                        var first = true
                        while (deg <= filledEndAngle) {
                            val envelope = sin(PI.toFloat() * (deg - startAngle) / filledSweep)
                            val rad = deg * DEG_TO_RAD
                            val r = arcRadius + amp * envelope * sin(rad * waveK + wavePhase)
                            val x = center.x + r * cos(rad)
                            val y = center.y + r * sin(rad)
                            if (first) {
                                centerline.moveTo(x, y)
                                first = false
                            } else {
                                centerline.lineTo(x, y)
                            }
                            deg += 2f
                        }
                        drawPath(
                            path = centerline,
                            color = segmentAccent,
                            style = Stroke(width = segmentWidthPx, cap = StrokeCap.Round)
                        )
                    }

                    // 剩余部分：柔化
                    drawArc(
                        color = segmentAccent.copy(alpha = 0.60f),
                        startAngle = filledEndAngle,
                        sweepAngle = (segmentEndAngle - filledEndAngle).coerceAtLeast(0f),
                        useCenter = false,
                        style = roundStyle,
                        size = arcSize,
                        topLeft = arcTopLeft
                    )
                }
            }

            // 当日圆点：强调色外环 + 卡片底色核心（静态）
            val angleRad = markerAngleDeg * DEG_TO_RAD
            val markerPos = Offset(
                center.x + arcRadius * cos(angleRad),
                center.y + arcRadius * sin(angleRad)
            )
            drawCircle(
                color = currentAccent,
                radius = MARKER_RING_RADIUS.toPx(),
                center = markerPos,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = containerColor,
                radius = MARKER_CORE_RADIUS.toPx(),
                center = markerPos
            )
        }

        content()
    }
}