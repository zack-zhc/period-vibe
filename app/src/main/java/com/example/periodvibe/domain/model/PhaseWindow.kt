package com.example.periodvibe.domain.model

// ============================================================================
// 周期相位窗口：把"周期第几天"切成 经期 / 卵泡 / 排卵 / 黄体 四段。
//
// 这里是全 App 唯一的切分口径：
//   · GetHomeDataUseCase 用它决定当前阶段与阶段起止天；
//   · 首页倒计时环、阶段详情、28 天时间线都消费同一份结果，
//     不再在 UI 层维护第二套算法（旧实现硬编码黄体期 14 天，和设置里的
//     lutealPhaseDefault 不一致，会出现"阶段名是排卵期、环心却按黄体期算天数"）。
//
// 预测模式下的 FERTILE / SAFE 不是"时段"（由预测窗口推导），不在这四段里；
// 需要四段语义时按当日落在哪一段做映射（时间线图例即如此）。
// ============================================================================

/** 设置缺省时的黄体期天数（排卵到下次经期的间隔）。 */
const val DEFAULT_LUTEAL_PHASE = 14

/** 黄体期天数的合法区间：来自设置，脏数据会破坏相位推导，统一钳制。 */
val LUTEAL_PHASE_RANGE = 10..16

/** 相位窗口（闭区间，单位是"周期第几天"，从 1 开始）。 */
data class PhaseWindow(
    val phase: CyclePhase,
    val startDay: Int,
    val endDay: Int
) {
    val length: Int get() = endDay - startDay + 1
}

/** 把设置里的黄体期天数钳制到 [LUTEAL_PHASE_RANGE]；缺省取 [DEFAULT_LUTEAL_PHASE]。 */
fun clampLutealPhase(lutealPhase: Int?): Int =
    (lutealPhase ?: DEFAULT_LUTEAL_PHASE).coerceIn(LUTEAL_PHASE_RANGE)

/**
 * 四段相位分界。
 *
 * clamp 保证四段各至少 1 天、且完整覆盖 `1..min(cycleLength, 4)`（周期低于 4 天时按 4 天兜底，
 * 有效周期 ≥ 15 天，这里只防脏数据），避免极端经期设置把某段挤成 0 天：
 * 例如 45 天周期 + 1 天经期，或 15 天周期 + 14 天经期。
 *
 * 已知边界（周期被挤压时）：若"经期 + 黄体期"几乎占满周期（如 23 天周期 / 7 天经期 /
 * 16 天黄体期），卵泡段会被压到 0，窗口按顺序整体后移以保证四段非空——此时
 * `ovulationDate = 周期开始 + (cycleLength - lutealPhase)` 可能落在卵泡段而非排卵段。
 * 这是相位数学生成的取舍：宁可保持四段完整，也不产出空段。
 *
 * @param lutealPhase 黄体期天数（来自设置）；为 `null` 时取 14，越界自动钳到 10~16
 */
fun buildPhaseWindows(
    cycleLength: Int,
    periodLength: Int,
    lutealPhase: Int? = DEFAULT_LUTEAL_PHASE
): List<PhaseWindow> {
    // 下限取 4：再短无法切出四个非空且首尾相接的窗口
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

/** 某一天所属的相位窗口；日期越界（如推迟超过预测周期）时返回 null。 */
fun phaseWindowForDay(
    day: Int,
    cycleLength: Int,
    periodLength: Int,
    lutealPhase: Int? = DEFAULT_LUTEAL_PHASE
): PhaseWindow? = buildPhaseWindows(cycleLength, periodLength, lutealPhase)
    .firstOrNull { day in it.startDay..it.endDay }
