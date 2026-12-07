package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * 历史页场景化空态的语义回归：
 * 状态标签 / 大标题 / 骨架节点 / 两个入口 / 旧文案移除 / 空态 → 有数据切换。
 */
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
    fun emptyHistoryShowsSceneLabelHeadlineAndSkeleton() {
        openEmptyHistory()

        // 状态标签 → 大标题（两行渲染在同一个 Text 里）
        composeRule.waitForTextContains("从今天起，")
        composeRule.waitForTextContains("每一次都算数。")
        // 记账骨架：今天 / 第 1 天 / 下一次经期 / 周期长度
        composeRule.waitForTextContains("今天 · ")
        composeRule.waitForText("第一条记录从现在开始")
        composeRule.waitForText("第 1 天")
        composeRule.waitForText("下一次经期")
        composeRule.waitForText("记录后自动预测日期")
        composeRule.waitForText("周期长度")
        composeRule.waitForText("满两次记录后自动累计")
        // 主次入口
        composeRule.waitForText("记录今日状态")
        composeRule.waitForText("补记过去的经期")

        // 旧空态文案不应再出现
        assertFalse("旧空态标题不应再出现", composeRule.existsText("暂无记录"))
        assertFalse("旧空态说明不应再出现", composeRule.existsTextContains("记录您的第一次经期"))
    }

    @Test
    fun emptyHistoryRecordCtaOpensRecordSheet() {
        openEmptyHistory()

        composeRule.clickText("记录今日状态")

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
