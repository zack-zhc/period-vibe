package com.example.periodvibe.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Aura Flow 设计标准配色（DESIGN.md 最新版）
// 浅色（Light, default）与深色（Dark）两套。
// 深色模式下 primary 保持品牌色 (#AE2F34)，on-surface 用浅粉白，#1A1111 为基底。
// ============================================================================

// ---------------------------------------------------------------------------
// 周期阶段色（Cycle Phases）—— 全应用统一的四个阶段色（浅色 / 深色）
// . 经期 Menstrual = 珊瑚红（品牌核心色）
// . 卵泡期 Follicular = 柔粉
// . 排卵期/易孕期 Ovulatory = 薰衣草紫
// . 黄体期 Luteal = 静谧蓝
// ---------------------------------------------------------------------------
val PhaseMenstrualLight = Color(0xFFAE2F34)   // Menstrual
val PhaseMenstrualDark = Color(0xFFAE2F34)
val PhaseFollicularLight = Color(0xFFF4B5B7)  // Follicular
val PhaseFollicularDark = Color(0xFFD88E91)
val PhaseOvulationLight = Color(0xFFB39DDB)   // Ovulatory / Fertile
val PhaseOvulationDark = Color(0xFF9575CD)
val PhaseLutealLight = Color(0xFF90CAF9)      // Luteal
val PhaseLutealDark = Color(0xFF64B5F6)

// 经期（深红珊瑚）上的对比文字色
val OnPhaseMenstrualLight = Color(0xFFFFFFFF)
val OnPhaseMenstrualDark = Color(0xFFFFFFFF)

// ---------------------------------------------------------------------------
// 浅色方案（Light, default）
// ---------------------------------------------------------------------------
val PrimaryLight = Color(0xFF8D151F)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFAE2F34)
val OnPrimaryContainerLight = Color(0xFFFFCDCA)

val SecondaryLight = Color(0xFF825153)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFFFBFC1)
val OnSecondaryContainerLight = Color(0xFF7B4B4D)

val TertiaryLight = Color(0xFF4F3D73)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFF68548D)
val OnTertiaryContainerLight = Color(0xFFE2D0FF)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF93000A)

// 背景与表面
val BackgroundLight = Color(0xFFFFF8F7)
val OnBackgroundLight = Color(0xFF251818)
val SurfaceLight = Color(0xFFFFF8F7)
val OnSurfaceLight = Color(0xFF2C1514)
val SurfaceVariantLight = Color(0xFFF5DDDB)
val OnSurfaceVariantLight = Color(0xFF534342)
val OutlineLight = Color(0xFF857371)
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

val SecondaryFixed = Color(0xFFFFDADA)
val SecondaryFixedDim = Color(0xFFF6B7B9)
val OnSecondaryFixed = Color(0xFF331013)
val OnSecondaryFixedVariant = Color(0xFF673A3C)

val TertiaryFixed = Color(0xFFEBDCFF)
val TertiaryFixedDim = Color(0xFFD3BCFC)
val OnTertiaryFixed = Color(0xFF230F45)
val OnTertiaryFixedVariant = Color(0xFF503D73)

// ---------------------------------------------------------------------------
// 深色方案（Dark；基底 #1A1111，primary 保持 #AE2F34）
// ---------------------------------------------------------------------------
val PrimaryDark = Color(0xFFAE2F34)
val OnPrimaryDark = Color(0xFFFFFFFF)
val PrimaryContainerDark = Color(0xFF7E1018)
val OnPrimaryContainerDark = Color(0xFFFFCDCA)

val SecondaryDark = Color(0xFFF3B7BA)
val OnSecondaryDark = Color(0xFF4A2526)
val SecondaryContainerDark = Color(0xFF3C2526)
val OnSecondaryContainerDark = Color(0xFFFFDADA)

val TertiaryDark = Color(0xFFD3BCFC)
val OnTertiaryDark = Color(0xFF2E1E50)
val TertiaryContainerDark = Color(0xFF3B2D5A)
val OnTertiaryContainerDark = Color(0xFFEBDCFF)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val BackgroundDark = Color(0xFF1A1111)
val OnBackgroundDark = Color(0xFFF0E0DF)
val SurfaceDark = Color(0xFF1A1111)
val OnSurfaceDark = Color(0xFFF0E0DF)
val SurfaceVariantDark = Color(0xFF4A3B3B)
val OnSurfaceVariantDark = Color(0xFFD9C4C2)
val OutlineDark = Color(0xFF9E7C7A)
val OutlineVariantDark = Color(0xFF524141)

// 深色表面层级（从 background/最深逐级提亮到 surface-container，表示"深度"）
val SurfaceContainerLowestDark = Color(0xFF150D0D)
val SurfaceContainerLowDark = Color(0xFF221616)
val SurfaceContainerDark = Color(0xFF2A1B1B)
val SurfaceContainerHighDark = Color(0xFF352324)
val SurfaceContainerHighestDark = Color(0xFF403031)
val SurfaceDimDark = Color(0xFF1A1111)
val SurfaceBrightDark = Color(0xFF3A2626)

val InverseSurfaceDark = Color(0xFFF0E0DF)
val InverseOnSurfaceDark = Color(0xFF2C1514)
val InversePrimaryDark = Color(0xFF8D151F)

// ---------------------------------------------------------------------------
// 日历 / 相位专用色（统一采用上述的四个阶段色，按明暗成对提供）
// 经期/卵泡/排卵/黄体 与圆环、首页、历史页全局一致。
// ---------------------------------------------------------------------------
val CalendarPeriodLight = PhaseMenstrualLight
val CalendarPeriodDark = PhaseMenstrualDark
val OnCalendarPeriodLight = Color(0xFFFFFFFF)
val OnCalendarPeriodDark = Color(0xFFFFFFFF)
val CalendarPredictedPeriodLight = Color(0xFFF2AEB0)
val CalendarPredictedPeriodDark = Color(0xFF6B4547)
val CalendarOvulationLight = PhaseOvulationLight
val CalendarOvulationDark = PhaseOvulationDark
val CalendarFertileLight = PhaseOvulationLight
val CalendarFertileDark = PhaseOvulationDark
val CalendarLutealLight = PhaseLutealLight
val CalendarLutealDark = PhaseLutealDark
val CalendarTodayLight = Color(0xFFC77800)
val CalendarTodayDark = Color(0xFFFFB74D)
val CalendarSundayLight = Color(0xFFB83A3A)
val CalendarSundayDark = Color(0xFFE07070)
