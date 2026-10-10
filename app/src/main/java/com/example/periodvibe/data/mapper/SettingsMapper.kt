package com.example.periodvibe.data.mapper

import com.example.periodvibe.data.local.entity.SettingsEntity
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.domain.model.Settings.GlassAppearance
import com.example.periodvibe.domain.model.Settings.ThemeMode
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsMapper @Inject constructor() {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun toDomain(entity: SettingsEntity): Settings {
        return Settings(
            autoCalculateCycle = entity.autoCalculateCycle,
            cycleLengthDefault = entity.cycleLengthDefault,
            periodLengthDefault = entity.periodLengthDefault,
            cycleLengthRange = entity.cycleLengthMin..entity.cycleLengthMax,
            periodLengthRange = entity.periodLengthMin..entity.periodLengthMax,
            lutealPhaseDefault = entity.lutealPhaseDefault,
            notificationEnabled = entity.notificationEnabled,
            notificationDaysBefore = entity.notificationDaysBefore,
            notificationTime = LocalTime.parse(entity.notificationTime, timeFormatter),
            // 旧版本可能存过已移除的枚举值（如 DYNAMIC 动态取色），未知值回退系统主题
            themeMode = ThemeMode.entries.firstOrNull { it.name == entity.themeMode }
                ?: ThemeMode.SYSTEM,
            // 玻璃效果未知值同样回退默认（普通）
            glassAppearance = GlassAppearance.entries.firstOrNull { it.name == entity.glassAppearance }
                ?: GlassAppearance.REGULAR,
            appLockEnabled = entity.appLockEnabled,
            appLockDelayMinutes = entity.appLockDelayMinutes,
            appLockBiometricEnabled = entity.appLockBiometricEnabled,
            privacyModeEnabled = entity.privacyModeEnabled,
            language = entity.language,
            onboardingVersion = entity.onboardingVersion,
            periodNotificationEnabled = entity.periodNotificationEnabled,
            ovulationNotificationEnabled = entity.ovulationNotificationEnabled,
            ovulationNotificationDaysBefore = entity.ovulationNotificationDaysBefore,
            padChangeNotificationEnabled = entity.padChangeNotificationEnabled,
            missedLogNotificationEnabled = entity.missedLogNotificationEnabled,
            periodEndNotificationEnabled = entity.periodEndNotificationEnabled,
            periodDueNotificationEnabled = entity.periodDueNotificationEnabled,
            fertileStartNotificationEnabled = entity.fertileStartNotificationEnabled
        )
    }

    fun toEntity(domain: Settings): SettingsEntity {
        return SettingsEntity(
            id = 1,
            autoCalculateCycle = domain.autoCalculateCycle,
            cycleLengthDefault = domain.cycleLengthDefault,
            periodLengthDefault = domain.periodLengthDefault,
            cycleLengthMin = domain.cycleLengthRange.first,
            cycleLengthMax = domain.cycleLengthRange.last,
            periodLengthMin = domain.periodLengthRange.first,
            periodLengthMax = domain.periodLengthRange.last,
            lutealPhaseDefault = domain.lutealPhaseDefault,
            notificationEnabled = domain.notificationEnabled,
            notificationDaysBefore = domain.notificationDaysBefore,
            notificationTime = domain.notificationTime.format(timeFormatter),
            themeMode = domain.themeMode.name,
            glassAppearance = domain.glassAppearance.name,
            appLockEnabled = domain.appLockEnabled,
            appLockDelayMinutes = domain.appLockDelayMinutes,
            appLockBiometricEnabled = domain.appLockBiometricEnabled,
            privacyModeEnabled = domain.privacyModeEnabled,
            language = domain.language,
            onboardingVersion = domain.onboardingVersion,
            periodNotificationEnabled = domain.periodNotificationEnabled,
            ovulationNotificationEnabled = domain.ovulationNotificationEnabled,
            ovulationNotificationDaysBefore = domain.ovulationNotificationDaysBefore,
            padChangeNotificationEnabled = domain.padChangeNotificationEnabled,
            missedLogNotificationEnabled = domain.missedLogNotificationEnabled,
            periodEndNotificationEnabled = domain.periodEndNotificationEnabled,
            periodDueNotificationEnabled = domain.periodDueNotificationEnabled,
            fertileStartNotificationEnabled = domain.fertileStartNotificationEnabled,
            updatedAt = System.currentTimeMillis()
        )
    }
}
