package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.theme.CalendarLutealDark
import com.example.periodvibe.ui.theme.CalendarLutealLight
import com.example.periodvibe.ui.theme.CalendarOvulationDark
import com.example.periodvibe.ui.theme.CalendarOvulationLight
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import com.example.periodvibe.ui.theme.PhaseFollicularDark
import com.example.periodvibe.ui.theme.PhaseFollicularLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Material 3 Expressive 分段圆环进度条
// 4 段相位弧按天数比例分配，每段两端圆角、段间留隙；
// 当前阶段以 Material Expressive 波浪进度条同款的流动波浪带填充（中心线正弦起伏，随相位沿弧流动），
// 当前日期处标注圆点。全部动效基于 spring 物理，深度用色调分层，不使用阴影。

private const val SEGMENT_GAP_DEGREES = 4f
private val RING_PADDING = 5.dp
// 当日标记：呼吸光晕 + 白芯 + 强调色圆心
private val MARKER_HALO_RADIUS = 12.dp
private val MARKER_CORE_RADIUS = 8.dp
private val MARKER_CENTER_RADIUS = 3.5.dp
private val DEG_TO_RAD = PI.toFloat() / 180f

internal data class PhaseSegment(
    val phase: CyclePhase,
    val startDay: Int,
    val endDay: Int
)

// 与 GetHomeDataUseCase.determinePhase 保持一致的相位边界；
// clamp 保证四段各至少 1 天（周期够长时），避免极端经期设置把某段挤成 0 天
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

// 各段弧角度：-90°（12 点）起顺时针；段两端留隙随弧段角宽自适应收缩，
// 保证超短段（如长周期下 1 天经期）扣隙后仍有可见 sweep，不会整段消失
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

// 轮盘分段配色：复用统一的四个阶段色，明暗主题下都能分辨
private fun accentColor(phase: CyclePhase, isDark: Boolean): Color = when (phase) {
    CyclePhase.MENSTRATION -> if (isDark) CalendarPeriodDark else CalendarPeriodLight
    CyclePhase.FOLLICULAR -> if (isDark) PhaseFollicularDark else PhaseFollicularLight
    CyclePhase.OVULATION, CyclePhase.FERTILE -> if (isDark) CalendarOvulationDark else CalendarOvulationLight
    CyclePhase.LUTEAL, CyclePhase.SAFE -> if (isDark) CalendarLutealDark else CalendarLutealLight
}

// 非当前段背景弧透明度：各段色固有对比不同（粉近卡底需更高透明度才可见，
// 蓝/紫存在感强用较低透明度压住），按相位分别取值，明暗主题各一套
private fun dimmedAlpha(phase: CyclePhase, isDark: Boolean): Float = when (phase) {
    CyclePhase.MENSTRATION -> if (isDark) 0.30f else 0.22f
    CyclePhase.FOLLICULAR -> if (isDark) 0.55f else 0.95f
    CyclePhase.OVULATION, CyclePhase.FERTILE -> if (isDark) 0.50f else 0.60f
    CyclePhase.LUTEAL, CyclePhase.SAFE -> if (isDark) 0.50f else 0.55f
}

// 预测模式下易孕/安全期没有独立弧段：按当日在周期中的位置落到对应弧段，
// 保证高亮弧覆盖当日标记点（排卵前的安全日落在卵泡期弧，而非固定映射到黄体期弧）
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

