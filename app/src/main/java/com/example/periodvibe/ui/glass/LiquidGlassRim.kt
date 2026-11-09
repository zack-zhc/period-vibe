package com.example.periodvibe.ui.glass

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// 液态玻璃的**边**：FlClash 的 rim（shaders/liquid_glass.frag，第 426-474 行）
//
// haze 的 GlassStyle 管的是"体"（折射 / 霜化 / 色调 / 增白），边只有两样东西：
//   - specularIntensity：一盏点在材质中心的光，法线朝外时 dot < 0 → 边上一律不亮。
//     实测（haze-glass 2.0.1 的 buildRim）：默认 lightPosition = Center 时镜面项恒为 0，
//     只剩 edgeShadow 那道内侧柔暗边——所以玻璃件"没有高光"不奇怪，它本来就没画。
//   - edgeShadow：**内侧**一圈暗边，四边等强，没有方向。
//
// FlClash 的边是两笔，方向明确（iOS 27 玻璃在模拟器上量的）：
//   1. **暗线**：贴边 0.67dp（shader 的 kLine），两侧最重（|normal.x|³）、上下最轻，
//      浅色的按钮档上下只给 1/4，深色档上下干脆不给（"a dark button's top and bottom"）；
//   2. **高光**：上下两条弧，权重是法线"朝上部分"的平方（normal.y²）——侧面归零，
//      1.2dp 内衰减完，另 1/6 摊成一条 4.5dp 的尾巴；落笔 = screen + 加光两笔
//      （shader 的 rimAdded 0.38：`glass += (1 - (1 - added) * glass) * shine`），
//      所以白片会被"抬亮"，而不是被刷上一层白。
//
// 为什么在 Compose 里按"形状 + 渐变"重画，而不是把 shader 搬过来：
// - 底纹已经是 haze 的（它按件采样、按件模糊），高光与暗线只需要**形状**，不需要背景；
// - shader 那套要在 API 33 才有 AGSL，而玻璃件是 API 31 也要有的基础件；
// - 圆角矩形的法线权重有解析解：圆角上 `normal.y = 1 - y / r`，故 `normal.y² = (1 - y/r)²`，
//   一条竖向渐变就能把它逐像素落下来（见 [glassLightBrush]），比逐像素 SDF 便宜得多。
//
// 数值换算（FlClash 的 darken 是"混黑的比例"，这里落成"黑的血量"）：
// 浅色页面 (242,241,246) 上，shader 的 `dark = max(under - 0.298, 0.22 * under)`，
// 故 alpha ≈ darken × 0.298 / 0.949——按钮档上下 0.25 → **8%**、两侧 0.75 → **24%**。
// ============================================================================

/**
 * 一道玻璃边的规格。缺省值 = FlClash `LiquidGlassStyle.regular`（按钮档）的量法。
 *
 * 用 [button] / [tinted] / [bar] 取档，不要在各调用点手写数值：这三档分别对应 FlClash 的
 * `regular`（浅玻璃按钮）/ `tinted`（着色按钮）/ `pill`（底栏胶囊）。
 */
