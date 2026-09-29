package com.example.periodvibe.ui.setup.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.setup.SetupMetrics
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

// ============================================================================
// _detent 滑杆（design-preview/setup-apple-preview.html buildSlider 同源）
//
// 直接操纵（apple-design §2）：按下即跳到触点并 1:1 跟手；越过整数刻度回调
// onDetent（触觉脉冲 + 数值弹跳）；松手按释放速度做动量投射（§6）再以弹簧
// 归位并继承速度（§5），甩动 dampingRatio 0.7、轻放临界阻尼；拇指按下放大、
// 松手回落；动画从当前值出发全程可打断（§3）。
// ============================================================================

private const val DECEL_RATE = 0.99f      // 滑杆投射减速率（比滚动更跟手）
private const val PROJECT_GAIN = 0.08f    // 投射增益：滑杆落点只轻微超前手指
private const val FLING_VALUE_PER_SEC = 6f

@Composable
fun DetentSlider(
    value: Int,
    valueRange: IntRange,
    onValueChange: (Int) -> Unit,
    onDetent: () -> Unit,
    modifier: Modifier = Modifier,
    metrics: SetupMetrics = SetupMetrics.Default
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    // 压缩档整体纵向收缩（预览 landscape .slider 36px 高）：
    // 轨道中线、刻度、拇指偏移按高度比等比换算，手势判定区不变
    val heightRatio = metrics.sliderHeight / 48.dp
    val trackTop = 18.dp * heightRatio
    val tickTop = 30.dp * heightRatio
    val tickLabelTop = 36.dp * heightRatio
    val thumbSize = if (metrics.isCompactHeight) 26.dp else 30.dp

    val span = (valueRange.last - valueRange.first).toFloat()
    val posAnim = remember { Animatable(value.toFloat()) }
    val scaleAnim = remember { Animatable(1f) }
    var dragging by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    // 自发射守卫：本组件自己回调出去的值不再触发外部回灌动画，
    // 否则松手归位期间 value 与 posAnim 目标不一致会互相取消弹簧
    var lastEmitted by remember { mutableStateOf(value) }

    LaunchedEffect(value) {
        if (!dragging && value != lastEmitted) {
            lastEmitted = value
            posAnim.animateTo(value.toFloat(), spring(dampingRatio = 1f, stiffness = 300f))
        }
    }

    val frac = ((posAnim.value - valueRange.first) / span).coerceIn(0f, 1f)
    val fillWidthDp = with(density) { (trackWidthPx * frac).toDp() }

    // 刻度：短区间逐天、长区间只标两端与中点
    val everyTick = valueRange.last - valueRange.first <= 8
    val mid = (valueRange.first + valueRange.last) / 2
    val marks: List<Int> = if (everyTick) valueRange.toList() else listOf(valueRange.first, mid, valueRange.last)
    val labeled = setOf(valueRange.first, mid, valueRange.last)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(metrics.sliderHeight)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .pointerInput(valueRange) {
                val w = { trackWidthPx }
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        settleJob?.cancel()
                        dragging = true
                        scope.launch { scaleAnim.animateTo(1.22f, spring(0.8f, 420f)) }

                        var lastTick = posAnim.value.roundToInt()
                        val history = ArrayDeque<Pair<Long, Float>>()

                        fun valueAt(x: Float): Float =
                            valueRange.first + (x / w().coerceAtLeast(1f)).coerceIn(0f, 1f) * span

                        fun applyPos(uptime: Long, x: Float) {
                            val clamped = valueAt(x)
                                .coerceIn(valueRange.first.toFloat(), valueRange.last.toFloat())
                            scope.launch { posAnim.snapTo(clamped) }
                            history.addLast(uptime to x)
                            while (history.size > 1 && uptime - history.first().first > 110) history.removeFirst()
                            val tick = clamped.roundToInt()
                            if (tick != lastTick) {
                                lastTick = tick
                                lastEmitted = tick
                                onValueChange(tick)
                                onDetent()
                            }
                        }

                        applyPos(down.uptimeMillis, down.position.x)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            applyPos(change.uptimeMillis, change.position.x)
                        }

                        // 释放：速度投射落点 + 弹簧接管（§5/§6）
                        var vVal = 0f
                        if (history.size >= 2) {
                            val (t0, x0) = history.first()
                            val (t1, x1) = history.last()
                            val dt = (t1 - t0) / 1000f
                            if (dt > 0.008f && w() > 0f) {
                                vVal = (x1 - x0) / dt / w() * span
                            }
                        }
                        dragging = false
                        scope.launch { scaleAnim.animateTo(1f, spring(0.8f, 420f)) }
                        val projected =
                            posAnim.value + vVal / 1000f * DECEL_RATE / (1f - DECEL_RATE) * PROJECT_GAIN
                        val target = round(projected).toInt().coerceIn(valueRange.first, valueRange.last)
                        settleJob = scope.launch {
                            posAnim.animateTo(
                                targetValue = target.toFloat(),
                                animationSpec = spring(
                                    dampingRatio = if (abs(vVal) > FLING_VALUE_PER_SEC) 0.7f else 1f,
                                    stiffness = 380f
                                ),
                                initialVelocity = vVal
                            )
                            lastEmitted = target
                            onValueChange(target)
                        }
                    }
                }
            }
    ) {
        // 轨道
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(top = trackTop)
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(cs.onSurface.copy(alpha = 0.16f))
        )
        // 已选段：品牌渐变
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(top = trackTop)
                .width(fillWidthDp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Brush.horizontalGradient(listOf(cs.inversePrimary, cs.primary)))
        )
        // 刻度与端点标签
        marks.forEach { v ->
            val markFrac = (v - valueRange.first) / span
            val xDp = with(density) { (trackWidthPx * markFrac).toDp() }
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(top = tickTop)
                    .offset(x = xDp - 1.dp)
                    .width(2.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(cs.onSurface.copy(alpha = 0.20f))
            )
            if (v in labeled) {
                Text(
                    text = v.toString(),
                    fontSize = if (metrics.isCompactHeight) 9.sp else 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface.copy(alpha = 0.40f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = tickLabelTop)
                        .graphicsLayer { translationX = with(density) { xDp.toPx() } }
                        .offset(x = (-8).dp)
                        .width(16.dp)
                )
            }
        }
        // 拇指：白瓷 + 品牌圆芯，按下放大
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = fillWidthDp - thumbSize / 2, y = trackTop + 3.dp - thumbSize / 2)
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                }
                .shadow(4.dp, CircleShape)
                .background(Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(12.dp)
                    .graphicsLayer {
                        val s = if (dragging) 1.25f else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(cs.inversePrimary, cs.primary)))
            )
        }
    }
}