// cycleDay 越界（如推迟超过预测周期）时回退到语义相位弧
private fun emphasisFallback(phase: CyclePhase): CyclePhase = when (phase) {
    CyclePhase.FERTILE -> CyclePhase.OVULATION
    else -> CyclePhase.LUTEAL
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
    strokeWidth: Dp = 14.dp,
    contentDescription: String? = null,
    content: @Composable () -> Unit
) {
    // 依据实际生效主题（含手动明暗/动态色覆盖）选择日历配色
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val emphasized = emphasisPhaseFor(cycleDay, cycleLength, periodLength, currentPhase)
    val currentAccent by animateColorAsState(
        targetValue = accentColor(emphasized, isDark),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "currentAccent"
    )
    val validLength = cycleLength.coerceAtLeast(1)
    val arcs = remember(cycleLength, periodLength) {
        segmentArcs(cycleLength, periodLength)
    }
    // 当日标记角：与当前相位弧段内已完成实弧的末端对齐（spring 跟随）
    val emphasizedArc = arcs.firstOrNull { it.phase == emphasized }
    val targetMarkerAngle = if (emphasizedArc != null) {
        val progress = phaseProgress(cycleDay, cycleLength, periodLength, emphasized)
        emphasizedArc.startAngle + emphasizedArc.sweep * progress
    } else {
        -90f + ((cycleDay - 0.5f).coerceAtLeast(0.5f) / validLength.toFloat()).coerceIn(0f, 1f) * 360f
    }
    val animatedMarkerAngle by animateFloatAsState(
        targetValue = targetMarkerAngle,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dayMarker"
    )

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

    // 当日标记呼吸光晕：无限循环，驱动 Canvas 逐帧重绘
    val haloTransition = rememberInfiniteTransition(label = "markerHalo")
    val haloPhase by haloTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloPhase"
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
            // 活动段加粗（随 emphasisGrow 弹性膨胀），非活动段保持基线宽度
            val activeWidthPx = strokeWidthPx * 1.35f * emphasisGrow.value
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)

            val arcOuter = size.toPx() / 2f - RING_PADDING.toPx()
            val arcRadius = arcOuter - strokeWidthPx / 2f
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val markerAngleDeg = animatedMarkerAngle

            // 各阶段弧段：活动段浅色底弧 + 已完成实弧，非活动段降透明退为背景层
            for (arc in arcs) {
                val startAngle = arc.startAngle
                val sweep = arc.sweep
                if (sweep <= 0f) continue

                val isEmphasized = arc.phase == emphasized
                val segmentAccent = accentColor(arc.phase, isDark)

                if (isEmphasized) {
                    // 底弧：整段浅色，作为进度背景
                    drawArc(
                        color = segmentAccent.copy(alpha = 0.22f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                        size = arcSize,
                        topLeft = arcTopLeft
                    )
                    // 已完成部分：实心加粗弧（随 emphasisGrow 弹性膨胀）
                    val progress = phaseProgress(cycleDay, cycleLength, periodLength, arc.phase)
                    if (progress > 0f) {
                        drawArc(
                            color = segmentAccent,
                            startAngle = startAngle,
                            sweepAngle = sweep * progress,
                            useCenter = false,
                            style = Stroke(width = activeWidthPx, cap = StrokeCap.Round),
                            size = arcSize,
                            topLeft = arcTopLeft
                        )
                    }
                } else {
                    drawArc(
                        color = segmentAccent.copy(alpha = dimmedAlpha(arc.phase, isDark)),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                        size = arcSize,
                        topLeft = arcTopLeft
                    )
                }
            }

            // 当日标记点：呼吸光晕 + 白芯 + 强调色圆心
            val angleRad = markerAngleDeg * DEG_TO_RAD
            val markerPos = Offset(
                center.x + arcRadius * cos(angleRad),
                center.y + arcRadius * sin(angleRad)
            )
            val haloScale = 1f + haloPhase * 0.9f
            val haloAlpha = 0.35f * (1f - haloPhase)
            drawCircle(
                color = currentAccent.copy(alpha = haloAlpha),
                radius = MARKER_HALO_RADIUS.toPx() * haloScale,
                center = markerPos
            )
            drawCircle(
                color = containerColor,
                radius = MARKER_CORE_RADIUS.toPx(),
                center = markerPos
            )
            drawCircle(
                color = currentAccent,
                radius = MARKER_CENTER_RADIUS.toPx(),
                center = markerPos
            )
        }

        content()
    }
}