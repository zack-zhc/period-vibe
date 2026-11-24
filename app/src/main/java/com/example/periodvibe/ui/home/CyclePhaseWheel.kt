package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.domain.model.CyclePhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import com.example.periodvibe.ui.theme.CalendarColors
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.phaseColor

// Apple 风格分段相位环 + 可擦洗当日标记（对应 design-preview/home-apple-preview.html）。
// 4 段相位弧按天数比例分配、每段两端圆角、段间留隙；当前相位以底弧 + 已完成实弧表达；
// 当日标记（呼吸光晕 + 白芯 + 强调色圆心）可沿圆周擦洗：拖拽 1:1 跟手、松手按 Apple 指数
// 衰减公式做动量投射后弹簧吸附到最近的日子，环心数字与强调色随擦洗日连续联动。
// 全部动效基于 spring 物理，深度用色调分层，不使用阴影。
//
// 对比度定级（WCAG 1.4.11「理解内容所必需的图形」）：
// - **进度指示器** = 当前段的已完成实弧（全不透明 accent）+ 当日标记：对 Hero 底
//   4.61–4.64:1（浅）/ 6.07–6.14:1（深），≥3:1 达标，这是本环必须可辨的图形。
// - **非当前段** = 装饰性上下文（其余三段只是"周期还有别的阶段"的背景信息，
//   当前相位与日数已由环心文字、今日贴士卡承担）→ 0.30/0.40 淡档 + 0.72× 细线，
//   并且当前段同时靠**线宽与实弧**区别于其它段，颜色不是唯一通道。
//   注：把非当前段也提到 3:1 需要 0.78 不透明度，此时它与已完成实弧只差 1.30:1，
//   进度就再也读不出来了——两个目标互斥，故按"指示器达标、底纹装饰"处理。

private const val SEGMENT_GAP_DEGREES = 4f
private val RING_PADDING = 5.dp

// ---- 弧段不透明度 ----------------------------------------------------------
// 当前段"剩余部分"的轨道：0.45 / 0.50。作用是让「已完成实弧」有一个可读的落点，
// 而不是垫一块高对比底（进度指示器本身是那条实弧，实测对 Hero 底 4.61–4.64:1 ≥ 3:1）。
private const val TRACK_ALPHA_LIGHT = 0.45f
private const val TRACK_ALPHA_DARK = 0.50f
// 非当前段：装饰性底纹，0.30 / 0.40。见 buildPhaseSegments 上方注释的定级说明。
private const val DIMMED_ALPHA_LIGHT = 0.30f
private const val DIMMED_ALPHA_DARK = 0.40f
// 非当前段线宽系数（0.72×）：让「当前段」同时靠**线宽**而不只靠色相被识别，
// 颜色不再是唯一通道（WCAG 1.4.1）。
private const val INACTIVE_STROKE_SCALE = 0.72f
// 当日标记：呼吸光晕 + 白芯 + 强调色圆心
private val MARKER_HALO_RADIUS = 12.dp
private val MARKER_CORE_RADIUS = 8.dp
private val MARKER_CENTER_RADIUS = 3.5.dp
private const val DEG_TO_RAD = PI.toFloat() / 180f

// ---- 擦洗物理常量（对齐预览：Apple 弹簧 / 指数衰减投射）----
// response ≈ 0.3s → 刚度 ω² = (2π/0.3)²
private const val RING_STIFFNESS = 438f
// 甩动阈值：角速度超过则用轻微回弹（damping 0.8），否则临界阻尼（1.0）
private const val FLICK_VELOCITY = 240f
// 指数衰减投射系数：d/(1-d)，d = 0.998
private const val PROJECT_FACTOR = 0.998f / (1f - 0.998f)
// 手势速度取样窗口（ms）
private const val VELOCITY_WINDOW_MS = 110L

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

// 某一天所属的相位段（与轮盘弧段一致），供擦洗时强调/取色使用
internal fun phaseForDay(day: Int, cycleLength: Int, periodLength: Int): CyclePhase =
    buildPhaseSegments(cycleLength, periodLength)
        .firstOrNull { day in it.startDay..it.endDay }?.phase ?: CyclePhase.LUTEAL

// 轮盘分段配色：复用统一的阶段色语义（CalendarColors.phaseColor），明暗主题下都能分辨
private fun accentColor(phase: CyclePhase, c: CalendarColors): Color = phase.phaseColor(c)

// 非当前段背景弧透明度：取统一的低透明档（浅 0.30 / 深 0.40）
private fun dimmedAlpha(isDark: Boolean): Float =
    if (isDark) DIMMED_ALPHA_DARK else DIMMED_ALPHA_LIGHT

