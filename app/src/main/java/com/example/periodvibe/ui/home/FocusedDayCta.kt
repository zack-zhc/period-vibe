package com.example.periodvibe.ui.home

import java.time.LocalDate

// ============================================================================
// 首页「当天动作」CTA：时间机器下 CTA 永远对**当前查看日**生效。
//
// 规则（与产品约定一致）：
//   · 未来日期不可记录 → 主按钮降级为「回到今天」（给用户一个明确出口）；
//   · 已有记录 → 编辑这一天的记录；
//   · 今天 + 没有进行中周期 → 开始经期；
//   · 今天 / 可补记的过去日且无记录 → 记录（补记）这一天；
//   · 早于第一次经期记录的过去日 → 无法归属周期，主按钮回到今天。
// ============================================================================

enum class FocusedDayCta {
    /** 编辑查看日的记录 */
    EditRecord,

    /** 记录（补记）查看日 */
    LogRecord,

    /** 开始经期（仅在查看今天且当前没有进行中周期时） */
    StartCycle,

    /** 未来日期 / 不可补记：主按钮回到今天 */
    BackToToday
}

fun resolveFocusedDayCta(
    focusedDate: LocalDate,
    today: LocalDate,
    hasRecord: Boolean,
    hasCurrentCycle: Boolean,
    canRecord: Boolean
): FocusedDayCta = when {
    focusedDate.isAfter(today) -> FocusedDayCta.BackToToday
    hasRecord -> FocusedDayCta.EditRecord
    focusedDate == today -> if (hasCurrentCycle) FocusedDayCta.LogRecord else FocusedDayCta.StartCycle
    canRecord -> FocusedDayCta.LogRecord
    else -> FocusedDayCta.BackToToday
}
