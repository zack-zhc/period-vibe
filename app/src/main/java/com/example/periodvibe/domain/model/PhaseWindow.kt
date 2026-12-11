package com.example.periodvibe.domain.model

const val DEFAULT_LUTEAL_PHASE = 14

val LUTEAL_PHASE_RANGE = 10..16

data class PhaseWindow(
    val phase: CyclePhase,
    val startDay: Int,
    val endDay: Int
) {
    val length: Int get() = endDay - startDay + 1
}

fun clampLutealPhase(lutealPhase: Int?): Int =
    (lutealPhase ?: DEFAULT_LUTEAL_PHASE).coerceIn(LUTEAL_PHASE_RANGE)

fun buildPhaseWindows(
    cycleLength: Int,
    periodLength: Int,
    lutealPhase: Int? = DEFAULT_LUTEAL_PHASE
): List<PhaseWindow> {
    val c = cycleLength.coerceAtLeast(4)
    val p = periodLength.coerceIn(1, c - 1)
    val luteal = clampLutealPhase(lutealPhase)
    val menstrualEnd = p.coerceAtMost((c - 3).coerceAtLeast(1))
    val follicularEnd = (c - luteal - 3)
        .coerceAtLeast(menstrualEnd + 1)
        .coerceAtMost((c - 2).coerceAtLeast(menstrualEnd + 1))
    val ovulationEnd = (c - luteal + 3)
        .coerceAtLeast(follicularEnd + 1)
        .coerceAtMost((c - 1).coerceAtLeast(follicularEnd + 1))
    return listOf(
        PhaseWindow(CyclePhase.MENSTRATION, 1, menstrualEnd),
        PhaseWindow(CyclePhase.FOLLICULAR, menstrualEnd + 1, follicularEnd),
        PhaseWindow(CyclePhase.OVULATION, follicularEnd + 1, ovulationEnd),
        PhaseWindow(CyclePhase.LUTEAL, ovulationEnd + 1, c)
    )
}

fun phaseWindowForDay(
    day: Int,
    cycleLength: Int,
    periodLength: Int,
    lutealPhase: Int? = DEFAULT_LUTEAL_PHASE
): PhaseWindow? = buildPhaseWindows(cycleLength, periodLength, lutealPhase)
    .firstOrNull { day in it.startDay..it.endDay }
