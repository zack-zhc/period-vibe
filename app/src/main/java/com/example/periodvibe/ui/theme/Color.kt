package com.example.periodvibe.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Aura Flow 设计标准配色（DESIGN.md）
// 浅色（Light, default）与深色（Dark, "Night-Flow"）两套。
//
// 深色模式：以 deep-charcoal (#1A1111) 为基底，相位色使用更低饱和、更高亮度，
// 保证在深色画布上"发光"而不振荡。固定色（*Fixed）两主题同值。
// ============================================================================

// ---------------------------------------------------------------------------
// 相位色（Cycle Phases）—— 交互元素 / Aura 强调应动态采用当前阶段色
// ---------------------------------------------------------------------------
// 浅色（Light）
val PhaseMenstrualLight = Color(0xFFFF6B6B)   // Warm Coral
val PhaseFollicularLight = Color(0xFF4D96FF)   // Soft Sky
val PhaseOvulationLight = Color(0xFF9B72AA)    // Deep Lavender
val PhaseLutealLight = Color(0xFF86A3B1)       // Sage Blue-Green

// 深色（Dark）—— 更低饱和、更高亮度的"夜光"版本
val PhaseMenstrualDark = Color(0xFFFF8A8A)
val PhaseFollicularDark = Color(0xFF82AAFF)
val PhaseOvulationDark = Color(0xFFBBA3CC)
val PhaseLutealDark = Color(0xFFA7C2CF)

// 珊瑚色（经期/主 CTA）上的对比文字色（对应设计稿 on-primary-container 语义）
val OnPhaseMenstrualLight = Color(0xFF6D0010)
val OnPhaseMenstrualDark = Color(0xFF4E0006)

// ---------------------------------------------------------------------------
// 浅色方案（Light, default；基底 creamy-white #FCFAFA 家族）
// ---------------------------------------------------------------------------
val PrimaryLight = Color(0xFF8D151F)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFAE2F34)
val OnPrimaryContainerLight = Color(0xFFFFCDCA)

val SecondaryLight = Color(0xFF005DB8)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFF619EFD)
val OnSecondaryContainerLight = Color(0xFF00346C)

val TertiaryLight = Color(0xFF5D386C)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFF765085)
val OnTertiaryContainerLight = Color(0xFFF3CBFF)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF93000A)

// 背景与表面：surface 与 background 同值（creamy-white 家族，比纯白更柔）
val BackgroundLight = Color(0xFFFFF8F7)
val OnBackgroundLight = Color(0xFF251818)
val SurfaceLight = Color(0xFFFFF8F7)
val OnSurfaceLight = Color(0xFF251818)
val SurfaceVariantLight = Color(0xFFF5DDDB)
val OnSurfaceVariantLight = Color(0xFF584140)
val OutlineLight = Color(0xFF8C706F)
val OutlineVariantLight = Color(0xFFE0BFBD)

// 浅色表面层级（从 Lowest 到 Highest 逐级加深，均带暖调）
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFFFF0EF)
val SurfaceContainerLight = Color(0xFFFFE9E7)
val SurfaceContainerHighLight = Color(0xFFFBE3E1)
val SurfaceContainerHighestLight = Color(0xFFF5DDDB)
val SurfaceDimLight = Color(0xFFEDD5D3)
val SurfaceBrightLight = Color(0xFFFFF8F7)

// 反色与 scrim
val InverseSurfaceLight = Color(0xFF3B2D2C)
val InverseOnSurfaceLight = Color(0xFFFFEDEB)
val InversePrimaryLight = Color(0xFFFFB3B0)
val Scrim = Color(0xFF000000)

// 固定色（两主题同值，用于 chips 与选中态容器、深色 primary 等）
val PrimaryFixed = Color(0xFFFFDAD8)
val PrimaryFixedDim = Color(0xFFFFB3B0)
val OnPrimaryFixed = Color(0xFF410006)
val OnPrimaryFixedVariant = Color(0xFF8C151F)