@Immutable
data class LiquidGlassRim(
    /** 贴边暗线宽度（shader 的 kLine = 0.67dp） */
    val lineWidth: Dp = 0.67.dp,
    /** 上下两条边上的暗线（深色档给 Transparent：FlClash 深色档不画上下线） */
    val line: Color = Color.Black.copy(alpha = 0.08f),
    /** 两侧的暗线（|normal.x|³ 加权，故比 [line] 重） */
    val lineSide: Color = Color.Black.copy(alpha = 0.24f),
    /** 高光强度（FlClash rim 0.28 / 栏体 0.35） */
    val light: Float = 0.28f,
    /**
     * 高光里"直接加光"那一份（FlClash 的 rimAdded）：0 = 全部按 screen 落（近白玻璃上几乎
     * 看不见），1 = 全部相加。按钮档 0.38、栏体档 FlClash 没写（= 0，纯 screen）。
     *
     * 拆解（逐像素等价）：`glass += (1 - (1 - added)·glass)·shine` 可以写成
     * `glass = screen(glass, shine·(1 - added)) + shine·added`——而 screen 恰好等于
     * "SrcOver 一层白、alpha = shine"（c·(1-a) + a，a = shine 时就是 c + shine(1-c)）。
     * 所以两笔：一笔 SrcOver 白 alpha = shine·(1 - added)，一笔 Plus 白 alpha = shine·added。
     */
    val added: Float = 0.38f,
    /** 最亮那道高光的宽度（按钮 1.2dp、栏体 1.3dp） */
    val lightWidth: Dp = 1.2.dp,
    /** 尾巴长度（shader 的 kRimTail 4.5dp） */
    val tail: Dp = 4.5.dp,
    /** 尾巴起点占高光的比例（shader 的 mix(band, tail, rimTail)，rimTail = 1/6） */
    val tailShare: Float = 0.12f
) {
    companion object {
        /**
         * 浅色玻璃按钮（FlClash `LiquidGlassStyle.regular`）：
         * 上下线 8% / 两侧线 24% / 高光 0.28。
         *
         * 深色档上下不画线（shader 的 hairline = 0），两侧仍是暗线。深色档那条侧线按 shader
         * 的原式算是**约 55% 黑**（暗玻璃贴近 `dark` 下限，暗得最狠）；这里收到 30%——
         * 深色档的玻璃片本身只有 (45,45,46)，55% 会在左右压出两道"括号"，读成描边而不是玻璃。
         */
        fun button(dark: Boolean): LiquidGlassRim = if (dark) {
            LiquidGlassRim(
                line = Color.Transparent,
                lineSide = Color.Black.copy(alpha = 0.30f),
                light = 0.28f
            )
        } else {
            LiquidGlassRim()
        }

        /**
         * 着色按钮（FlClash `LiquidGlassStyle.tinted`）：线更淡、高光只有按钮档的 0.6 倍——
         * 实底上再打一圈白高光会把色相洗掉，FlClash 在 tinted 档就是这么收的（rim 0.2 / 0.14）。
         */
        fun tinted(dark: Boolean): LiquidGlassRim = if (dark) {
            LiquidGlassRim(
                line = Color.Transparent,
                lineSide = Color.Black.copy(alpha = 0.24f),
                light = 0.14f
            )
        } else {
            LiquidGlassRim(
                line = Color.Black.copy(alpha = 0.10f),
                lineSide = Color.Black.copy(alpha = 0.16f),
                light = 0.20f
            )
        }

        /**
         * 底栏 / 顶栏那类"栏体"（FlClash `LiquidGlassStyle.pill`）：线**四边等强**
         * （pill 档只写 hairline、不写 hairlineSide，故 darken 恒为 0.35 → 11%），高光 0.35，
         * 亮带宽 1.3dp。
         *
         * 深色档 FlClash 不画线；本应用深色底栏仍留一道 8% 白线——深色页面上没有这条线，
         * 栏体的轮廓就只剩投影（深色档投影本来就弱），整条栏会散掉。
         *
         * 栏体的 [added] 比按钮低：FlClash 的 pill 档没写 rimAdded（= 0，纯 screen），
         * 而它是**大面积**玻璃，全相加会在栏沿拉出一条白带。取 0.2：仍比纯 screen 抬一档，
         * 白栏压白页时顶边读得出"一道边"，又不至于读成白条。
         */
        fun bar(dark: Boolean): LiquidGlassRim = if (dark) {
            LiquidGlassRim(
                line = Color.White.copy(alpha = 0.08f),
                lineSide = Color.White.copy(alpha = 0.08f),
                light = 0.35f,
                added = 0.2f,
                lightWidth = 1.3.dp
            )
        } else {
            LiquidGlassRim(
                line = Color.Black.copy(alpha = 0.11f),
                lineSide = Color.Black.copy(alpha = 0.11f),
                light = 0.35f,
                added = 0.2f,
                lightWidth = 1.3.dp
            )
        }
    }
}

