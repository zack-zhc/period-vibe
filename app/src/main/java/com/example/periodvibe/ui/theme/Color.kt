package com.example.periodvibe.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// iOS 系统色语言（design-preview/home-apple-preview.html 同源令牌）
// 浅色：#F2F2F7 分组底 + 纯白卡面；深色：纯黑底 + #1C1C1E 卡面。
// 主色 systemPink（浅 #FF2D55 / 深 #FF375F），文字纯黑/纯白，
// 二级文字与分隔线用 iOS label/separator 半透明值。
// ============================================================================

// iOS 二级/三级标签色（labelSecondary 60% / labelTertiary 45%）
val TextSubLight = Color(0x993C3C43)
val TextSubDark = Color(0x99EBEBF5)
val TextFaintLight = Color(0x733C3C43)
val TextFaintDark = Color(0x73EBEBF5)

// iOS separator（浅 14% / 深 60%）与 track（系统灰 16% / 32%）
val SeparatorLight = Color(0x243C3C43)
val SeparatorDark = Color(0x99545458)
val TrackLight = Color(0x29787880)   // rgba(120,120,128,0.16)
val TrackDark = Color(0x52787880)    // rgba(120,120,128,0.32)

// iOS 分段控件轨道（浅 12% / 深 24%）
val SegTrackLight = Color(0x1F767680)
val SegTrackDark = Color(0x3D767680)

// ---------------------------------------------------------------------------
// iOS 系统色（settings-apple-preview.html 同源）：设置页图标瓷贴 / 开关 / 勾选。
// systemBlue = Secondary、systemPurple = PhaseOvulation、systemRed = Error 已同值，直接复用
// ---------------------------------------------------------------------------
val SysGreenLight = Color(0xFF34C759)
val SysGreenDark = Color(0xFF30D158)
val SysIndigoLight = Color(0xFF5856D6)
val SysIndigoDark = Color(0xFF5E5CE6)
val SysOrangeLight = Color(0xFFFF9500)
val SysOrangeDark = Color(0xFFFF9F0A)
val SysTealLight = Color(0xFF32ADE6)
val SysTealDark = Color(0xFF40C8E0)

// ---------------------------------------------------------------------------
// 周期阶段色（Cycle Phases）—— 全应用统一的四个阶段色（浅色 / 深色）
// . 经期 Menstrual   = systemPink
// . 卵泡期 Follicular = systemTeal / Cyan
// . 排卵期 Ovulatory  = systemPurple
// . 黄体期 Luteal     = systemBlue
// ---------------------------------------------------------------------------
val PhaseMenstrualLight = Color(0xFFFF2D55)
val PhaseMenstrualDark = Color(0xFFFF375F)
val PhaseFollicularLight = Color(0xFF30B0C7)
val PhaseFollicularDark = Color(0xFF64D2FF)
val PhaseOvulationLight = Color(0xFFAF52DE)
val PhaseOvulationDark = Color(0xFFBF5AF2)
val PhaseLutealLight = Color(0xFF007AFF)
val PhaseLutealDark = Color(0xFF0A84FF)

// 经期（systemPink）上的对比文字色
val OnPhaseMenstrualLight = Color(0xFFFFFFFF)
val OnPhaseMenstrualDark = Color(0xFFFFFFFF)

// ---------------------------------------------------------------------------
// 阶段色的「文字安全」浅色变体（accentText 用）
// 上面四个浅色阶段色是 iOS 系统色：饱和度高、明度也高，当 13sp 文字压在自身
// 12% tint 底上只有 2.1–3.2:1（WCAG AA 小字需 4.5:1、非文本图形需 3:1），
// 卵泡期 teal 连图形那条线都没过。这组是同色相压暗后的等价值，实测：
// 在自身 12% tint 上 4.5:1、在白卡上 5.9–6.1:1。原色继续用于填充、弧段与标记点。
// ---------------------------------------------------------------------------
val PhaseMenstrualInkLight = Color(0xFFBD213F)  // tint 4.51:1 / white 6.08:1
val PhaseFollicularInkLight = Color(0xFF1E6D7B) // tint 4.53:1 / white 5.95:1
val PhaseOvulationInkLight = Color(0xFF8C42B2)  // tint 4.51:1 / white 5.94:1
val PhaseLutealInkLight = Color(0xFF005FC7)     // tint 4.55:1 / white 6.07:1

