package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class HistoryEmptyTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    @Test
    fun emptyHistoryShowsStateLabelAndRecordEntry() {
        composeRule.waitForText("首页")
        composeRule.clickText("日历")
        composeRule.waitForContentDescription("今天")

        composeRule.clickContentDescription("更多")
        composeRule.waitForText("历史记录")
        composeRule.clickText("历史记录")

        composeRule.waitForText("还没有经期记录")
        composeRule.waitForTextContains("从今天起")
        composeRule.waitForText("记录今日状态")
    }
}
