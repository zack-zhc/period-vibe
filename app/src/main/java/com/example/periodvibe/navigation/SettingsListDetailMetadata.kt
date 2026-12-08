package com.example.periodvibe.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import com.example.periodvibe.ui.settings.SettingsDetailPlaceholder

// ============================================================================
// 设置页 list/detail 双栏的 NavEntry metadata（Material3 Adaptive 的 Navigation 3
// Scene 策略：ListDetailSceneStrategy）。
//
// 为什么改用官方策略（2026-11 迁移，替换原自绘 SettingsListDetailSceneStrategy）：
// 原自绘的动机是"adaptive-navigation3 1.3.0 的 aar-metadata 要求 compileSdk 37，
// 与 AGP 9.1.0 的 compileSdk 上限 36 冲突"。实测 1.4.0-alpha03 已把要求降回
// compileSdk 36（minAGP 8.9.1）；它依赖 nav3-ui 1.0.0，但 Scene / SceneStrategy /
// NavEntry 在 1.0.0→1.1.0 的 JVM 签名一致（SceneStrategyScope 仅由 final 变 open），
// 且已在 nav3 1.1.0 + material3 1.5.0-alpha18 + Kotlin 2.3.10 下验证源码级可编译，
// 故改用官方实现，少维护一份 Scene。
// 升级此依赖前必须重新核对 aar-metadata 的 minCompileSdk（1.3.0 就是 37）。
//
// 产品语义不变：
// - 分栏门限仍由 supportsListDetailPanes（WSC 派生的 Tablet 档：宽 Expanded ≥840dp
//   且高度非 Compact ≥480dp）决定，由 PeriodVibeNavHost 决定是否把策略放进 sceneStrategies 链；
// - 仅"列表栏在栈顶（详情占位）"或"列表栏 + 紧邻的详情"分栏。
//   注意官方策略只收集"栈顶往下连续的 pane 入口"：本项目所有路径都保证详情栏紧邻
//   列表栏（设置详情只能从设置列表进入），所以不会出现"列表栏与详情栏之间插入其它
//   页面"的形态；该形态若出现，策略只会收集到详情栏本身、退化成"空列表栏 + 详情"的
//   双栏（不是单栏回退）。
// ============================================================================

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal object SettingsListDetailMetadata {

    /**
     * 列表栏（设置根页）metadata：
     * - detailPlaceholder：宽屏未选中任何设置项时，详情栏显示的空态（一句引导 + 设置详情
     *   内容骨架，见 SettingsDetailPlaceholder）；
     * - 宽度不设 preferredPaneSize，走 directive 的官方首选宽度（Expanded 档 360dp、
     *   Large/XLarge 档 412dp），栏间留白同样用官方的 24dp 分区留白。
     */
    val ListPane: Map<String, Any> =
        ListDetailSceneStrategy.listPane(
            detailPlaceholder = { SettingsDetailPlaceholder() }
        )

    /** 详情栏（周期参数 / 提醒 / 隐私 / 数据管理 4 个设置子页）metadata */
    val DetailPane: Map<String, Any> = ListDetailSceneStrategy.detailPane()
}
