package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

@HiltAndroidTest
class PeriodEditDatesTest : HiltUiTestBase() {

    private val start = today.minusDays(40)
    private val end = start.plusDays(4)

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedCompletedCycle(entryPoint, start = start, end = end)
    }

    @Test
    fun editPeriodDatesDialogSavesAndKeepsDataConsistent() {
        composeRule.waitForText("首页")
        composeRule.clickText("日历")
        composeRule.waitForContentDescription("今天")
        composeRule.clickContentDescription("更多")
        composeRule.waitForText("历史记录")
        composeRule.clickText("历史记录")
        composeRule.waitForText("历史记录")

        composeRule.waitForTextContains("经期 5 天")
        composeRule.clickTextContains("经期 5 天")
        composeRule.waitForText("每日记录")

        composeRule.clickContentDescription("经期操作")
        composeRule.waitForText("调整起止日")
        composeRule.clickText("调整起止日")

        composeRule.waitForText("调整经期起止日")
        composeRule.clickText("保存")

        composeRule.waitUntil(UI_TIMEOUT) {
            runBlocking { cycleDao.getCycleById(1L)?.periodLength == 5 }
        }

        val cycle = runBlocking { cycleDao.getCycleById(1L) }
        assertEquals(start, cycle?.startDate)
        assertEquals(end, cycle?.endDate)
        assertEquals(5, cycle?.periodLength)
        val records = runBlocking { recordDao.getAllDailyRecords().first() }
        assertEquals(5, records.size)
    }
}
