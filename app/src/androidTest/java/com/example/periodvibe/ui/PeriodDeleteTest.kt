package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class PeriodDeleteTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedCompletedCycle(entryPoint, start = today.minusDays(40), end = today.minusDays(36))
    }

    @Test
    fun deletePeriodCascadesRecordsAndEmptiesHistory() {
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
        composeRule.waitForText("删除这次经期")
        composeRule.clickText("删除这次经期")

        composeRule.waitForText("删除经期记录")
        composeRule.clickText("删除")

        composeRule.waitUntil(UI_TIMEOUT) {
            runBlocking { cycleDao.getAllCycles().first().isEmpty() }
        }

        assertTrue(runBlocking { cycleDao.getAllCycles().first().isEmpty() })
        assertTrue(runBlocking { recordDao.getAllDailyRecords().first().isEmpty() })
    }
}
