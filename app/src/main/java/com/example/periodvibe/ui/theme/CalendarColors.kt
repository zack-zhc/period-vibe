package com.example.periodvibe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.periodvibe.domain.model.CyclePhase

/**
 * 日历专用语义色。
 *
 * 与 `MaterialTheme.colorScheme` 同源、同样由 tone 板生成：每个角色都带成对的 `on*`，
 * 一律不透明，禁止再叠透明度凑对比度。
 *
 * 阶段色与「品牌/语义角色」已经解耦：经期不再等于 primary、排卵不再等于 tertiary、
 * 周日高亮不再借用 error（旧实现里 `CalendarSundayLight` 与 `ErrorLight` 是同一个
 * `#FF3B30`，M3 明令 error 不得承载非错误语义）。
 */
data class CalendarColors(
    /** 已记录经期填充（tone 40 / 80），配 [onPeriod] 文字 */
    val period: Color,
    /** 已记录经期上的文字/图标（tone 100 / 20） */
    val onPeriod: Color,
    /** 预测经期填充（同族 tone 80 / 30，与已记录经期靠明度区分） */
    val predictedPeriod: Color,
    /** 预测经期上的文字（tone 10 / 90） */
    val onPredictedPeriod: Color,
    /** 排卵期色（紫族 tone 40 / 80，图形用） */
    val ovulation: Color,
    /** 易孕期色（与排卵期同族，产品语义如此） */
    val fertile: Color,
    /** 卵泡期色（青族 tone 40 / 80） */
    val follicular: Color,
    /** 黄体期色（蓝族 tone 40 / 80） */
    val luteal: Color,
    /** 周日文字色：复用品牌 primary（tone 40 / 80），不再借用 error */
    val sundayInk: Color,
)

/** 当前日历配色。未在 [PeriodVibeTheme] 下使用会抛出异常。 */
val LocalCalendarColors = staticCompositionLocalOf<CalendarColors> {
    error("CalendarColors not provided. Wrap content in PeriodVibeTheme or ProvideCalendarColors.")
}

/** 浅色主题日历配色 */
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

/** 深色主题日历配色 */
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

/**
 * 按主题提供日历配色。通常由 [PeriodVibeTheme] 统一调用，
 * 单独使用（如预览、测试）时也可手动包裹。
 */
@Composable
fun ProvideCalendarColors(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkCalendarColors else LightCalendarColors
    CompositionLocalProvider(LocalCalendarColors provides colors, content = content)
}

/** 读取当前日历配色。 */
val MaterialThemeCalendarColors: CalendarColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCalendarColors.current

/**
 * 相位 → 日历配色映射（全应用统一的阶段色语义）：
 * 首页相位轮盘、日历图例、历史页等共享，替代散落的 `if (isDark) XDark else XLight`。
 */
fun CyclePhase.phaseColor(c: CalendarColors): Color = when (this) {
    CyclePhase.MENSTRATION -> c.period
    CyclePhase.FOLLICULAR -> c.follicular
    CyclePhase.OVULATION, CyclePhase.FERTILE -> c.ovulation
    CyclePhase.LUTEAL, CyclePhase.SAFE -> c.luteal
}
