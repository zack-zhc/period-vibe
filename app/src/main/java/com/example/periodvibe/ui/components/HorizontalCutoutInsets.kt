package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun Modifier.horizontalCutoutInsets(): Modifier {
    val sides = if (LocalNavRailVisible.current) {
        WindowInsetsSides.End
    } else {
        WindowInsetsSides.Horizontal
    }
    return windowInsetsPadding(WindowInsets.safeDrawing.only(sides))
}
