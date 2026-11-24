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
    // 历史字段：主题只读系统（跟随系统深浅色），应用内不提供切换。
    // 保留列是为了不动数据库结构（Room 删字段要迁移），当前没有任何读取方。
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    // Android 系统动态取色（Material You）：开启后从系统壁纸提取色板，替换应用的品牌配色。
    // 默认关闭——升级后的老用户观感不变，品牌粉仍是默认表现；由设置页「外观」里的开关显式开启。
    // minSdk = 31，动态取色在所有受支持设备上都可用，无需版本判断。
    val dynamicColorEnabled: Boolean = false,
    // 历史字段：曾是开发者选项里"液态透镜 shader"的 A/B 开关，现已撤掉那个 UI。
    // 底栏按平台能力（API 33+ / AGSL 编译成功与否）自行取舍，没有任何读取方；
    // 保留只为不动 `liquid_lens` 这一列（Room 删字段要迁移）。
    val liquidLensEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    // 应用锁自动锁定时机（分钟）：0=立即，1=1分钟后，5=5分钟后
    val appLockDelayMinutes: Int = 0,
    // 生物识别解锁（指纹等），默认关闭，需用户手动开启
    val appLockBiometricEnabled: Boolean = false,
    val privacyModeEnabled: Boolean = false,
    // 历史字段：应用语言只读系统（跟随系统语言），应用内不提供切换。
    // 保留列同上，当前没有任何读取方。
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
