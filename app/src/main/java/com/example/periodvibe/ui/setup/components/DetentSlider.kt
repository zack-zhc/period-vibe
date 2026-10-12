package com.example.periodvibe.ui.setup.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.lerp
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
import com.example.periodvibe.ui.theme.isDarkTheme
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
//
// 外观（轨道 / 刻度 / 拇指几何与按压形态）按 Apple Figma「Sliders」
// （iOS & iPadOS 27 Community 文件，node 507:24685 / 组件 7:53847）重制：
//   轨道 6 高、半径 3 全圆、Fills/Primary（浅 rgba(120,120,120,0.20) /
//     深 rgba(120,120,128,0.36)）；
//   刻度 = 4dp 圆点、中心在轨道中心下方 9dp、Labels/Quaternary
//     （浅 #3C3C43@18% / 深 #EBEBF5@16%）；
//   拇指 = 白药丸 38×24（阴影 0 0.5px 4 rgba(0,0,0,.12) + 0 6px 13 rgba(0,0,0,.12)）、
//     行程两端各内缩 16dp（拇指不捅出轨道端头，只按轨道圆角外露 3dp）；
//     按下胀成更大的半透明玻璃胶囊（实测 ≈1.5×1.65，带 0.5px 描边）。
// 保留的 App 口径：已选段仍用品牌渐变（强调色身份同相位环/CTA，Figma 用 systemBlue）；
// 刻度位置仍是**真实触点**（首/中/末，短区间逐天）而不是 Figma 的
// 0/25/50/75/100% 等分标尺——离散天数滑杆的语义；刻度下保留数值标签
// （Figma 用端点符号）。
// ============================================================================

// Figma「Sliders」配色 token（轨道 = Fills/Primary，刻度 = Labels/Quaternary）
private val SliderTrackLight = Color(0x33787878)
private val SliderTrackDark = Color(0x5C787880)
private val SliderTickLight = Color(0x2E3C3C43)
private val SliderTickDark = Color(0x29EBEBF5)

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
    // 刻度圆点：4dp 圆，中心落在轨道中心（trackTop + 3）下方 9dp
    val tickDot = 4.dp * heightRatio
    val tickTop = 30.dp * heightRatio - tickDot / 2
    val tickLabelTop = 36.dp * heightRatio
    // 拇指：Figma 的白药丸 38×24；行程两端各内缩 16dp。压缩档按高比等比缩
    val knobWidth = 38.dp * heightRatio
    val knobHeight = 24.dp * heightRatio
    val knobInset = 16.dp * heightRatio
    val trackColor = if (isDarkTheme()) SliderTrackDark else SliderTrackLight
    val tickColor = if (isDarkTheme()) SliderTickDark else SliderTickLight

    val span = (valueRange.last - valueRange.first).toFloat()
    val posAnim = remember { Animatable(value.toFloat()) }
    // 按压进度 0→1：拇指由白药丸胀成半透明玻璃胶囊（Figma 的 Pressed 档）
    val pressAnim = remember { Animatable(0f) }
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
    // 已选段：从轨道起点画到拇指中心（0 = 空）。拇指中心按 Figma 的行程算——
    // 两端各内缩 knobInset；已选段仍按轨道全宽取 frac，两端与拇指中心最多差 16dp，
    // 但拇指本身宽 38dp，差量始终落在拇指体内（视觉上连线不断），
    // 且 0% 时不会留下一截 16dp 的"残根"
    val fillWidthDp = with(density) { (trackWidthPx * frac).toDp() }
    val insetPx = with(density) { knobInset.toPx() }
    val knobCenterDp = with(density) {
        (insetPx + frac * (trackWidthPx - insetPx * 2).coerceAtLeast(0f)).toDp()
    }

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
                        scope.launch { pressAnim.animateTo(1f, spring(0.8f, 420f)) }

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
                        scope.launch { pressAnim.animateTo(0f, spring(0.8f, 420f)) }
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
                .background(trackColor)
        )
        // 已选段：品牌渐变（App 强调色；Figma 用 systemBlue）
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
                    .offset(x = xDp - tickDot / 2)
                    .size(tickDot)
                    .clip(CircleShape)
                    .background(tickColor)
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
        // 拇指：Figma 的白药丸（38×24 全圆 + 双层软投影）；按下沿同一形状胀到
        // ≈1.5×1.65 并转半透明 + 0.5px 描边，读作"手指把这块玻璃捏起来"
        val press = pressAnim.value
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(
                    x = knobCenterDp - knobWidth / 2,
                    y = trackTop + 3.dp - knobHeight / 2
                )
                .size(knobWidth, knobHeight)
                .graphicsLayer {
                    scaleX = 1f + 0.5f * press
                    scaleY = 1f + 0.65f * press
                }
                .shadow(
                    // Figma 的两层投影（0 0.5px 4px 12% + 0 6px 13px 12%）在 Compose 里
                    // 只能合成一层：Compose 会把 alpha 摊在很宽的软影上，照搬 12% 实测
                    // 只剩一团糊光（白色药丸在白卡上失去轮廓），故取 4dp + 0.62 收成
                    // 「一眼看出是枚浮起的白药丸」的紧致软影
                    elevation = 4.dp,
                    shape = SliderKnobShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.62f),
                    spotColor = Color.Black.copy(alpha = 0.62f)
                )
                .clip(SliderKnobShape)
                .background(lerp(Color.White, Color.White.copy(alpha = 0.55f), press))
                .border(
                    width = 0.5.dp,
                    color = Color(0xFFCCCCCC).copy(alpha = 0.60f * press),
                    shape = SliderKnobShape
                )
        )
    }
}

/** 拇指形状：全圆药丸（Figma rounded-[100px]） */
private val SliderKnobShape = RoundedCornerShape(50)
