package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Test

@HiltAndroidTest
class HomeEmptyCanvasTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    @Test
    fun emptyCanvasShowsQuietStoryAndStartAction() {
        composeRule.waitForText("还没有记录")
        composeRule.waitForText("记录今天，周期会从这里慢慢长出来。")
        composeRule.waitForText("开始记录")
        assertFalse(composeRule.existsText("你的记录柱"))
    }
}
