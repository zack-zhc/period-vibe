package com.example.periodvibe.ui.settings

import android.app.AlarmManager
import android.content.Context
import android.content.SharedPreferences
import com.example.periodvibe.data.exportimport.CsvExportImportService
import com.example.periodvibe.data.exportimport.DataExportImportService
import com.example.periodvibe.data.exportimport.ImportResult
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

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

    @Test
    fun `screenState collapses dialog visibility into one snapshot`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showTimeDialog()
        assertTrue(viewModel.screenState.value.showTimeDialog)
        viewModel.hideTimeDialog()
        assertFalse(viewModel.screenState.value.showTimeDialog)

        viewModel.showExportFormatDialog()
        viewModel.showClearDataConfirmationDialog()
        val state = viewModel.screenState.value
        assertTrue(state.showExportFormatDialog)
        assertTrue(state.showClearDataConfirmationDialog)
    }

    @Test
    fun `confirmImportData without pending data reports failure and resets processing`() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.showImportConfirmationDialog()
            viewModel.confirmImportData()
            advanceUntilIdle()

            val state = viewModel.screenState.value
            assertFalse(state.isProcessing)
            assertNull(state.processingOperation)
            assertTrue(state.showImportResultDialog)
            assertTrue(state.importResult is ImportResult.Failure)
        }

    @Test
    fun `clearAllData closes confirmation and resets processing`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.showClearDataConfirmationDialog()
        assertTrue(viewModel.screenState.value.showClearDataConfirmationDialog)

        viewModel.clearAllData()
        advanceUntilIdle()

        val state = viewModel.screenState.value
        assertFalse(state.showClearDataConfirmationDialog)
        assertFalse(state.isProcessing)
        assertNull(state.processingOperation)
    }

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