// ---------------------------------------------------------------------------
// 浅色方案（Light, default）：iOS grouped 浅灰底 + 白卡
// ---------------------------------------------------------------------------
val PrimaryLight = Color(0xFFFF2D55)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFFFD9E1)
val OnPrimaryContainerLight = Color(0xFF4A0016)
// 品牌主色的「文字安全」浅色变体（primaryInk 用）：primary 当 13sp 文字压在自身
// 10–12% tint 底上只有 2.78:1，压暗后 tint 上 4.5:1、白卡上 6.1:1（算法同阶段色 ink）
val PrimaryInkLight = Color(0xFFBD213F)

val SecondaryLight = Color(0xFF007AFF)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFCCE4FF)
val OnSecondaryContainerLight = Color(0xFF003D7A)

val TertiaryLight = Color(0xFFAF52DE)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFF0E0FF)
val OnTertiaryContainerLight = Color(0xFF3D1560)

val ErrorLight = Color(0xFFFF3B30)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFD9D5)
val OnErrorContainerLight = Color(0xFF8A0F06)

// 背景与表面：分组底 #F2F1F6（iOS 26 系统分组底的取值，按参考实机截图实测
// (242,241,246)：比 Material 默认的 #F2F2F7 更偏冷紫一点点），卡面纯白
val BackgroundLight = Color(0xFFF2F1F6)
val OnBackgroundLight = Color(0xFF000000)
val SurfaceLight = Color(0xFFF2F1F6)
val OnSurfaceLight = Color(0xFF000000)
val SurfaceVariantLight = TrackLight
val OnSurfaceVariantLight = TextSubLight
val OutlineLight = SeparatorLight
val OutlineVariantLight = SeparatorLight

// 浅色表面层级（Lowest=卡面 → 逐级下沉到分组底之下）
//
// 卡面 = **接近白的极浅冷白 (#FCFBFF)**，比分组底 (242,241,246) 亮 10 级：
// - 曾按 iPhone 参考截图（小米互传，iOS 27）取 (246,245,250)，只差 4 级；
//   而参考里卡片有发丝描边兜边界，本应用按需求撤掉了描边 → 4 级在灰度屏上糊成一片
//   （实机看就是"卡片和背景分不开"）；
// - 纯白 255 又硬一档（13 级，白卡贴在灰底上的观感）；
// 取 10 级：不靠描边也读得出层级，又不会跳成一张白纸。
// 色相仍跟分组底同族（B 比 R 高 3 级），不是中性白。
val SurfaceContainerLowestLight = Color(0xFFFCFBFF)
val SurfaceContainerLowLight = Color(0xFFFCFBFF)
val SurfaceContainerLight = Color(0xFFF0EFF5)
val SurfaceContainerHighLight = Color(0xFFEFEFF4)
val SurfaceContainerHighestLight = Color(0xFFE7E7EC)
val SurfaceDimLight = Color(0xFFDDDDE3)
val SurfaceBrightLight = Color(0xFFFBFBFD)

// 反色与 scrim
val InverseSurfaceLight = Color(0xFF1C1C1E)
val InverseOnSurfaceLight = Color(0xFFF2F2F7)
val InversePrimaryLight = Color(0xFFFF6482)
val Scrim = Color(0xFF000000)

// 固定色（两主题同值，用于 chips 与选中态容器、深色 primary 等）
val PrimaryFixed = Color(0xFFFFD9E1)
val PrimaryFixedDim = Color(0xFFFFB3C5)
val OnPrimaryFixed = Color(0xFF4A0016)
val OnPrimaryFixedVariant = Color(0xFF8D0030)

val SecondaryFixed = Color(0xFFCCE4FF)
val SecondaryFixedDim = Color(0xFF9ECCFF)
val OnSecondaryFixed = Color(0xFF001B3D)
val OnSecondaryFixedVariant = Color(0xFF004A94)

val TertiaryFixed = Color(0xFFF0E0FF)
val TertiaryFixedDim = Color(0xFFDDBCFE)
val OnTertiaryFixed = Color(0xFF2B004A)
val OnTertiaryFixedVariant = Color(0xFF5E2A8A)

// ---------------------------------------------------------------------------
// 深色方案（Dark；基底纯黑，卡面 #1C1C1E，primary #FF375F）
// ---------------------------------------------------------------------------
val PrimaryDark = Color(0xFFFF375F)
val OnPrimaryDark = Color(0xFFFFFFFF)
val PrimaryContainerDark = Color(0xFF5A0A20)
val OnPrimaryContainerDark = Color(0xFFFFD9E1)

val SecondaryDark = Color(0xFF0A84FF)
val OnSecondaryDark = Color(0xFFFFFFFF)
val SecondaryContainerDark = Color(0xFF0A3A66)
val OnSecondaryContainerDark = Color(0xFFB3DCFF)

