package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Test

@HiltAndroidTest
class StatisticsEmptyTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    private fun openEmptyStatistics() {
        composeRule.waitForText("首页")
        composeRule.clickText("分析")
        composeRule.waitForText("还没有周期数据")
    }

    @Test
    fun emptyStatisticsShowsSceneLabelHeadlineAndTrendSkeleton() {
        openEmptyStatistics()

        composeRule.waitForTextContains("先记一次，")
        composeRule.waitForTextContains("让这条线开始生长。")
        composeRule.waitForText("周期长度趋势")
        composeRule.waitForText("今天")
        composeRule.waitForText("满 1 个周期")
        composeRule.waitForText("满 3 个周期")
        composeRule.waitForText("0 个完整周期")
        composeRule.waitForText("记录今日状态")

        assertFalse("旧空态标题不应再出现", composeRule.existsText("暂无统计数据"))
    }

    @Test
    fun emptyStatisticsRecordCtaOpensRecordSheet() {
        openEmptyStatistics()

        composeRule.clickText("记录今日状态")

        composeRule.waitForText("保存记录")
    }

    @Test
    fun emptyStatisticsTransitionsToDataWhenCycleArrives() {
        openEmptyStatistics()

        insertCompletedCycleNow()

        composeRule.waitUntil(UI_TIMEOUT) { !composeRule.existsText("还没有周期数据") }
        composeRule.waitForText("周期规律性")
        composeRule.waitForText("数据不足")
    }
}