// 当前段"剩余部分"轨道的不透明度：略高于非当前段，但仍是底纹量级
private fun trackAlpha(isDark: Boolean): Float =
    if (isDark) TRACK_ALPHA_DARK else TRACK_ALPHA_LIGHT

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

// ---- 角度 ↔ 天数 映射（均匀映射，对齐预览 dayToAngle / angleToDay）----
internal fun dayToAngle(day: Int, cycleLength: Int): Float {
    val length = cycleLength.coerceAtLeast(1)
    return (day - 0.5f) / length * 360f - 90f
}

internal fun angleToDay(angle: Float, cycleLength: Int): Int {
    val length = cycleLength.coerceAtLeast(1)
    val a = ((angle + 90f) % 360f + 360f) % 360f
    return (a / 360f * length + 0.5f).roundToInt().coerceIn(1, length)
}

// 圆周最短差（-180..180），用于连续展开角累加、避免跨 0° 跳变
private fun shortDiffDeg(a: Float, b: Float): Float = ((a - b + 180f) % 360f + 360f) % 360f - 180f

// 把目标角折算到与当前展开角最近的等价角（±360k），保证弹簧走最短路径
private fun nearestEquivalentAngle(target: Float, current: Float): Float =
    current + shortDiffDeg(target, current)

// 指针相对环心的极角（度）
private fun pointerAngleDeg(pos: Offset, center: Offset): Float =
    atan2(pos.y - center.y, pos.x - center.x) / DEG_TO_RAD

// Apple 指数衰减投射：由释放角速度推算惯性滑行的额外角度
private fun projectDeg(velocity: Float): Float = velocity / 1000f * PROJECT_FACTOR

/**
 * 相位环擦洗状态：持有连续展开角弹簧，暴露实时擦洗日与预览态，供环心数字、
 * 强调色、相位胶囊、"回到今天"按钮联动。仅在存在当前周期（可擦洗）时创建。
 */
@Stable
class CycleRingScrubState internal constructor(
    internal val ringAngle: Animatable<Float, AnimationVector1D>,
    internal val cycleLength: Int,
    internal val scope: CoroutineScope
) {
    // 今天的周期日（随数据刷新在组合侧更新）
    internal var todayDay: Int = angleToDay(ringAngle.value, cycleLength)

    var isScrubbing by mutableStateOf(false)
        internal set

    // 实时擦洗日：由当前环角换算，拖拽/弹簧途中每帧更新
    val previewDay: Int
        get() = angleToDay(ringAngle.value, cycleLength).coerceIn(1, cycleLength)

    // 是否偏离今天：驱动"回到今天"按钮与胶囊预览文案
    val isPreviewing: Boolean
        get() = previewDay != todayDay

    internal fun settle(unwrapped: Float, history: List<Pair<Long, Float>>) {
        var v = 0f
        if (history.size >= 2) {
            val a = history.first()
            val b = history.last()
            val dt = (b.first - a.first) / 1000f
            if (dt > 0.008f) v = (b.second - a.second) / dt
        }
        val projDay = angleToDay(unwrapped + projectDeg(v), cycleLength).coerceIn(1, cycleLength)
        val target = nearestEquivalentAngle(dayToAngle(projDay, cycleLength), unwrapped)
        val zeta = if (abs(v) > FLICK_VELOCITY) 0.8f else Spring.DampingRatioNoBouncy
        scope.launch {
            ringAngle.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = zeta, stiffness = RING_STIFFNESS),
                initialVelocity = v
            )
        }
    }

    fun backToToday() {
        scope.launch {
            val target = nearestEquivalentAngle(dayToAngle(todayDay, cycleLength), ringAngle.value)
            ringAngle.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = RING_STIFFNESS),
                initialVelocity = ringAngle.velocity
            )
        }
    }

    /**
     * 按天步进（无障碍动作 / 键盘）：把预览日移 [delta] 天并吸附到该日。
     *
     * 这是擦洗手势的**等价路径**——TalkBack 的自定义动作、开关控制与硬件键盘都走这里，
     * 因此"看某天属于哪个相位"不再只有指针手势一条路。
     */
    fun step(delta: Int) {
        scope.launch {
            val targetDay = (previewDay + delta).coerceIn(1, cycleLength)
            val target = nearestEquivalentAngle(dayToAngle(targetDay, cycleLength), ringAngle.value)
            ringAngle.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = RING_STIFFNESS
                ),
                initialVelocity = ringAngle.velocity
            )
        }
    }
}

/**
 * 创建并记忆相位环擦洗状态。[enabled] 为 false（预测模式/无当前周期）时返回 null，
 * 环退回静态展示。数据刷新时若未在擦洗，弹簧跟随到新的"今天"。
 */
