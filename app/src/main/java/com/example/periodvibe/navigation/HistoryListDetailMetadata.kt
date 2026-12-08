package com.example.periodvibe.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import com.example.periodvibe.ui.history.HistoryDetailPlaceholder

// ============================================================================
// 历史记录 list/detail 双栏的 NavEntry metadata（与 SettingsListDetailMetadata 同一套
// Material3 Adaptive × Nav3 Scene 策略）。
//
// - 列表栏 = Screen.History（历史记录列表）
// - 详情栏 = Screen.HistoryDetail(cycleId)（单次经期详情）
//
// 分栏门限仍由 PeriodVibeNavHost 的 supportsListDetailPanes 统一控制（WSC 派生的
// Tablet 档：宽 Expanded ≥840dp 且高度非 Compact ≥480dp）。门限不满足时不注册策略，
// Nav3 自动落回单栏：列表整页 + 详情整页滑入，返回即回列表。
//
// 详情栏占位用一句引导 + 详情页内容骨架（概览卡 + 每日记录行），而不是空白或列表的
// 概览卡：占位只回答"右边为什么是空的、点哪里、点选后会长出什么"，数据读数留在列表页顶部。
// 宽屏进入历史页会默认选中最近一次经期（见 HistoryExpressiveScreen），占位只在
// 用户主动从详情栏返回列表、历史无数据、或删掉当前选中项后无剩余经期时出现。
// ============================================================================

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal object HistoryListDetailMetadata {

    /** 列表栏（历史记录页）metadata：未选中经期时详情栏显示占位 */
    val ListPane: Map<String, Any> =
        ListDetailSceneStrategy.listPane(
            detailPlaceholder = { HistoryDetailPlaceholder() }
        )

    /** 详情栏（单次经期详情）metadata */
    val DetailPane: Map<String, Any> = ListDetailSceneStrategy.detailPane()
}
