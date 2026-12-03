package com.example.periodvibe.ui

import com.example.periodvibe.test.TestEntryPoint
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

@HiltAndroidTest
class OnboardingFlowTest : HiltUiTestBase() {

    override fun seed(entryPoint: TestEntryPoint) = Unit

    @Test
    fun onboardingAndInitialSetupLeadToHome() {
        composeRule.waitForText("跳过")
        composeRule.clickText("跳过")
        composeRule.waitForText("完成")
        composeRule.clickText("完成")
        composeRule.waitForText("开始记录")

        val settings = runBlocking { settingsDao.getSettingsSync() }
        assertEquals(1, settings?.onboardingVersion)
    }
}
