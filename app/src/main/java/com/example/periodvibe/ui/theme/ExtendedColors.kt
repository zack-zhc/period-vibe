package com.example.periodvibe.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/**
 * 全站扩展语义色（`MaterialTheme.colorScheme` 未覆盖的自定角色）。
 *
 * 与 [androidx.compose.material3.MaterialTheme] 的 colorScheme 同源：由 [PeriodVibeTheme]
 * 按深浅色一并提供，Composable 通过 [LocalExtendedColors] / [extendedColors] 读取。
 *
 * 约定：**扩展色一律不透明**，且每个角色都由 tone 板生成（tone 40 浅色 / tone 80 深色），
 * 因此可以直接当图形/图标色使用（对卡面 ≥6.2:1），不需要 `.copy(alpha = ...)` 兜底。
 * 正文次级色请直接用 `colorScheme.onSurfaceVariant`，不要再手工调透明度。
 */
data class ExtendedColors(
    /** 分段控件轨道（自定组件）：= surfaceContainerHighest */
    val segTrack: Color,
    /**
     * 引导插画的中性芯（花心环 / 预测环旋钮内点）。
     *
     * 浅色取白、深色取 tone 30 暖中性；**不要**再用 `surfaceContainerLowest` 当插画中性色：
     * 深色下它是 near-black，压在品牌粉花瓣上会读成硬黑圈。
     */
    val illustrationNeutral: Color,
    /**
     * 概览类卡片（`primaryContainer`）上的次级文字。
     *
     * = `onPrimaryContainer` 以 78% 压在 `primaryContainer` 上的**实色版**，明暗各一。
     * 屏幕层不要再写 `onPrimaryContainer.copy(alpha = …)`（那是手工合成，绕过令牌且深色
     * 只剩 4.83:1 的余量）；需要"弱一档的主容器文字"时取本角色。
     */
    val onPrimaryContainerSupporting: Color,
    // 分类色：图表序列 / 状态标记 / 图标瓷贴（只用于图形，不承载正文）
    val sysGreen: Color,
    /** 成功标记上的内容色（tone 100 / 20），与 [sysGreen] 成对 */
    val onSysGreen: Color,
    val sysIndigo: Color,
    val sysOrange: Color,
    // 情绪五档（统计页专用，色相彼此错开 ≥15°）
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

/** 深色扩展配色 */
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

/** 读取当前扩展配色。 */
val extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current

/**
 * 动态取色（Material You）下的扩展语义色。
 *
 * 只重算「与 colorScheme 同源」的两个角色，其余保持不变：
 * - [ExtendedColors.segTrack] 本就是 `surfaceContainerHighest` 的别名，跟动态容器阶梯走；
 * - [ExtendedColors.onPrimaryContainerSupporting] 是「onPrimaryContainer 78% 压在
 *   primaryContainer 上的实色版」。动态色板换了 primaryContainer 之后，品牌版实色会压在
 *   壁纸色卡面上且对比度无保证，所以用同一推导从动态角色重算（结果仍是不透明实色）。
 *
 * 分类色（sys* / mood*）与插画中性色是**内容语义**，不随壁纸变色，继续用固定 tone 板。
 */
fun ExtendedColors.withDynamicColorScheme(colorScheme: ColorScheme): ExtendedColors = copy(
    segTrack = colorScheme.surfaceContainerHighest,
    onPrimaryContainerSupporting = colorScheme.onPrimaryContainer
        .copy(alpha = 0.78f)
        .compositeOver(colorScheme.primaryContainer)
)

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
