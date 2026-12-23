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
    fun emptyStatisticsShowsInsightArtworkWithQuietStatusAndAction() {
        openEmptyStatistics()

        composeRule.waitForText("记录满两次经期后，这里会展示周期长度趋势")
        composeRule.waitForText("开始记录")

        assertFalse("旧趋势卡不应再出现在空态", composeRule.existsText("周期长度趋势"))
        assertFalse("旧周期计数不应再出现在空态", composeRule.existsText("0 个完整周期"))
        assertFalse("原营销式大标题不应再出现", composeRule.existsTextContains("先记一次，"))
        assertFalse("原营销式大标题不应再出现", composeRule.existsTextContains("让这条线开始生长。"))
        assertFalse("旧空态标题不应再出现", composeRule.existsText("暂无统计数据"))
    }

    @Test
    fun emptyStatisticsRecordCtaOpensRecordSheet() {
        openEmptyStatistics()

        composeRule.clickText("开始记录")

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
