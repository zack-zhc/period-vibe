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

/**
 * 阶段色映射到「强调色 + colorScheme tonal 角色」，随主题明暗自动适配。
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
        icon = phaseIcon(phase)
    )
}

private fun phaseIcon(phase: CyclePhase): ImageVector = when (phase) {
    CyclePhase.MENSTRATION -> PhaseIcons.Menstruation
    CyclePhase.FOLLICULAR -> PhaseIcons.Follicular
    CyclePhase.OVULATION -> PhaseIcons.Ovulation
    CyclePhase.FERTILE -> PhaseIcons.Fertile
    CyclePhase.LUTEAL -> PhaseIcons.Luteal
    CyclePhase.SAFE -> PhaseIcons.Safe
}
