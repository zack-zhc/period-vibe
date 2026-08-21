package com.example.periodvibe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.home.PhaseIcons

/**
 * 相位主题数据：把 [CyclePhase] 映射到 [androidx.compose.material3.MaterialTheme.colorScheme]
 * 的语义角色 + 对应图标。随主题明暗自动适配。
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

/**
 * 阶段颜色映射到 colorScheme role，随主题明暗自动适配。
 */
@Composable
fun phaseData(phase: CyclePhase): PhaseData {
    val scheme = MaterialTheme.colorScheme
    return when (phase) {
        CyclePhase.MENSTRATION -> PhaseData(
            container = scheme.errorContainer,
            onContainer = scheme.onErrorContainer,
            accent = scheme.error,
            onAccent = scheme.onError,
            icon = PhaseIcons.Menstruation
        )
        CyclePhase.OVULATION -> PhaseData(
            container = scheme.tertiaryContainer,
            onContainer = scheme.onTertiaryContainer,
            accent = scheme.tertiary,
            onAccent = scheme.onTertiary,
            icon = PhaseIcons.Ovulation
        )
        CyclePhase.FERTILE -> PhaseData(
            container = scheme.primaryContainer,
            onContainer = scheme.onPrimaryContainer,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            icon = PhaseIcons.Fertile
        )
        CyclePhase.SAFE -> PhaseData(
            container = scheme.secondaryContainer,
            onContainer = scheme.onSecondaryContainer,
            accent = scheme.secondary,
            onAccent = scheme.onSecondary,
            icon = PhaseIcons.Safe
        )
        CyclePhase.FOLLICULAR -> PhaseData(
            container = scheme.secondaryContainer,
            onContainer = scheme.onSecondaryContainer,
            accent = scheme.secondary,
            onAccent = scheme.onSecondary,
            icon = PhaseIcons.Follicular
        )
        CyclePhase.LUTEAL -> PhaseData(
            container = scheme.tertiaryContainer,
            onContainer = scheme.onTertiaryContainer,
            accent = scheme.tertiary,
            onAccent = scheme.onTertiary,
            icon = PhaseIcons.Luteal
        )
    }
}
