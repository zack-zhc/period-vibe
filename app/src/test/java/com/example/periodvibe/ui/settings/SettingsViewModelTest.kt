package com.example.periodvibe.ui.settings

import android.app.AlarmManager
import android.content.Context
import android.content.SharedPreferences
import com.example.periodvibe.data.exportimport.CsvExportImportService
import com.example.periodvibe.data.exportimport.DataExportImportService
import com.example.periodvibe.data.local.AppDatabase
import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.data.repository.SecurityRepository
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.utils.NotificationScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * 应用锁重置的回归测试。
 *
 * 背景（真机 bug）：「忘记 PIN → 清除并重置」此前只清记录、不清锁——置 isUnlocked 只是
 * 本进程的临时豁免，appLockEnabled 与 PIN 仍残留，切后台/重启后照样弹锁屏，而 PIN 已被
 * 用户遗忘，等于把人锁在门外。字符串承诺的是"清除全部应用数据并重置应用锁"。
 */
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var securityRepository: SecurityRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        settingsRepository = mockk(relaxed = true)
        securityRepository = mockk(relaxed = true)
        every { settingsRepository.getSettings() } returns emptyFlow()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): SettingsViewModel {
        // AlarmScheduler 在构造期就要 ALARM_SERVICE 与 SharedPreferences（见其字段初始化）
        val context = mockk<Context>(relaxed = true)
        every { context.getSystemService(Context.ALARM_SERVICE) } returns mockk<AlarmManager>(relaxed = true)
        every { context.getSharedPreferences(any(), any()) } returns mockk<SharedPreferences>(relaxed = true)
        return SettingsViewModel(
            context = context,
            database = mockk<AppDatabase>(relaxed = true),
            settingsRepository = settingsRepository,
            cycleRepository = mockk<CycleRepository>(relaxed = true),
            securityRepository = securityRepository,
            dataExportImportService = mockk<DataExportImportService>(relaxed = true),
            csvExportImportService = mockk<CsvExportImportService>(relaxed = true),
            notificationScheduler = mockk<NotificationScheduler>(relaxed = true)
        )
    }

    @Test
    fun `resetAppLock deletes pin, clears lockout and turns app lock off`() = runTest(dispatcher) {
        coEvery { settingsRepository.getSettingsSync() } returns
            Settings(appLockEnabled = true, appLockBiometricEnabled = true)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.resetAppLock()
        advanceUntilIdle()

        verify { securityRepository.deletePin() }
        verify { securityRepository.resetFailedAttempts() }
        coVerify {
            settingsRepository.updateSettings(
                match { !it.appLockEnabled && !it.appLockBiometricEnabled }
            )
        }
    }

    /** 其它设置项不能被动到：重置的只是锁，不是整份设置。 */
    @Test
    fun `resetAppLock keeps unrelated settings`() = runTest(dispatcher) {
        coEvery { settingsRepository.getSettingsSync() } returns Settings(
            appLockEnabled = true,
            appLockDelayMinutes = 5,
            privacyModeEnabled = true,
            themeMode = Settings.ThemeMode.DARK
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.resetAppLock()
        advanceUntilIdle()

        coVerify {
            settingsRepository.updateSettings(
                match {
                    it.appLockDelayMinutes == 5 &&
                        it.privacyModeEnabled &&
                        it.themeMode == Settings.ThemeMode.DARK
                }
            )
        }
    }

    /**
     * 动态取色开关必须真正落库：MainActivity 根组合读同一份设置流来切换色板，
     * 若这里只翻转内存态（或 transform 写错字段），开关点了不会变色。
     */
    @Test
    fun `toggleDynamicColor persists the flag`() = runTest(dispatcher) {
        coEvery { settingsRepository.getSettingsSync() } returns Settings()
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleDynamicColor(true)
        advanceUntilIdle()

        coVerify { settingsRepository.updateSettings(match { it.dynamicColorEnabled }) }
    }
}