/**
 * 给一块玻璃画边：贴边暗线 + 上下高光（含尾巴）。
 *
 * 必须画在玻璃材质**之后**（`hazeGlass(...).liquidGlassRim(...)`），且调用方负责把内容
 * 裁进形状里；本 modifier 只按形状描边，不做裁剪。
 *
 * 用 `drawBehind` 而不是 `drawWithContent`：边要落在内容**之下**——按钮的图标 / 文字、
 * 底栏的透镜与标签都可能压到栏沿，高光若盖在它们上面会被读成"横过内容的一道亮痕"。
 * 玻璃材质先画、边其次、内容最后，正是 FlClash 的层序（pane → rim → child）。
 *
 * @param cornerRadius 圆角；不传 = 药丸件（半径取短边一半）。传了圆角卡片才不会读成胶囊。
 */
fun Modifier.liquidGlassRim(
    rim: LiquidGlassRim,
    cornerRadius: Dp = Dp.Unspecified
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawWithCache onDrawBehind {}

    val lineWidth = rim.lineWidth.toPx()
    // 短边决定半径上限：描边中心线还要再往里收 lineWidth，故上限先减掉它
    val maxRadius = ((min(w, h) - lineWidth) / 2f).coerceAtLeast(0f)
    val radius = (if (cornerRadius == Dp.Unspecified) maxRadius else cornerRadius.toPx())
        .coerceIn(0f, maxRadius)

    // 圆角占宽的比例 = "拐角区间"：这里从 [lineSide] 线性过渡到 [line]。
    // FlClash 用的是 |normal.x|³，线性插值在 45° 处给 0.5、立方给 0.35——同一档，
    // 这个宽度（1px 级别）上看不出差别，省掉逐像素法线。
    val flank = (radius / w).coerceIn(0.001f, 0.499f)
    val lineBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0f to rim.lineSide,
            flank to rim.line,
            (1f - flank) to rim.line,
            1f to rim.lineSide
        ),
        startX = 0f,
        endX = w
    )

    // 高光的两笔：FlClash 的 `glass += (1 - (1 - added) * glass) * shine`，
    // 拆成 screen + 加光两笔，正好逐像素等价（推导见文件头 / LiquidGlassRim.added）。
    // 两笔的 brush 都只与尺寸有关，故在这里按尺寸缓存一次，不要每帧重建。
    val lightWidth = rim.lightWidth.toPx()
    val tail = rim.tail.toPx()
    val lightBands = buildList {
        if (rim.light > 0f) {
            if (tail > lightWidth) {
                add(
                    GlassLightBand(
                        inset = lineWidth + tail / 2f,
                        width = tail,
                        brushes = glassLightBrush(
                            height = h,
                            radius = radius,
                            alpha = rim.light * rim.tailShare,
                            added = rim.added
                        )
                    )
                )
            }
            add(
                GlassLightBand(
                    inset = lineWidth + lightWidth / 2f,
                    width = lightWidth,
                    brushes = glassLightBrush(
                        height = h,
                        radius = radius,
                        alpha = rim.light,
                        added = rim.added
                    )
                )
            )
        }
    }

    onDrawBehind {
        // ---- 1) 高光先落 ----
        lightBands.forEach { band ->
            val topLeft = Offset(band.inset, band.inset)
            val bandSize = Size(w - 2f * band.inset, h - 2f * band.inset)
            val corner = CornerRadius((radius - band.inset).coerceAtLeast(0f))
            // screen 那一份：白 alpha = shine * (1 - added)，SrcOver 白就等于 screen
            drawRoundRect(
                brush = band.screen,
                topLeft = topLeft,
                size = bandSize,
                cornerRadius = corner,
                style = Stroke(band.width)
            )
            // 加光那一份：直接相加（白片被抬亮，而不是被刷白）
            drawRoundRect(
                brush = band.added,
                topLeft = topLeft,
                size = bandSize,
                cornerRadius = corner,
                style = Stroke(band.width),
                blendMode = BlendMode.Plus
            )
        }

        // ---- 2) 暗线最后落 ----
        //
        // 画在**高光之后**：UIKit 把这道线画在玻璃**外面**（"just outside the bounds"），
        // 所以它不参与高光、反而把高光的外沿压住——先画高光、再落线，最外一像素才会是
        // 那道发灰的轮廓，而不是被加光冲成纯白（实测：反过来的顺序，顶边整条消失）。
        if (rim.line.alpha > 0f || rim.lineSide.alpha > 0f) {
            drawRoundRect(
                brush = lineBrush,
                topLeft = Offset(lineWidth / 2f, lineWidth / 2f),
                size = Size(w - lineWidth, h - lineWidth),
                cornerRadius = CornerRadius((radius - lineWidth / 2f).coerceAtLeast(0f)),
                style = Stroke(lineWidth)
            )
        }
    }
}

