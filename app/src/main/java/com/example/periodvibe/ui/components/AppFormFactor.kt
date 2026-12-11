package com.example.periodvibe.ui.components

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

enum class AppFormFactor { Portrait, Wide, WideCompact, Tablet }

fun appFormFactorFor(windowSizeClass: WindowSizeClass): AppFormFactor = when {
    windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact -> AppFormFactor.Portrait
    windowSizeClass.heightSizeClass == WindowHeightSizeClass.Compact -> AppFormFactor.WideCompact
    windowSizeClass.widthSizeClass == WindowWidthSizeClass.Medium -> AppFormFactor.Wide
    else -> AppFormFactor.Tablet
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
fun windowSizeClassFor(windowSize: DpSize): WindowSizeClass =
    WindowSizeClass.calculateFromSize(windowSize)

val LocalWindowSizeClass = staticCompositionLocalOf<WindowSizeClass?> { null }

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun currentWindowSizeClass(): WindowSizeClass {
    LocalWindowSizeClass.current?.let { return it }
    val config = LocalConfiguration.current
    return remember(config.screenWidthDp, config.screenHeightDp) {
        windowSizeClassFor(DpSize(config.screenWidthDp.dp, config.screenHeightDp.dp))
    }
}

@Composable
fun isCompactHeightWindow(): Boolean =
    currentWindowSizeClass().heightSizeClass == WindowHeightSizeClass.Compact

fun supportsListDetailPanes(windowSizeClass: WindowSizeClass): Boolean =
    appFormFactorFor(windowSizeClass) == AppFormFactor.Tablet

interface AppFormFactorMetrics {

    val factor: AppFormFactor

    val isWide: Boolean get() = factor != AppFormFactor.Portrait

    val isTabletForm: Boolean get() = factor == AppFormFactor.Tablet

    val isCompactHeight: Boolean get() = factor == AppFormFactor.WideCompact

    val useCenteredFormSheet: Boolean get() = isTabletForm
}

class SimpleAppFormFactorMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics

val DefaultAppFormFactorMetrics: AppFormFactorMetrics =
    SimpleAppFormFactorMetrics(AppFormFactor.Portrait)

val LocalAppFormFactorMetrics = staticCompositionLocalOf { DefaultAppFormFactorMetrics }
