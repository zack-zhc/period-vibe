package com.example.periodvibe.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.theme.phaseData
import kotlin.math.cos
import kotlin.math.sin

// ============================================================================
// 引导页品牌插画（design-preview/onboarding-apple-preview.html 同源 SVG 移植）
//
// 设计坐标系 200×200。注意：不使用 DrawScope.translate/scale 嵌套变换
// （实测该运行时下嵌套变换绘制错位），全部坐标在 Kotlin 侧换算为像素，
// 路径类图形用 Path.transform(显式仿射矩阵) 一次性变换。
//
// 用色：全部从主题角色派生（见 ArtColors），本文件不出现任何字面色值——
// 之前这里写死了 iOS 的 #FF2D55/#6EC1FF/#AF52DE 等，品牌色改成 tone 板后
// 插画会变成「一个画面两种粉」。四张图各自对应一个阶段色相，因此直接复用
// phaseData() 的 accent + container 作为「强调 → 淡底」的渐变对。
// ============================================================================

private const val DESIGN = 200f

/** 四页插画索引 */
object OnboardingArt {
    const val BLOOM = 0
    const val PREDICTION = 1
    const val HEALTH = 2
    const val REMINDER = 3
}

/** 设计坐标 → 像素的换算上下文 */
private class ArtScale(val s: Float, val ox: Float, val oy: Float) {
    fun x(d: Float) = ox + d * s
    fun y(d: Float) = oy + d * s
    fun px(d: Float) = d * s
    fun point(d: Offset) = Offset(x(d.x), y(d.y))
    fun rect(l: Float, t: Float, r: Float, b: Float) = Rect(x(l), y(t), x(r), y(b))

    /** 缩放+平移矩阵。Compose Matrix 为列主存储（SkM44）：
     *  values[0,4,12] = 第一行 (a,c,e)，values[1,5,13] = 第二行 (b,d,f) */
    fun matrix(): Matrix = Matrix(
        floatArrayOf(
            s, 0f, 0f, 0f,
            0f, s, 0f, 0f,
            0f, 0f, 1f, 0f,
            ox, oy, 0f, 1f
        )
    )

    /** 缩放 + 绕设计坐标 pivot 旋转 θ 度 + 平移（列主存储） */
    fun matrixRotate(degrees: Float, pivot: Offset): Matrix {
        val t = Math.toRadians(degrees.toDouble())
        val c = cos(t).toFloat()
        val sn = sin(t).toFloat()
        val rp = Offset(pivot.x * c - pivot.y * sn, pivot.x * sn + pivot.y * c)
        val e = ox + s * (pivot.x - rp.x)
        val f = oy + s * (pivot.y - rp.y)
        return Matrix(
            floatArrayOf(
                s * c, s * sn, 0f, 0f,
                -s * sn, s * c, 0f, 0f,
                0f, 0f, 1f, 0f,
                e, f, 0f, 1f
            )
        )
    }
}

/**
 * 插画用色：全部从主题角色派生。
 *
 * 四页分别对应一个周期阶段色相（Bloom=经期粉、Prediction=黄体蓝、Health=经期粉、
 * Reminder=排卵紫），所以直接把 [phaseData] 的 container/accent 当作「淡底 → 强调」
 * 的渐变对；金色取 tertiary 族，中性面取表面积角色。换主题/深浅切换时插画自动跟随。
 */
private data class ArtColors(
    val brand: Color,
    val brandPale: Color,
    val onBrand: Color,
    val gold: Color,
    val goldDeep: Color,
    val neutral: Color,
    /** 装饰性细线（轨道点、环底）：outlineVariant，不叠透明度 */
    val hairline: Color,
    val cool: Color,
    val coolSoft: Color,
    val violet: Color,
    val violetSoft: Color,
)

@Composable
fun OnboardingIllustration(
    index: Int,
    timeSec: Float,
    modifier: Modifier = Modifier
) = OnboardingIllustration(index = index, timeProvider = { timeSec }, modifier = modifier)

@Composable
fun OnboardingIllustration(
    index: Int,
    timeProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val luteal = phaseData(CyclePhase.LUTEAL)
    val ovulation = phaseData(CyclePhase.OVULATION)
    val colors = ArtColors(
        brand = scheme.primary,
        brandPale = scheme.inversePrimary,
        onBrand = scheme.onPrimary,
        gold = scheme.tertiaryContainer,
        goldDeep = scheme.tertiaryFixedDim,
        neutral = extendedColors.illustrationNeutral,
        hairline = scheme.outlineVariant,
        cool = luteal.accent,
        coolSoft = luteal.container,
        violet = ovulation.accent,
        violetSoft = ovulation.container,
    )

    Canvas(modifier = modifier) {
        val timeSec = timeProvider()
        val s = size.minDimension / DESIGN
        val art = ArtScale(s, size.width / 2f - 100f * s, size.height / 2f - 100f * s)
        when (index) {
            OnboardingArt.BLOOM -> drawBloom(art, colors)
            OnboardingArt.PREDICTION -> drawPrediction(art, colors, timeSec)
            OnboardingArt.HEALTH -> drawHealth(art, colors, timeSec)
            OnboardingArt.REMINDER -> drawReminder(art, colors, timeSec)
        }
    }
}

