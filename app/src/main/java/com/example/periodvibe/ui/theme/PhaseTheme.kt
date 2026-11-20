package com.example.periodvibe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.home.PhaseIcons

/**
 * 相位主题数据：把 [CyclePhase] 映射到 强调色（accent）+ 图标。
 *
 * 全部取自阶段色族（tone 板）：accent 40/80、container 90/30、on* 成对，
 * 与 `MaterialTheme.colorScheme` 的 primary/secondary/tertiary/error **不再共享值**
 * ——旧实现把经期映射到 errorContainer、排卵映射到 tertiaryContainer，等于让
 * 「错误红」去表示「经期」，既违反 M3 的 error 语义，也让两个角色无法独立演进。
 *
 * 角色用法：
 * - [PhaseData.accent] 填充类：弧段、标记点、大色块（图形阈值 3:1，实测 ≥6.2:1）
 * - [PhaseData.accentText] 文字/图标：与 accent 同值（tone 40/80 本身即文字安全）
 * - [PhaseData.container] / [PhaseData.onContainer] 淡底与淡底上的文字，
 *   替代旧的 `accent.copy(alpha = 0.14f)` 手工叠透明
 */
data class PhaseData(
    val container: Color,
    val onContainer: Color,
    val accent: Color,
    val onAccent: Color,
    /** 文字/图标专用强调色：与 accent 同值，保留字段以表达「填充 ≠ 文字」的意图 */
    val accentText: Color,
    val icon: ImageVector
)

/**
 * 阶段色映射，随当前主题明暗自动适配（判定入口统一走 [isDarkTheme]）。
 */
@Composable
fun phaseData(phase: CyclePhase): PhaseData {
    val dark = isDarkTheme()

    val set = when (phase) {
        CyclePhase.MENSTRATION -> PhaseSet(
            light = PhaseFamily(
                PhaseMenstrualLight, OnPhaseMenstrualLight,
                PhaseMenstrualContainerLight, OnPhaseMenstrualContainerLight
            ),
            dark = PhaseFamily(
                PhaseMenstrualDark, OnPhaseMenstrualDark,
                PhaseMenstrualContainerDark, OnPhaseMenstrualContainerDark
            )
        )
        CyclePhase.FOLLICULAR -> PhaseSet(
            light = PhaseFamily(
                PhaseFollicularLight, OnPhaseFollicularLight,
                PhaseFollicularContainerLight, OnPhaseFollicularContainerLight
            ),
            dark = PhaseFamily(
                PhaseFollicularDark, OnPhaseFollicularDark,
                PhaseFollicularContainerDark, OnPhaseFollicularContainerDark
            )
        )
        CyclePhase.OVULATION, CyclePhase.FERTILE -> PhaseSet(
            light = PhaseFamily(
                PhaseOvulationLight, OnPhaseOvulationLight,
                PhaseOvulationContainerLight, OnPhaseOvulationContainerLight
            ),
            dark = PhaseFamily(
                PhaseOvulationDark, OnPhaseOvulationDark,
                PhaseOvulationContainerDark, OnPhaseOvulationContainerDark
            )
        )
        CyclePhase.LUTEAL, CyclePhase.SAFE -> PhaseSet(
            light = PhaseFamily(
                PhaseLutealLight, OnPhaseLutealLight,
                PhaseLutealContainerLight, OnPhaseLutealContainerLight
            ),
            dark = PhaseFamily(
                PhaseLutealDark, OnPhaseLutealDark,
                PhaseLutealContainerDark, OnPhaseLutealContainerDark
            )
        )
    }

    val family = if (dark) set.dark else set.light
    return PhaseData(
        container = family.container,
        onContainer = family.onContainer,
        accent = family.accent,
        onAccent = family.onAccent,
        accentText = family.accent,
        icon = phaseIcon(phase)
    )
}

private data class PhaseFamily(
    val accent: Color,
    val onAccent: Color,
    val container: Color,
    val onContainer: Color,
)

private data class PhaseSet(val light: PhaseFamily, val dark: PhaseFamily)

/**
 * 品牌主色的「文字/图标」变体。
 *
 * tone 板落地后 primary 已经是 tone 40（浅色 5.6:1 / 深色 9.7:1），不再需要压暗补丁；
 * 该函数保留为语义入口，返回 `colorScheme.primary`。
 */
@Composable
fun primaryInk(): Color = MaterialTheme.colorScheme.primary

private fun phaseIcon(phase: CyclePhase): ImageVector = when (phase) {
    CyclePhase.MENSTRATION -> PhaseIcons.Menstruation
    CyclePhase.FOLLICULAR -> PhaseIcons.Follicular
    CyclePhase.OVULATION -> PhaseIcons.Ovulation
    CyclePhase.FERTILE -> PhaseIcons.Fertile
    CyclePhase.LUTEAL -> PhaseIcons.Luteal
    CyclePhase.SAFE -> PhaseIcons.Safe
}
