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

    // 重试计数：每次自增都会重建设置流（错误态的唯一出口见 retryLoad）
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
                // 读库失败不能停在没有出口的加载态：发一次错误态，由页面给"重试"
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

    /**
     * 已安排的提醒快照（提醒设置页"下次提醒"展示）。
     * 只在 [rescheduleNotificationsInternal] 里刷新：重排是异步的，若由 UI 侧直接读
     * SharedPreferences，会读到重排前的旧值（用户改了时间却看到旧时间）。
     */
    private val _scheduledAlarms = MutableStateFlow<List<AlarmScheduler.ScheduledAlarm>>(emptyList())
    val scheduledAlarms: StateFlow<List<AlarmScheduler.ScheduledAlarm>> = _scheduledAlarms.asStateFlow()

    // 弹层/导入导出/处理中的一次性状态：与数据态 uiState 分开，页面只收一条快照流
    private val _screenState = MutableStateFlow(SettingsScreenState())
    val screenState: StateFlow<SettingsScreenState> = _screenState.asStateFlow()

    // 错误消息资源 ID，用于 Snackbar 反馈
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    // 当前选择的导出格式
    private var selectedExportFormat: ExportFormat = ExportFormat.JSON

    // 临时存储待导入的数据
    private var pendingImportData: Pair<List<Cycle>, List<DailyRecord>>? = null

    // 待导入文件显示名（SAF 回调处由 UI 层查询传入）
    private var pendingImportFileName: String? = null

    // 导入预览时产生的警告（如部分 CSV 行解析失败被跳过）
    private var pendingImportWarnings: List<String> = emptyList()

    // JSON 导入时为缺少逐日记录的历史周期自动补齐的记录数
    private var pendingImportFilledCount: Int = 0

    private var pendingImportMode: ImportMode = ImportMode.OVERWRITE

    init {
        // 进入设置页先取一次调度记录（应用启动时已重排过，这里只是把现状读出来）
        viewModelScope.launch {
            _scheduledAlarms.value = alarmScheduler.scheduledAll()
        }
    }

    /** 错误态的重试入口：重建设置流（[loadAttempt] 自增会先发出加载态） */
    fun retryLoad() {
        loadAttempt.update { it + 1 }
    }

    /**
     * 统一的设置写入：读-改-写 + 失败反馈（Snackbar）。
     *
     * - 写库失败 → 一次性 [errorMessage]，页面 Snackbar 提示"保存失败，请重试"，
     *   不再静默失败（此前 18 个 toggle/update 全都没有 try/catch）；
     * - [afterSave] 里的通知重排失败只记日志：设置已经落库，报"保存失败"会误导用户。
     */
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

    /**
     * 导出数据到 Uri
     */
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

    /**
     * 从 Uri 预览导入数据（不实际导入）
     * fileName 为 UI 层从 SAF 查询到的文件显示名，用于确认对话框展示
     */
    fun previewImportData(uri: Uri, fileName: String? = null) {
        viewModelScope.launch {
            _screenState.update {
                it.copy(isProcessing = true, processingOperation = ProcessingOperation.IMPORT)
            }
            pendingImportFileName = fileName
            try {
                // 获取文件扩展名
                val fileExtension = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()

                // 读取文件全部内容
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

                // 检测文件类型 - 先通过扩展名猜测
                val isJsonByExtension = fileExtension == "json"
                val isCsvByExtension = fileExtension == "csv"

                // 通过内容检测
                val fileType = csvExportImportService.detectFileType(fileContent)

                // 根据检测结果尝试解析
                when {
                    // 先尝试 JSON（通过内容或扩展名判断）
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
                                    // JSON 失败，如果是 CSV 扩展名则尝试 CSV
                                    if (isCsvByExtension || fileType != CsvExportImportService.FileType.UNKNOWN) {
                                        // 继续尝试 CSV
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
                            // JSON 解析异常，继续尝试 CSV
                        }
                    }
                }

                // 尝试 CSV（通过内容或扩展名判断）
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
                                        // 给周期赋临时唯一 ID，确保日常记录能关联到正确的周期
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
                                // 只有日常记录数据的 CSV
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
                            // CSV 解析异常，继续
                        }
                    }
                }

                // 所有方法都失败了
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

    /**
     * 获取待导入数据的数量信息
     */
    fun getPendingImportDataCount(): Pair<Int, Int> {
        return pendingImportData?.let { (cycles, records) ->
            Pair(cycles.size, records.size)
        } ?: Pair(0, 0)
    }

    fun getPendingImportFileName(): String? = pendingImportFileName

    fun getPendingImportWarnings(): List<String> = pendingImportWarnings

    /**
     * 当待导入数据为空时显示错误并返回 true（防止覆盖模式清空现有数据）
     */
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

    /**
     * 设置导入模式
     */
    fun setImportMode(mode: ImportMode) {
        pendingImportMode = mode
    }

    /**
     * 确认导入数据
     */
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

    /**
     * 覆盖模式导入
     */
    private suspend fun importOverwrite(cycles: List<Cycle>, dailyRecords: List<DailyRecord>) {
        // 整个"清空+写入"在单事务中执行，中途失败自动回滚，避免旧数据全部丢失
        database.withTransaction {
            // 先清除现有数据
            cycleRepository.deleteAllDailyRecords()
            cycleRepository.deleteAllCycles()

            // 导入新数据 - 先插入周期，获取新生成的 ID
            val insertedCycleIds = cycleRepository.insertAllCycles(cycles)
            val cyclesWithIds = cycles.zip(insertedCycleIds) { cycle, newId ->
                cycle.copy(id = newId)
            }

            // 更新日常记录的 cycleId 为新生成的 ID
            val originalStartDateToNewId = cyclesWithIds.associate { it.startDate to it.id }
            val recordsWithUpdatedCycleIds = dailyRecords.map { record ->
                val originalCycle = cycles.find { cycle ->
                    record.cycleId?.let { cycle.id == it } == true
                }
                val newCycleId = originalCycle?.startDate?.let { originalStartDateToNewId[it] }
                record.copy(cycleId = newCycleId)
            }

            // 插入日常记录
            cycleRepository.insertAllDailyRecords(recordsWithUpdatedCycleIds)
        }

        // 重新安排通知
        tryRescheduleNotification()

        // 结果仅用于展示数量统计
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

    /**
     * 合并模式导入
     */
    private suspend fun importMerge(cycles: List<Cycle>, dailyRecords: List<DailyRecord>) {
        // 获取现有数据
        val existingCycles = cycleRepository.getAllCyclesOnce()
        val existingRecords = cycleRepository.getAllDailyRecordsOnce()

        // 现有数据的日期集合
        val existingCycleDates = existingCycles.map { it.startDate }.toSet()
        val existingRecordDates = existingRecords.map { it.date }.toSet()

        // 筛选出新的周期（startDate 不存在的）
        val newCycles = cycles.filter { it.startDate !in existingCycleDates }

        val newCyclesWithIds = database.withTransaction {
            // 插入新周期
            val insertedCycleIds = cycleRepository.insertAllCycles(newCycles)
            val withIds = newCycles.zip(insertedCycleIds) { cycle, newId ->
                cycle.copy(id = newId)
            }

            // 构建完整的 startDate -> cycleId 映射（包含旧的和新的）
            val allCycles = existingCycles + withIds
            val startDateToCycleId = allCycles.associate { it.startDate to it.id }

            // 筛选出新的日常记录，同时更新它们的 cycleId
            val newRecords = dailyRecords
                .filter { it.date !in existingRecordDates }
                .map { record ->
                    // 找到这条记录对应的原始周期
                    val originalCycle = cycles.find { cycle ->
                        record.cycleId?.let { cycle.id == it } == true
                    }
                    // 通过原始周期的 startDate 查找新的 cycleId
                    val newCycleId = originalCycle?.startDate?.let { startDateToCycleId[it] }
                    record.copy(cycleId = newCycleId)
                }

            // 插入新的日常记录
            cycleRepository.insertAllDailyRecords(newRecords)
            Pair(withIds, newRecords)
        }

        // 重新安排通知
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

    /**
     * 重排提醒并刷新"下次提醒"快照。
     * 所有"改设置 → 重排"都走这里（而不是直接调 notificationScheduler），
     * 保证调度记录与页面展示同步更新。
     */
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

    /** 应用锁开关：开启必须先走 PIN 设置流程（由 UI 层负责导航），这里只负责落库 */
    fun toggleAppLock(enabled: Boolean) {
        saveSettings(transform = { it.copy(appLockEnabled = enabled) })
    }

    fun updateAppLockDelay(minutes: Int) {
        saveSettings(transform = { it.copy(appLockDelayMinutes = minutes) })
    }

    fun toggleAppLockBiometric(enabled: Boolean) {
        saveSettings(transform = { it.copy(appLockBiometricEnabled = enabled) })
    }

    /** 验证当前 PIN（关闭应用锁等场景），失败计入递增锁定计数 */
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

    /**
     * 动态取色（Material You）开关。
     *
     * 只落库，不重排通知：主题在 MainActivity 根组合读同一份设置流，写库成功即全局换色板，
     * 不需要重启 Activity 或额外的"应用"动作。
     */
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
                // 删除所有周期和日常记录数据
                cycleRepository.deleteAllDailyRecords()
                cycleRepository.deleteAllCycles()
                // 取消所有通知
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

    /**
     * 重置应用锁：删除 PIN、清失败次数与锁定倒计时，并关闭应用锁与生物识别开关。
     *
     * 「忘记 PIN → 清除并重置」是锁门上唯一的出路（字符串承诺"清除全部应用数据并重置应用锁"）：
     * 只清记录不清锁会把人锁在门外——置 isUnlocked 只是本进程的临时豁免，appLockEnabled 仍为
     * true 时切后台/重启后照样弹锁屏，而 PIN 已被用户遗忘，形成死循环（FLAG_SECURE 也继续生效）。
     * 与「数据管理 → 清除所有数据」区分：后者只清记录，不动锁。
     */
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

    /** 读设置失败：页面必须给"重试"出口，而不是永久停在加载中 */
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

/**
 * 设置页的弹层/导入导出/处理中状态（单一不可变快照）。
 *
 * 与数据态 [SettingsUiState] 分开：数据态来自设置流（可由 [SettingsViewModel.uiState] 重建），
 * 这些是一次性交互状态，只能由用户动作和异步任务改写。
 */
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
