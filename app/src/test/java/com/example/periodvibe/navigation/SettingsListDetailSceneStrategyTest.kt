package com.example.periodvibe.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.SceneStrategyScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 设置页 list/detail 场景策略纯逻辑测试（不涉及组合与渲染）：
 * 验证分栏门限（enabled）、分栏入口组合（列表栏 / 列表栏 + 详情），
 * 以及"非本组页面落回单栏"的边界。
 */
class SettingsListDetailSceneStrategyTest {

    /** 入口构造：设置根页带列表栏 metadata，5 个设置子页带详情栏 metadata，其余不带 metadata */
    private fun navEntry(screen: Screen): NavEntry<Screen> {
        val metadata = when (screen) {
            Screen.Settings -> settingsListPaneMetadata()
            Screen.CycleParameters,
            Screen.Reminders,
            Screen.Privacy,
            Screen.DataManagement,
            Screen.About -> settingsDetailPaneMetadata()
            else -> emptyMap()
        }
        return NavEntry(key = screen, metadata = metadata) { }
    }

    /** 按栈顺序构造入口，并返回（入口列表，策略算出的场景） */
    private fun calculate(
        vararg screens: Screen,
        enabled: Boolean = true
    ): Pair<List<NavEntry<Screen>>, androidx.navigation3.scene.Scene<Screen>?> {
        val entries = screens.map(::navEntry)
        val strategy = SettingsListDetailSceneStrategy<Screen>(enabled = enabled)
        val scene = with(strategy) {
            SceneStrategyScope<Screen>().calculateScene(entries)
        }
        return entries to scene
    }

    @Test
    fun `窄窗（enabled=false）不接管，交回默认单栏`() {
        assertNull(calculate(Screen.Home, Screen.Settings, enabled = false).second)
        assertNull(
            calculate(
                Screen.Home, Screen.Settings, Screen.Reminders,
                enabled = false
            ).second
        )
    }

    @Test
    fun `仅列表栏在栈顶时分栏，详情位由占位填充`() {
        val (entries, scene) = calculate(Screen.Home, Screen.Settings)
        assertNotNull(scene)
        // 场景只渲染列表栏入口
        assertEquals(listOf(entries[1]), scene!!.entries)
        // 预测性返回：列表栏弹出后的入口列表
        assertEquals(listOf(entries[0]), scene.previousEntries)
    }

    @Test
    fun `列表栏加详情时分栏，两个入口都进场景`() {
        val (entries, scene) = calculate(Screen.Home, Screen.Settings, Screen.CycleParameters)
        assertNotNull(scene)
        assertEquals(listOf(entries[1], entries[2]), scene!!.entries)
        assertEquals(listOf(entries[0], entries[1]), scene.previousEntries)
    }

    @Test
    fun `连续多个详情只渲染最后一个（中间的旧详情由返回栈保留）`() {
        val (entries, scene) = calculate(
            Screen.Home, Screen.Settings, Screen.CycleParameters, Screen.Reminders
        )
        assertNotNull(scene)
        assertEquals(listOf(entries[1], entries[3]), scene!!.entries)
    }

    @Test
    fun `列表栏与详情之间插入其他页面时不接管（整页单栏展示）`() {
        // 关于 → 开发者选项：开发者选项不属于本组，整页推入
        assertNull(
            calculate(Screen.Home, Screen.Settings, Screen.About, Screen.DeveloperOptions).second
        )
    }

    @Test
    fun `详情栏之下没有列表栏时不接管`() {
        // 异常路径（没有设置根页打底）保守落回单栏
        assertNull(calculate(Screen.Home, Screen.Calendar, Screen.Reminders).second)
    }

    @Test
    fun `非设置页在栈顶时不接管`() {
        assertNull(calculate(Screen.Home).second)
        assertNull(calculate(Screen.Home, Screen.Calendar).second)
        assertNull(calculate(Screen.Home, Screen.Settings, Screen.History).second)
    }
}
