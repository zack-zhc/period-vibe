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

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
class SettingsListDetailSceneTest {

    private fun strategy(maxHorizontalPartitions: Int): ListDetailSceneStrategy<Screen> =
        ListDetailSceneStrategy(
            shouldHandleSinglePaneLayout = false,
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
        val (entries4, scene4) = calculate(
            2, Screen.Home, Screen.Settings, Screen.CycleParameters, Screen.Reminders
        )
        assertNotNull(scene4)
        assertEquals(3, scene4!!.previousEntries.size)
        assertEquals(entries4.take(3), scene4.previousEntries)

        val (entries3, scene3) = calculate(2, Screen.Home, Screen.Settings, Screen.CycleParameters)
        assertNotNull(scene3)
        assertEquals(2, scene3!!.previousEntries.size)
        assertEquals(entries3.take(2), scene3.previousEntries)

        val (entries2, scene2) = calculate(2, Screen.Home, Screen.Settings)
        assertNotNull(scene2)
        assertEquals(1, scene2!!.previousEntries.size)
        assertEquals(entries2.take(1), scene2.previousEntries)
    }

    @Test
    fun `栈顶不是列表或详情栏时不接管`() {
        assertNull(calculate(2, Screen.Home, Screen.Settings, Screen.History).second)
        assertNull(calculate(2, Screen.Home).second)
        assertNull(calculate(2, Screen.Home, Screen.Calendar).second)
    }
}
