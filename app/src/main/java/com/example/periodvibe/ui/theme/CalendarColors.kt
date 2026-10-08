package com.example.periodvibe.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.periodvibe.domain.model.CyclePhase

/**
 * 日历专用语义色。
 *
 * 按 light/dark 主题预构建两套实例，通过 [LocalCalendarColors] 在 Compose 树中提供，
 * 让日历 Composable 直接读取，避免 darkTheme 布尔值层层透传、绕过 MaterialTheme
 * 主题机制。与 [androidx.compose.material3.MaterialTheme] 的 colorScheme 同源：
 * 在 [PeriodVibeTheme] 中按 darkTheme 一并提供。
 */
data class CalendarColors(
    /** 实际经期记录色（鲜明红） */
    val period: Color,
    /** 预测经期色（柔和粉，与实际经期区分） */
    val predictedPeriod: Color,
    /** 排卵期/易孕期色（薰衣草紫） */
    val ovulation: Color,
    /** 易孕期色（与排卵期同紫） */
    val fertile: Color,
    /** 卵泡期色（青色；轮盘/图例/首页相位色一致的四处来源） */
    val follicular: Color,
    /** 黄体期色（静谧蓝） */
    val luteal: Color,
    /** 周日高亮色：柔和砖红，区别于 error（错误语义）与 period（经期语义） */
    val sundayHighlight: Color,
    /** 经期色的文字/图标安全变体：勾选徽标等压在浅底上的小图形用（浅色模式压暗一档） */
    val periodInk: Color,
    /** 周日高亮的文字安全变体：星期行与网格里的周日数字都是文字（浅色模式压暗一档） */
    val sundayInk: Color,
)

/** 当前日历配色。未在 [PeriodVibeTheme] 下使用会抛出异常。 */
val LocalCalendarColors = staticCompositionLocalOf<CalendarColors> {
    error("CalendarColors not provided. Wrap content in PeriodVibeTheme or ProvideCalendarColors.")
}

/** 浅色主题日历配色 */
val LightCalendarColors = CalendarColors(
    period = CalendarPeriodLight,
    predictedPeriod = CalendarPredictedPeriodLight,
    ovulation = CalendarOvulationLight,
    fertile = CalendarFertileLight,
    follicular = PhaseFollicularLight,
    luteal = CalendarLutealLight,
    sundayHighlight = CalendarSundayLight,
    periodInk = PhaseMenstrualInkLight,
    sundayInk = CalendarSundayInkLight,
)

/** 深色主题日历配色 */
val DarkCalendarColors = CalendarColors(
    period = CalendarPeriodDark,
    predictedPeriod = CalendarPredictedPeriodDark,
    ovulation = CalendarOvulationDark,
    fertile = CalendarFertileDark,
    follicular = PhaseFollicularDark,
    luteal = CalendarLutealDark,
    sundayHighlight = CalendarSundayDark,
    // 深色模式原系统色已达标（period 4.83:1 / sunday 4.99:1），文字变体即原色
    periodInk = CalendarPeriodDark,
    sundayInk = CalendarSundayDark,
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
