package com.example.periodvibe.ui.settings

import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.AppFormFactorMetrics
import com.example.periodvibe.ui.components.appFormFactorFor

@Immutable
class SettingsMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics {

    val pinHorizontalLayout: Boolean = isCompactHeight

    val pinKeySize: Dp? = when (factor) {
        AppFormFactor.WideCompact -> 46.dp
        AppFormFactor.Tablet -> 60.dp
        else -> null
    }

    val pinKeySpacing: Dp = when (factor) {
        AppFormFactor.WideCompact -> 10.dp
        AppFormFactor.Tablet -> 12.dp
        else -> 14.dp
    }

    val lockGateTopPad: Dp = if (isTabletForm) 150.dp else 0.dp

    companion object {
        val Default: SettingsMetrics = SettingsMetrics(AppFormFactor.Portrait)

        fun forWindowSizeClass(windowSizeClass: WindowSizeClass): SettingsMetrics =
            SettingsMetrics(appFormFactorFor(windowSizeClass))
    }
}
