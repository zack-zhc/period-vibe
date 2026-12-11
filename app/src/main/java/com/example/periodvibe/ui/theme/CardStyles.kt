package com.example.periodvibe.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath
import kotlin.math.min

class SuperellipseShape(
    private val corner: Dp,
    private val smoothing: Float = ContinuousCornerSmoothing
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) return Outline.Rectangle(size.toRect())
        val radius = min(with(density) { corner.toPx() }, size.minDimension / 2f)
        if (radius <= 0f) return Outline.Rectangle(size.toRect())
        val polygon = RoundedPolygon.rectangle(
            width = size.width,
            height = size.height,
            rounding = CornerRounding(radius, smoothing),
            centerX = size.width / 2f,
            centerY = size.height / 2f
        )
        return Outline.Generic(polygon.toPath().asComposePath())
    }

    override fun equals(other: Any?): Boolean =
        other is SuperellipseShape && other.corner == corner && other.smoothing == smoothing

    override fun hashCode(): Int = 31 * corner.hashCode() + smoothing.hashCode()
}

private const val ContinuousCornerSmoothing = 0.5286f

val CardCorner: Dp = 34.dp

val CardCornerWide: Dp = 32.dp

val CardShape: Shape = SuperellipseShape(CardCorner)

val CardShapeWide: Shape = SuperellipseShape(CardCornerWide)

val ListCardCorner: Dp = 24.dp

val ListCardShape: Shape = SuperellipseShape(ListCardCorner)

val SettingsItemOuterCorner: Dp = 16.dp

val SettingsItemInnerCorner: Dp = 4.dp

val CardContentInset: Dp = 8.dp

fun cardShapeFor(wide: Boolean): Shape = if (wide) CardShapeWide else CardShape
