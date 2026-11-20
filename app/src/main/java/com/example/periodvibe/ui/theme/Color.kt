package com.example.periodvibe.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Material 3 色彩令牌（tone 板）
// ----------------------------------------------------------------------------
// 生成方法：tone = CIELAB L*（与 Material 3 / HCT 对 "tone" 的定义一致）。
// 每个色相族固定 Lab 色相与彩度，角色只选 tone；越出 sRGB 时按彩度二分收敛。
// 种子色 = 品牌粉 #FF2D55（Lab h=22.2°, C=82.5），沿用 Fidelity 策略：
// 主色保持品牌彩度，辅色降为种子彩度 1/3，三级色取 +72° 互补族，中性族彩度 3。
//
// 角色 → tone 的对应关系就是 M3 基线（浅色 / 深色）：
//   primary 40/80 · onPrimary 100/20 · primaryContainer 90/30 · onPrimaryContainer 10/90
//   surface 94/6 · onSurface 10/90 · onSurfaceVariant 30/80
//   outline 50/60 · outlineVariant 80/30 · 容器阶梯 100/99/90/87/84 ↔ 4/12/15/19/24
// 对比度实测见 docs/色彩体系-M3令牌表.md（全部角色对已逐条校验）。
//
// 两处有意偏离 M3 基线，理由写在对应位置：
//   1. 浅色 surface 取 tone 94（基线 98）、卡面 Low 取 99：本项目卡面无描边/无投影，
//      层级只能靠明度差表达，卡面必须高于页面（基线里 Low 在 surface 之下）。
//   2. 深色 surfaceContainerLow 取 12（基线 10）：同上，补偿无描边的边界识别。
// ============================================================================

// ---------------------------------------------------------------------------
// 浅色方案
// ---------------------------------------------------------------------------
val PrimaryLight = Color(0xFFBD0437)              // tone 40 · C 70
val OnPrimaryLight = Color(0xFFFFFFFF)            // tone 100
val PrimaryContainerLight = Color(0xFFFFDAD9)     // tone 90
val OnPrimaryContainerLight = Color(0xFF400109)  // tone 10

val SecondaryLight = Color(0xFF8A4D4E)            // tone 40 · C 28
val OnSecondaryLight = Color(0xFFFFFFFF)          // tone 100
val SecondaryContainerLight = Color(0xFFFEDAD9)   // tone 90
val OnSecondaryContainerLight = Color(0xFF3C060C) // tone 10

val TertiaryLight = Color(0xFF6B5E1C)             // tone 40 · C 38（+72° 互补族）
val OnTertiaryLight = Color(0xFFFFFFFF)           // tone 100
val TertiaryContainerLight = Color(0xFFF7E29A)    // tone 90
val OnTertiaryContainerLight = Color(0xFF211B00)  // tone 10

val ErrorLight = Color(0xFFAA342B)                // tone 40 · C 58（固定红族 h 35）
val OnErrorLight = Color(0xFFFFFFFF)              // tone 100
val ErrorContainerLight = Color(0xFFFEDBD4)       // tone 90
val OnErrorContainerLight = Color(0xFF390B00)     // tone 10

val BackgroundLight = Color(0xFFF4ECEC)           // tone 94（见文件头偏离说明 1）
val OnBackgroundLight = Color(0xFF201A1A)         // tone 10
val SurfaceLight = Color(0xFFF4ECEC)              // tone 94
val OnSurfaceLight = Color(0xFF201A1A)            // tone 10
val OnSurfaceVariantLight = Color(0xFF514443)     // tone 30 · 不透明
val OutlineLight = Color(0xFF827473)              // tone 50 · 1.65→4.35:1（功能描边）
val OutlineVariantLight = Color(0xFFD3C3C2)       // tone 80（装饰分隔线）

val SurfaceDimLight = Color(0xFFDED5D5)           // tone 86
val SurfaceBrightLight = Color(0xFFFFFFFF)        // tone 100
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)             // tone 100
val SurfaceContainerLowLight = Color(0xFFFFFBFB)               // tone 99
val SurfaceContainerLight = Color(0xFFE9E1E0)                  // tone 90
val SurfaceContainerHighLight = Color(0xFFE0D8D8)              // tone 87
val SurfaceContainerHighestLight = Color(0xFFD8D0CF)           // tone 84
val SurfaceVariantLight = SurfaceContainerHighestLight          // M3 已弃用别名

val InverseSurfaceLight = Color(0xFF352F2F)       // tone 20
val InverseOnSurfaceLight = Color(0xFFF7EFEF)     // tone 95
val InversePrimaryLight = Color(0xFFFFB3B3)       // tone 80

// ---------------------------------------------------------------------------
// 深色方案
// ---------------------------------------------------------------------------
val PrimaryDark = Color(0xFFFFB3B3)               // tone 80
val OnPrimaryDark = Color(0xFF67021A)             // tone 20
val PrimaryContainerDark = Color(0xFF910428)      // tone 30
val OnPrimaryContainerDark = Color(0xFFFFDAD9)    // tone 90

