package com.example.periodvibe.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldDefaults
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategyScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 设置页 list/detail 双栏的场景契约测试。
 *
 * 双栏已从"自绘 Scene"换成 Material3 Adaptive 的 [ListDetailSceneStrategy]，
 * 这里守住本项目依赖的几条语义（升级 adaptive 依赖后若行为变化会直接失败）：
 * 1. 分栏由 directive 的水平分区数决定（1 = 单栏窗口，2 = Tablet 双栏）；
 * 2. 仅列表栏在栈顶时仍接管，详情栏由占位填充（宽屏一进来就是双栏）；
 * 3. 列表栏 + 详情栏同时渲染；
 * 4. 连续多个详情只渲染最后一个（中间的旧详情留在返回栈、不参与渲染）；
 * 5. 栈顶不是列表/详情栏（如历史页）时不接管。
 *
 * 不覆盖的路径：列表栏与详情栏之间插入其它页面（如 设置 → 历史 → 周期参数）。
 * 本项目不存在该路径（设置详情只能从设置列表进入）；官方策略此时只会收集到详情栏
 * 本身、退化成"空列表栏 + 详情"双栏，因此这里不作契约。
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
class SettingsListDetailSceneTest {

    /** 分区数：1 = 手机 / 折叠展开（单栏窗口），2 = Tablet 档（双栏窗口） */
    private fun strategy(maxHorizontalPartitions: Int): ListDetailSceneStrategy<Screen> =
        ListDetailSceneStrategy(
            shouldHandleSinglePaneLayout = false,
            // 与生产配置一致（PeriodVibeNavHost）：默认的 PopUntilScaffoldValueChange 在
            // list/detail 里感知不到"列表 → 列表+详情"（都是两栏），返回会直接跳出设置组
            backNavigationBehavior = BackNavigationBehavior.PopUntilContentChange,
            directive = PaneScaffoldDirective(
                maxHorizontalPartitions = maxHorizontalPartitions,
                horizontalPartitionSpacerSize = 0.dp,
                maxVerticalPartitions = 1,
                verticalPartitionSpacerSize = 0.dp,
                defaultPanePreferredWidth = 360.dp,
                excludedBounds = emptyList()
            ),
            adaptStrategies = ListDetailPaneScaffoldDefaults.adaptStrategies(),
            paneExpansionDragHandle = null,
            paneExpansionState = null
        )

    /** 按与 PeriodVibeNavHost 相同的 metadata 构造入口：设置根页=列表栏，4 个设置子页=详情栏 */
    private fun entry(screen: Screen): NavEntry<Screen> {
        val metadata = when (screen) {
            Screen.Settings -> SettingsListDetailMetadata.ListPane
            Screen.CycleParameters,
            Screen.Reminders,
            Screen.Privacy,
            Screen.DataManagement -> SettingsListDetailMetadata.DetailPane
            else -> emptyMap()
        }
        return NavEntry(key = screen, metadata = metadata) { }
    }

    /** 按栈顺序构造入口，并返回（入口列表，策略算出的场景） */
    private fun calculate(
        maxHorizontalPartitions: Int,
        vararg screens: Screen
    ): Pair<List<NavEntry<Screen>>, Scene<Screen>?> {
        val entries = screens.map(::entry)
        val strategy = strategy(maxHorizontalPartitions)
        val scene = with(strategy) {
            SceneStrategyScope<Screen>().calculateScene(entries)
        }
        return entries to scene
    }

    @Test
    fun `单栏窗口不接管，交回 Nav3 默认单栏`() {
        assertNull(calculate(1, Screen.Home, Screen.Settings).second)
        assertNull(calculate(1, Screen.Home, Screen.Settings, Screen.CycleParameters).second)
    }

    @Test
    fun `双栏窗口下仅列表栏在栈顶时接管，详情栏由占位填充`() {
        val (entries, scene) = calculate(2, Screen.Home, Screen.Settings)
        assertNotNull(scene)
        // 场景只渲染列表栏入口（详情栏由 detailPlaceholder 填充，不是 NavEntry）
        assertEquals(listOf(entries[1]), scene!!.entries)
    }

    @Test
    fun `双栏窗口下列表栏加详情时两栏都渲染`() {
        val (entries, scene) = calculate(2, Screen.Home, Screen.Settings, Screen.CycleParameters)
        assertNotNull(scene)
        assertEquals(listOf(entries[1], entries[2]), scene!!.entries)
    }

    @Test
    fun `连续多个详情只渲染最后一个，中间的旧详情只留在返回栈`() {
        val (entries, scene) = calculate(
            2, Screen.Home, Screen.Settings, Screen.CycleParameters, Screen.Reminders
        )
        assertNotNull(scene)
        assertEquals(3, scene!!.entries.size)
        assertEquals(entries[1], scene.entries[0])
        assertEquals(entries[3], scene.entries[2])
    }

    @Test
    fun `返回语义：详情逐层收起，退到占位后再退出设置组`() {
        // 详情 → 上一个详情：连续详情时一次只弹一层（返回栈 [Home, Settings, Cycle, Reminders]）
        val (entries4, scene4) = calculate(
            2, Screen.Home, Screen.Settings, Screen.CycleParameters, Screen.Reminders
        )
        assertNotNull(scene4)
        // previousEntries = 场景认为"按一次返回后"的栈：弹出最后一个详情
        assertEquals(3, scene4!!.previousEntries.size)
        assertEquals(entries4.take(3), scene4.previousEntries)

        // 详情 → 占位：弹出唯一详情后列表栏仍在（[Home, Settings, Cycle] → [Home, Settings]）
        val (entries3, scene3) = calculate(2, Screen.Home, Screen.Settings, Screen.CycleParameters)
        assertNotNull(scene3)
        assertEquals(2, scene3!!.previousEntries.size)
        assertEquals(entries3.take(2), scene3.previousEntries)

        // 占位 → 退出设置组（[Home, Settings] → [Home]）
        val (entries2, scene2) = calculate(2, Screen.Home, Screen.Settings)
        assertNotNull(scene2)
        assertEquals(1, scene2!!.previousEntries.size)
        assertEquals(entries2.take(1), scene2.previousEntries)
    }

    @Test
    fun `栈顶不是列表或详情栏时不接管`() {
        // 设置 → 历史：历史页没有 pane 角色，场景策略立即放弃
        assertNull(calculate(2, Screen.Home, Screen.Settings, Screen.History).second)
        assertNull(calculate(2, Screen.Home).second)
        assertNull(calculate(2, Screen.Home, Screen.Calendar).second)
    }
}
