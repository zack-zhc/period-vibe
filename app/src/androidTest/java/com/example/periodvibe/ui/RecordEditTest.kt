package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class RecordEditTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedActiveCycle(entryPoint)
    }

    @Test
    fun editRecordAddsSymptomsAndMood() {
        composeRule.waitForText("编辑今日记录")
        composeRule.clickText("编辑今日记录")
        composeRule.waitForText("保存记录")

        composeRule.clickText("痉挛")
        composeRule.clickText("开心")
        composeRule.clickText("保存记录")
        composeRule.waitForText("痉挛")
        composeRule.waitForText("开心")

        val record = runBlocking { recordDao.getDailyRecordByDate(today) }
        assertTrue("symptoms=${record?.symptoms}", record?.symptoms.orEmpty().contains("CRAMPS"))
        assertEquals("HAPPY", record?.mood)
    }
}