/* ---------------- 页 1 · Bloom 花 ---------------- */
private fun DrawScope.drawBloom(art: ArtScale, colors: ArtColors) {
    val petalBrush = Brush.linearGradient(
        colors = listOf(colors.brandPale, colors.brand),
        start = art.point(Offset(100f, 10f)),
        end = art.point(Offset(100f, 102f))
    )
    repeat(6) { i ->
        val petalPath = Path().apply {
            addOval(Rect(76f, 10f, 124f, 102f))
            transform(art.matrixRotate(i * 60f, Offset(100f, 100f)))
        }
        drawPath(petalPath, petalBrush, alpha = 0.92f)
    }
    drawCircle(color = colors.neutral, radius = art.px(30f), center = art.point(Offset(100f, 100f)))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(colors.gold, colors.goldDeep),
            center = art.point(Offset(100f, 96f)),
            radius = art.px(22f)
        ),
        radius = art.px(22f),
        center = art.point(Offset(100f, 100f))
    )
}

/* ---------------- 页 2 · 预测环 ---------------- */
private fun DrawScope.drawPrediction(art: ArtScale, colors: ArtColors, timeSec: Float) {
    val center = art.point(Offset(100f, 100f))
    val dotColor = colors.hairline
    // 点状轨道慢速旋转（24s/圈，对应预览稿 orbit 动画）
    val orbitDeg = (timeSec % 24f) / 24f * 360f
    repeat(40) { i ->
        val a = Math.toRadians(i * 9.0 + orbitDeg)
        drawCircle(
            color = dotColor,
            radius = art.px(1.1f),
            center = center + Offset((cos(a) * art.px(84f)).toFloat(), (sin(a) * art.px(84f)).toFloat())
        )
    }
    drawCircle(
        color = colors.coolSoft,
        radius = art.px(64f),
        center = center,
        style = Stroke(width = art.px(11f))
    )
    val arcFrom = colors.coolSoft
    val arcTo = colors.cool
    drawArc(
        brush = Brush.linearGradient(
            colors = listOf(arcFrom, arcTo),
            start = art.point(Offset(36f, 36f)),
            end = art.point(Offset(164f, 164f))
        ),
        startAngle = 135f,
        sweepAngle = 260f,
        useCenter = false,
        topLeft = art.point(Offset(36f, 36f)),
        size = Size(art.px(128f), art.px(128f)),
        style = Stroke(width = art.px(11f), cap = StrokeCap.Round)
    )
    val knobAngle = Math.toRadians(35.0)
    val knob = center + Offset(
        (cos(knobAngle) * art.px(64f)).toFloat(),
        (sin(knobAngle) * art.px(64f)).toFloat()
    )
    drawCircle(color = arcTo, radius = art.px(9f), center = knob)
    drawCircle(color = colors.neutral, radius = art.px(4f), center = knob)
    drawStar(
        art = art,
        center = Offset(100f, 100f),
        r = 34f,
        waist = 0.16f,
        brush = Brush.linearGradient(
            colors = listOf(arcTo, colors.violet),
            start = art.point(Offset(80f, 76f)),
            end = art.point(Offset(120f, 124f))
        )
    )
    drawStar(
        art = art,
        center = Offset(138f, 64f),
        r = 14f,
        waist = 0.2f,
        brush = Brush.linearGradient(listOf(arcFrom, arcFrom))
    )
}

private fun DrawScope.drawStar(art: ArtScale, center: Offset, r: Float, waist: Float, brush: Brush) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(
            center.x + r * waist, center.y - r * waist,
            center.x + r, center.y
        )
        quadraticTo(
            center.x + r * waist, center.y + r * waist,
            center.x, center.y + r
        )
        quadraticTo(
            center.x - r * waist, center.y + r * waist,
            center.x - r, center.y
        )
        quadraticTo(
            center.x - r * waist, center.y - r * waist,
            center.x, center.y - r
        )
        close()
    }
    path.transform(art.matrix())
    drawPath(path, brush)
}

