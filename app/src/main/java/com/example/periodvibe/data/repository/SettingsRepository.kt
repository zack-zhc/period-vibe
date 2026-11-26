package com.example.periodvibe.data.repository

import com.example.periodvibe.data.local.dao.SettingsDao
import com.example.periodvibe.data.mapper.SettingsMapper
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.widget.WidgetUpdater
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val settingsDao: SettingsDao,
    private val settingsMapper: SettingsMapper,
    private val widgetUpdater: WidgetUpdater
) {

    fun getSettings(): Flow<Settings?> {
        return settingsDao.getSettings().map { entity ->
            entity?.let { settingsMapper.toDomain(it) }
        }
    }

    suspend fun getSettingsSync(): Settings? {
        val entity = settingsDao.getSettingsSync()
        return entity?.let { settingsMapper.toDomain(it) }
    }

    suspend fun insertSettings(settings: Settings) {
        val entity = settingsMapper.toEntity(settings)
        settingsDao.insertSettings(entity)
        Log.d(TAG, "insertSettings: theme=${settings.themeMode} appLock=${settings.appLockEnabled} privacy=${settings.privacyModeEnabled}")
        widgetUpdater.refresh()
    }

    suspend fun updateSettings(settings: Settings) {
        val entity = settingsMapper.toEntity(settings)
        settingsDao.updateSettings(entity)
        Log.d(TAG, "updateSettings: theme=${settings.themeMode} appLock=${settings.appLockEnabled} privacy=${settings.privacyModeEnabled} notification=${settings.notificationEnabled}")
        widgetUpdater.refresh()
    }

    suspend fun saveInitialSettings(
        cycleLength: Int,
        periodLength: Int,
        autoCalculateCycle: Boolean = true
    ) {
        // 首启流程：引导页已经先写过 onboardingVersion（见 updateOnboardingVersion），
        // 这里用 REPLACE 插入初始设置时必须把完成标记带上，否则会被默认值 0 覆盖，
        // 表现为"完成引导后每次冷启动又回到引导页"。
        val existing = getSettingsSync()
        val settings = Settings(
            autoCalculateCycle = autoCalculateCycle,
            cycleLengthDefault = cycleLength,
            periodLengthDefault = periodLength,
            onboardingVersion = existing?.onboardingVersion ?: 0
        )
        insertSettings(settings)
    }

    suspend fun updateOnboardingVersion(version: Int) {
        val settings = getSettingsSync()
        settings?.let {
            updateSettings(it.copy(onboardingVersion = version))
        }
    }

    suspend fun setAutoCalculateCycle(enabled: Boolean) {
        val settings = getSettingsSync()
        settings?.let {
            updateSettings(it.copy(autoCalculateCycle = enabled))
        }
    }

    private companion object {
        const val TAG = "PV-LOG"
    }
}