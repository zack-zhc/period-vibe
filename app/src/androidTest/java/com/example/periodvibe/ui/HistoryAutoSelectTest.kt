package com.example.periodvibe.ui

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test

@HiltAndroidTest
class HistoryAutoSelectTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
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

        composeRule.waitForText("每日记录")
        composeRule.waitUntil(UI_TIMEOUT) {
            composeRule.onAllNodes(hasText("量多", substring = true) and isSelected())
                .fetchSemanticsNodes().size == 1
        }
        assertFalse(composeRule.existsText("尚未选择经期"))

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
