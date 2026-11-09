package com.example.periodvibe.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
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
//   刻度 = 每个刻度值一枚数值标签（Labels/Quaternary 同色：墨 40%）；
//     原稿的 4dp 刻度圆点已去掉（数值就在下方，圆点冗余）；
//   拇指 = 白药丸 38×24（阴影 0 0.5px 4 rgba(0,0,0,.12) + 0 6px 13 rgba(0,0,0,.12)）、
//     行程两端各内缩 16dp（拇指不捅出轨道端头，只按轨道圆角外露 3dp）；
//     按下胀成更大的半透明玻璃胶囊（实测 ≈1.5×1.65，带 0.5px 描边）。
// 保留的 App 口径：已选段仍用品牌渐变（强调色身份同相位环/CTA，Figma 用 systemBlue）；
// 刻度位置仍是**真实触点**（短区间逐天全标，长区间首/中/末）而不是 Figma 的
// 0/25/50/75/100% 等分标尺——离散天数滑杆的语义；每枚刻度都带数值标签
// （Figma 只在两端用端点符号）。
// ============================================================================

// Figma「Sliders」配色 token（轨道 = Fills/Primary）
private val SliderTrackLight = Color(0x33787878)
private val SliderTrackDark = Color(0x5C787880)

private const val DECEL_RATE = 0.99f      // 滑杆投射减速率（比滚动更跟手）
private const val PROJECT_GAIN = 0.08f    // 投射增益：滑杆落点只轻微超前手指
private const val FLING_VALUE_PER_SEC = 6f