val SecondaryDark = Color(0xFFFCB4B4)             // tone 80
val OnSecondaryDark = Color(0xFF551E22)           // tone 20
val SecondaryContainerDark = Color(0xFF6F3537)    // tone 30
val OnSecondaryContainerDark = Color(0xFFFEDAD9)  // tone 90

val TertiaryDark = Color(0xFFDAC67F)              // tone 80
val OnTertiaryDark = Color(0xFF383002)            // tone 20
val TertiaryContainerDark = Color(0xFF524702)     // tone 30
val OnTertiaryContainerDark = Color(0xFFF7E29A)   // tone 90

val ErrorDark = Color(0xFFFDB5A7)                 // tone 80
val OnErrorDark = Color(0xFF670405)               // tone 20
val ErrorContainerDark = Color(0xFF8C1615)        // tone 30
val OnErrorContainerDark = Color(0xFFFEDBD4)      // tone 90

val BackgroundDark = Color(0xFF181212)            // tone 6
val OnBackgroundDark = Color(0xFFE9E1E0)          // tone 90
val SurfaceDark = Color(0xFF181212)               // tone 6
val OnSurfaceDark = Color(0xFFE9E1E0)             // tone 90
val OnSurfaceVariantDark = Color(0xFFD3C3C2)      // tone 80 · 不透明
val OutlineDark = Color(0xFF9C8D8D)               // tone 60
val OutlineVariantDark = Color(0xFF514443)        // tone 30

val SurfaceDimDark = Color(0xFF160F0F)            // tone 5
val SurfaceBrightDark = Color(0xFF403A3A)         // tone 25
val SurfaceContainerLowestDark = Color(0xFF140C0C)             // tone 4（低于 surface，M3 语义）
val SurfaceContainerLowDark = Color(0xFF241E1E)                // tone 12（见文件头偏离说明 2）
val SurfaceContainerDark = Color(0xFF2A2424)                   // tone 15
val SurfaceContainerHighDark = Color(0xFF332D2D)               // tone 19
val SurfaceContainerHighestDark = Color(0xFF3E3837)            // tone 24
val SurfaceVariantDark = SurfaceContainerHighestDark

val InverseSurfaceDark = Color(0xFFE9E1E0)        // tone 90
val InverseOnSurfaceDark = Color(0xFF352F2F)      // tone 20
val InversePrimaryDark = Color(0xFFBD0437)        // tone 40

val Scrim = Color(0xFF000000)

// ---------------------------------------------------------------------------
// 固定色（两主题同值）：只在「内容放在彩色容器上」的场景使用，不随主题翻转
// ---------------------------------------------------------------------------
val PrimaryFixed = Color(0xFFFFDAD9)              // tone 90
val PrimaryFixedDim = Color(0xFFFFB3B3)           // tone 80
val OnPrimaryFixed = Color(0xFF400109)            // tone 10
val OnPrimaryFixedVariant = Color(0xFF910428)     // tone 30

val SecondaryFixed = Color(0xFFFEDAD9)            // tone 90
val SecondaryFixedDim = Color(0xFFFCB4B4)         // tone 80
val OnSecondaryFixed = Color(0xFF3C060C)          // tone 10
val OnSecondaryFixedVariant = Color(0xFF6F3537)   // tone 30

val TertiaryFixed = Color(0xFFF7E29A)             // tone 90
val TertiaryFixedDim = Color(0xFFDAC67F)          // tone 80
val OnTertiaryFixed = Color(0xFF211B00)           // tone 10
val OnTertiaryFixedVariant = Color(0xFF524702)    // tone 30

// ---------------------------------------------------------------------------
// 周期阶段色（自定角色）
// 四个阶段各自独立成族，不再是 primary / secondary / tertiary / error 的别名：
// accent 用于填充、弧段、标记点；container 用于淡底（替代旧的 accent.copy(alpha=0.14f)）；
// on* 成对使用，全部实测 ≥6.4:1（accent）与 ≥13:1（container），深色 ≥7.2:1。
//   menstrual = 品牌红偏移 -7°   follicular = 青 219°   ovulation = 紫 317°   luteal = 蓝 287°
// tone 40 / 80 · container 90 / 30 · on* 100 / 20 与 10 / 90
// ---------------------------------------------------------------------------
val PhaseMenstrualLight = Color(0xFFBA0F46)       // accent  tone 40
val PhaseMenstrualDark = Color(0xFFFEB3B9)        // accent  tone 80
val PhaseMenstrualContainerLight = Color(0xFFFEDADC)
val PhaseMenstrualContainerDark = Color(0xFF910133)
val OnPhaseMenstrualLight = Color(0xFFFFFFFF)     // onAccent tone 100
val OnPhaseMenstrualDark = Color(0xFF670022)      // onAccent tone 20
val OnPhaseMenstrualContainerLight = Color(0xFF400011)
val OnPhaseMenstrualContainerDark = Color(0xFFFEDADC)
/** 预测经期：同族 tone 80 / 30，与「已记录经期」(tone 40 / 80) 靠明度区分 */
val PhaseMenstrualPredictedLight = Color(0xFFFEB3B9)
val PhaseMenstrualPredictedDark = Color(0xFF910133)

