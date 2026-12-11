package com.example.periodvibe.utils

object AppLockGuard {

    @Volatile
    var isSystemPickerActive: Boolean = false

    @Volatile
    var isUnlocked: Boolean = false

    @Volatile
    var lastUnlockedAt: Long = 0L

    fun shouldLockOnStop(
        isUnlocked: Boolean,
        appLockEnabled: Boolean,
        isChangingConfigurations: Boolean = false
    ): Boolean {
        return isUnlocked && appLockEnabled && !isSystemPickerActive && !isChangingConfigurations
    }

    fun shouldPromptBiometric(
        biometricEnabled: Boolean,
        biometricAvailable: Boolean,
        hasPin: Boolean,
        lockoutActive: Boolean
    ): Boolean {
        return biometricEnabled && biometricAvailable && hasPin && !lockoutActive
    }
}