@Composable
fun rememberCycleRingScrubState(
    todayDay: Int,
    cycleLength: Int,
    enabled: Boolean
): CycleRingScrubState? {
    val scope = rememberCoroutineScope()
    val state = remember(cycleLength, enabled) {
        if (!enabled) null else CycleRingScrubState(
            ringAngle = Animatable(dayToAngle(todayDay.coerceIn(1, cycleLength), cycleLength)),
            cycleLength = cycleLength.coerceAtLeast(1),
            scope = scope
        )
    }
    if (state != null) {
        state.todayDay = todayDay.coerceIn(1, cycleLength)
        LaunchedEffect(todayDay, cycleLength) {
            if (!state.isScrubbing) {
                val target = nearestEquivalentAngle(
                    dayToAngle(todayDay.coerceIn(1, cycleLength), cycleLength),
                    state.ringAngle.value
                )
                state.ringAngle.animateTo(
                    targetValue = target,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = RING_STIFFNESS
                    )
                )
            }
        }
    }
    return state
}

// 环擦洗手势（§2 直接操控 / §10 手势设计）：起手做**空间**仲裁——触点落在环带上
// （含当日标记光晕的余量）则本次手势归擦洗，落在环内圈数字区或圆外四角留白则让位页面滚动。
// 此前用方向仲裁（dx/dy 谁大谁定夺），但环是圆：3 点 / 9 点位置的切向就是竖直方向，
// "从当天标记往下拖"会被判成纵向滚动而弃权——长周期下约第 8 / 22 天根本擦不动。
// 内圈仍保留方向仲裁（横拖接管、竖拖归滚动），维持原有手感。
// 拖拽 1:1 跟手，松手动量投射 + 弹簧吸附（速度接管）。子级消费 positionChange 后父级
// verticalScroll 不再滚动。
private fun Modifier.ringScrubGesture(state: CycleRingScrubState, strokeWidth: Dp): Modifier =
    pointerInput(state, strokeWidth) {
        val slop = viewConfiguration.touchSlop
        // 环带判定半径：外沿 = 环外缘 + 标记光晕半径（抓标记时手感更松），
        // 内沿 = 环外缘 − 2.5 倍环宽（覆盖活动段加粗 1.35× 与落点误差）
        // 环形画布为正方形，取短边即直径（IntSize 无 minDimension）
        val outerHalf = minOf(size.width, size.height) / 2f
        val outerPx = outerHalf + MARKER_HALO_RADIUS.toPx()
        val innerPx = outerHalf - strokeWidth.toPx() * 2.5f
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val center = Offset(size.width / 2f, size.height / 2f)
            val grabRadius = hypot(down.position.x - center.x, down.position.y - center.y)
            val onBand = grabRadius in innerPx..outerPx
            val grabOffset = state.ringAngle.value - pointerAngleDeg(down.position, center)
            var unwrapped = state.ringAngle.value
            var scrubbing = false
            var canceled = false
            val history = ArrayList<Pair<Long, Float>>()
            history.add(down.uptimeMillis to unwrapped)
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.any { it.isConsumed || it.changedToUpIgnoreConsumed() }) {
                    canceled = true
                    break
                }
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (!scrubbing) {
                    if (hypot(dx, dy) > slop) {
                        // 环带上无条件接管（圆的切向在左右两侧为竖直）；内圈沿用方向仲裁
                        if (onBand || abs(dx) >= abs(dy)) {
                            scrubbing = true
                            state.isScrubbing = true
                        } else {
                            break // 纵向意图：环弃权，页面滚动接管
                        }
                    }
                }
                if (scrubbing) {
                    change.consume()
                    val pa = pointerAngleDeg(change.position, center)
                    unwrapped += shortDiffDeg(pa + grabOffset, unwrapped)
                    // 拖拽期 1:1 直写（打断进行中的弹簧）；snapTo 为挂起函数，经状态协程作用域派发
                    state.scope.launch { state.ringAngle.snapTo(unwrapped) }
                    history.add(change.uptimeMillis to unwrapped)
                    val cutoff = change.uptimeMillis - VELOCITY_WINDOW_MS
                    while (history.size > 2 && history.first().first < cutoff) history.removeAt(0)
                }
            }
            state.isScrubbing = false
            // 手势被父级滚动抢走时不做投射，直接按当前角就近吸附
            if (scrubbing) {
                if (canceled) {
                    state.settle(unwrapped, emptyList())
                } else {
                    state.settle(unwrapped, history)
                }
            }
        }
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
    strokeWidth: Dp = 16.dp,
    scrubState: CycleRingScrubState? = null,
    contentDescription: String? = null,
    /** 无障碍自定义动作（下一天 / 上一天 / 回到今天）：擦洗手势的等价路径 */
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
    /** 当日标记的呼吸光晕是否运行。滚出视口或系统要求减弱动效时传 false（静态光晕） */
    animateMarker: Boolean = true,
    content: @Composable () -> Unit
) {
    // 依据实际生效主题（含手动明暗/动态色覆盖）选择日历配色
    val isDark = isDarkTheme()
    val calendarColors = MaterialThemeCalendarColors
    val interactive = scrubState != null
    // 擦洗时展示日随环角连续变化；静态时即当日
    val displayDay = if (interactive) scrubState!!.previewDay else cycleDay
    // 强调弧：擦洗时按展示日所属段，静态时按语义相位（预测模式易孕/安全期落到对应弧）
    val emphasized = if (interactive) {
        phaseForDay(displayDay, cycleLength, periodLength)
    } else {
        emphasisPhaseFor(cycleDay, cycleLength, periodLength, currentPhase)
    }
    val currentAccent by animateColorAsState(
        targetValue = accentColor(emphasized, calendarColors),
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
    // 当日标记角：擦洗时取连续展开环角（1:1 跟手/弹簧吸附），静态时对齐已完成实弧末端
    val emphasizedArc = arcs.firstOrNull { it.phase == emphasized }
    val staticTargetAngle = if (emphasizedArc != null) {
        val progress = phaseProgress(cycleDay, cycleLength, periodLength, emphasized)
        emphasizedArc.startAngle + emphasizedArc.sweep * progress
    } else {
        -90f + ((cycleDay - 0.5f).coerceAtLeast(0.5f) / validLength.toFloat()).coerceIn(0f, 1f) * 360f
    }
    val animatedStaticAngle by animateFloatAsState(
        targetValue = staticTargetAngle,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dayMarker"
    )
    val markerAngleDeg = if (interactive) scrubState!!.ringAngle.value else animatedStaticAngle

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

    // 当日标记呼吸光晕：无限循环，驱动 Canvas 逐帧重绘。
    // 只在 [animateMarker] 为真时才组合这段动画——滚出视口 / 减弱动效时整段离开组合，
    // 时间轴不再产帧（不是把时长调快，而是停掉）。
    val haloPhase: Float = if (animateMarker) {
        val haloTransition = rememberInfiniteTransition(label = "markerHalo")
        val animated by haloTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "haloPhase"
        )
        animated
    } else {
        0f
    }

    // 语义：可擦洗时整枚环合并成一个节点，子级文字不再单独朗读（否则"第 4 天"会被念两遍），
    // 并把步进 / 回到今天挂成自定义动作 —— 读屏与键盘因此有与手势等价的操作路径。
    val semanticsModifier = when {
        interactive -> Modifier.clearAndSetSemantics {
            if (contentDescription != null) this.contentDescription = contentDescription
            if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions
        }
        contentDescription != null -> Modifier.semantics { this.contentDescription = contentDescription }
        else -> Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(semanticsModifier)
            .then(if (interactive) Modifier.ringScrubGesture(scrubState!!, strokeWidth) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidthPx = strokeWidth.toPx()
            // 活动段加粗（随 emphasisGrow 弹性膨胀），非活动段收细为非活动档
            val activeWidthPx = strokeWidthPx * 1.35f * emphasisGrow.value
            val inactiveWidthPx = strokeWidthPx * INACTIVE_STROKE_SCALE
            val center = Offset(size.toPx() / 2f, size.toPx() / 2f)

            val arcOuter = size.toPx() / 2f - RING_PADDING.toPx()
            val arcRadius = arcOuter - strokeWidthPx / 2f
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)

            // 各阶段弧段：活动段浅色底弧 + 已完成实弧，非活动段降透明并以细线退为背景层
            for (arc in arcs) {
                val startAngle = arc.startAngle
                val sweep = arc.sweep
                if (sweep <= 0f) continue

                val isEmphasized = arc.phase == emphasized
                val segmentAccent = accentColor(arc.phase, calendarColors)

                if (isEmphasized) {
                    // 底弧（本段剩余部分）：整段浅色，作为进度落点
                    drawArc(
                        color = segmentAccent.copy(alpha = trackAlpha(isDark)),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                        size = arcSize,
                        topLeft = arcTopLeft
                    )
                    // 已完成部分：实心加粗弧（随 emphasisGrow 弹性膨胀），擦洗时跟随展示日
                    val progress = phaseProgress(displayDay, cycleLength, periodLength, arc.phase)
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
                        color = segmentAccent.copy(alpha = dimmedAlpha(isDark)),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        // 细一档：当前段的身份不只靠色相，线宽也是通道
                        style = Stroke(width = inactiveWidthPx, cap = StrokeCap.Round),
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
