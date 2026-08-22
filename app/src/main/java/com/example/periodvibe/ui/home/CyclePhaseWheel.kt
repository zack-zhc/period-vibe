package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
private val MARKER_RING_RADIUS = 10.dp
private val MARKER_CORE_RADIUS = 8.dp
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
    strokeWidth: Dp = 10.dp,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    // 依据实际生效主题（含手动明暗/动态色覆盖）选择日历配色
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val trackColor = MaterialTheme.colorScheme.surfaceContainer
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
            // 活动段加粗（随 emphasisGrow 弹性膨胀），非活动段保持基线细宽度
            val activeWidthPx = strokeWidthPx * 2f * emphasisGrow.value
            val trackWidthPx = 5.dp.toPx()
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)

            val arcOuter = size.toPx() / 2f - RING_PADDING.toPx()
            val arcRadius = arcOuter - strokeWidthPx / 2f
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val markerAngleDeg = -90f + animatedFraction * 360f

            // 背景细轨道：浅色 surface-container 环
            drawCircle(
                color = trackColor,
                radius = arcRadius,
                center = center,
                style = Stroke(width = trackWidthPx)
            )

            for (segment in segments) {
                val startAngle = (segment.startDay - 1).toFloat() / validLength.toFloat() * 360f - 90f + SEGMENT_GAP_DEGREES
                val sweep = (segment.endDay - segment.startDay + 1).toFloat() / validLength.toFloat() * 360f - SEGMENT_GAP_DEGREES * 2f
                if (sweep <= 0f) continue

                val isEmphasized = segment.phase == emphasized
                val segmentAccent = accentColor(segment.phase, isDark)
                val roundStyle = Stroke(
                    width = if (isEmphasized) activeWidthPx else strokeWidthPx,
                    cap = StrokeCap.Round
                )

                if (isEmphasized) {
                    // 软光晕：更宽更淡的强调色弧，营造"发光"
                    drawArc(
                        color = segmentAccent.copy(alpha = 0.25f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = activeWidthPx + 12.dp.toPx(), cap = StrokeCap.Round),
                        size = arcSize,
                        topLeft = arcTopLeft
                    )
                    // 主弧：整段实心强调色加粗
                    drawArc(
                        color = segmentAccent,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = roundStyle,
                        size = arcSize,
                        topLeft = arcTopLeft
                    )
                } else {
                    // 非活动段：更细、半透明
                    drawArc(
                        color = segmentAccent.copy(alpha = 0.35f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = roundStyle,
                        size = arcSize,
                        topLeft = arcTopLeft
                    )
                }
            }

            // 当日圆点：强调色描边 + 卡片底色核心（浅色下为白色，贴合设计稿）
            val angleRad = markerAngleDeg * DEG_TO_RAD
            val markerPos = Offset(
                center.x + arcRadius * cos(angleRad),
                center.y + arcRadius * sin(angleRad)
            )
            drawCircle(
                color = currentAccent,
                radius = MARKER_RING_RADIUS.toPx(),
                center = markerPos,
                style = Stroke(width = 2.dp.toPx())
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