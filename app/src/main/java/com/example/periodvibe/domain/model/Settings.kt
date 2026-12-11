package com.example.periodvibe.domain.model

import java.time.LocalTime

data class Settings(
    val autoCalculateCycle: Boolean = true,
    val cycleLengthDefault: Int = 28,
    val periodLengthDefault: Int = 5,
    val cycleLengthRange: IntRange = 21..35,
    val periodLengthRange: IntRange = 3..7,
    val lutealPhaseDefault: Int = 14,
    val notificationEnabled: Boolean = true,
    val notificationDaysBefore: Int = 3,
    val notificationTime: LocalTime = LocalTime.of(9, 0),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val liquidLensEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val appLockDelayMinutes: Int = 0,
    val appLockBiometricEnabled: Boolean = false,
    val privacyModeEnabled: Boolean = false,
    val language: String = "system",
    val onboardingVersion: Int = 0,
    val periodNotificationEnabled: Boolean = true,
    val ovulationNotificationEnabled: Boolean = true,
    val ovulationNotificationDaysBefore: Int = 1,
    val padChangeNotificationEnabled: Boolean = false,
    val missedLogNotificationEnabled: Boolean = false,
    val periodEndNotificationEnabled: Boolean = false,
    val periodDueNotificationEnabled: Boolean = false,
    val fertileStartNotificationEnabled: Boolean = false
) {
    enum class ThemeMode {
        LIGHT, DARK, SYSTEM
    }

    fun updateNotificationSettings(
        enabled: Boolean,
        daysBefore: Int,
        time: LocalTime
    ): Settings {
        return copy(
            notificationEnabled = enabled,
            notificationDaysBefore = daysBefore,
            notificationTime = time
        )
    }

    fun updateCycleParameters(
        cycleLength: Int,
        periodLength: Int
    ): Settings {
        return copy(
            cycleLengthDefault = cycleLength,
            periodLengthDefault = periodLength
        )
    }
}
