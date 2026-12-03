package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

@HiltAndroidTest
class SettingsPrivacyTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    @Test
    fun privacyModeTogglePersists() {
        composeRule.waitForText("开始记录")
        composeRule.clickContentDescription("更多")
        composeRule.waitForText("设置")
        composeRule.clickText("设置")
        composeRule.waitForText("隐私设置")
        composeRule.clickText("隐私设置")
        composeRule.waitForText("隐私模式")
        composeRule.clickText("隐私模式")

        var enabled = false
        composeRule.waitUntil(UI_TIMEOUT) {
            enabled = runBlocking { settingsDao.getSettingsSync()?.privacyModeEnabled == true }
            enabled
        }
        assertEquals(true, enabled)
    }
}