val PhaseFollicularLight = Color(0xFF096877)      // accent  tone 40
val PhaseFollicularDark = Color(0xFF73D4E9)       // accent  tone 80
val PhaseFollicularContainerLight = Color(0xFFA7EEFE)
val PhaseFollicularContainerDark = Color(0xFF074E5A)
val OnPhaseFollicularLight = Color(0xFFFFFFFF)
val OnPhaseFollicularDark = Color(0xFF03363E)
val OnPhaseFollicularContainerLight = Color(0xFF011F25)
val OnPhaseFollicularContainerDark = Color(0xFFA7EEFE)

val PhaseOvulationLight = Color(0xFF774F89)       // accent  tone 40
val PhaseOvulationDark = Color(0xFFE4B6F7)        // accent  tone 80
val PhaseOvulationContainerLight = Color(0xFFF4D9FE)
val PhaseOvulationContainerDark = Color(0xFF5D376F)
val OnPhaseOvulationLight = Color(0xFFFFFFFF)
val OnPhaseOvulationDark = Color(0xFF452057)
val OnPhaseOvulationContainerLight = Color(0xFF2D0A3F)
val OnPhaseOvulationContainerDark = Color(0xFFF4D9FE)

val PhaseLutealLight = Color(0xFF455B9D)          // accent  tone 40
val PhaseLutealDark = Color(0xFFB9C3FE)           // accent  tone 80
val PhaseLutealContainerLight = Color(0xFFDDE1FF)
val PhaseLutealContainerDark = Color(0xFF294482)
val OnPhaseLutealLight = Color(0xFFFFFFFF)
val OnPhaseLutealDark = Color(0xFF002E69)
val OnPhaseLutealContainerLight = Color(0xFF001A41)
val OnPhaseLutealContainerDark = Color(0xFFDDE1FF)

// ---------------------------------------------------------------------------
// 分类色（自定角色）：只用于图形填充（图表序列、情绪分布条、图标瓷贴、成功标记），
// 不承载正文；一律 tone 40 / 80，对卡面 ≥6.2:1（图形阈值 3:1）。
// 图表序列靠色相区分，不靠明度，故彼此错开 ≥15°。
// ---------------------------------------------------------------------------
val SysGreenLight = Color(0xFF2C6B36)             // h 144
val SysGreenDark = Color(0xFF95D69A)
/** 成功标记上的图标/文字：与 sysGreen 成对（tone 100 / 20） */
val OnSysGreenLight = Color(0xFFFFFFFF)
val OnSysGreenDark = Color(0xFF003A0A)
val SysIndigoLight = Color(0xFF5F5697)            // h 300
val SysIndigoDark = Color(0xFFCBBEFD)
val SysOrangeLight = Color(0xFF8B5004)            // h 67
val SysOrangeDark = Color(0xFFFFB874)

val MoodHappyLight = Color(0xFF735C06)            // h 88 芥末金（黄色在浅底上唯一合法的 tone 40）
val MoodHappyDark = Color(0xFFE7C263)
val MoodCalmLight = Color(0xFF2A6A40)             // h 150
val MoodCalmDark = Color(0xFF93D5A4)
val MoodIrritableLight = Color(0xFF974816)        // h 55
val MoodIrritableDark = Color(0xFFFEB68E)
val MoodAnxiousLight = Color(0xFF824B7C)          // h 330
val MoodAnxiousDark = Color(0xFFF1B3E9)
val MoodSadLight = Color(0xFF00629D)              // h 268
val MoodSadDark = Color(0xFFA0CAFE)

// ---------------------------------------------------------------------------
// 插画专用暖色锚点（自定、不属 M3 角色）
// 相位绽放花的花心与花粉：固定暖奶油/金，不随品牌色相变化，只随深浅调明度，
// 给页面留一个「非数据」的人文锚点。集中放在令牌层，屏幕代码不写字面色值。
// ---------------------------------------------------------------------------
val BloomCoreLight = Color(0xFFFFFDF6)
val BloomCoreDark = Color(0xFFFFF6E3)
val BloomCoreEdgeLight = Color(0xFFF3CE8A)
val BloomCoreEdgeDark = Color(0xFFE8A94E)
val BloomPollen = Color(0xFFC98A3D)

// 分段控件轨道（自定组件）：= surfaceContainerHighest，保持不透明
val SegTrackLight = SurfaceContainerHighestLight
val SegTrackDark = SurfaceContainerHighestDark
