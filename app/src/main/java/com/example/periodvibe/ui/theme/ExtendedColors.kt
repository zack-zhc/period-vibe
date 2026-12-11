package com.example.periodvibe.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

data class ExtendedColors(
    val segTrack: Color,
    val illustrationNeutral: Color,
    val onPrimaryContainerSupporting: Color,
    val sysGreen: Color,
    val onSysGreen: Color,
    val sysIndigo: Color,
    val sysOrange: Color,
    val moodHappy: Color,
    val moodCalm: Color,
    val moodIrritable: Color,
    val moodAnxious: Color,
    val moodSad: Color,
)

val LocalExtendedColors = staticCompositionLocalOf<ExtendedColors> {
    error("ExtendedColors not provided. Wrap content in PeriodVibeTheme.")
}

val LightExtendedColors = ExtendedColors(
    segTrack = SegTrackLight,
    illustrationNeutral = IllustrationNeutralLight,
    onPrimaryContainerSupporting = OnPrimaryContainerSupportingLight,
    sysGreen = SysGreenLight,
    onSysGreen = OnSysGreenLight,
    sysIndigo = SysIndigoLight,
    sysOrange = SysOrangeLight,
    moodHappy = MoodHappyLight,
    moodCalm = MoodCalmLight,
    moodIrritable = MoodIrritableLight,
    moodAnxious = MoodAnxiousLight,
    moodSad = MoodSadLight,
)

val DarkExtendedColors = ExtendedColors(
    segTrack = SegTrackDark,
    illustrationNeutral = IllustrationNeutralDark,
    onPrimaryContainerSupporting = OnPrimaryContainerSupportingDark,
    sysGreen = SysGreenDark,
    onSysGreen = OnSysGreenDark,
    sysIndigo = SysIndigoDark,
    sysOrange = SysOrangeDark,
    moodHappy = MoodHappyDark,
    moodCalm = MoodCalmDark,
    moodIrritable = MoodIrritableDark,
    moodAnxious = MoodAnxiousDark,
    moodSad = MoodSadDark,
)

val extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current

fun ExtendedColors.withDynamicColorScheme(colorScheme: ColorScheme): ExtendedColors = copy(
    segTrack = colorScheme.surfaceContainerHighest,
    onPrimaryContainerSupporting = colorScheme.onPrimaryContainer
        .copy(alpha = 0.78f)
        .compositeOver(colorScheme.primaryContainer)
)

@Composable
@ReadOnlyComposable
fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f
