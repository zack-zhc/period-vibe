package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

val LocalBottomBarInset: ProvidableCompositionLocal<Dp> = compositionLocalOf { 0.dp }

val LocalNavRailVisible: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }

val NavRailWidth: Dp = 80.dp

@Composable
fun pageContentWidthDp(): Int {
    val windowWidth = LocalConfiguration.current.screenWidthDp
    return if (LocalNavRailVisible.current) {
        windowWidth - NavRailWidth.value.roundToInt()
    } else {
        windowWidth
    }
}

@Composable
fun bottomBarContentWindowInsets(): WindowInsets {
    val bottomBarInset = LocalBottomBarInset.current
    var insets = ScaffoldDefaults.contentWindowInsets
    if (bottomBarInset > 0.dp) {
        insets = insets.union(WindowInsets(bottom = bottomBarInset))
    }
    return insets
}
