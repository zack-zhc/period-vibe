package com.example.periodvibe.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeEffectDrawScope
import dev.chrisbanes.haze.HazeEffectFactory
import dev.chrisbanes.haze.HazeEffectRenderer
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.InternalHazeApi
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// 液态玻璃片（AGSL）：把 haze 抓到的**真实背景**录进一张带 padding 的图层，
// 再挂上 [LiquidGlassProgram] 的 RenderEffect，于是 shader 里的 `content`
// 就是玻璃片背后那片画面——折射 / 色散 / 边光都在它上面逐像素发生。
//
// 为什么要自己录图层，而不是用 haze 的 GlassStyle：
// - haze 的 GlassStyle 是一套"近似模型"（雾化 + 边缘位移 + 色调），够用但不是 FlClash 的
//   圆形斜面剖面，也不能把色散与边光放到同一个 pass 里；
// - haze 的自定义 effect 正好留了口子：`drawInput()` 把选中的背景画进当前 DrawScope。
//   把它录进我们的图层、再给图层挂 RenderEffect，就得到"背景纹理 + 光学 shader"。
//
// padding：折射最远会把采样点推到玻璃片外 `min(refraction, 短边/2)`，再加上色散与霜化的
// 半径，故图层四周各留这么多——不留就会在边缘采到自己（读成一条硬边）。
//
// 层序：haze 的 effect 画在内容**之下**（HazeEffectNode 先 drawEffect 再 drawContent），
// 所以按钮的图标 / 文字照旧压在这块玻璃上面。
// ============================================================================

/**
 * 把 [hazeState] 选中的背景做成一块液态玻璃。
 *
 * @param interactionSource 传了就有**按压光**：按下时指尖处亮起一片（FlClash 的 glow，
 *   进 120ms / 出 360ms）；不传 = 静态玻璃。
 *
 * 只支持 API 33+（`RuntimeShader`）；调用方用 [isLiquidGlassShaderSupported] 判断，
 * 低版本落回 haze 的 GlassStyle 近似。
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun Modifier.liquidGlassPane(
    hazeState: HazeState,
    style: GlassPaneStyle,
    interactionSource: InteractionSource? = null
): Modifier {
    val factory = remember { LiquidGlassFactory }
    val effectiveStyle = if (interactionSource == null) {
        style
    } else {
        rememberGlowStyle(style, interactionSource)
    }
    return this.hazeEffect(
        factory = factory,
        input = HazeInput.Sources(hazeState),
        style = effectiveStyle
    )
}

/** 按下时点亮的那片光：进 120ms、出 360ms（FlClash 的 `glowIn` / `glowOut`） */
private const val GlowInMillis = 120
private const val GlowOutMillis = 360

/** 按下峰值强度（FlClash `glow.strength = press × 0.16`） */
private const val GlowStrength = 0.16f

/** 松手时光斑散开的倍数（FlClash `_glowSpread = 3`） */
private const val GlowSpread = 3f

/**
 * 把交互源里的"按下 + 按在哪"翻成 [GlassGlow]。
 *
 * 位置来自 `PressInteraction.Press.pressPosition`（与玻璃片同一套本地坐标，因为
 * `clickable` 与玻璃挂在同一颗节点上），所以不用另加 pointerInput。
 */
@Composable
private fun rememberGlowStyle(
    style: GlassPaneStyle,
    source: InteractionSource
): GlassPaneStyle {
    val pressed by source.collectIsPressedAsState()
    var pressAt by remember(source) { mutableStateOf(Offset.Zero) }
    LaunchedEffect(source) {
        source.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                pressAt = interaction.pressPosition
            }
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = if (pressed) tween(GlowInMillis) else tween(GlowOutMillis),
        label = "liquidGlassGlow"
    )
    if (progress <= 0.001f) return style
    return style.copy(
        glow = GlassGlow(
            center = pressAt,
            strength = progress * GlowStrength,
            spread = GlowSpread * (1f - progress)
        )
    )
}

private object LiquidGlassFactory : HazeEffectFactory<GlassPaneStyle> {
    override fun createRenderer(): HazeEffectRenderer<GlassPaneStyle> = LiquidGlassRenderer()
}

@OptIn(InternalHazeApi::class)
private class LiquidGlassRenderer : HazeEffectRenderer<GlassPaneStyle> {

    private var layer: GraphicsLayer? = null
    private var graphicsContext: GraphicsContext? = null
    private var program: LiquidGlassProgram? = null
    private var programChecked = false

    /** 缓存上一次生成的 RenderEffect：uniform 只跟尺寸 / 材质有关，不跟内容 */
    private var effectKey: EffectKey? = null
    private var effect: android.graphics.RenderEffect? = null

    private class EffectKey(
        val style: GlassPaneStyle,
        val width: Int,
        val height: Int,
        val padding: Float,
        val radius: Float,
        val density: Float
    )

