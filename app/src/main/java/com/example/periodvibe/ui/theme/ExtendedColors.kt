package com.example.periodvibe.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * 全站扩展语义色（退散散落各页的 `if (isDark) XDark else XLight` 二元组）。
 *
 * 与 MaterialTheme.colorScheme 同源：由 [PeriodVibeTheme] 按深浅色一并提供，
 * Composable 通过 [LocalExtendedColors] / [extendedColors] 读取。
 * 三级标签色/分段轨道/滑块/系统色/iOS 辅助色在此统一注册；
 * 日历专用相位色见 [LocalCalendarColors]（同为扩展色，独立成族）。
 */
data class ExtendedColors(
    /** iOS 三级标签色（labelTertiary 45%）：分组头、脚注、次级值 */
    val textFaint: Color,
    /** 控件轨道色（开关/步进器，系统灰 16% / 32%） */
    val track: Color,
    /** 分段控件轨道（浅 12% / 深 24%） */
    val segTrack: Color,
    /** 分段控件实底滑块（浅纯白 / 深 #48484A，预览 --card-solid） */
    val segPill: Color,
    // iOS 系统色（settings-apple-preview 同源）：systemBlue = colorScheme.secondary、
    // systemPurple = tertiary、systemRed = error 均不在此重复，直接读 colorScheme
    val sysGreen: Color,
    val sysIndigo: Color,
    val sysOrange: Color,
    val sysTeal: Color,
    // 情绪专属色（design-preview --mood-*）：开心 systemYellow / 平静 systemGreen /
    // 烦躁 systemOrange / 焦虑 systemPurple / 难过 systemBlue
    val moodHappy: Color,
    val moodCalm: Color,
    val moodIrritable: Color,
    val moodAnxious: Color,
    val moodSad: Color,
)

/** 当前扩展配色。未在 [PeriodVibeTheme] 下使用会抛出异常。 */
val LocalExtendedColors = staticCompositionLocalOf<ExtendedColors> {
    error("ExtendedColors not provided. Wrap content in PeriodVibeTheme.")
}

/** 浅色扩展配色 */
val LightExtendedColors = ExtendedColors(
    textFaint = TextFaintLight,
    track = TrackLight,
    segTrack = SegTrackLight,
    segPill = SegPillLight,
    sysGreen = SysGreenLight,
    sysIndigo = SysIndigoLight,
    sysOrange = SysOrangeLight,
    sysTeal = SysTealLight,
    moodHappy = MoodHappyLight,
    moodCalm = MoodCalmLight,
    moodIrritable = MoodIrritableLight,
    moodAnxious = MoodAnxiousLight,
    moodSad = MoodSadLight,
)

/** 深色扩展配色 */
val DarkExtendedColors = ExtendedColors(
    textFaint = TextFaintDark,
    track = TrackDark,
    segTrack = SegTrackDark,
    segPill = SegPillDark,
    sysGreen = SysGreenDark,
    sysIndigo = SysIndigoDark,
    sysOrange = SysOrangeDark,
    sysTeal = SysTealDark,
    moodHappy = MoodHappyDark,
    moodCalm = MoodCalmDark,
    moodIrritable = MoodIrritableDark,
    moodAnxious = MoodAnxiousDark,
    moodSad = MoodSadDark,
)

/** 读取当前扩展配色。 */
val extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current

/**
 * 当前主题是否深色——全站 isDark 判定的唯一入口。
 *
 * 说明：Composable 中直接 `isSystemInDarkTheme()` 与 PeriodVibeTheme 的
 * darkTheme 参数（预览可注入）可能不一致；主题判定权威在 [PeriodVibeTheme]，
 * 这里从 colorScheme.surface 亮度推导（与历史行为一致，值随 darkTheme 注入走）。
 * 非 Composable 场景沿主题边界向内传值，不要在本函数外再写 luminance 检查。
 */
@Composable
@ReadOnlyComposable
fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f
