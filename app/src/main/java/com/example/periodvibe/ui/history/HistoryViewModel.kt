package com.example.periodvibe.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.BackfillPeriodUseCase
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.domain.usecase.GetHistoryDataUseCase
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.domain.usecase.UpdatePeriodDatesUseCase
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val getHistoryDataUseCase: GetHistoryDataUseCase,
    private val saveRecordUseCase: SaveRecordUseCase,
    private val backfillPeriodUseCase: BackfillPeriodUseCase,
    private val updatePeriodDatesUseCase: UpdatePeriodDatesUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val _historyData = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val historyData: StateFlow<HistoryUiState> = _historyData.asStateFlow()

    private val _selectedCycleId = MutableStateFlow<Long?>(null)
    val selectedCycleId: StateFlow<Long?> = _selectedCycleId.asStateFlow()

    private val _showDeleteDialog = MutableStateFlow<Long?>(null)
    val showDeleteDialog: StateFlow<Long?> = _showDeleteDialog.asStateFlow()

    private val _showDeleteRecordDialog = MutableStateFlow<Long?>(null)
    val showDeleteRecordDialog: StateFlow<Long?> = _showDeleteRecordDialog.asStateFlow()

    private val _showEditDialog = MutableStateFlow<com.example.periodvibe.domain.model.DailyRecord?>(null)
    val showEditDialog: StateFlow<com.example.periodvibe.domain.model.DailyRecord?> = _showEditDialog.asStateFlow()

    // 空态"去记录"就地弹的记录抽屉（不再回首页）
    private val _showRecordSheet = MutableStateFlow(false)
    val showRecordSheet: StateFlow<Boolean> = _showRecordSheet.asStateFlow()

    // 编辑模式状态
    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()

    // 多选选中的周期
    private val _selectedCycles = MutableStateFlow<Set<Long>>(emptySet())
    val selectedCycles: StateFlow<Set<Long>> = _selectedCycles.asStateFlow()

    // 批量删除确认弹窗
    private val _showDeleteSelectedDialog = MutableStateFlow(false)
    val showDeleteSelectedDialog: StateFlow<Boolean> = _showDeleteSelectedDialog.asStateFlow()

    // 补记经期对话框（独立入口：开始日 + 结束日）
    private val _showBackfillDialog = MutableStateFlow(false)
    val showBackfillDialog: StateFlow<Boolean> = _showBackfillDialog.asStateFlow()

    // 编辑经期起止日：非空 = 打开对话框，值为目标经期（含其每日记录）
    private val _editPeriodTarget = MutableStateFlow<CycleWithRecords?>(null)
    val editPeriodTarget: StateFlow<CycleWithRecords?> = _editPeriodTarget.asStateFlow()

    // 错误消息资源 ID，用于 Snackbar 反馈
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    init {
        loadHistoryData()
    }

    private fun loadHistoryData() {
        viewModelScope.launch {
            getHistoryDataUseCase().collect { data ->
                _historyData.value = HistoryUiState.Success(
                    cycles = data.cycles,
                    totalCycles = data.totalCycles,
                    hasData = data.hasData,
                    avgCycleLength = data.avgCycleLength,
                    longestCycle = data.longestCycle,
                    shortestCycle = data.shortestCycle,
                    avgPeriodLength = data.avgPeriodLength
                )
            }
        }
    }

    fun selectCycle(cycleId: Long) {
        _selectedCycleId.value = cycleId
    }

    fun deselectCycle() {
        _selectedCycleId.value = null
    }

    fun showDeleteDialog(cycleId: Long) {
        _showDeleteDialog.value = cycleId
    }

    fun hideDeleteDialog() {
        _showDeleteDialog.value = null
    }

    fun showDeleteRecordDialog(recordId: Long) {
        _showDeleteRecordDialog.value = recordId
    }

    fun hideDeleteRecordDialog() {
        _showDeleteRecordDialog.value = null
    }

    fun showEditDialog(record: com.example.periodvibe.domain.model.DailyRecord) {
        _showEditDialog.value = record
    }

    fun hideEditDialog() {
        _showEditDialog.value = null
    }

    fun showRecordSheet() {
        _showRecordSheet.value = true
    }

    fun hideRecordSheet() {
        _showRecordSheet.value = false
    }

    /**
     * 空态"去记录"保存：AUTO 模式——空态没有任何周期，use case 会先开新周期再落记录
     * （与首页缺省记录路径同一条）。历史数据是 Flow 订阅，落库后列表自动刷新。
     */
    fun saveDailyRecord(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        viewModelScope.launch {
            saveRecordUseCase(date, RecordMode.AUTO, flowLevel, symptoms, mood, note)
                .onSuccess {
                    hideRecordSheet()
                    notificationScheduler.rescheduleAllNotifications()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    hideRecordSheet()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        }
    }

    fun deleteCycle(cycleId: Long) {
        viewModelScope.launch {
            try {
                getHistoryDataUseCase.deleteCycle(cycleId)
                _showDeleteDialog.value = null
                if (_selectedCycleId.value == cycleId) {
                    _selectedCycleId.value = null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = com.example.periodvibe.R.string.error_delete_failed
            }
        }
    }

    fun deleteDailyRecord(recordId: Long) {
        viewModelScope.launch {
            try {
                getHistoryDataUseCase.deleteDailyRecord(recordId)
                _showDeleteRecordDialog.value = null
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = com.example.periodvibe.R.string.error_delete_failed
            }
        }
    }

    fun updateDailyRecord(record: com.example.periodvibe.domain.model.DailyRecord) {
        viewModelScope.launch {
            try {
                getHistoryDataUseCase.updateDailyRecord(record)
                _showEditDialog.value = null
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = periodEditErrorRes(e)
            }
        }
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    fun toggleEditMode() {
        _isEditMode.value = !_isEditMode.value
        if (!_isEditMode.value) {
            _selectedCycles.value = emptySet()
        }
    }

    // 长按周期：进入编辑模式并选中该周期（替代直接弹删除确认，避免误触）
    fun enterEditModeWithSelection(cycleId: Long) {
        _isEditMode.value = true
        _selectedCycles.value = setOf(cycleId)
    }

    fun toggleCycleSelection(cycleId: Long) {
        val current = _selectedCycles.value.toMutableSet()
        if (current.contains(cycleId)) {
            current.remove(cycleId)
        } else {
            current.add(cycleId)
        }
        _selectedCycles.value = current
    }

    fun showDeleteSelectedDialog() {
        _showDeleteSelectedDialog.value = true
    }

    fun hideDeleteSelectedDialog() {
        _showDeleteSelectedDialog.value = false
    }

    fun deleteSelectedCycles() {
        viewModelScope.launch {
            val targets = _selectedCycles.value
            // 这一轮会不会把历史删空：删空时"退出编辑态"要和"数据变空"落在同一帧，
            // 否则历史页的退场层会先退回浏览态列表，读作"先到有数据再到无数据"
            val willEmpty = historyData.value
                .let { it is HistoryUiState.Success && it.cycles.isNotEmpty() && it.cycles.size == targets.size }
            try {
                getHistoryDataUseCase.deleteCycles(targets.toList())
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = com.example.periodvibe.R.string.error_delete_failed
            }
            _selectedCycles.value = emptySet()
            if (willEmpty) {
                // 等数据流确认已经变空（正常只差几毫秒，超时也不卡住界面）
                withTimeoutOrNull(300) {
                    historyData.first { it is HistoryUiState.Success && !it.hasData }
                }
            }
            _isEditMode.value = false
            _showDeleteSelectedDialog.value = false
        }
    }

    fun clearSelection() {
        _selectedCycles.value = emptySet()
    }

    // ==================== 补记经期 / 编辑经期起止日 ====================

    fun showBackfillDialog() {
        _showBackfillDialog.value = true
    }

    fun hideBackfillDialog() {
        _showBackfillDialog.value = false
    }

    fun backfillPeriod(startDate: LocalDate, endDate: LocalDate) {
        viewModelScope.launch {
            backfillPeriodUseCase(startDate, endDate)
                .onSuccess {
                    hideBackfillDialog()
                    notificationScheduler.rescheduleAllNotifications()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        }
    }

    /** 打开某次经期的起止日编辑框；数据已随 historyData 在内存里，不必再查库 */
    fun showEditPeriod(cycleId: Long) {
        val data = _historyData.value as? HistoryUiState.Success ?: return
        _editPeriodTarget.value = data.cycles.firstOrNull { it.cycle.id == cycleId }
    }

    fun hideEditPeriod() {
        _editPeriodTarget.value = null
    }

    fun updatePeriodDates(
        cycleId: Long,
        startDate: LocalDate,
        endDate: LocalDate?
    ) {
        viewModelScope.launch {
            updatePeriodDatesUseCase(cycleId, startDate, endDate)
                .onSuccess {
                    hideEditPeriod()
                    notificationScheduler.rescheduleAllNotifications()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        }
    }
}

sealed class HistoryUiState {
    object Loading : HistoryUiState()
    data class Success(
        val cycles: List<com.example.periodvibe.domain.usecase.CycleWithRecords>,
        val totalCycles: Int,
        val hasData: Boolean,
        val avgCycleLength: Int? = null,
        val longestCycle: Int? = null,
        val shortestCycle: Int? = null,
        val avgPeriodLength: Int? = null
    ) : HistoryUiState()
}
