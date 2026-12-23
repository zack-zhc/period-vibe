package com.example.periodvibe.ui.history

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.phaseData

private data class RecordStackCard(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    val corner: Float,
    val angle: Float,
    val color: Color,
    val delay: Float,
    val hero: Boolean
)

@Composable
internal fun rememberHistoryRecordStackGrowth(): State<Float> {
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    return animateFloatAsState(
        targetValue = if (entered || reducedMotion) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.defaultSpatialSpec()
        },
        label = "historyEmptyStack"
    )
}

@Composable
internal fun HistoryEmptyRecordStackArtwork(
    growth: State<Float>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val pink = MaterialTheme.colorScheme.primaryContainer
    val follicular = phaseData(CyclePhase.FOLLICULAR)
    val ovulation = phaseData(CyclePhase.OVULATION)
    val luteal = phaseData(CyclePhase.LUTEAL)
    val dark = isDarkTheme()
    val cards = listOf(
        RecordStackCard(204f, 110f, 154f, 116f, 38f, 15f, follicular.accent, 0.06f, hero = false),
        RecordStackCard(140f, 120f, 150f, 116f, 38f, -14f, ovulation.accent, 0.18f, hero = false),
        RecordStackCard(170f, 140f, 164f, 120f, 40f, -2f, primary, 0.30f, hero = true)
    )

    Canvas(
        modifier = modifier.clearAndSetSemantics { }
    ) {
        val d = 1.dp.toPx()
        val designWidth = 340f * d
        val designHeight = 256f * d
        val scale = minOf(size.width / designWidth, size.height / designHeight)
        val offsetX = (size.width - designWidth * scale) / 2f
        val offsetY = (size.height - designHeight * scale) / 2f
        val progress = growth.value
        val backdrop = (progress / 0.55f).coerceIn(0f, 1f)
        val topLift = if (dark) 0.12f else 0.18f
        val origin = Offset(172f * d, 140f * d)

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawCircle(
                color = follicular.container.copy(alpha = backdrop),
                radius = 56f * d * (0.84f + 0.16f * backdrop),
                center = Offset(108f * d, 158f * d)
            )
            drawCircle(
                color = pink.copy(alpha = backdrop),
                radius = 94f * d * (0.82f + 0.18f * backdrop),
                center = Offset(200f * d, 110f * d)
            )
            drawCircle(
                color = luteal.accent.copy(alpha = 0.62f * backdrop),
                radius = 11f * d * (0.7f + 0.3f * backdrop),
                center = Offset(54f * d, 78f * d),
                style = Stroke(width = 3f * d)
            )
            drawCircle(
                color = ovulation.accent.copy(alpha = 0.9f * backdrop),
                radius = 6f * d * backdrop,
                center = Offset(292f * d, 168f * d)
            )
            drawCircle(
                color = follicular.accent.copy(alpha = 0.9f * backdrop),
                radius = 5f * d * backdrop,
                center = Offset(72f * d, 58f * d)
            )
            drawOval(
                color = luteal.accent.copy(alpha = 0.10f * backdrop),
                topLeft = Offset(78f * d, 208f * d),
                size = Size(194f * d, 24f * d)
            )

            cards.forEach { card ->
                val raw = ((progress - card.delay) / (1f - card.delay)).coerceAtLeast(0f)
                if (raw <= 0f) return@forEach
                val settle = raw.coerceIn(0f, 1.06f)
                val pose = raw.coerceIn(0f, 1f)
                val scaleFactor = 0.84f + 0.16f * settle
                val center = Offset(
                    origin.x + (card.centerX * d - origin.x) * pose,
                    origin.y + (card.centerY * d - origin.y) * pose
                )
                val width = card.width * d * scaleFactor
                val height = card.height * d * scaleFactor
                val corner = card.corner * d * scaleFactor
                val topColor = lerp(card.color, Color.White, topLift).copy(alpha = pose)
                val bottomColor = card.color.copy(alpha = pose)
                val left = center.x - width / 2f
                val top = center.y - height / 2f
                val alpha = pose

                rotate(degrees = card.angle * pose, pivot = center) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topColor, bottomColor),
                            startY = top,
                            endY = top + height
                        ),
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(corner)
                    )
                    if (card.hero) {
                        val badgeRadius = 22f * d * scaleFactor
                        val badgeCenter = Offset(
                            left + 18f * d * scaleFactor + badgeRadius,
                            top + 18f * d * scaleFactor + badgeRadius
                        )
                        drawCircle(
                            color = onPrimary.copy(alpha = alpha),
                            radius = badgeRadius,
                            center = badgeCenter
                        )
                        val check = Path().apply {
                            moveTo(badgeCenter.x - badgeRadius * 0.42f, badgeCenter.y + badgeRadius * 0.02f)
                            lineTo(badgeCenter.x - badgeRadius * 0.10f, badgeCenter.y + badgeRadius * 0.34f)
                            lineTo(badgeCenter.x + badgeRadius * 0.48f, badgeCenter.y - badgeRadius * 0.34f)
                        }
                        drawPath(
                            path = check,
                            color = card.color.copy(alpha = alpha),
                            style = Stroke(
                                width = 4.5f * d * scaleFactor,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        val lineX = badgeCenter.x + badgeRadius + 14f * d * scaleFactor
                        drawRoundRect(
                            color = onPrimary.copy(alpha = 0.92f * alpha),
                            topLeft = Offset(lineX, top + 22f * d * scaleFactor),
                            size = Size(54f * d * scaleFactor, 9f * d * scaleFactor),
                            cornerRadius = CornerRadius(4.5f * d * scaleFactor)
                        )
                        drawRoundRect(
                            color = onPrimary.copy(alpha = 0.56f * alpha),
                            topLeft = Offset(lineX, top + 41f * d * scaleFactor),
                            size = Size(36f * d * scaleFactor, 7f * d * scaleFactor),
                            cornerRadius = CornerRadius(3.5f * d * scaleFactor)
                        )
                        drawRecordSparkle(
                            center = Offset(
                                left + width - 28f * d * scaleFactor,
                                top + height - 28f * d * scaleFactor
                            ),
                            radius = 9f * d * scaleFactor * pose,
                            color = onPrimary.copy(alpha = 0.88f * alpha)
                        )
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRecordSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    if (radius <= 0f) return
    val inner = radius * 0.16f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}
