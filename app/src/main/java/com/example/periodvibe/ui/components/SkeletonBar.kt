package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun SkeletonBar(
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    shape: Shape = CircleShape
) {
    Box(
        modifier = modifier
            .height(height)
            .background(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = shape)
    )
}
