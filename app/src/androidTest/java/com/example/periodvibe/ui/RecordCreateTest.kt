package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class RecordCreateTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    @Test
    fun startRecordingPersistsCycleAndRecord() {
        composeRule.waitForText("开始记录")
        composeRule.clickText("开始记录")
        composeRule.waitForText("开始经期")
        composeRule.clickText("中等")
        composeRule.clickText("保存记录")
        composeRule.waitForText("编辑今日记录")

        val cycle = runBlocking { cycleDao.getActiveCycle() }
        assertNotNull("应创建进行中的经期", cycle)

        val record = runBlocking { recordDao.getDailyRecordByDate(today) }
        assertNotNull(record)
        assertTrue(record!!.isPeriod)
        assertEquals("MEDIUM", record.flowLevel)
    }
}
