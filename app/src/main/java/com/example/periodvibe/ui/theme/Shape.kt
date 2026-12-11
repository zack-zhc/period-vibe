package com.example.periodvibe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val ExtraLargeShapeRadius = 32.dp

val BottomSheetShapeRadius = 28.dp

val BottomSheetTopShape = RoundedCornerShape(
    topStart = BottomSheetShapeRadius,
    topEnd = BottomSheetShapeRadius
)

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(ExtraLargeShapeRadius)
)

val PillShape: RoundedCornerShape = RoundedCornerShape(50)
