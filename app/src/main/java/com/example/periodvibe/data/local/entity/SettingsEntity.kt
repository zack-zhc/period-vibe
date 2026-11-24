package com.example.periodvibe.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey
    val id: Int = 1,

    @ColumnInfo(name = "auto_calculate_cycle")
    val autoCalculateCycle: Boolean,

    @ColumnInfo(name = "cycle_length_default")
    val cycleLengthDefault: Int,

    @ColumnInfo(name = "period_length_default")
    val periodLengthDefault: Int,

    @ColumnInfo(name = "cycle_length_min")
    val cycleLengthMin: Int,

    @ColumnInfo(name = "cycle_length_max")
    val cycleLengthMax: Int,

    @ColumnInfo(name = "period_length_min")
    val periodLengthMin: Int,

    @ColumnInfo(name = "period_length_max")
    val periodLengthMax: Int,

    @ColumnInfo(name = "luteal_phase_default")
    val lutealPhaseDefault: Int,

    @ColumnInfo(name = "notification_enabled")
    val notificationEnabled: Boolean,

    @ColumnInfo(name = "notification_days_before")
    val notificationDaysBefore: Int,

    @ColumnInfo(name = "notification_time")
    val notificationTime: String,

    @ColumnInfo(name = "theme_mode")
    val themeMode: String,

    // Android 系统动态取色（Material You）开关，默认 0 = 关闭（保持品牌配色）
    @ColumnInfo(name = "dynamic_color_enabled", defaultValue = "0")
    val dynamicColorEnabled: Boolean = false,

    @ColumnInfo(name = "app_lock_enabled")
    val appLockEnabled: Boolean,

    @ColumnInfo(name = "app_lock_delay_minutes")
    val appLockDelayMinutes: Int,

    @ColumnInfo(name = "app_lock_biometric_enabled")
    val appLockBiometricEnabled: Boolean,

    @ColumnInfo(name = "privacy_mode_enabled")
    val privacyModeEnabled: Boolean,

    @ColumnInfo(name = "language")
    val language: String,

    @ColumnInfo(name = "onboarding_version")
    val onboardingVersion: Int,

    @ColumnInfo(name = "period_notification_enabled")
    val periodNotificationEnabled: Boolean,

    @ColumnInfo(name = "ovulation_notification_enabled")
    val ovulationNotificationEnabled: Boolean,

    @ColumnInfo(name = "ovulation_notification_days_before")
    val ovulationNotificationDaysBefore: Int,

    @ColumnInfo(name = "pad_change_notification_enabled")
    val padChangeNotificationEnabled: Boolean,

    @ColumnInfo(name = "missed_log_notification_enabled")
    val missedLogNotificationEnabled: Boolean,

    @ColumnInfo(name = "period_end_notification_enabled")
    val periodEndNotificationEnabled: Boolean,

    @ColumnInfo(name = "period_due_notification_enabled")
    val periodDueNotificationEnabled: Boolean,

    @ColumnInfo(name = "fertile_start_notification_enabled")
    val fertileStartNotificationEnabled: Boolean,

    // 玻璃基材档位：'REGULAR'（普通）/ 'CLEAR'（通透），玻璃 UI 已删除，历史列仅为免一次 Room 迁移。
    // 列原本就存在（设置项一度撤掉、列留着不动 Room 迁移），现在重新启用。
    @ColumnInfo(name = "glass_appearance")
    val glassAppearance: String,

    // 历史列：曾是开发者选项里"液态透镜 shader"的 A/B 开关（见 Settings.liquidLensEnabled）。
    // UI 已撤，也没有读取方；列留着不动只为免去一次 Room 迁移。
    @ColumnInfo(name = "liquid_lens", defaultValue = "1")
    val liquidLens: Boolean = true,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
