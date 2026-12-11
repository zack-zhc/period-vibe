package com.example.periodvibe.ui.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.data.exportimport.CsvExportImportService
import com.example.periodvibe.data.exportimport.CsvImportResult
import com.example.periodvibe.data.exportimport.DataExportImportService
import com.example.periodvibe.data.exportimport.ExportFormat
import com.example.periodvibe.data.exportimport.ImportResult
import com.example.periodvibe.data.local.AppDatabase
import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.data.repository.SecurityRepository
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.utils.AlarmScheduler
import com.example.periodvibe.utils.NotificationScheduler
import androidx.room.withTransaction
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val settingsRepository: SettingsRepository,
    private val cycleRepository: CycleRepository,
    private val securityRepository: SecurityRepository,
    private val dataExportImportService: DataExportImportService,
    private val csvExportImportService: CsvExportImportService,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val alarmScheduler = AlarmScheduler(context)

    private val loadAttempt = MutableStateFlow(0)

    val uiState: StateFlow<SettingsUiState> = loadAttempt
        .flatMapLatest { attempt ->
            settingsRepository.getSettings()
                .map { settings ->
                    if (settings == null) {
                        settingsRepository.insertSettings(defaultSettings())
                        SettingsUiState.Loading
                    } else {
                        settings.toUiState()
                    }
                }
                .catch { e ->
                    e.printStackTrace()
                    emit(SettingsUiState.Error)
                }
                .let { flow ->
                    if (attempt == 0) flow else flow.onStart { emit(SettingsUiState.Loading) }
                }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SettingsUiState.Loading
        )

    private val _scheduledAlarms = MutableStateFlow<List<AlarmScheduler.ScheduledAlarm>>(emptyList())
    val scheduledAlarms: StateFlow<List<AlarmScheduler.ScheduledAlarm>> = _scheduledAlarms.asStateFlow()

    private val _screenState = MutableStateFlow(SettingsScreenState())
    val screenState: StateFlow<SettingsScreenState> = _screenState.asStateFlow()

    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    private var selectedExportFormat: ExportFormat = ExportFormat.JSON

    private var pendingImportData: Pair<List<Cycle>, List<DailyRecord>>? = null

    private var pendingImportFileName: String? = null

    private var pendingImportWarnings: List<String> = emptyList()

    private var pendingImportFilledCount: Int = 0

    private var pendingImportMode: ImportMode = ImportMode.OVERWRITE

    init {
        viewModelScope.launch {
            _scheduledAlarms.value = alarmScheduler.scheduledAll()
        }
    }

    fun retryLoad() {
        loadAttempt.update { it + 1 }
    }

    private fun saveSettings(
        transform: (Settings) -> Settings,
        afterSave: (suspend (Settings) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val current = try {
                settingsRepository.getSettingsSync()
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = com.example.periodvibe.R.string.error_save_failed
                return@launch
            } ?: return@launch
            val updated = transform(current)
            try {
                settingsRepository.updateSettings(updated)
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = com.example.periodvibe.R.string.error_save_failed
                return@launch
            }
            if (afterSave != null) {
                try {
                    afterSave(updated)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    fun showTimeDialog() {
        _screenState.update { it.copy(showTimeDialog = true) }
    }

    fun hideTimeDialog() {
        _screenState.update { it.copy(showTimeDialog = false) }
    }

    fun showClearDataConfirmationDialog() {
        _screenState.update { it.copy(showClearDataConfirmationDialog = true) }
    }

    fun hideClearDataConfirmationDialog() {
        _screenState.update { it.copy(showClearDataConfirmationDialog = false) }
    }

    fun showImportConfirmationDialog() {
        _screenState.update { it.copy(showImportConfirmationDialog = true) }
    }

    fun hideImportConfirmationDialog() {
        _screenState.update { it.copy(showImportConfirmationDialog = false) }
        pendingImportData = null
        pendingImportWarnings = emptyList()
        pendingImportFileName = null
    }

    fun showImportResultDialog() {
        _screenState.update { it.copy(showImportResultDialog = true) }
    }

    fun hideImportResultDialog() {
        _screenState.update { it.copy(showImportResultDialog = false, importResult = null) }
    }

    fun showExportResultDialog() {
        _screenState.update { it.copy(showExportResultDialog = true) }
    }

    fun hideExportResultDialog() {
        _screenState.update { it.copy(showExportResultDialog = false, exportResult = null) }
    }

    fun showExportFormatDialog() {
        _screenState.update { it.copy(showExportFormatDialog = true) }
    }

    fun hideExportFormatDialog() {
        _screenState.update { it.copy(showExportFormatDialog = false) }
    }

    fun setSelectedExportFormat(format: ExportFormat) {
        selectedExportFormat = format
        hideExportFormatDialog()
    }

    fun getSelectedExportFormat(): ExportFormat = selectedExportFormat

    fun exportData(uri: Uri) {
        viewModelScope.launch {
            _screenState.update {
                it.copy(
                    isProcessing = true,
                    processingOperation = ProcessingOperation.EXPORT,
                    lastExportedFile = null
                )
            }
            try {
                val cycles = cycleRepository.getAllCyclesOnce()
                val dailyRecords = cycleRepository.getAllDailyRecordsOnce()
                val success = when (selectedExportFormat) {
                    ExportFormat.JSON -> {
                        val jsonString = dataExportImportService.exportToJson(cycles, dailyRecords)
                        dataExportImportService.writeToFile(context, uri, jsonString)
                    }
                    ExportFormat.CSV -> {
                        val cyclesCsv = csvExportImportService.exportCyclesToCsv(cycles)
                        val recordsCsv = csvExportImportService.exportDailyRecordsToCsv(dailyRecords, cycles)
                        csvExportImportService.writeCsvToFile(context, uri, cyclesCsv, recordsCsv)
                    }
                }

                if (success) {
                    val exportedFile = Pair(uri, selectedExportFormat)
                    _screenState.update {
                        it.copy(
                            lastExportedFile = exportedFile,
                            exportResult = Pair(
                                true,
                                context.getString(
                                    com.example.periodvibe.R.string.set_export_success,
                                    cycles.size,
                                    dailyRecords.size,
                                    context.getString(selectedExportFormat.displayNameRes())
                                )
                            )
                        )
                    }
                } else {
                    _screenState.update {
                        it.copy(
                            exportResult = Pair(
                                false,
                                context.getString(com.example.periodvibe.R.string.set_write_file_failed)
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _screenState.update {
                    it.copy(
                        exportResult = Pair(
                            false,
                            context.getString(
                                com.example.periodvibe.R.string.set_export_failed_with_reason,
                                e.message
                            )
                        )
                    )
                }
            } finally {
                _screenState.update { it.copy(isProcessing = false, processingOperation = null) }
            }
            showExportResultDialog()
        }
    }

    fun previewImportData(uri: Uri, fileName: String? = null) {
        viewModelScope.launch {
            _screenState.update {
                it.copy(isProcessing = true, processingOperation = ProcessingOperation.IMPORT)
            }
            pendingImportFileName = fileName
            try {
                val fileExtension = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()

                val fileContent = csvExportImportService.readFileContent(context, uri)
                    ?: run {
                        _screenState.update {
                            it.copy(
                                importResult = ImportResult.Failure(
                                    context.getString(com.example.periodvibe.R.string.set_read_file_failed)
                                )
                            )
                        }
                        showImportResultDialog()
                        return@launch
                    }

                val isJsonByExtension = fileExtension == "json"
                val isCsvByExtension = fileExtension == "csv"

                val fileType = csvExportImportService.detectFileType(fileContent)

                when {
                    fileType == CsvExportImportService.FileType.JSON || isJsonByExtension -> {
                        try {
                            val result = dataExportImportService.importFromJson(fileContent)
                            when (result) {
                                is ImportResult.Success -> {
                                    pendingImportData = Pair(result.cycles, result.dailyRecords)
                                    pendingImportWarnings = result.warnings
                                    pendingImportFilledCount = result.filledRecordCount
                                    if (showNoDataErrorIfEmpty()) return@launch
                                    showImportConfirmationDialog()
                                    return@launch
                                }
                                is ImportResult.Failure -> {
                                    if (isCsvByExtension || fileType != CsvExportImportService.FileType.UNKNOWN) {
                                    } else {
                                        _screenState.update {
                                            it.copy(
                                                importResult = ImportResult.Failure(
                                                    context.getString(
                                                        com.example.periodvibe.R.string.set_json_parse_failed,
                                                        result.errorMessage
                                                    )
                                                )
                                            )
                                        }
                                        showImportResultDialog()
                                        return@launch
                                    }
                                }
                            }
                        } catch (e: Exception) {
                        }
                    }
                }

                when {
                    fileType == CsvExportImportService.FileType.COMBINED_CSV ||
                            fileType == CsvExportImportService.FileType.CYCLES_CSV ||
                            fileType == CsvExportImportService.FileType.DAILY_RECORDS_CSV ||
                            isCsvByExtension -> {
                        try {
                            val (cyclesCsv, recordsCsv) = csvExportImportService.readCsvFromFile(context, uri)

                            if (cyclesCsv != null) {
                                val cyclesResult = csvExportImportService.importCyclesFromCsv(cyclesCsv)
                                when (cyclesResult) {
                                    is CsvImportResult.Success -> {
                                        val cycles = cyclesResult.data.mapIndexed { index, cycle ->
                                            cycle.copy(id = index + 1L)
                                        }
                                        val (records, warnings) = if (recordsCsv != null) {
                                            when (val recordsResult = csvExportImportService.importDailyRecordsFromCsv(recordsCsv, cycles)) {
                                                is CsvImportResult.Success ->
                                                    recordsResult.data to (cyclesResult.warnings + recordsResult.warnings)
                                                is CsvImportResult.Failure ->
                                                    emptyList<DailyRecord>() to cyclesResult.warnings
                                            }
                                        } else {
                                            emptyList<DailyRecord>() to cyclesResult.warnings
                                        }
                                        pendingImportData = Pair(cycles, records)
                                        pendingImportWarnings = warnings
                                        pendingImportFilledCount = 0
                                        if (showNoDataErrorIfEmpty()) return@launch
                                        showImportConfirmationDialog()
                                        return@launch
                                    }
                                    is CsvImportResult.Failure -> {
                                        _screenState.update {
                                            it.copy(
                                                importResult = ImportResult.Failure(
                                                    context.getString(
                                                        com.example.periodvibe.R.string.set_csv_parse_failed,
                                                        cyclesResult.errorMessage
                                                    )
                                                )
                                            )
                                        }
                                        showImportResultDialog()
                                        return@launch
                                    }
                                }
                            } else if (recordsCsv != null) {
                                when (val recordsResult = csvExportImportService.importDailyRecordsFromCsv(recordsCsv, emptyList())) {
                                    is CsvImportResult.Success -> {
                                        pendingImportData = Pair(emptyList(), recordsResult.data)
                                        pendingImportWarnings = recordsResult.warnings
                                        pendingImportFilledCount = 0
                                        if (showNoDataErrorIfEmpty()) return@launch
                                        showImportConfirmationDialog()
                                        return@launch
                                    }
                                    is CsvImportResult.Failure -> {
                                        _screenState.update {
                                            it.copy(
                                                importResult = ImportResult.Failure(
                                                    context.getString(
                                                        com.example.periodvibe.R.string.set_csv_parse_failed,
                                                        recordsResult.errorMessage
                                                    )
                                                )
                                            )
                                        }
                                        showImportResultDialog()
                                        return@launch
                                    }
                                }
                            }
                        } catch (e: Exception) {
                        }
                    }
                }

                _screenState.update {
                    it.copy(
                        importResult = ImportResult.Failure(
                            context.getString(
                                com.example.periodvibe.R.string.set_unrecognized_format,
                                fileExtension ?: context.getString(com.example.periodvibe.R.string.set_unknown),
                                fileContent.length
                            )
                        )
                    )
                }
                showImportResultDialog()
            } catch (e: Exception) {
                _screenState.update {
                    it.copy(
                        importResult = ImportResult.Failure(
                            context.getString(
                                com.example.periodvibe.R.string.set_import_failed_with_reason,
                                e.javaClass.simpleName,
                                e.message
                            )
                        )
                    )
                }
                showImportResultDialog()
            } finally {
                _screenState.update { it.copy(isProcessing = false, processingOperation = null) }
            }
        }
    }

    fun getPendingImportDataCount(): Pair<Int, Int> {
        return pendingImportData?.let { (cycles, records) ->
            Pair(cycles.size, records.size)
        } ?: Pair(0, 0)
    }

    fun getPendingImportFileName(): String? = pendingImportFileName

    fun getPendingImportWarnings(): List<String> = pendingImportWarnings

    private fun showNoDataErrorIfEmpty(): Boolean {
        val (cycles, records) = pendingImportData ?: return false
        if (cycles.isEmpty() && records.isEmpty()) {
            _screenState.update {
                it.copy(
                    importResult = ImportResult.Failure(
                        context.getString(com.example.periodvibe.R.string.set_no_data_to_import)
                    )
                )
            }
            showImportResultDialog()
            return true
        }
        return false
    }

    fun setImportMode(mode: ImportMode) {
        pendingImportMode = mode
    }

    fun confirmImportData() {
        viewModelScope.launch {
            _screenState.update {
                it.copy(isProcessing = true, processingOperation = ProcessingOperation.IMPORT)
            }
            try {
                val (cycles, dailyRecords) = pendingImportData ?: run {
                    _screenState.update {
                        it.copy(
                            importResult = ImportResult.Failure(
                                context.getString(com.example.periodvibe.R.string.set_no_pending_import)
                            )
                        )
                    }
                    showImportResultDialog()
                    return@launch
                }

                if (cycles.isEmpty() && dailyRecords.isEmpty()) {
                    _screenState.update {
                        it.copy(
                            importResult = ImportResult.Failure(
                                context.getString(com.example.periodvibe.R.string.set_no_data_to_import)
                            )
                        )
                    }
                    hideImportConfirmationDialog()
                    showImportResultDialog()
                    return@launch
                }

                when (pendingImportMode) {
                    ImportMode.OVERWRITE -> {
                        importOverwrite(cycles, dailyRecords)
                    }
                    ImportMode.MERGE -> {
                        importMerge(cycles, dailyRecords)
                    }
                }
            } catch (e: Exception) {
                _screenState.update {
                    it.copy(
                        importResult = ImportResult.Failure(
                            context.getString(
                                com.example.periodvibe.R.string.set_import_failed_simple,
                                e.message
                            )
                        )
                    )
                }
                hideImportConfirmationDialog()
                showImportResultDialog()
            } finally {
                _screenState.update { it.copy(isProcessing = false, processingOperation = null) }
            }
        }
    }

    private suspend fun importOverwrite(cycles: List<Cycle>, dailyRecords: List<DailyRecord>) {
        database.withTransaction {
            cycleRepository.deleteAllDailyRecords()
            cycleRepository.deleteAllCycles()

            val insertedCycleIds = cycleRepository.insertAllCycles(cycles)
            val cyclesWithIds = cycles.zip(insertedCycleIds) { cycle, newId ->
                cycle.copy(id = newId)
            }

            val originalStartDateToNewId = cyclesWithIds.associate { it.startDate to it.id }
            val recordsWithUpdatedCycleIds = dailyRecords.map { record ->
                val originalCycle = cycles.find { cycle ->
                    record.cycleId?.let { cycle.id == it } == true
                }
                val newCycleId = originalCycle?.startDate?.let { originalStartDateToNewId[it] }
                record.copy(cycleId = newCycleId)
            }

            cycleRepository.insertAllDailyRecords(recordsWithUpdatedCycleIds)
        }

        tryRescheduleNotification()

        _screenState.update {
            it.copy(
                importResult = ImportResult.Success(
                    cycles,
                    dailyRecords,
                    warnings = pendingImportWarnings,
                    filledRecordCount = pendingImportFilledCount
                )
            )
        }
        hideImportConfirmationDialog()
        showImportResultDialog()
    }

    private suspend fun importMerge(cycles: List<Cycle>, dailyRecords: List<DailyRecord>) {
        val existingCycles = cycleRepository.getAllCyclesOnce()
        val existingRecords = cycleRepository.getAllDailyRecordsOnce()

        val existingCycleDates = existingCycles.map { it.startDate }.toSet()
        val existingRecordDates = existingRecords.map { it.date }.toSet()

        val newCycles = cycles.filter { it.startDate !in existingCycleDates }

        val newCyclesWithIds = database.withTransaction {
            val insertedCycleIds = cycleRepository.insertAllCycles(newCycles)
            val withIds = newCycles.zip(insertedCycleIds) { cycle, newId ->
                cycle.copy(id = newId)
            }

            val allCycles = existingCycles + withIds
            val startDateToCycleId = allCycles.associate { it.startDate to it.id }

            val newRecords = dailyRecords
                .filter { it.date !in existingRecordDates }
                .map { record ->
                    val originalCycle = cycles.find { cycle ->
                        record.cycleId?.let { cycle.id == it } == true
                    }
                    val newCycleId = originalCycle?.startDate?.let { startDateToCycleId[it] }
                    record.copy(cycleId = newCycleId)
                }

            cycleRepository.insertAllDailyRecords(newRecords)
            Pair(withIds, newRecords)
        }

        tryRescheduleNotification()

        _screenState.update {
            it.copy(
                importResult = ImportResult.Success(
                    newCyclesWithIds.first,
                    newCyclesWithIds.second,
                    warnings = pendingImportWarnings,
                    filledRecordCount = pendingImportFilledCount
                )
            )
        }
        hideImportConfirmationDialog()
        showImportResultDialog()
    }

    private suspend fun rescheduleNotificationsInternal() {
        notificationScheduler.rescheduleAllNotifications()
        _scheduledAlarms.value = alarmScheduler.scheduledAll()
    }

    private suspend fun tryRescheduleNotification() {
        try {
            rescheduleNotificationsInternal()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun rescheduleNotifications() {
        viewModelScope.launch {
            tryRescheduleNotification()
        }
    }

    fun updateCycleLength(cycleLength: Int) {
        saveSettings(transform = { it.copy(cycleLengthDefault = cycleLength) })
    }

    fun updatePeriodLength(periodLength: Int) {
        saveSettings(transform = { it.copy(periodLengthDefault = periodLength) })
    }

    fun updateLutealPhase(lutealPhase: Int) {
        saveSettings(transform = { it.copy(lutealPhaseDefault = lutealPhase) })
    }

    fun toggleAutoCalculateCycle(enabled: Boolean) {
        saveSettings(transform = { it.copy(autoCalculateCycle = enabled) })
    }

    fun toggleAppLock(enabled: Boolean) {
        saveSettings(transform = { it.copy(appLockEnabled = enabled) })
    }

    fun updateAppLockDelay(minutes: Int) {
        saveSettings(transform = { it.copy(appLockDelayMinutes = minutes) })
    }

    fun toggleAppLockBiometric(enabled: Boolean) {
        saveSettings(transform = { it.copy(appLockBiometricEnabled = enabled) })
    }

    fun verifyCurrentPin(pin: String): Boolean {
        val matches = securityRepository.getPin() == pin
        if (!matches) {
            securityRepository.recordFailedAttempt()
        } else {
            securityRepository.resetFailedAttempts()
        }
        return matches
    }

    fun togglePrivacyMode(enabled: Boolean) {
        saveSettings({ it.copy(privacyModeEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }

    fun toggleDynamicColor(enabled: Boolean) {
        saveSettings(transform = { it.copy(dynamicColorEnabled = enabled) })
    }

    fun toggleNotificationEnabled(enabled: Boolean) {
        saveSettings({ it.copy(notificationEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }

    fun updateNotificationDaysBefore(daysBefore: Int) {
        saveSettings({ it.copy(notificationDaysBefore = daysBefore) }) { rescheduleNotificationsInternal() }
    }

    fun updateNotificationTime(time: LocalTime) {
        saveSettings({ it.copy(notificationTime = time) }) {
            rescheduleNotificationsInternal()
            hideTimeDialog()
        }
    }

    fun togglePeriodNotification(enabled: Boolean) {
        saveSettings({ it.copy(periodNotificationEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }

    fun toggleOvulationNotification(enabled: Boolean) {
        saveSettings({ it.copy(ovulationNotificationEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }

    fun updateOvulationDaysBefore(daysBefore: Int) {
        saveSettings({ it.copy(ovulationNotificationDaysBefore = daysBefore) }) { rescheduleNotificationsInternal() }
    }

    fun togglePadChangeNotification(enabled: Boolean) {
        saveSettings({ it.copy(padChangeNotificationEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }

    fun toggleMissedLogNotification(enabled: Boolean) {
        saveSettings({ it.copy(missedLogNotificationEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }

    fun togglePeriodEndNotification(enabled: Boolean) {
        saveSettings({ it.copy(periodEndNotificationEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }

    fun togglePeriodDueNotification(enabled: Boolean) {
        saveSettings({ it.copy(periodDueNotificationEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }

    fun toggleFertileStartNotification(enabled: Boolean) {
        saveSettings({ it.copy(fertileStartNotificationEnabled = enabled) }) { rescheduleNotificationsInternal() }
    }
    fun clearAllData() {
        viewModelScope.launch {
            hideClearDataConfirmationDialog()
            _screenState.update {
                it.copy(isProcessing = true, processingOperation = ProcessingOperation.CLEAR)
            }
            try {
                cycleRepository.deleteAllDailyRecords()
                cycleRepository.deleteAllCycles()
                alarmScheduler.cancelAll()
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = com.example.periodvibe.R.string.error_clear_data_failed
            } finally {
                _screenState.update { it.copy(isProcessing = false, processingOperation = null) }
            }
        }
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    fun resetAppLock() {
        viewModelScope.launch {
            securityRepository.deletePin()
            securityRepository.resetFailedAttempts()
            val currentSettings = settingsRepository.getSettingsSync()
            currentSettings?.let {
                settingsRepository.updateSettings(
                    it.copy(appLockEnabled = false, appLockBiometricEnabled = false)
                )
            }
        }
    }
}

sealed class SettingsUiState {
    object Loading : SettingsUiState()

    object Error : SettingsUiState()

    @Immutable
    data class Success(
        val autoCalculateCycle: Boolean,
        val cycleLengthDefault: Int,
        val periodLengthDefault: Int,
        val cycleLengthRange: IntRange,
        val periodLengthRange: IntRange,
        val lutealPhaseDefault: Int,
        val notificationEnabled: Boolean,
        val notificationDaysBefore: Int,
        val notificationTime: LocalTime,
        val themeMode: com.example.periodvibe.domain.model.Settings.ThemeMode,
        val dynamicColorEnabled: Boolean,
        val appLockEnabled: Boolean,
        val appLockDelayMinutes: Int,
        val appLockBiometricEnabled: Boolean,
        val privacyModeEnabled: Boolean,
        val language: String,
        val periodNotificationEnabled: Boolean,
        val ovulationNotificationEnabled: Boolean,
        val ovulationNotificationDaysBefore: Int,
        val padChangeNotificationEnabled: Boolean,
        val missedLogNotificationEnabled: Boolean,
        val periodEndNotificationEnabled: Boolean,
        val periodDueNotificationEnabled: Boolean,
        val fertileStartNotificationEnabled: Boolean
    ) : SettingsUiState()
}

@Immutable
data class SettingsScreenState(
    val showTimeDialog: Boolean = false,
    val showClearDataConfirmationDialog: Boolean = false,
    val showImportConfirmationDialog: Boolean = false,
    val showImportResultDialog: Boolean = false,
    val showExportResultDialog: Boolean = false,
    val showExportFormatDialog: Boolean = false,
    val importResult: ImportResult? = null,
    val exportResult: Pair<Boolean, String>? = null,
    val isProcessing: Boolean = false,
    val processingOperation: ProcessingOperation? = null,
    val lastExportedFile: Pair<Uri, ExportFormat>? = null
)

private fun Settings.toUiState(): SettingsUiState.Success = SettingsUiState.Success(
    autoCalculateCycle = autoCalculateCycle,
    cycleLengthDefault = cycleLengthDefault,
    periodLengthDefault = periodLengthDefault,
    cycleLengthRange = cycleLengthRange,
    periodLengthRange = periodLengthRange,
    lutealPhaseDefault = lutealPhaseDefault,
    notificationEnabled = notificationEnabled,
    notificationDaysBefore = notificationDaysBefore,
    notificationTime = notificationTime,
    themeMode = themeMode,
    dynamicColorEnabled = dynamicColorEnabled,
    appLockEnabled = appLockEnabled,
    appLockDelayMinutes = appLockDelayMinutes,
    appLockBiometricEnabled = appLockBiometricEnabled,
    privacyModeEnabled = privacyModeEnabled,
    language = language,
    periodNotificationEnabled = periodNotificationEnabled,
    ovulationNotificationEnabled = ovulationNotificationEnabled,
    ovulationNotificationDaysBefore = ovulationNotificationDaysBefore,
    padChangeNotificationEnabled = padChangeNotificationEnabled,
    missedLogNotificationEnabled = missedLogNotificationEnabled,
    periodEndNotificationEnabled = periodEndNotificationEnabled,
    periodDueNotificationEnabled = periodDueNotificationEnabled,
    fertileStartNotificationEnabled = fertileStartNotificationEnabled
)

private fun defaultSettings(): Settings = Settings(
    autoCalculateCycle = true,
    cycleLengthDefault = 28,
    periodLengthDefault = 5,
    cycleLengthRange = 21..35,
    periodLengthRange = 3..7,
    notificationEnabled = true,
    notificationDaysBefore = 1,
    notificationTime = java.time.LocalTime.of(9, 0),
    themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
    appLockEnabled = false,
    appLockDelayMinutes = 0,
    appLockBiometricEnabled = false,
    privacyModeEnabled = false,
    language = "system",
    periodNotificationEnabled = true,
    ovulationNotificationEnabled = true,
    ovulationNotificationDaysBefore = 1
)
