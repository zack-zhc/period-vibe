package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class StatisticsEmptyTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    @Test
    fun emptyStatisticsShowsGuidanceAndRecordEntry() {
        composeRule.waitForText("首页")
        composeRule.clickText("分析")

        composeRule.waitForTextContains("先记一次")
        composeRule.waitForTextContains("让这条线开始生长")
        composeRule.waitForText("还没有周期数据")
        composeRule.waitForText("周期长度趋势")
        composeRule.waitForTextContains("个完整周期")
        composeRule.waitForText("记录今日状态")
    }
}
