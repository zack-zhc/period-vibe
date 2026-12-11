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

    @ColumnInfo(name = "glass_appearance")
    val glassAppearance: String,

    @ColumnInfo(name = "liquid_lens", defaultValue = "1")
    val liquidLens: Boolean = true,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
