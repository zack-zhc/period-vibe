package com.example.periodvibe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.home.PhaseIcons

/**
 * 相位主题数据：把 [CyclePhase] 映射到 强调色（accent）+ 图标。
 *
 * 依据 Aura Flow 设计标准（DESIGN.md），交互元素与 Aura 强调色应动态采用
 * 当前周期阶段色；accent 为阶段主题色（明暗主题各自一套），onAccent 统一白色
 * （primary 按钮：阶段色底 + 白字）。container/onContainer 保留 colorScheme
 * 的 tonal 角色（如日历 SmartActionCard 的容器底色），保证文字/图标对比度。
 *
 * 首页 MainStatusCard 与日历 SmartActionCard 共用，避免各处重复定义相位色映射。
 */
data class PhaseData(
    val container: Color,
    val onContainer: Color,
    val accent: Color,
    val onAccent: Color,
    /** 文字/图标专用强调色：浅色模式下为压暗的「文字安全」变体（见 PhaseData.accentText 说明） */
    val accentText: Color,
    val icon: ImageVector
)

// 相位强调色（随当前生效主题明暗，含手动明暗/动态色覆盖）
private val MenstrualAccentLight = PhaseMenstrualLight
private val FollicularAccentLight = PhaseFollicularLight
private val OvulationAccentLight = PhaseOvulationLight
private val LutealAccentLight = PhaseLutealLight
private val MenstrualAccentDark = PhaseMenstrualDark
private val FollicularAccentDark = PhaseFollicularDark
private val OvulationAccentDark = PhaseOvulationDark
private val LutealAccentDark = PhaseLutealDark

// 文字/图标用「文字安全」变体（浅色模式）：原系统色压暗一档，见 Color.kt 注释
private val MenstrualInkLight = PhaseMenstrualInkLight
private val FollicularInkLight = PhaseFollicularInkLight
private val OvulationInkLight = PhaseOvulationInkLight
private val LutealInkLight = PhaseLutealInkLight

/**
 * 阶段色映射到「强调色 + colorScheme tonal 角色」，随主题明暗自动适配。
 *
 * [PhaseData.accent] 用于填充类：弧段、标记点、大色块（原系统色，饱和度与识别度优先）；
 * [PhaseData.accentText] 用于文字/图标：浅色模式下换成压暗一档的同色相变体，否则
 * 13sp 文字压在自身 12% tint 底上只有 2.1–3.2:1（卵泡期 teal 2.09:1）；深色模式两者相同。
 */
@Composable
fun phaseData(phase: CyclePhase): PhaseData {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() >= 0.5f

    // accent：当前阶段的统一阶段色（浅色/深色各一套）
    val accent = when (phase) {
        CyclePhase.MENSTRATION -> if (light) MenstrualAccentLight else MenstrualAccentDark
        CyclePhase.FOLLICULAR -> if (light) FollicularAccentLight else FollicularAccentDark
        CyclePhase.OVULATION, CyclePhase.FERTILE -> if (light) OvulationAccentLight else OvulationAccentDark
        CyclePhase.LUTEAL, CyclePhase.SAFE -> if (light) LutealAccentLight else LutealAccentDark
    }
    // accentText：浅色模式压暗一档（文字安全），深色模式沿用原色
    val accentText = when (phase) {
        CyclePhase.MENSTRATION -> if (light) MenstrualInkLight else MenstrualAccentDark
        CyclePhase.FOLLICULAR -> if (light) FollicularInkLight else FollicularAccentDark
        CyclePhase.OVULATION, CyclePhase.FERTILE -> if (light) OvulationInkLight else OvulationAccentDark
        CyclePhase.LUTEAL, CyclePhase.SAFE -> if (light) LutealInkLight else LutealAccentDark
    }
    // onAccent：按阶段色明暗自动选择文字色（浅色阶段用深字，深色阶段用白字）
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF2C1514) else Color.White

    // container/onContainer：colorScheme tonal 角色，用于日历等处的容器底色，保证文字/图标对比度
    val container: Pair<Color, Color> = when (phase) {
        CyclePhase.MENSTRATION -> scheme.errorContainer to scheme.onErrorContainer
        CyclePhase.FOLLICULAR, CyclePhase.SAFE -> scheme.secondaryContainer to scheme.onSecondaryContainer
        CyclePhase.OVULATION, CyclePhase.LUTEAL -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        CyclePhase.FERTILE -> scheme.primaryContainer to scheme.onPrimaryContainer
    }

    return PhaseData(
        container = container.first,
        onContainer = container.second,
        accent = accent,
        onAccent = onAccent,
        accentText = accentText,
        icon = phaseIcon(phase)
    )
}

/**
 * 品牌主色的「文字安全」变体：浅色模式下 [MaterialTheme.colorScheme] 的 primary 是
 * systemPink（#FF2D55），当 13sp 文字压在自身 10–12% tint 底上只有 2.78:1；
 * 这里换用压暗一档的同色相（Color.kt PrimaryInkLight）。深色模式直接用 primary。
 * 用于「回到今天」胶囊、着色底上的主色图标等；大色块填充仍用 primary 原色。
 */
@Composable
fun primaryInk(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() >= 0.5f) {
        PrimaryInkLight
    } else {
        MaterialTheme.colorScheme.primary
    }

private fun phaseIcon(phase: CyclePhase): ImageVector = when (phase) {
    CyclePhase.MENSTRATION -> PhaseIcons.Menstruation
    CyclePhase.FOLLICULAR -> PhaseIcons.Follicular
    CyclePhase.OVULATION -> PhaseIcons.Ovulation
    CyclePhase.FERTILE -> PhaseIcons.Fertile
    CyclePhase.LUTEAL -> PhaseIcons.Luteal
    CyclePhase.SAFE -> PhaseIcons.Safe
}
