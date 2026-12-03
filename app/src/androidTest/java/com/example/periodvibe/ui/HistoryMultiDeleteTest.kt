package com.example.periodvibe.ui

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

@HiltAndroidTest
class HistoryMultiDeleteTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedCompletedCycles(
            entryPoint,
            listOf(today.minusDays(120), today.minusDays(90), today.minusDays(60))
        )
    }

    @Test
    fun selectTwoCyclesAndDeleteThemInOneBatch() {
        composeRule.waitForText("首页")
        composeRule.clickText("日历")
        composeRule.waitForContentDescription("今天")
        composeRule.clickContentDescription("更多")
        composeRule.waitForText("历史记录")
        composeRule.clickText("历史记录")
        composeRule.waitForText("历史记录")

        composeRule.clickContentDescription("选择")
        composeRule.waitForTextContains("已选择")

        val rows = composeRule.onAllNodes(hasText("经期", substring = true) and hasClickAction())
        rows.onFirst().performClick()
        composeRule.waitForTextContains("已选择 1 个")
        rows.onLast().performClick()
        composeRule.waitForTextContains("已选择 2 个")

        composeRule.clickContentDescription("删除")
        composeRule.waitForTextContains("确定要删除选中的 2 次经期")
        composeRule.onAllNodes(hasText("删除") and hasClickAction()).onLast().performClick()

        composeRule.waitUntil(UI_TIMEOUT) {
            runBlocking { cycleDao.getAllCycles().first().size == 1 }
        }

        assertEquals(1, runBlocking { cycleDao.getAllCycles().first().size })
        assertEquals(5, runBlocking { recordDao.getAllDailyRecords().first().size })
    }
}