@Composable
fun GlassSlider(
    value: Int,
    valueRange: IntRange,
    onValueChange: (Int) -> Unit,
    onDetent: () -> Unit,
    modifier: Modifier = Modifier,
    metrics: GlassSliderMetrics = GlassSliderMetrics()
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    // 压缩档整体纵向收缩（预览 landscape .slider 36px 高）：
    // 轨道中线、刻度、拇指偏移按高度比等比换算，手势判定区不变
    val heightRatio = metrics.height / 48.dp
    val trackTop = 18.dp * heightRatio
    // 数值标签位置（原刻度圆点位置 30dp 下方；圆点已去掉，标签位置不动）
    val tickLabelTop = 36.dp * heightRatio
    // 标签字级 / 行高：只传 fontSize 会留下默认正文样式的行高（24sp），行盒 24dp 塞进
    // 槽内可用的 12dp（sliderHeight − tickLabelTop）后字形被居中裁掉大半，读出来就是一条"横杠"。
    // 这里按字级给紧行高，整行落在槽内。
    val tickLabelSize = if (metrics.compact) 9.sp else 10.sp
    val tickLabelLineHeight = (tickLabelSize.value * 1.2f).sp
    // 拇指：Figma 的白药丸 38×24；行程两端各内缩 16dp。压缩档按高比等比缩
    val knobWidth = 38.dp * heightRatio
    val knobHeight = 24.dp * heightRatio
    val knobInset = 16.dp * heightRatio
    val trackColor = if (isDarkTheme()) SliderTrackDark else SliderTrackLight

    // 拇指的玻璃材质：**两种模式都是白玻璃**——原稿的白药丸在深浅色档都是白的，
    // 换成玻璃后仍要保持"比轨道亮一级"这个身份：浅色取 54% 的 #FDFDFD（浅玻璃按钮同档），
    // 深色取白 54%（不是那套 62% 的深灰玻璃片：拇指压在 63 的浅灰轨道上，深灰会读成一个洞）。
    // 对比度项关掉：底下是整块卡片，没有需要"加厚以防压字"的内容。
    val dark = isDarkTheme()
    val knobWash = if (dark) Color.White.copy(alpha = 0.54f) else GlassPaneStyle.lightTint
    val knobPaneStyle = remember(knobWash, dark) {
        GlassPaneStyle(
            tint = knobWash,
            saturation = if (dark) 1.9f else 2f,
            contrast = 0f,
            // 拇指是"放大镜"：霜化压到 0.8dp，底下的轨道要**认得出是一条**，
            // 而不是糊成一团粉色；折射保留默认（贴边最强，压着轨道时边缘会把红段推开）
            frost = 0.8.dp,
            // 拇指是要捏起来的小圆角件，边取按钮档（比栏体档亮一档，读得出轮廓）
            rim = LiquidGlassRim.button(dark)
        )
    }
    // 已选段的品牌渐变（App 强调色；Figma 用 systemBlue）：brush 只跟主题色有关，缓存一份
    val fillBrush = remember(cs.inversePrimary, cs.primary) {
        Brush.horizontalGradient(listOf(cs.inversePrimary, cs.primary))
    }
    // 拇指自身不接点击（整条轨道的手势在父层），交互源只为满足材质签名
    val knobInteraction = remember { MutableInteractionSource() }
    // 拇指的采样源：卡片面 + 轨道（见下方 ① 层）。拇指玻璃只认这一层，
    // 于是已选段会从拇指里透出来并被折射——"放大镜"效果。
    val sliderSource = rememberHazeState()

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

    // 拇指位置与已选段宽都只在绘制期读（posAnim.value / pressAnim.value 不进组合）：
    // settle 弹簧飞行期间整棵滑杆只重绘、不重组（刻度标签、采样源层全部跳过）
    val insetPx = with(density) { knobInset.toPx() }
    val knobCenterPx: () -> Float = {
        val frac = ((posAnim.value - valueRange.first) / span).coerceIn(0f, 1f)
        insetPx + frac * (trackWidthPx - insetPx * 2).coerceAtLeast(0f)
    }

    // 刻度值：短区间逐天（3/4/5/6/7 全标），长区间只标两端与中点（21/28/35）——
    // 每个刻度都带数值标签，所以不再另画刻度圆点（数值就在下方，圆点是冗余的）
    val everyTick = valueRange.last - valueRange.first <= 8
    val mid = (valueRange.first + valueRange.last) / 2
    val marks: List<Int> = if (everyTick) valueRange.toList() else listOf(valueRange.first, mid, valueRange.last)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(metrics.height)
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
        // ① 采样源层：**卡片面 + 轨道 + 刻度**。拇指要"放大"的就是这一层——
        //    它画在拇指之下、且本身不含拇指，玻璃采样不会指回自己（同一层自采样会读到上一帧）。
        //    底色取卡片自己的 surfaceContainerLow：采样层不能是透明的，否则玻璃里会缺一块底。
        Box(
            modifier = Modifier
                .matchParentSize()
                .hazeSource(sliderSource)
        ) {
            Box(Modifier.matchParentSize().background(cs.surfaceContainerLow))
            // 轨道 + 已选段合为一个节点：两条都是纯绘制，且已选段宽随 posAnim 逐帧变，
            // 画在 drawBehind 里让宽度读取落在绘制期（settle 弹簧期间不重组本层）。
            // 已选段：从轨道起点画到拇指中心（0 = 空）。拇指中心按 Figma 的行程算——
            // 两端各内缩 knobInset；已选段仍按轨道全宽取 frac，两端与拇指中心最多差 16dp，
            // 但拇指本身宽 38dp，差量始终落在拇指体内（视觉上连线不断），
            // 且 0% 时不会留下一截 16dp 的"残根"
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(top = trackTop)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .drawBehind {
                        drawRect(color = trackColor)
                        val frac =
                            ((posAnim.value - valueRange.first) / span).coerceIn(0f, 1f)
                        val fill = size.width * frac
                        if (fill > 0f) {
                            drawRect(
                                brush = fillBrush,
                                topLeft = Offset.Zero,
                                size = Size(fill, size.height)
                            )
                        }
                    }
            )
            // 刻度数值标签（每个刻度一枚；宽 16dp 的盒子以刻度为中心）
            marks.forEach { v ->
                val markFrac = (v - valueRange.first) / span
                val xDp = with(density) { (trackWidthPx * markFrac).toDp() }
                Text(
                    text = v.toString(),
                    fontSize = tickLabelSize,
                    lineHeight = tickLabelLineHeight,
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
        // ② 拇指：Figma 的白药丸（38×24 全圆 + 双层软投影）；按下沿同一形状胀到
        // ≈1.5×1.65 并转半透明 + 0.5px 描边，读作"手指把这块玻璃捏起来"。
        // 玻璃采的是上面那层（卡片面 + 轨道）——已选段的红色会从拇指里透出来并被折射，
        // 这就是"放大镜"那一下。
        // 位置与按压形变全部在绘制期读（lambda offset / graphicsLayer）：
        // 按压与 settle 弹簧期间拇指只重绘，不带动整棵滑杆重组。
        CompositionLocalProvider(LocalPageHazeState provides sliderSource) {
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset {
                    IntOffset(
                        x = (knobCenterPx() - knobWidth.toPx() / 2).roundToInt(),
                        y = (trackTop + 3.dp - knobHeight / 2).roundToPx()
                    )
                }
                .size(knobWidth, knobHeight)
                .graphicsLayer {
                    val press = pressAnim.value
                    scaleX = 1f + 0.5f * press
                    scaleY = 1f + 0.65f * press
                }
                // 投影只落在玻璃**外面**（全站玻璃件同一条规则）：`Modifier.shadow` 会连
                // 形状内部一起画，玻璃是半透的、会把这团影采进体内——白药丸下半截发灰。
                // 量值改回设计稿那两层软影（0.5px/4px/12% + 6px/13px/12%）：
                // 之前为了"在白卡上看出轮廓"把它收成了一层 4dp/62%，玻璃一换就露馅——
                // 影全落在形状外、浓度没被药丸盖住，边缘读成一圈灰箍。
                .glassShadowLayer(
                    shape = SliderKnobShape,
                    color = Color.Black.copy(alpha = 0.20f),
                    blur = 4.dp,
                    offsetY = 0.5.dp
                )
                .glassShadowLayer(
                    shape = SliderKnobShape,
                    color = Color.Black.copy(alpha = 0.12f),
                    blur = 13.dp,
                    offsetY = 6.dp
                )
                // 玻璃体：与指示器 / 浅玻璃按钮同一条链路（API 33+ 走 AGSL 液态玻璃，
                // 低版本落回 haze 近似），tint / 边 / 折射都由它给
                .hazeGlassButton(
                    shape = SliderKnobShape,
                    wash = knobWash,
                    interactionSource = knobInteraction,
                    rim = LiquidGlassRim.button(dark),
                    paneStyle = knobPaneStyle,
                    pressResponse = false
                )
                // 按压描边：原稿 0.5px 灰边（只在按下时出现）保留，画在玻璃之上；
                // alpha 跟着按压弹簧走，也放绘制期
                .drawWithContent {
                    drawContent()
                    val a = 0.60f * pressAnim.value
                    if (a > 0.005f) {
                        drawRoundRect(
                            color = Color(0xFFCCCCCC).copy(alpha = a),
                            cornerRadius = CornerRadius(size.height / 2f),
                            style = Stroke(width = 0.5.dp.toPx())
                        )
                    }
                }
        )
        }
    }
}

/** 拇指形状：全圆药丸（Figma rounded-[100px]） */
private val SliderKnobShape = RoundedCornerShape(50)

/**
 * 滑杆的度量：只留"高度"和"是否压缩档"两个真正影响几何的量，
 * 其余（tint / 刻度字级 / 拇指尺寸）都由组件内部按高度折算——调用方不必再传一整套页面度量。
 */
data class GlassSliderMetrics(
    val height: Dp = 48.dp,
    /** 压缩档（手机横屏）：刻度字级 10sp → 9sp、拇指与内缩按高度等比缩 */
    val compact: Boolean = false
)
