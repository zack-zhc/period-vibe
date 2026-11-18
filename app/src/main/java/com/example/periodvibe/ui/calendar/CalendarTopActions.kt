package com.example.periodvibe.ui.calendar

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.CalendarDay

// ============================================================================
// 日历页的"选中日动作"判定（2026-11 第二版：动作从月头部搬到网格下方的动作条，见
// CalendarScreen 的 SelectedDayActions）。
//
// 图标语汇（只有两种读法）：
// - **单独一枚 ✚ / ▶** = 要记录（新建记录 / 开始周期）
// - **铅笔 + 停止方块** = 记录 + 结束周期（选中日在活动周期内时，这一组同时能
//   记录那天、结束这个周期；记录那一枚此时用铅笔，与"编辑已有记录"是同一支笔）
// 另外：当天已有经期记录时，记录那一枚本来就是铅笔（编辑）。
// 未选中日期 → 整条动作条不出。
// ============================================================================

/** 动作条此刻可出的周期动作（枚举而非布尔组：调用处按集合判定，读起来就是需求原话） */
enum class CalendarTopAction {
    /** 周期外且当天没有记录 → 顶栏 **+**，抽屉按 [RecordMode.NEW_CYCLE] 打开 */
    NEW_CYCLE,

    /**
     * 有周期上下文、当天还没有经期记录 → 动作条的记录钮，
     * 抽屉按 [RecordMode.AUTO] 打开（记录当天）。
     * 图标看同组有没有 [STOP]：有就是**铅笔**（记录 + 结束），没有就是 **+**（纯记录）。
     */
    RECORD,

    /** 当天已有经期记录 → 动作条 **铅笔**，抽屉按 [RecordMode.EDIT] 打开 */
    EDIT,

    /** 选中日落在**活动**周期内 → 动作条 **停止方块**（结束周期，点后二次确认） */
    STOP
}

/**
 * 按选中日与活动周期算出动作条要出的动作（纯函数，无 Compose 依赖，便于单测）。
 *
 * 判定与撤卡前那张操作卡逐条对齐（判定不变，入口先后从底部操作卡挪到顶栏、再挪到网格下方）：
 * - 没有选中日 → 无动作；
 * - 周期外且当天没有流量记录 → 只有 [CalendarTopAction.NEW_CYCLE]（原"开始周期"按钮：
 *   仅症状/备注的记录不算"已在周期里"，与原 `hasDataBranch` 口径一致）；
 * - 其余情况 → [CalendarTopAction.EDIT]（当天有经期记录）或 [CalendarTopAction.RECORD]，
 *   选中日在活动周期内时追加 [CalendarTopAction.STOP]（原"结束周期"按钮）。
 *
 * @param day 选中日（当前月缓存里的那一格；翻页时 VM 会清掉选中日，故它恒属于当前月）
 * @param activeCycle 选中日上下文里的周期（`getActiveCycleBeforeDate` 的结果：过去日期
 *   可能是已完成周期，只有 [Cycle.isCurrentCycle] 才允许"结束周期"）
 */
fun calendarTopActions(
    day: CalendarDay.Data?,
    activeCycle: Cycle?
): Set<CalendarTopAction> {
    if (day == null) return emptySet()

    val record = day.record
    val inActiveCycle = activeCycle?.isCurrentCycle == true &&
        !day.date.isBefore(activeCycle.startDate)

    // 周期外 + 当天没有流量记录：与原操作卡的"开始周期"分支同一条件
    if (activeCycle == null && record?.flowLevel == null) {
        return setOf(CalendarTopAction.NEW_CYCLE)
    }

    return buildSet {
        add(if (record?.isPeriod == true) CalendarTopAction.EDIT else CalendarTopAction.RECORD)
        if (inActiveCycle) add(CalendarTopAction.STOP)
    }
}
