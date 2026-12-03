package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class HomeCtaTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedActiveCycle(entryPoint)
    }

    @Test
    fun editTodayCtaOpensRecordSheet() {
        composeRule.waitForText("编辑今日记录")
        composeRule.clickText("编辑今日记录")
        composeRule.waitForText("保存记录")
        composeRule.waitForText("编辑记录")
    }
}
