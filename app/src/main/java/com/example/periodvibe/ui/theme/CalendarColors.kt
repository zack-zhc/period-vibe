package com.example.periodvibe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ColorScheme
import com.example.periodvibe.domain.model.CyclePhase

data class CalendarColors(
    val period: Color,
    val onPeriod: Color,
    val predictedPeriod: Color,
    val onPredictedPeriod: Color,
    val ovulation: Color,
    val fertile: Color,
    val follicular: Color,
    val luteal: Color,
    val sundayInk: Color,
)

val LocalCalendarColors = staticCompositionLocalOf<CalendarColors> {
    error("CalendarColors not provided. Wrap content in PeriodVibeTheme.")
}

val LightCalendarColors = CalendarColors(
    period = PhaseMenstrualLight,
    onPeriod = OnPhaseMenstrualLight,
    predictedPeriod = PhaseMenstrualPredictedLight,
    onPredictedPeriod = OnPhaseMenstrualContainerLight,
    ovulation = PhaseOvulationLight,
    fertile = PhaseOvulationLight,
    follicular = PhaseFollicularLight,
    luteal = PhaseLutealLight,
    sundayInk = PrimaryLight,
)

val DarkCalendarColors = CalendarColors(
    period = PhaseMenstrualDark,
    onPeriod = OnPhaseMenstrualDark,
    predictedPeriod = PhaseMenstrualPredictedDark,
    onPredictedPeriod = OnPhaseMenstrualContainerDark,
    ovulation = PhaseOvulationDark,
    fertile = PhaseOvulationDark,
    follicular = PhaseFollicularDark,
    luteal = PhaseLutealDark,
    sundayInk = PrimaryDark,
)

fun CalendarColors.withDynamicColorScheme(colorScheme: ColorScheme): CalendarColors =
    copy(sundayInk = colorScheme.primary)

val MaterialThemeCalendarColors: CalendarColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCalendarColors.current

fun CyclePhase.phaseColor(c: CalendarColors): Color = when (this) {
    CyclePhase.MENSTRATION -> c.period
    CyclePhase.FOLLICULAR -> c.follicular
    CyclePhase.OVULATION, CyclePhase.FERTILE -> c.ovulation
    CyclePhase.LUTEAL, CyclePhase.SAFE -> c.luteal
}