val TertiaryDark = Color(0xFFBF5AF2)
val OnTertiaryDark = Color(0xFFFFFFFF)
val TertiaryContainerDark = Color(0xFF3A2450)
val OnTertiaryContainerDark = Color(0xFFEAD9FF)

val ErrorDark = Color(0xFFFF453A)
val OnErrorDark = Color(0xFF4A0500)
val ErrorContainerDark = Color(0xFF63130C)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val BackgroundDark = Color(0xFF000000)
val OnBackgroundDark = Color(0xFFFFFFFF)
val SurfaceDark = Color(0xFF000000)
val OnSurfaceDark = Color(0xFFFFFFFF)
val SurfaceVariantDark = TrackDark
val OnSurfaceVariantDark = TextSubDark
val OutlineDark = SeparatorDark
val OutlineVariantDark = SeparatorDark

// 深色表面层级（Lowest=卡面 #1F1F1F → 逐级提亮表示"浮起"）
// 卡面按同一份参考截图实测 (31,31,31)（比原先的 #1C1C1E 亮 3 级）。
val SurfaceContainerLowestDark = Color(0xFF1F1F1F)
val SurfaceContainerLowDark = Color(0xFF1F1F1F)
val SurfaceContainerDark = Color(0xFF2C2C2E)
val SurfaceContainerHighDark = Color(0xFF3A3A3C)
val SurfaceContainerHighestDark = Color(0xFF48484A)
val SurfaceDimDark = Color(0xFF000000)
val SurfaceBrightDark = Color(0xFF2C2C2E)

val InverseSurfaceDark = Color(0xFFF2F2F7)
val InverseOnSurfaceDark = Color(0xFF1C1C1E)
val InversePrimaryDark = Color(0xFFFF2D55)

// ---------------------------------------------------------------------------
// 日历 / 相位专用色（统一采用上述的四个阶段色，按明暗成对提供）
// 经期/卵泡/排卵/黄体 与圆环、首页、历史页全局一致。
// ---------------------------------------------------------------------------
val CalendarPeriodLight = PhaseMenstrualLight
val CalendarPeriodDark = PhaseMenstrualDark
val OnCalendarPeriodLight = Color(0xFFFFFFFF)
val OnCalendarPeriodDark = Color(0xFFFFFFFF)
val CalendarPredictedPeriodLight = Color(0xFFFF8FA8)
val CalendarPredictedPeriodDark = Color(0xFF7A3A4A)
val CalendarOvulationLight = PhaseOvulationLight
val CalendarOvulationDark = PhaseOvulationDark
val CalendarFertileLight = PhaseOvulationLight
val CalendarFertileDark = PhaseOvulationDark
val CalendarLutealLight = PhaseLutealLight
val CalendarLutealDark = PhaseLutealDark
// iOS 分段控件实底滑块（浅纯白 / 深 #48484A，预览 --card-solid；track 复用上方 SegTrack*）
val SegPillLight = Color(0xFFFFFFFF)
val SegPillDark = Color(0xFF48484A)

// 今天标记：iOS systemOrange
val CalendarTodayLight = Color(0xFFFF9F0A)
val CalendarTodayDark = Color(0xFFFF9F0A)
val CalendarSundayLight = Color(0xFFFF3B30)
val CalendarSundayDark = Color(0xFFFF453A)
// 周日高亮的「文字安全」浅色变体（sundayInk 用）：#FF3B30 当 11–15sp 文字压在卡面上只有
// 3.55:1，压暗后白底 6.07:1 / 自身 tint 4.52:1；深色模式原色 4.99:1 已达标，不另设
val CalendarSundayInkLight = Color(0xFFBA2B23)

// ---------------------------------------------------------------------------
// 情绪专属色（design-preview --mood-*，浅色/深色两档）：iOS 系统色
// 开心 systemYellow / 平静 systemGreen / 烦躁 systemOrange /
// 焦虑 systemPurple / 难过 systemBlue
// ---------------------------------------------------------------------------
val MoodHappyLight = Color(0xFFFFCC00)
val MoodHappyDark = Color(0xFFFFD60A)
val MoodCalmLight = Color(0xFF34C759)
val MoodCalmDark = Color(0xFF30D158)
val MoodIrritableLight = Color(0xFFFF9500)
val MoodIrritableDark = Color(0xFFFF9F0A)
val MoodAnxiousLight = Color(0xFFAF52DE)
val MoodAnxiousDark = Color(0xFFBF5AF2)
val MoodSadLight = Color(0xFF007AFF)
val MoodSadDark = Color(0xFF0A84FF)