/* ---------------- 页 3 · 心形 + 心电 ---------------- */
private fun DrawScope.drawHealth(art: ArtScale, colors: ArtColors, timeSec: Float) {
    val heart = Path().apply {
        moveTo(100f, 168f)
        cubicTo(46f, 128f, 28f, 96f, 44f, 68f)
        cubicTo(57f, 45f, 88f, 43f, 100f, 66f)
        cubicTo(112f, 43f, 143f, 45f, 156f, 68f)
        cubicTo(172f, 96f, 154f, 128f, 100f, 168f)
        close()
    }
    heart.transform(art.matrix())
    drawPath(
        heart,
        Brush.verticalGradient(
            colors = listOf(colors.brandPale, colors.brand),
            startY = art.y(40f),
            endY = art.y(168f)
        )
    )
    val ecg = Path().apply {
        moveTo(52f, 104f)
        lineTo(74f, 104f)
        lineTo(84f, 84f)
        lineTo(96f, 126f)
        lineTo(106f, 96f)
        lineTo(116f, 104f)
        lineTo(148f, 104f)
    }
    ecg.transform(art.matrix())
    // 心电描线循环（2.8s：前 55% 描完、其余保持，对应预览稿 ecg 关键帧）
    val measure = PathMeasure().apply { setPath(ecg, false) }
    val cycle = (timeSec % 2.8f) / 2.8f
    val frac = minOf(1f, cycle / 0.55f)
    if (frac > 0.01f) {
        val segment = Path()
        measure.getSegment(0f, measure.length * frac, segment, true)
        drawPath(
            segment,
            color = colors.onBrand,
            style = Stroke(width = art.px(6.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/* ---------------- 页 4 · 提醒铃 ---------------- */
private fun DrawScope.drawReminder(art: ArtScale, colors: ArtColors, timeSec: Float) {
    val from = colors.violetSoft
    val to = colors.violet
    val bell = Path().apply {
        // 与预览稿 SVG 同坐标：铃身跨 x 56~144，顶钮为 r9 半圆凸包（一体路径，非独立圆）
        moveTo(100f, 26f)
        arcTo(Rect(91f, 26f, 109f, 44f), 270f, 90f, false)   // 顶钮右半：顶(100,26)→右(109,35)
        lineTo(109f, 40.6f)
        cubicTo(130.4f, 46.4f, 144f, 66f, 144f, 91f)
        lineTo(144f, 112.6f)
        lineTo(155.2f, 125.8f)
        cubicTo(157.6f, 128.6f, 155.6f, 133f, 151.9f, 133f)
        lineTo(48.1f, 133f)
        cubicTo(44.4f, 133f, 42.4f, 128.6f, 44.8f, 125.8f)
        lineTo(56f, 112.6f)
        lineTo(56f, 91f)
        cubicTo(56f, 66f, 69.6f, 46.4f, 91f, 40.6f)
        lineTo(91f, 35f)
        arcTo(Rect(91f, 26f, 109f, 44f), 180f, 90f, false)   // 顶钮左半：左(91,35)→顶(100,26)
        close()
    }
    bell.transform(art.matrix())
    drawPath(
        bell,
        Brush.verticalGradient(listOf(from, to), startY = art.y(34f), endY = art.y(146f))
    )
    drawArc(
        color = to,
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        // 铃舌下半圆：圆心 (100,140)、r16 → 包围盒顶边 y=124
        topLeft = art.point(Offset(84f, 124f)),
        size = Size(art.px(32f), art.px(32f)),
        style = Stroke(width = art.px(8f), cap = StrokeCap.Round)
    )
    // 两侧声波脉冲（2.6s 周期、双环错相 0.5s，对应预览稿 ripple 关键帧）
    fun drawRipple(r: Float, w: Float, t: Float, mul: Float) {
        val scale = 0.72f + 0.43f * t
        val alpha = (if (t < 0.25f) t / 0.25f else 1f - (t - 0.25f) / 0.75f) * 0.8f * mul
        if (alpha <= 0.01f) return
        val rr = art.px(r * scale)
        val c = art.point(Offset(100f, 96f))
        val tl = Offset(c.x - rr, c.y - rr)
        val sz = Size(rr * 2f, rr * 2f)
        drawArc(color = to.copy(alpha = alpha), startAngle = 165f, sweepAngle = 30f,
            useCenter = false, topLeft = tl, size = sz,
            style = Stroke(width = art.px(w), cap = StrokeCap.Round))
        drawArc(color = to.copy(alpha = alpha), startAngle = -15f, sweepAngle = 30f,
            useCenter = false, topLeft = tl, size = sz,
            style = Stroke(width = art.px(w), cap = StrokeCap.Round))
    }
    drawRipple(64f, 5f, (timeSec % 2.6f) / 2.6f, 1f)
    drawRipple(82f, 4f, ((timeSec + 2.1f) % 2.6f) / 2.6f, 0.5f)
}