/** 一条高光带：中心线距边 [inset]、宽 [width]，screen / 加光两笔各自的 brush */
private class GlassLightBand(
    val inset: Float,
    val width: Float,
    brushes: Pair<Brush, Brush>
) {
    val screen: Brush = brushes.first
    val added: Brush = brushes.second
}

/**
 * 高光的竖向渐变：顶边最亮、到底边同样亮，两侧为零。
 *
 * 权重取 `(1 - y / r)²`，这正是圆角上的 `normal.y²`（圆心 (r, r)、半径 r 的圆上
 * `y = r - r·cosθ`、`normal.y = cosθ`，故 `normal.y = 1 - y/r`）。直边上 `normal.y = 1`、
 * y ≈ 0，同一支式子给满值——一笔同时对上直边与拐角。
 */
private fun glassLightBrush(
    height: Float,
    radius: Float,
    alpha: Float,
    added: Float
): Pair<Brush, Brush> {
    val r = radius.coerceIn(0.5f, height / 2f)

    fun brushOf(scale: Float): Brush {
        val stops = ArrayList<Pair<Float, Color>>(12)

        fun add(progress: Float, value: Float) {
            val position = progress.coerceIn(0f, 1f)
            if (stops.isEmpty() || position > stops.last().first + 1e-4f) {
                stops.add(position to Color.White.copy(alpha = value * scale))
            }
        }

        // 顶边：4 段折线逼近 (1 - t)²（t = y / r）
        for (index in 0..4) {
            val t = index / 4f
            add(r / height * t, alpha * (1f - t) * (1f - t))
        }
        // 腰上（两侧）：没有高光
        add(0.5f, 0f)
        // 底边：镜像，同样 4 段
        for (index in 4 downTo 0) {
            val t = index / 4f
            add(1f - r / height * t, alpha * (1f - t) * (1f - t))
        }
        return Brush.verticalGradient(
            colorStops = stops.toTypedArray(),
            startY = 0f,
            endY = height
        )
    }

    val screen = (1f - added).coerceIn(0f, 1f)
    val lit = added.coerceIn(0f, 1f)
    return brushOf(screen) to brushOf(lit)
}

