package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Test

@HiltAndroidTest
class HistoryEmptyTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    private fun openEmptyHistory() {
        composeRule.waitForText("首页")
        composeRule.clickText("日历")
        composeRule.waitForContentDescription("今天")

        composeRule.clickContentDescription("更多")
        composeRule.waitForText("历史记录")
        composeRule.clickText("历史记录")

        composeRule.waitForText("还没有经期记录")
    }

    @Test
    fun emptyHistoryShowsRecordStackArtworkWithQuietTitleAndAction() {
        openEmptyHistory()

        composeRule.waitForText("开始记录")
        composeRule.waitForText("补记过去的经期")

        assertFalse("旧账本内容不应再出现在空态", composeRule.existsText("第一条记录从现在开始"))
        assertFalse("旧账本内容不应再出现在空态", composeRule.existsText("记录后自动预测日期"))
        assertFalse("旧账本内容不应再出现在空态", composeRule.existsText("满两次记录后自动累计"))
        assertFalse("原营销式大标题不应再出现", composeRule.existsTextContains("从今天起，"))
        assertFalse("旧空态标题不应再出现", composeRule.existsText("暂无记录"))
        assertFalse("旧空态说明不应再出现", composeRule.existsTextContains("记录您的第一次经期"))
    }

    @Test
    fun emptyHistoryRecordCtaOpensRecordSheet() {
        openEmptyHistory()

        composeRule.clickText("开始记录")

        composeRule.waitForText("保存记录")
    }

    @Test
    fun emptyHistoryBackfillActionOpensBackfillDialog() {
        openEmptyHistory()

        composeRule.clickText("补记过去的经期")

        composeRule.waitForText("补记经期")
        composeRule.waitForTextContains("补记一次已经结束的经期")
    }

    @Test
    fun emptyHistoryTransitionsToListWhenDataArrives() {
        openEmptyHistory()

        insertCompletedCycleNow()

        composeRule.waitUntil(UI_TIMEOUT) { !composeRule.existsText("还没有经期记录") }
        composeRule.waitForText("平均周期")
    }
}
