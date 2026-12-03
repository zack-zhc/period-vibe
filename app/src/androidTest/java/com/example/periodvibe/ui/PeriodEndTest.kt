package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class PeriodEndTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedActiveCycle(entryPoint, startDate = today.minusDays(2))
    }

    @Test
    fun endPeriodFillsMissingDaysAndCompletesCycle() {
        composeRule.waitForText("首页")
        composeRule.clickContentDescription("更多选项")
        composeRule.waitForText("结束本次经期")
        composeRule.clickText("结束本次经期")

        composeRule.waitForText("经期结束")
        composeRule.clickText("结束经期")

        composeRule.waitUntil(UI_TIMEOUT) {
            runBlocking { cycleDao.getActiveCycle() == null }
        }

        val cycles = runBlocking { cycleDao.getAllCycles().first() }
        assertEquals(1, cycles.size)
        assertEquals(today, cycles.first().endDate)
        assertTrue(cycles.first().isCompleted)
        assertNull(runBlocking { cycleDao.getActiveCycle() })

        val records = runBlocking { recordDao.getAllDailyRecords().first() }
        assertEquals(3, records.size)
        assertTrue(records.all { it.isPeriod })
        assertEquals(3, cycles.first().periodLength)
    }
}
