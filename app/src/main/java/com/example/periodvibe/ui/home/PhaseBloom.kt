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
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.theme.BloomCoreDark
import com.example.periodvibe.ui.theme.BloomCoreEdgeDark
import com.example.periodvibe.ui.theme.BloomCoreEdgeLight
import com.example.periodvibe.ui.theme.BloomCoreLight
import com.example.periodvibe.ui.theme.BloomPollen
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.phaseData
import kotlin.math.PI
import kotlin.math.sin

private val BloomPhaseOrder = listOf(
    CyclePhase.MENSTRATION,
    CyclePhase.FOLLICULAR,
    CyclePhase.OVULATION,
    CyclePhase.LUTEAL
)

private const val PetalLength = 0.78f
private const val PetalWidth = 0.42f
private const val PetalBase = 0.10f
private const val BleedScale = 1.10f
private const val CoreRadius = 0.17f
private const val BloomTilt = 12f
private const val PulseDurationMs = 3200

private val CoreCreamLight = BloomCoreLight
private val CoreCreamDark = BloomCoreDark
private val CoreEdgeLight = BloomCoreEdgeLight
private val CoreEdgeDark = BloomCoreEdgeDark
private val PollenColor = BloomPollen

@Composable
private fun rememberBloomPulse(): Float {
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
    return pulse
}

@Composable
fun PhaseBloomFlower(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val dark = isDarkTheme()
    val reducedMotion = rememberReducedMotion()
    val accents = BloomPhaseOrder.map { phaseData(it).accent }
    val coreLight = if (dark) CoreCreamDark else CoreCreamLight
    val coreEdge = if (dark) CoreEdgeDark else CoreEdgeLight
    val tint = Color(
        red = (accents[0].red + accents[1].red + accents[2].red + accents[3].red) / 4f,
        green = (accents[0].green + accents[1].green + accents[2].green + accents[3].green) / 4f,
        blue = (accents[0].blue + accents[1].blue + accents[2].blue + accents[3].blue) / 4f,
        alpha = 1f
    )

    val pulse = if (reducedMotion) 0f else rememberBloomPulse()

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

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

        accents.forEachIndexed { index, accent ->
            val angle = BloomTilt + index * 90f
            val breathe = 1f + 0.035f * sin((pulse + index * 0.25f) * 2f * PI.toFloat())

            withTransform({
                translate(center.x, center.y)
                rotate(angle, pivot = Offset.Zero)
                scale(breathe * BleedScale, breathe * BleedScale, pivot = Offset.Zero)
            }) {
                drawPath(petalPath, color = accent.copy(alpha = 0.13f))
            }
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
