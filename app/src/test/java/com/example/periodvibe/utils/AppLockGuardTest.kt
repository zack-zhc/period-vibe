package com.example.periodvibe.utils

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppLockGuardTest {

    @Before
    fun setUp() {
        AppLockGuard.isSystemPickerActive = false
    }

    @After
    fun tearDown() {
        AppLockGuard.isSystemPickerActive = false
    }

    @Test
    fun `locks when unlocked and app lock enabled and no picker`() {
        assertTrue(AppLockGuard.shouldLockOnStop(isUnlocked = true, appLockEnabled = true))
    }

    @Test
    fun `does not lock when system picker is active`() {
        AppLockGuard.isSystemPickerActive = true

        assertFalse(AppLockGuard.shouldLockOnStop(isUnlocked = true, appLockEnabled = true))
    }

    @Test
    fun `does not lock when app lock disabled`() {
        assertFalse(AppLockGuard.shouldLockOnStop(isUnlocked = true, appLockEnabled = false))
    }

    @Test
    fun `does not lock when already locked`() {
        assertFalse(AppLockGuard.shouldLockOnStop(isUnlocked = false, appLockEnabled = true))
    }

    @Test
    fun `does not lock when picker active and app lock disabled`() {
        AppLockGuard.isSystemPickerActive = true

        assertFalse(AppLockGuard.shouldLockOnStop(isUnlocked = true, appLockEnabled = false))
    }

    @Test
    fun `locks again after picker flag is cleared`() {
        AppLockGuard.isSystemPickerActive = true
        assertFalse(AppLockGuard.shouldLockOnStop(isUnlocked = true, appLockEnabled = true))

        AppLockGuard.isSystemPickerActive = false

        assertTrue(AppLockGuard.shouldLockOnStop(isUnlocked = true, appLockEnabled = true))
    }

    @Test
    fun `does not lock while activity is being recreated for configuration change`() {
        // 横竖屏 / 折叠展开 / 深浅色切换：Activity 会先 ON_STOP 再重建，
        // 这一趟不能当作切后台锁定，否则重建后要重新验证 PIN
        assertFalse(
            AppLockGuard.shouldLockOnStop(
                isUnlocked = true,
                appLockEnabled = true,
                isChangingConfigurations = true
            )
        )
    }

    @Test
    fun `locks when app really goes background after rebuild`() {
        // 重建结束（isChangingConfigurations=false）后正常切后台仍要锁定
        assertTrue(
            AppLockGuard.shouldLockOnStop(
                isUnlocked = true,
                appLockEnabled = true,
                isChangingConfigurations = false
            )
        )
    }

    @Test
    fun `prompts biometric when all conditions met`() {
        assertTrue(
            AppLockGuard.shouldPromptBiometric(
                biometricEnabled = true,
                biometricAvailable = true,
                hasPin = true,
                lockoutActive = false
            )
        )
    }

    @Test
    fun `does not prompt biometric when setting off`() {
        assertFalse(
            AppLockGuard.shouldPromptBiometric(
                biometricEnabled = false,
                biometricAvailable = true,
                hasPin = true,
                lockoutActive = false
            )
        )
    }

    @Test
    fun `does not prompt biometric when device unsupported`() {
        assertFalse(
            AppLockGuard.shouldPromptBiometric(
                biometricEnabled = true,
                biometricAvailable = false,
                hasPin = true,
                lockoutActive = false
            )
        )
    }

    @Test
    fun `does not prompt biometric when no pin`() {
        assertFalse(
            AppLockGuard.shouldPromptBiometric(
                biometricEnabled = true,
                biometricAvailable = true,
                hasPin = false,
                lockoutActive = false
            )
        )
    }

    @Test
    fun `does not auto prompt during lockout`() {
        assertFalse(
            AppLockGuard.shouldPromptBiometric(
                biometricEnabled = true,
                biometricAvailable = true,
                hasPin = true,
                lockoutActive = true
            )
        )
    }
}
