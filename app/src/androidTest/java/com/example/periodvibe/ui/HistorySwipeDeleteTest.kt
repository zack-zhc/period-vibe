package com.example.periodvibe.ui

import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Test

@HiltAndroidTest
class HistorySwipeDeleteTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedActiveCycle(entryPoint)
    }

    @Test
    fun swipeLeftOnRecordAndDelete() {
        composeRule.waitForText("编辑今日记录")
        composeRule.clickText("日历")
        composeRule.waitForContentDescription("今天")

        composeRule.clickContentDescription("更多")
        composeRule.waitForText("历史记录")
        composeRule.clickText("历史记录")
        composeRule.waitForText("历史记录")

        composeRule.waitForTextContains("经期 1 天")
        composeRule.clickTextContains("经期 1 天")

        composeRule.waitForText("每日记录")
        composeRule.waitForText("量中等")

        val row = composeRule.onAllNodes(hasText("量中等") and hasClickAction()).onFirst()
        var swiped = false
        for (attempt in 0 until 3) {
            row.performTouchInput {
                swipe(
                    start = Offset(width * 0.9f, height / 2f),
                    end = Offset(width * 0.05f, height / 2f),
                    durationMillis = 300
                )
            }
            composeRule.waitForIdle()
            val revealed = composeRule.existsContentDescription("删除")
            val dismissed = composeRule.existsText("删除记录")
            Log.d("UiTest", "swipe attempt=$attempt revealed=$revealed dialog=$dismissed")
            if (revealed || dismissed) {
                swiped = true
                break
            }
        }
        check(swiped) { "滑动手势没有露出删除动作" }

        if (!composeRule.existsText("删除记录")) {
            composeRule.waitForContentDescription("删除")
            composeRule.clickContentDescription("删除")
            composeRule.waitForText("删除记录")
        }

        composeRule.onAllNodes(hasText("删除") and hasClickAction()).onLast().performClick()

        composeRule.waitForText("0 条记录")
        assertNull(runBlocking { recordDao.getDailyRecordByDate(today) })
    }
}
