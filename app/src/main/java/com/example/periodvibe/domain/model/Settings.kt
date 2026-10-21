package com.example.periodvibe.domain.model

import java.time.LocalTime
import com.example.periodvibe.ui.glass.LiquidLens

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
    // 玻璃基材档位：全站玻璃件（底栏 / 抽屉 / 动作组 / 按钮 / 警示框）统一读它，
    // 对应 haze 的两套内建材质 GlassStyle.regular / GlassStyle.clear
    val glassEffect: GlassEffect = GlassEffect.REGULAR,
    // 底栏那枚"会放大内容的液态透镜"要不要走 AGSL shader（见 ui/components/LiquidLens.kt）。
    // 默认开；关掉就退回本地的自绘近似（极淡底色 + 内缘亮线），用来 A/B 对比——
    // 这个效果在浅色页面上偏微妙，能一键切换最容易判断它值不值
    val liquidLensEnabled: Boolean = true,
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

    /**
     * 玻璃基材：**普通**（regular，内建那套提亮 + 镜面）/ **通透**（clear，看得见背后内容）。
     *
     * 两档直接映射到 haze 的两套内建材质（`GlassStyle.regular` / `GlassStyle.clear`），
     * 不是同一套的强弱档——clear 的折射更细、模糊更浅、whitePoint 更低。
     */
    enum class GlassEffect {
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