    override fun HazeEffectDrawScope.draw(style: GlassPaneStyle) {
        val runtime = this as? dev.chrisbanes.haze.HazeEffectRuntimeDrawScope
        val paneWidth = size.width
        val paneHeight = size.height
        if (runtime == null || paneWidth <= 0f || paneHeight <= 0f) {
            drawFallback(style)
            return
        }
        val currentProgram = obtainProgram() ?: run {
            drawFallback(style)
            return
        }

        val shortest = min(paneWidth, paneHeight)
        // shader 的折射位移沿法线**向内**（`shift = -normal * depth`），故折射不需要外扩采样；
        // 但霜化是先把**整张图层**模糊再交给 shader 取样，图层边沿的模糊会往内糊进玻璃片
        // （实测 padding 只留 1.5 倍霜化半径时，玻璃片的边整圈发虚）。所以 padding 要覆盖
        // 模糊核的作用半径（≈3σ），再给色散留一点。
        val padding = max(style.frost.toPx() * 3f, 2f) + style.dispersion.toPx() * 0.6f
        val layerSize = IntSize(
            (paneWidth + padding * 2f).roundToInt(),
            (paneHeight + padding * 2f).roundToInt()
        )
        if (layerSize.width <= 0 || layerSize.height <= 0) {
            drawFallback(style)
            return
        }

        val context = currentValueOf(LocalGraphicsContext)
        graphicsContext = context
        val target = layer ?: context.createGraphicsLayer().also { layer = it }
        target.record(this, layoutDirection, layerSize) {
            // 图层原点是玻璃片左上角再往外一个 padding，故把"effect 坐标"里的输入
            // 平移 +padding 落进图层；shader 里再用 uOrigin 把它减回去。
            translate(padding, padding) {
                val shifted = this
                with(runtime) { shifted.drawInput() }
            }
        }

        val radius = if (style.cornerRadius == Dp.Unspecified) {
            shortest * 0.5f
        } else {
            style.cornerRadius.toPx()
        }.coerceIn(0f, shortest * 0.5f)

        val key = EffectKey(
            // 「在场度」不进缓存键：它只影响落笔时的图层 alpha，跟 shader 的 uniform 无关。
            // 进键的话淡出期间每帧都会重新编译一次 RenderEffect。
            style = style.copy(opacity = 1f),
            width = size.width.roundToInt(),
            height = size.height.roundToInt(),
            padding = padding,
            radius = radius,
            density = density
        )
        if (key != effectKey || effect == null) {
            effect = currentProgram.effect(
                style = style,
                cornerRadiusPx = radius,
                paneWidth = paneWidth,
                paneHeight = paneHeight,
                layerWidth = layerSize.width.toFloat(),
                layerHeight = layerSize.height.toFloat(),
                padding = padding,
                density = density
            )
            effectKey = key
        }
        target.renderEffect = effect?.asComposeRenderEffect()
        // 材质自己的"在场度"：整片玻璃（折射 / tint / 边光）跟着这一个 alpha 落笔。
        // **不靠外层图层的 alpha**——给子树挂动态 alpha 时，Android 会把这块 RenderEffect
        // 先合成进上层图层再整体淡化，玻璃的圆角在那几帧会塌成小圆角矩形
        // （胶囊"先变方再消失"，实测可复现）。这里 alpha 挂在我们自己这层玻璃上，
        // 外面的裁剪与 shader 的尺寸/圆角都不参与，形状全程不变。
        target.alpha = style.opacity.coerceIn(0f, 1f)

        val outline = Path().apply {
            addRoundRect(
                RoundRect(0f, 0f, paneWidth, paneHeight, CornerRadius(radius))
            )
        }
        clipPath(outline) {
            translate(-padding, -padding) {
                drawLayer(target)
            }
        }
    }

    /** 兜底：shader 不可用时至少画一层 tint（形状仍是玻璃片的形状），别让按钮整个消失 */
    private fun DrawScope.drawFallback(style: GlassPaneStyle) {
        val radius = if (style.cornerRadius == Dp.Unspecified) {
            min(size.width, size.height) * 0.5f
        } else {
            style.cornerRadius.toPx()
        }
        drawRoundRect(
            color = style.tint.copy(
                alpha = maxOf(style.tint.alpha, 0.72f) * style.opacity.coerceIn(0f, 1f)
            ),
            cornerRadius = CornerRadius(radius)
        )
    }

    private fun obtainProgram(): LiquidGlassProgram? {
        if (!programChecked) {
            programChecked = true
            program = LiquidGlassProgram.obtain()
        }
        return program
    }

    override fun onTrimMemory(level: dev.chrisbanes.haze.TrimMemoryLevel) {
        releaseLayer()
    }

    override fun dispose() {
        releaseLayer()
        effect = null
        effectKey = null
    }

    private fun releaseLayer() {
        val current = layer ?: return
        graphicsContext?.releaseGraphicsLayer(current)
        layer = null
    }
}
