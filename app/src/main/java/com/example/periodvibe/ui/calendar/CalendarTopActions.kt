package com.example.periodvibe.ui.calendar

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.CalendarDay
import java.time.LocalDate

// ============================================================================
// 日历页的"选中日动作"判定。
//
// 术语（与全站一致）：一条 Cycle = 一次经期（从开始日到结束日），
// "周期"只用于"两次经期开始日之间的间隔"这类统计概念。
//
// 图标语汇（只有两种读法）：
// - **单独一枚 ✚ / ▶** = 要记录（新建记录 / 经期来了）
// - **铅笔 + 停止方块** = 记录 + 经期结束（选中日在进行中的经期里时，这一组同时能
//   记录那天、结束这次经期；记录那一枚此时用铅笔）
// - **回旋箭头** = 补记一次已经结束的历史经期（开始日 + 结束日）
//
// 未来日期不给任何写入动作：既不记录未来的经期日，也不允许"结束在未来"。
// ============================================================================

/** 动作条此刻可出的动作（枚举而非布尔组：调用处按集合判定，读起来就是需求原话） */
enum class CalendarTopAction {
    /** 没有进行中的经期、且选中日晚于最近一次经期开始日 → **+**，按 [RecordMode.NEW_CYCLE] 打开 */
    NEW_CYCLE,

    /**
     * 进行中的经期内、当天还没有记录 → 记录钮，按 [RecordMode.AUTO] 打开。
     * 图标看同组有没有 [STOP]：有就是**铅笔**（记录 + 结束），没有就是 **+**（纯记录）。
     */
    RECORD,

    /** 当天已有记录 → **铅笔**，按 [RecordMode.EDIT] 打开 */
    EDIT,

    /** 选中日落在**进行中**的经期内 → **停止方块**（结束经期，点后弹结束日选择） */
    STOP,

    /**
     * 选中日早于最近一次经期的开始日、且当天没有记录 → **回旋箭头**（补记经期）。
     * 这类日子不能直接"开始新经期"：那会把已有经期的结束日写成它自己的前一天。
     */
    BACKFILL
}

/**
 * 按选中日与进行中经期算出动作条要出的动作（纯函数，无 Compose 依赖，便于单测）。
 *
 * @param day 选中日
 * @param activeCycle 选中日上下文里的进行中经期（`getActiveCycleBeforeDate` 的结果，
 *   只可能 `isCurrentCycle == true`）；没有进行中的经期时为 null
 * @param latestCycleStart 最近一次经期的开始日（含已结束的）；没有数据时为 null
 * @param today 今天（未来日期不提供写入动作）
 * @param coveredByPeriod 选中日是否落在**某一次已记录经期**的区间内（含进行中的）：
 *   落在里面但当天没记录时，应该是"补记这一天"（记录进那次经期），而不是补记一整段
 */
fun calendarTopActions(
    day: CalendarDay.Data?,
    activeCycle: Cycle?,
    latestCycleStart: LocalDate? = null,
    today: LocalDate = LocalDate.now(),
    coveredByPeriod: Boolean = false
): Set<CalendarTopAction> {
    if (day == null) return emptySet()
    // 未来日期：既不补记，也不开始/结束
    if (day.date.isAfter(today)) return emptySet()

    val record = day.record
    val inActiveCycle = activeCycle?.isCurrentCycle == true &&
        !day.date.isBefore(activeCycle.startDate)

    // 已有记录：唯一合理动作是编辑（记录里的 isPeriod 恒为 true，不再看 flowLevel 猜"算不算进入周期"）
    if (record != null) {
        return buildSet {
            add(CalendarTopAction.EDIT)
            if (inActiveCycle) add(CalendarTopAction.STOP)
        }
    }

    // 进行中的经期
    if (activeCycle?.isCurrentCycle == true) {
        return if (inActiveCycle) {
            setOf(CalendarTopAction.RECORD, CalendarTopAction.STOP)
        } else {
            // 早于这次经期的开始日：只能补记一段已经结束的历史经期
            setOf(CalendarTopAction.BACKFILL)
        }
    }

    // 落在某次已结束经期的区间内、当天没记录：把这一天补进去，不要新开一段
    if (coveredByPeriod) {
        return setOf(CalendarTopAction.RECORD)
    }

    // 没有进行中的经期：早于最近一次开始日 → 补记；否则是新的一次经期
    if (latestCycleStart != null && !day.date.isAfter(latestCycleStart)) {
        return setOf(CalendarTopAction.BACKFILL)
    }
    return setOf(CalendarTopAction.NEW_CYCLE)
}
