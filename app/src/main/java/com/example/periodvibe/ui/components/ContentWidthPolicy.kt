package com.example.periodvibe.ui.components

import androidx.compose.ui.unit.dp

// ============================================================================
// 全应用页面内容宽度的唯一口径（与 AppFormFactor 分工：形态看窗口，宽度看内容类型）。
//
// 两条 M3 约束在这里落成数字：
// - Line length（Lists / Layouts）：文本阅读面按行宽限制容器。640dp 在 16sp 下约 40
//   个字符，落在 40–60 的舒适区；大屏上限也只到 120 字符，不值得再拉宽。
// - Large screen：仪表盘/工具页不靠"收窄"适应宽屏，而是按可用内容宽换布局（更多列、
//   更高图表）；只有两栏合计超过可读上限时才限宽居中。
//
// 断点口径约定：
// - 「窗口/机位」判断读 AppFormFactor（LocalAppFormFactorMetrics）；
// - 「页面里放不放得下、要不要换列」读**内容宽**——已扣掉左侧导航轨的可用宽
//   （BoxWithConstraints 的 maxWidth，或 pageContentWidthDp()）；
// - 页面级最大宽度只负责「超过可读宽度后居中」，不承担布局切换。
// ============================================================================

object ContentWidthPolicy {

    /** 文本阅读 / 列表 / 详情 / 表单：单列内容列宽（历史两页、设置子页共用） */
    val ReadingMaxWidth = 640.dp

    /** 日历网格：单页最大宽度 */
    val CalendarMaxWidth = 900.dp

    /** 设置根页矮窗双列：两列合计上限 */
    val SettingsTwoColumnMaxWidth = 1080.dp

    /** 分析页：内容宽达到该值才从单列切到宽窗重排（指标 1×4 / 症状情绪并排 / 图表加高） */
    val DashboardWideMinContentWidth = 720.dp

    /** 分析页：内容宽达到该值才切左右双栏（两栏各自放得下） */
    val DashboardTwoPaneMinContentWidth = 1000.dp

    /** 分析页：双栏合计上限（再宽就限宽居中） */
    val DashboardTwoPaneMaxWidth = 1200.dp
}
