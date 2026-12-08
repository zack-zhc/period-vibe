package com.example.periodvibe.ui

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 宽屏 list/detail：进入历史页默认选中最近一次经期（右侧不停在占位）；
 * 从详情栏返回列表后回到占位，且不会被自动选中重新弹开。
 */
@HiltAndroidTest
class HistoryAutoSelectTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        // 三次经期用不同经量区分：最近一次（today-60）是"量多"，被自动选中的行应带"量多"
        seedCompletedCycle(
            entryPoint,
            start = today.minusDays(120),
            end = today.minusDays(116),
            flowLevel = "LIGHT"
        )
        seedCompletedCycle(
            entryPoint,
            start = today.minusDays(90),
            end = today.minusDays(86),
            flowLevel = "MEDIUM"
        )
        seedCompletedCycle(
            entryPoint,
            start = today.minusDays(60),
            end = today.minusDays(56),
            flowLevel = "HEAVY"
        )
    }

    @Test
    fun wideHistoryAutoSelectsMostRecentCycle() {
        assumeTrue(
            "只有宽屏双栏才默认选中最近经期",
            isListDetailWindow(composeRule.activity)
        )
        openHistory()

        // 右侧详情栏直接显示详情，而不是"尚未选择经期"占位
        composeRule.waitForText("每日记录")
        // 被自动选中的是最近一次（量多）那一行；导航栏的选中 tab 也会带 selected，故用行文案过滤
        composeRule.waitUntil(UI_TIMEOUT) {
            composeRule.onAllNodes(hasText("量多", substring = true) and isSelected())
                .fetchSemanticsNodes().size == 1
        }
        assertFalse(composeRule.existsText("尚未选择经期"))

        // 从详情栏返回列表：回到占位，且不会被自动选中重新弹开
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForText("尚未选择经期")
        composeRule.waitForIdle()
        assertFalse(composeRule.existsText("每日记录"))
    }

    private fun openHistory() {
        composeRule.waitForText("首页")
        composeRule.clickText("日历")
        composeRule.waitForContentDescription("今天")
        composeRule.clickContentDescription("更多")
        composeRule.waitForText("历史记录")
        composeRule.clickText("历史记录")
        composeRule.waitForText("历史记录")
    }
}