val SecondaryFixed = Color(0xFFD6E3FF)
val SecondaryFixedDim = Color(0xFFAAC7FF)
val OnSecondaryFixed = Color(0xFF001B3E)
val OnSecondaryFixedVariant = Color(0xFF00468D)

val TertiaryFixed = Color(0xFFF8D8FF)
val TertiaryFixedDim = Color(0xFFE4B7F3)
val OnTertiaryFixed = Color(0xFF2D0A3D)
val OnTertiaryFixedVariant = Color(0xFF5D386C)

// ---------------------------------------------------------------------------
// 深色方案（Dark, "Night-Flow"；基底 deep-charcoal #1A1111）
// ---------------------------------------------------------------------------
val PrimaryDark = Color(0xFFFFB3B0)
val OnPrimaryDark = Color(0xFF5C0007)
val PrimaryContainerDark = Color(0xFF7E1018)
val OnPrimaryContainerDark = Color(0xFFFFDAD8)

val SecondaryDark = Color(0xFFAAC7FF)
val OnSecondaryDark = Color(0xFF00345B)
val SecondaryContainerDark = Color(0xFF004C86)
val OnSecondaryContainerDark = Color(0xFFD6E3FF)

val TertiaryDark = Color(0xFFE4B7F3)
val OnTertiaryDark = Color(0xFF4A285B)
val TertiaryContainerDark = Color(0xFF5D386C)
val OnTertiaryContainerDark = Color(0xFFF8D8FF)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val BackgroundDark = Color(0xFF1A1111)
val OnBackgroundDark = Color(0xFFF2E9E8)
val SurfaceDark = Color(0xFF1A1111)
val OnSurfaceDark = Color(0xFFF2E9E8)
val SurfaceVariantDark = Color(0xFF4A3B3B)
val OnSurfaceVariantDark = Color(0xFFD9C4C2)
val OutlineDark = Color(0xFFBFA5A3)
val OutlineVariantDark = Color(0xFF524141)
val SurfaceTintDark = Color(0xFFFFB3B0)

// 深色表面层级（从 background/最深逐级提亮到 surface-container，表示"深度"）
val SurfaceContainerLowestDark = Color(0xFF150D0D)
val SurfaceContainerLowDark = Color(0xFF221616)
val SurfaceContainerDark = Color(0xFF2A1B1B)
val SurfaceContainerHighDark = Color(0xFF352324)
val SurfaceContainerHighestDark = Color(0xFF403031)
val SurfaceDimDark = Color(0xFF1A1111)
val SurfaceBrightDark = Color(0xFF3A2626)

val InverseSurfaceDark = Color(0xFFF2E9E8)
val InverseOnSurfaceDark = Color(0xFF332626)
val InversePrimaryDark = Color(0xFF8D151F)

// ---------------------------------------------------------------------------
// 日历 / 相位专用色（按明暗成对提供，遵循设计标准）
// 经期=珊瑚红，排卵=深薰衣草，易孕/卵泡=柔天空蓝，黄体/安全=鼠尾草蓝绿
// ---------------------------------------------------------------------------
val CalendarPeriodLight = Color(0xFFFF6B6B)
val CalendarPeriodDark = Color(0xFFFF8A8A)
val OnCalendarPeriodLight = Color(0xFFFFFFFF)
val OnCalendarPeriodDark = Color(0xFF4E0006)
val CalendarPredictedPeriodLight = Color(0xFFFF9E9E)
val CalendarPredictedPeriodDark = Color(0xFFFFB0B0)
val CalendarOvulationLight = Color(0xFF9B72AA)
val CalendarOvulationDark = Color(0xFFBBA3CC)
val CalendarFertileLight = Color(0xFF4D96FF)
val CalendarFertileDark = Color(0xFF82AAFF)
val CalendarLutealLight = Color(0xFF86A3B1)
val CalendarLutealDark = Color(0xFFA7C2CF)
val CalendarTodayLight = Color(0xFFC77800)
val CalendarTodayDark = Color(0xFFFFB74D)
val CalendarSundayLight = Color(0xFFB83A3A)
val CalendarSundayDark = Color(0xFFE07070)
