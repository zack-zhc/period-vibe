package com.example.periodvibe.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.history.CycleCard
import com.example.periodvibe.ui.history.HistoryMetrics
import java.time.YearMonth

// ============================================================================
// 日历页底部的"本月记录"卡（2026-11 改版第二步：撤掉选中日操作卡后，
// 底部换成这个月的周期记录展示）。
//
// 卡片就是历史页那张周期卡（同一个 [CycleCard]，不是复制一份）：
// 水滴图标 + 周期日期区间 + 经期天数/平均流量筹码 + 节奏点带 + 展开的记录行。
// 两处差异只在"用哪一档"：
// - **默认展开**：进来就是展开态（历史页默认折叠），点卡片或箭头可收拢；
// - **只读**：不给行尾的编辑 / 删除圆钮，也没有长按进多选（showRecordActions = false）。
// 数据也直接复用历史页的 [CycleWithRecords]（含"下一个周期开始日"算出的周期长度），
// 于是两处读到的同一个周期永远是同一份数字。
// ============================================================================

/**
 * 这个月有记录的周期（一条周期一张卡）。
 *
 * 判定口径：周期的**每日记录**里有一天落在 [month] 内。刻意不看周期的起止日期——
 * 卡片只在"这个月确实记过东西"时出现（周期跨月时，两个月都会看到同一张卡，
 * 因为那张卡展示的是**整个周期**的记录，与历史页一致）。
 *
 * 顺序沿用历史页数据源（新周期在前）。
 */
fun cyclesWithRecordsInMonth(
    cycles: List<CycleWithRecords>,
    month: YearMonth
): List<CycleWithRecords> = cycles.filter { cycleWithRecords ->
    cycleWithRecords.records.any { YearMonth.from(it.date) == month }
}

/** 本月记录卡列表：没有记录时整块不出现（不留空卡） */
@Composable
fun CalendarMonthRecordCards(
    cycles: List<CycleWithRecords>,
    isDark: Boolean,
    historyMetrics: HistoryMetrics = HistoryMetrics.Default,
    modifier: Modifier = Modifier
) {
    if (cycles.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        // 卡片间距走历史页列表档（与历史页两张周期卡之间的呼吸一致）
        verticalArrangement = Arrangement.spacedBy(historyMetrics.listItemSpacing)
    ) {
        cycles.forEach { cycleWithRecords ->
            // 按周期 id 分组：翻月换掉列表内容时，展开 / 收拢状态跟着各自的周期走
            key(cycleWithRecords.cycle.id) {
                CalendarMonthRecordCard(
                    cycleWithRecords = cycleWithRecords,
                    isDark = isDark,
                    historyMetrics = historyMetrics
                )
            }
        }
    }
}

@Composable
private fun CalendarMonthRecordCard(
    cycleWithRecords: CycleWithRecords,
    isDark: Boolean,
    historyMetrics: HistoryMetrics
) {
    // 默认展开（= 不折叠）；用户收拢后翻月回来仍保持，直到这个周期卡被销毁
    var collapsed by rememberSaveable(cycleWithRecords.cycle.id) { mutableStateOf(false) }

    CycleCard(
        cycleWithRecords = cycleWithRecords,
        isExpanded = !collapsed,
        isEditMode = false,
        isSelected = false,
        onClick = { collapsed = !collapsed },
        // 只读展示：没有长按进多选
        onLongClick = null,
        isDark = isDark,
        // 只读展示：记录行不出编辑 / 删除圆钮
        showRecordActions = false,
        metrics = historyMetrics
    )
}