/**
 * 玻璃的投影：**只落在形状外面**（FlClash 的 `_paintShadows`：
 * "It casts [shadows] only outside itself, as one under it would show through"）。
 *
 * 为什么不能用 [androidx.compose.foundation.layout.padding] 之外的 `Modifier.shadow`：
 * 那一道是按形状画的一团模糊影，**连形状内部也有**；玻璃是半透的、而且 haze 采样的正是
 * 它自己下面那一片场景，于是影子被采进玻璃里——实测 29dp 圆钮压在白卡上，圆钮下半部
 * 浮着一团灰（本文件改成 outside-only 后消失）。玻璃的影只能落在外面，里面是玻璃，不是地面。
 *
 * 实现：BlurMaskFilter 模糊一版同形状的填充，再用 `ClipOp.Difference` 把形状内部裁掉。
 *
 * 两个入口：
 * - [liquidGlassShadow]（elevation 版）按 Material 的观感折模糊 / 下沉（× 0.65 / × 0.35）；
 * - [glassShadowLayer] 直接给实测的模糊 / 下移，用来逐层复刻 FlClash 的 `BoxShadow`
 *   （它的浮起件影都极淡：底栏 1.3% 黑 / 3.8dp / 6.5dp，透镜 5.5% / 5dp / 8dp，
 *   菜单与警示框两层 9% / 16.5dp / 4dp ＋ 4.5% / 42dp / 8dp）。
 *
 * @param elevation 抬升量
 * @param color 影子色（FlClash 的浮起件都是很淡的黑，见上）
 * @param blur 模糊半径；缺省 = elevation × 0.65
 * @param offsetY 下移量；缺省 = elevation × 0.35
 */
fun Modifier.liquidGlassShadow(
    elevation: Dp,
    shape: RoundedCornerShape,
    color: Color,
    blur: Dp = elevation * 0.65f,
    offsetY: Dp = elevation * 0.35f,
    /** 运行期附加淡化（**绘制期**读取）：抬升量这类动画值从这里给。写进 [color] 是组合期读取，会逐帧重组宿主 */
    alphaFactor: (() -> Float)? = null
): Modifier = glassShadowLayer(
    shape = shape,
    color = color,
    blur = blur,
    offsetY = offsetY,
    alphaFactor = alphaFactor
)

/**
 * 一层玻璃影：直接给实测的模糊半径与下移（复刻 FlClash 的 BoxShadow 用）。
 *
 * 多层就叠多个本修饰符——FlClash 的菜单 / 警示框就是**两层**：
 * `9% 黑 / 16.5dp / 下移 4dp` + `4.5% 黑 / 42dp / 下移 8dp`（深色档再 ×1.5）。
 * 每一层都只在形状外落下，互不叠加在玻璃体内。
 *
 * 影的形状、滤镜、偏移都只跟尺寸 / 参数有关：用 `drawWithCache` 缓存，动画期间
 * 逐帧只有 alpha 在变（[alphaFactor]），不再每帧新建 Paint / BlurMaskFilter / Path。
 */
fun Modifier.glassShadowLayer(
    shape: RoundedCornerShape,
    color: Color,
    blur: Dp,
    offsetY: Dp,
    alphaFactor: (() -> Float)? = null
): Modifier = drawWithCache {
    if (color.alpha <= 0f || blur <= 0.dp) {
        return@drawWithCache onDrawBehind { }
    }
    val blurPx = blur.toPx().coerceAtLeast(0.5f)
    val offsetPx = offsetY.toPx()
    val radius = shape.topStart.toPx(size, this)
        .coerceIn(0f, min(size.width, size.height) / 2f)
    val outline = Path().apply {
        addRoundRect(
            RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius))
        )
    }
    // 平台 Paint：模糊滤镜只有 android.graphics 一侧有，Compose 的 Paint 最终也要落到它
    val shadowPaint = android.graphics.Paint().apply {
        this.color = color.toArgb()
        isAntiAlias = true
        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
    }
    onDrawBehind {
        if (alphaFactor != null) {
            shadowPaint.alpha = (color.alpha * alphaFactor().coerceIn(0f, 1f) * 255f).roundToInt()
        }
        if (shadowPaint.alpha <= 0) return@onDrawBehind
        clipPath(outline, clipOp = ClipOp.Difference) {
            drawIntoCanvas { canvas ->
                canvas.save()
                canvas.translate(0f, offsetPx)
                canvas.nativeCanvas.drawRoundRect(
                    0f,
                    0f,
                    size.width,
                    size.height,
                    radius,
                    radius,
                    shadowPaint
                )
                canvas.restore()
            }
        }
    }
}
