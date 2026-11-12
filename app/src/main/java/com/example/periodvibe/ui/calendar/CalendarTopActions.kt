package com.example.periodvibe.ui.calendar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.ui.glass.GlassAction
import java.time.LocalDate

// ============================================================================
// 日历页顶栏的记录动作（2026-11 改版：页面底部那张"选中日操作卡"撤掉，
// 创建 / 修改 / 结束周期统一收进月头部右端的玻璃动作组）。
//
// 图标语汇（只有两种读法）：
// - **单独一枚 +** = 要记录（新建记录 / 开始周期）
// - **铅笔 + 停止方块** = 记录 + 结束周期（选中日在活动周期内时，这一组同时能
//   记录那天、结束这个周期；记录那一枚此时用铅笔，与"编辑已有记录"是同一支笔）
// 另外：当天已有经期记录时，记录那一枚本来就是铅笔（编辑）。
// 未选中日期 → 不出这枚玻璃件（顶栏只剩月名 / 3 点菜单）。
// ============================================================================

/** 顶栏此刻可出的记录动作（枚举而非布尔组：调用处按集合判定，读起来就是需求原话） */
enum class CalendarTopAction {
    /** 周期外且当天没有记录 → 顶栏 **+**，抽屉按 [RecordMode.NEW_CYCLE] 打开 */
    NEW_CYCLE,

    /**
     * 有周期上下文、当天还没有经期记录 → 顶栏的记录钮，
     * 抽屉按 [RecordMode.AUTO] 打开（记录当天）。
     * 图标看同组有没有 [STOP]：有就是**铅笔**（记录 + 结束），没有就是 **+**（纯记录）。
     */
    RECORD,

    /** 当天已有经期记录 → 顶栏 **铅笔**，抽屉按 [RecordMode.EDIT] 打开 */
    EDIT,

    /** 选中日落在**活动**周期内 → 顶栏 **停止方块**（结束周期，点后二次确认） */
    STOP
}

/**
 * 按选中日与活动周期算出顶栏要出的动作（纯函数，无 Compose 依赖，便于单测）。
 *
 * 判定与撤卡前那张操作卡逐条对齐（行为不变，只是入口从底部挪到顶栏）：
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

/**
 * 把 [calendarTopActions] 的结果翻成顶栏的玻璃动作组。
 *
 * 组内顺序与首页顶栏同档（主记录动作在前、结束周期在后），
 * 单动作档 [com.example.periodvibe.ui.glass.GlassActionGroup] 自然退化成圆钮，
 * 两动作档是一枚玻璃胶囊——两者都由组件自己决定，这里只给动作本身。
 *
 * 记录那一枚的图标：**单独出现 = +**（就是"要记录"）；
 * **与停止方块同组 = 铅笔**（读作"记录 + 结束"，与编辑已有记录共用同一支笔）。
 *
 * @param date 动作所属的日期（选中日）：为 null 时动作无效（也不会出现在组里）
 */
@Composable
fun calendarRecordActions(
    actions: Set<CalendarTopAction>,
    date: LocalDate?,
    onNewCycleClick: (LocalDate) -> Unit,
    onRecordClick: (LocalDate) -> Unit,
    onEditClick: (LocalDate) -> Unit,
    onEndCycleClick: () -> Unit
): List<GlassAction> {
    // "记录 + 结束"是一枚胶囊：此时记录那一枚换成铅笔（见文件头的图标语汇）
    val inStopGroup = CalendarTopAction.STOP in actions

    return listOfNotNull(
        when {
            CalendarTopAction.NEW_CYCLE in actions -> GlassAction(
                icon = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cal_start_cycle),
                onClick = { date?.let(onNewCycleClick) }
            )

            CalendarTopAction.RECORD in actions -> GlassAction(
                icon = if (inStopGroup) Icons.Rounded.Edit else Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cal_record_today),
                onClick = { date?.let(onRecordClick) }
            )

            else -> null
        },
        if (CalendarTopAction.EDIT in actions) {
            GlassAction(
                icon = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.cal_edit_record),
                onClick = { date?.let(onEditClick) }
            )
        } else {
            null
        },
        if (CalendarTopAction.STOP in actions) {
            GlassAction(
                icon = Icons.Rounded.Stop,
                contentDescription = stringResource(R.string.cal_end_cycle),
                onClick = onEndCycleClick,
                // 停止方块的字形画幅只有盒的 0.5（28dp 盒实画 13.9dp），
                // 跟铅笔（20.5dp）并排会明显小一号——单枚补到 36dp 盒（与首页顶栏同档）
                iconSize = 36.dp
            )
        } else {
            null
        }
    )
}
