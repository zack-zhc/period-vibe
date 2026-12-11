package com.example.periodvibe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.home.PhaseIcons

data class PhaseData(
    val container: Color,
    val onContainer: Color,
    val accent: Color,
    val onAccent: Color,
    val accentText: Color,
    val heroContainer: Color,
    val ink: Color,
    val icon: ImageVector
)

@Composable
fun phaseData(phase: CyclePhase): PhaseData {
    val dark = isDarkTheme()

    val set = when (phase) {
        CyclePhase.MENSTRATION -> PhaseSet(
            light = PhaseFamily(
                PhaseMenstrualLight, OnPhaseMenstrualLight,
                PhaseMenstrualContainerLight, OnPhaseMenstrualContainerLight,
                PhaseMenstrualHeroLight, OnPhaseMenstrualInkLight
            ),
            dark = PhaseFamily(
                PhaseMenstrualDark, OnPhaseMenstrualDark,
                PhaseMenstrualContainerDark, OnPhaseMenstrualContainerDark,
                PhaseMenstrualHeroDark, OnPhaseMenstrualInkDark
            )
        )
        CyclePhase.FOLLICULAR -> PhaseSet(
            light = PhaseFamily(
                PhaseFollicularLight, OnPhaseFollicularLight,
                PhaseFollicularContainerLight, OnPhaseFollicularContainerLight,
                PhaseFollicularHeroLight, OnPhaseFollicularInkLight
            ),
            dark = PhaseFamily(
                PhaseFollicularDark, OnPhaseFollicularDark,
                PhaseFollicularContainerDark, OnPhaseFollicularContainerDark,
                PhaseFollicularHeroDark, OnPhaseFollicularInkDark
            )
        )
        CyclePhase.OVULATION, CyclePhase.FERTILE -> PhaseSet(
            light = PhaseFamily(
                PhaseOvulationLight, OnPhaseOvulationLight,
                PhaseOvulationContainerLight, OnPhaseOvulationContainerLight,
                PhaseOvulationHeroLight, OnPhaseOvulationInkLight
            ),
            dark = PhaseFamily(
                PhaseOvulationDark, OnPhaseOvulationDark,
                PhaseOvulationContainerDark, OnPhaseOvulationContainerDark,
                PhaseOvulationHeroDark, OnPhaseOvulationInkDark
            )
        )
        CyclePhase.LUTEAL, CyclePhase.SAFE -> PhaseSet(
            light = PhaseFamily(
                PhaseLutealLight, OnPhaseLutealLight,
                PhaseLutealContainerLight, OnPhaseLutealContainerLight,
                PhaseLutealHeroLight, OnPhaseLutealInkLight
            ),
            dark = PhaseFamily(
                PhaseLutealDark, OnPhaseLutealDark,
                PhaseLutealContainerDark, OnPhaseLutealContainerDark,
                PhaseLutealHeroDark, OnPhaseLutealInkDark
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
        heroContainer = family.hero,
        ink = family.ink,
        icon = phaseIcon(phase)
    )
}

private data class PhaseFamily(
    val accent: Color,
    val onAccent: Color,
    val container: Color,
    val onContainer: Color,
    val hero: Color,
    val ink: Color,
)

private data class PhaseSet(val light: PhaseFamily, val dark: PhaseFamily)

@Composable
fun primaryInk(): Color = MaterialTheme.colorScheme.primary

@Composable
fun heroBarNeutral(): Color = if (isDarkTheme()) HeroBarNeutralDark else HeroBarNeutralLight

@Composable
fun heroBadgeSurface(): Color = if (isDarkTheme()) HeroBadgeSurfaceDark else HeroBadgeSurfaceLight

private fun phaseIcon(phase: CyclePhase): ImageVector = when (phase) {
    CyclePhase.MENSTRATION -> PhaseIcons.Menstruation
    CyclePhase.FOLLICULAR -> PhaseIcons.Follicular
    CyclePhase.OVULATION -> PhaseIcons.Ovulation
    CyclePhase.FERTILE -> PhaseIcons.Fertile
    CyclePhase.LUTEAL -> PhaseIcons.Luteal
    CyclePhase.SAFE -> PhaseIcons.Safe
}
