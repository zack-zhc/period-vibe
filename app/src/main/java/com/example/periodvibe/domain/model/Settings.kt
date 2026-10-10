package com.example.periodvibe.domain.model

import java.time.LocalTime

data class Settings(
    val autoCalculateCycle: Boolean = true,
    val cycleLengthDefault: Int = 28,
    val periodLengthDefault: Int = 5,
    val cycleLengthRange: IntRange = 21..35,
    val periodLengthRange: IntRange = 3..7,
    // 黄体期天数（排卵到下次经期的间隔，取决定排卵日/易孕窗口的推导基准）
    val lutealPhaseDefault: Int = 14,
    val notificationEnabled: Boolean = true,
    val notificationDaysBefore: Int = 3,
    val notificationTime: LocalTime = LocalTime.of(9, 0),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    // 玻璃效果：普通（regular，磨砂柔化）/ 通透（clear，浅模糊、内容更清晰）。
    // 全站玻璃面共用（导航玻璃件 / 悬浮底栏 / 抽屉面板 / form sheet）
    val glassAppearance: GlassAppearance = GlassAppearance.REGULAR,
    val appLockEnabled: Boolean = false,
    // 应用锁自动锁定时机（分钟）：0=立即，1=1分钟后，5=5分钟后
    val appLockDelayMinutes: Int = 0,
    // 生物识别解锁（指纹等），默认关闭，需用户手动开启
    val appLockBiometricEnabled: Boolean = false,
    val privacyModeEnabled: Boolean = false,
    // 应用语言：system=跟随系统 / zh=简体中文 / en=English
    val language: String = "system",
    val onboardingVersion: Int = 0,
    val periodNotificationEnabled: Boolean = true,
    val ovulationNotificationEnabled: Boolean = true,
    val ovulationNotificationDaysBefore: Int = 1,
    // 更多通知类型（默认关闭，不打扰存量用户）
    val padChangeNotificationEnabled: Boolean = false,
    val missedLogNotificationEnabled: Boolean = false,
    val periodEndNotificationEnabled: Boolean = false,
    val periodDueNotificationEnabled: Boolean = false,
    val fertileStartNotificationEnabled: Boolean = false
) {
    enum class ThemeMode {
        LIGHT, DARK, SYSTEM
    }

    /** 玻璃效果档位（对应 haze 内建 regular / clear 两种材质） */
    enum class GlassAppearance {
        REGULAR, CLEAR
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
