package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Test

@HiltAndroidTest
class HomeRecordCanvasTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        seedActiveCycle(
            entryPoint = entryPoint,
            symptoms = "FATIGUE,CRAMPS",
            mood = "CALM"
        )
    }

    @Test
    fun chartCanvasKeepsGuideAndSinglePrimaryActionWithoutRecordReadout() {
        composeRule.waitForText("阶段指南")
        composeRule.waitForText("编辑今日记录")

        assertFalse(composeRule.existsText("当日记录"))
        assertFalse(composeRule.existsText("中等"))
        assertFalse(composeRule.existsText("痉挛、疲劳"))
        assertFalse(composeRule.existsText("平静"))
        assertFalse(composeRule.existsText("当日贴士"))
        assertFalse(composeRule.existsText("当前阶段"))
    }

    @Test
    fun phaseGuideOpensFromTheRecordCanvas() {
        composeRule.waitForText("阶段指南")
        composeRule.clickText("阶段指南")

        composeRule.waitForText("本阶段贴士")
    }
}
