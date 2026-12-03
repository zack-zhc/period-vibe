package com.example.periodvibe.ui

import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

@HiltAndroidTest
class StatisticsDataTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
        val base = today.minusDays(240)
        val starts = listOf(
            base,
            base.plusDays(26),
            base.plusDays(56),
            base.plusDays(90),
            base.plusDays(112)
        )
        seedCompletedCycle(
            entryPoint,
            start = starts[0],
            end = starts[0].plusDays(4),
            symptoms = "CRAMPS",
            mood = "HAPPY"
        )
        seedCompletedCycle(
            entryPoint,
            start = starts[1],
            end = starts[1].plusDays(4),
            symptoms = "CRAMPS",
            mood = "HAPPY"
        )
        seedCompletedCycle(entryPoint, start = starts[2], end = starts[2].plusDays(4))
        seedCompletedCycle(entryPoint, start = starts[3], end = starts[3].plusDays(4))
        seedCompletedCycle(
            entryPoint,
            start = starts[4],
            end = starts[4].plusDays(4),
            cycleLength = 28
        )
    }

    @Test
    fun statisticsScreenShowsTrendMetricsSymptomsAndMoods() {
        composeRule.waitForText("首页")
        composeRule.clickText("分析")

        composeRule.waitForText("周期长度趋势")
        composeRule.waitForText("关键指标")
        composeRule.waitForText("周期规律性")
        composeRule.waitForText("周期区间")
        composeRule.waitForText("28")
        composeRule.waitForText("规律")

        repeat(3) {
            composeRule.onRoot().performTouchInput { swipeUp() }
            composeRule.waitForIdle()
        }

        composeRule.waitForTextContains("症状统计")
        composeRule.waitForTextContains("情绪分布")
        composeRule.waitForTextContains("痉挛")
        composeRule.waitForTextContains("开心")
    }
}
