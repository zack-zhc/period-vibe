package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class PeriodBackfillTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedCompletedCycle(entryPoint, start = today.minusDays(90), end = today.minusDays(86))
    }

    @Test
    fun backfillPeriodCreatesCompletedCycleWithEveryDay() {
        composeRule.waitForText("首页")
        composeRule.clickText("日历")
        composeRule.waitForContentDescription("今天")
        composeRule.clickContentDescription("更多")
        composeRule.waitForText("历史记录")
        composeRule.clickText("历史记录")
        composeRule.waitForText("历史记录")

        composeRule.clickContentDescription("补记经期")
        composeRule.waitForText("补记经期")
        composeRule.clickText("补记")

        // 补记分多次写库（先插周期、再补每日记录）：只等周期数会撞上中间态，
        // 必须等新周期的 5 条经期日记录一起落库再断言
        composeRule.waitUntil(UI_TIMEOUT) {
            runBlocking {
                val created = cycleDao.getAllCycles().first()
                    .firstOrNull { it.startDate == today.minusDays(30) } ?: return@runBlocking false
                recordDao.getAllDailyRecords().first().count { it.cycleId == created.id } == 5
            }
        }

        val created = runBlocking { cycleDao.getAllCycles().first().first { it.startDate == today.minusDays(30) } }
        assertEquals(today.minusDays(26), created.endDate)
        assertTrue(created.isCompleted)
        assertEquals(5, created.periodLength)

        val records = runBlocking {
            recordDao.getAllDailyRecords().first().filter { it.cycleId == created.id }
        }
        assertEquals(5, records.size)
        assertTrue(records.all { it.isPeriod })
    }
}
