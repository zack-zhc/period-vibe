package com.example.periodvibe.ui

import android.os.Build
import android.provider.Settings
import androidx.navigationevent.NavigationEvent
import androidx.test.platform.app.InstrumentationRegistry
import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.FileInputStream

/**
 * 返回行为回归（行为层，不断言像素）：
 * - 页面返回按钮 / 系统返回键：走普通返回，能正确回到首页；
 * - 预测性返回手势：右边缘 / 左边缘滑动提交后回到首页，手势取消则留在原页。
 *
 * 手势用 `input motionevent` 注入（与手工验证相同的路径，系统手势导航会先接管指针），
 * 因此需要 API 34+ 且开启手势导航的专用模拟器；不满足时整类跳过。
 */
@HiltAndroidTest
class PredictiveBackGestureTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    // ---------------- 普通返回（任何设备可跑） ----------------

    @Test
    fun settingsBackButtonReturnsHome() {
        // 分栏机位：设置根页是列表栏、不出顶栏返回钮（返回语义交给详情栏与系统返回），
        // 这条单栏用例直接跳过；返回键路径由 systemBackReturnsHome 覆盖。
        assumeTrue("分栏机位不显示设置根页的顶栏返回钮", !isListDetailWindow(composeRule.activity))
        openSettings()

        composeRule.clickContentDescription("返回")

        composeRule.waitForText(HOME_EMPTY_CTA)
    }

    @Test
    fun systemBackReturnsHome() {
        openSettings()

        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.waitForText(HOME_EMPTY_CTA)
    }

    // ---------------- 预测性返回手势（API 34+ 手势导航） ----------------

    @Test
    fun leftEdgePredictiveSwipeBackReturnsHome() {
        assumePredictiveBackEnvironment()
        openSettings()

        dragBackFrom(edge = NavigationEvent.EDGE_LEFT, commit = true)

        composeRule.waitForText(HOME_EMPTY_CTA)
    }

    @Test
    fun rightEdgePredictiveSwipeBackReturnsHome() {
        assumePredictiveBackEnvironment()
        openSettings()

        dragBackFrom(edge = NavigationEvent.EDGE_RIGHT, commit = true)

        composeRule.waitForText(HOME_EMPTY_CTA)
    }

    @Test
    fun rightEdgePredictiveSwipeCancelledKeepsSettings() {
        assumePredictiveBackEnvironment()
        openSettings()

        dragBackFrom(edge = NavigationEvent.EDGE_RIGHT, commit = false)

        composeRule.waitForText(SETTINGS_SUBTITLE)
        assertFalse("取消手势后不应离开设置页", composeRule.existsText(HOME_EMPTY_CTA))
    }

    // ---------------- helpers ----------------

    private fun openSettings() {
        composeRule.waitForText("首页")
        composeRule.clickContentDescription("更多")
        composeRule.waitForText("设置")
        composeRule.clickText("设置")
        composeRule.waitForText(SETTINGS_SUBTITLE)
    }

    private fun assumePredictiveBackEnvironment() {
        assumeTrue("预测性返回进度回调需要 API 34+", Build.VERSION.SDK_INT >= 34)
        val navigationMode = Settings.Secure.getInt(
            InstrumentationRegistry.getInstrumentation().targetContext.contentResolver,
            "navigation_mode",
            -1
        )
        assumeTrue("需要手势导航（当前 navigation_mode=$navigationMode）", navigationMode == 2)
    }

    /**
     * 从屏幕边缘向内拖动；[commit] 为 true 时拖过阈值后松手提交，否则拖回边缘再松手取消。
     */
    private fun dragBackFrom(edge: Int, commit: Boolean) {
        val bounds = composeRule.activity.windowManager.currentWindowMetrics.bounds
        val width = bounds.width()
        val height = bounds.height()
        val y = height / 2
        val fromRight = edge == NavigationEvent.EDGE_RIGHT
        val startX = if (fromRight) width - EDGE_START_INSET_PX else EDGE_START_INSET_PX
        val travel = (width * if (commit) COMMIT_TRAVEL_FRACTION else CANCEL_TRAVEL_FRACTION).toInt()
        val endX = if (fromRight) startX - travel else startX + travel
        val settleMs = 70L

        try {
            touch("DOWN", startX, y)
            Thread.sleep(140)
            for (step in 1..SWIPE_STEPS) {
                touch("MOVE", startX + (endX - startX) * step / SWIPE_STEPS, y)
                Thread.sleep(settleMs)
            }
            Thread.sleep(160)
            if (!commit) {
                // 慢慢拖回起始边缘，系统会把这次手势判为取消
                for (step in 1..CANCEL_STEPS) {
                    touch("MOVE", endX + (startX - endX) * step / CANCEL_STEPS, y)
                    Thread.sleep(60)
                }
            }
            touch("UP", if (commit) endX else startX, y)
            Thread.sleep(250)
        } finally {
            // 兜底：断言失败也不要让模拟器残留一个按下的手指
            runCatching { touch("CANCEL", startX, y) }
        }
    }

    private fun touch(action: String, x: Int, y: Int) {
        shell("input touchscreen motionevent $action $x $y")
    }

    private fun shell(command: String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand(command)
            .use { descriptor -> FileInputStream(descriptor.fileDescriptor).use { it.readBytes() } }
    }

    private companion object {
        const val HOME_EMPTY_CTA = "开始记录"
        const val SETTINGS_SUBTITLE = "你的节奏，你来定义"
        const val EDGE_START_INSET_PX = 8
        const val SWIPE_STEPS = 10
        const val CANCEL_STEPS = 4
        const val COMMIT_TRAVEL_FRACTION = 0.55f
        const val CANCEL_TRAVEL_FRACTION = 0.10f
    }
}
