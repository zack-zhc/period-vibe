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

        composeRule.waitForText("暂无统计数据")
        composeRule.waitForTextContains("记录满两次经期后")
        composeRule.waitForText("记录今日状态")
    }
}
