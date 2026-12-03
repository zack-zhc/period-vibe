package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

@HiltAndroidTest
class AppLockPinTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    @Test
    fun setPinEnablesAppLock() {
        composeRule.waitForText("开始记录")
        composeRule.clickContentDescription("更多")
        composeRule.waitForText("设置")
        composeRule.clickText("设置")

        composeRule.waitForText("隐私设置")
        composeRule.clickText("隐私设置")

        composeRule.waitForText("应用锁")
        composeRule.clickText("应用锁")

        composeRule.waitForText("设置 PIN 码")
        listOf("1", "2", "3", "4").forEach(composeRule::clickText)
        composeRule.waitForText("确认 PIN 码")
        listOf("1", "2", "3", "4").forEach(composeRule::clickText)

        var enabled = false
        composeRule.waitUntil(UI_TIMEOUT) {
            enabled = runBlocking { settingsDao.getSettingsSync()?.appLockEnabled == true }
            enabled
        }
        assertTrue("应用锁应已开启", enabled)
        assertTrue("PIN 应已保存", runBlocking { securityRepository.hasPin() })
    }
}
