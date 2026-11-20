package com.example.periodvibe.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.theme.BloomCoreDark
import com.example.periodvibe.ui.theme.BloomCoreEdgeDark
import com.example.periodvibe.ui.theme.BloomCoreEdgeLight
import com.example.periodvibe.ui.theme.BloomCoreLight
import com.example.periodvibe.ui.theme.BloomPollen
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.phaseData
import kotlin.math.PI
import kotlin.math.sin

// ============================================================================
// 相位绽放花：空状态 Hero 的矢量插画（温暖人文语汇，取代轨道系统的科技感）。
//
// 一朵四瓣花：花瓣按周期顺序（月经粉 → 卵泡青 → 排卵紫 → 黄体蓝）顺时针排布，
// 每瓣就是一段相位旅程。水彩质感来自两层叠加——外圈更淡更大的"洇色"层 +
// 本体从瓣根到瓣尖的渐亮渐变；四瓣以微小相位差交替呼吸，读作"正在生长"。
// 花心是暖奶油色（花粉点环绕），整朵花罩在四色均混的柔光里。
// 颜色全部走相位主题（明暗主题各取各的那套色），无位图、无文字。
// ============================================================================

/** 四相位（按周期顺序：月经→卵泡→排卵→黄体）= 四瓣花顺时针排布顺序 */
private val BloomPhaseOrder = listOf(
    CyclePhase.MENSTRATION,
    CyclePhase.FOLLICULAR,
    CyclePhase.OVULATION,
    CyclePhase.LUTEAL
)

// 画布坐标系：按 0..1 相对半径给出（本文件唯一"魔数"集中地）
private const val PetalLength = 0.78f     // 花瓣长度（自花心外缘起）
private const val PetalWidth = 0.42f      // 花瓣半宽 / 长度
private const val PetalBase = 0.10f       // 瓣根离花心的距离（藏在花心圆之下）
private const val BleedScale = 1.10f      // 水彩"洇色"外层的放大倍率
private const val CoreRadius = 0.17f      // 花心半径
private const val BloomTilt = 12f         // 整朵花的自然倾斜（度，破除呆板正放）
private const val PulseDurationMs = 3200  // 呼吸一吸一呼

// 暖色花心取自令牌层（Color.kt 的 BloomCore*）：不随相位主题变，只随深浅调明度
private val CoreCreamLight = BloomCoreLight
private val CoreCreamDark = BloomCoreDark
private val CoreEdgeLight = BloomCoreEdgeLight
private val CoreEdgeDark = BloomCoreEdgeDark
private val PollenColor = BloomPollen

/**
 * 相位绽放花。
 *
 * @param size 画布边长（正方形；外层呼吸光环由 EmptyHaloHero 承担）
 */
@Composable
fun PhaseBloomFlower(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val dark = isDarkTheme()
    // 颜色在组合侧解析（Canvas 的 DrawScope 非 @Composable）
    val accents = BloomPhaseOrder.map { phaseData(it).accent }
    val coreLight = if (dark) CoreCreamDark else CoreCreamLight
    val coreEdge = if (dark) CoreEdgeDark else CoreEdgeLight
    // 四色均混作花外柔光（分量手动平均，避开实验性 Color.plus）
    val tint = Color(
        red = (accents[0].red + accents[1].red + accents[2].red + accents[3].red) / 4f,
        green = (accents[0].green + accents[1].green + accents[2].green + accents[3].green) / 4f,
        blue = (accents[0].blue + accents[1].blue + accents[2].blue + accents[3].blue) / 4f,
        alpha = 1f
    )

    // 呼吸：0→1 往复；四瓣各自叠加 1/4 周期相位差，交替起伏读作"生长"
    val transition = rememberInfiniteTransition(label = "phaseBloom")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = PulseDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bloomPulse"
    )

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // ---- 花外柔光：四色均混的一团暖雾，随呼吸明暗 ----
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tint.copy(alpha = 0.14f + 0.05f * pulse),
                    tint.copy(alpha = 0f)
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // ---- 花瓣路径：以原点为瓣根、朝 -y 的饱满水滴形（四瓣共用一条）----
        val petalLen = radius * PetalLength
        val petalHalfW = petalLen * PetalWidth
        val petalBase = radius * PetalBase
        val petalPath = Path().apply {
            moveTo(0f, -petalBase)
            cubicTo(
                -petalHalfW, -petalBase - petalLen * 0.30f,
                -petalHalfW * 0.85f, -petalBase - petalLen * 0.88f,
                0f, -petalBase - petalLen
            )
            cubicTo(
                petalHalfW * 0.85f, -petalBase - petalLen * 0.88f,
                petalHalfW, -petalBase - petalLen * 0.30f,
                0f, -petalBase
            )
            close()
        }

        // ---- 四瓣：顺时针 = 周期顺序；每瓣先洇色后本体，带 1/4 周期差的呼吸缩放 ----
        accents.forEachIndexed { index, accent ->
            val angle = BloomTilt + index * 90f
            // 交替呼吸：各瓣正弦相位错开 90°，此起彼伏
            val breathe = 1f + 0.035f * sin((pulse + index * 0.25f) * 2f * PI.toFloat())

            // 洇色层：更大更淡，水彩在纸上晕开的边
            withTransform({
                translate(center.x, center.y)
                rotate(angle, pivot = Offset.Zero)
                scale(breathe * BleedScale, breathe * BleedScale, pivot = Offset.Zero)
            }) {
                drawPath(petalPath, color = accent.copy(alpha = 0.13f))
            }
            // 本体：瓣根浓、瓣尖透且提亮（向白渐混），读作光从花尖透过来
            withTransform({
                translate(center.x, center.y)
                rotate(angle, pivot = Offset.Zero)
                scale(breathe, breathe, pivot = Offset.Zero)
            }) {
                drawPath(
                    path = petalPath,
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to accent.copy(alpha = 0.88f),
                            0.72f to accent.copy(alpha = 0.66f),
                            1f to lerp(accent, Color.White, 0.45f).copy(alpha = 0.52f)
                        ),
                        start = Offset(0f, -petalBase),
                        end = Offset(0f, -petalBase - petalLen)
                    )
                )
            }
        }

        // ---- 花心：暖奶油球 + 环绕花粉点（人文感的温度锚点）----
        val coreR = radius * CoreRadius * (1f + 0.03f * pulse)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    coreLight.copy(alpha = 0.55f),
                    coreLight.copy(alpha = 0f)
                ),
                center = center,
                radius = coreR * 1.7f
            ),
            radius = coreR * 1.7f,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to coreLight,
                    0.72f to lerp(coreLight, coreEdge, 0.55f),
                    1f to coreEdge
                ),
                center = Offset(center.x - coreR * 0.3f, center.y - coreR * 0.35f),
                radius = coreR * 2.1f
            ),
            radius = coreR,
            center = center
        )
        // 花粉点：8 粒小点绕花心一圈（跟着整体倾斜，随呼吸轻微张合）
        val pollenRing = coreR * 0.52f * (1f + 0.06f * pulse)
        val pollenR = coreR * 0.095f
        for (i in 0 until 8) {
            val a = Math.toRadians((BloomTilt + i * 45.0))
            drawCircle(
                color = PollenColor.copy(alpha = 0.50f),
                radius = pollenR,
                center = Offset(
                    center.x + pollenRing * sin(a).toFloat(),
                    center.y - pollenRing * kotlin.math.cos(a).toFloat()
                )
            )
        }
    }
}
