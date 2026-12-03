package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class CalendarHistoryTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedCompletedCycles(entryPoint, listOf(today.minusDays(60), today.minusDays(30)))
    }

    @Test
    fun calendarOpensHistoryList() {
        composeRule.waitForText("首页")
        composeRule.clickText("日历")
        composeRule.waitForContentDescription("今天")

        composeRule.clickContentDescription("更多")
        composeRule.waitForText("历史记录")
        composeRule.clickText("历史记录")

        composeRule.waitForText("历史记录")
    }
}
