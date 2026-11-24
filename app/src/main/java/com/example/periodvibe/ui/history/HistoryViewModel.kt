package com.example.periodvibe.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.R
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
import kotlinx.coroutines.flow.catch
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

    // 删除中的忙态：确认框按钮据此禁用，避免重复提交同一批删除
    private val _isDeleting = MutableStateFlow(false)
    val isDeleting: StateFlow<Boolean> = _isDeleting.asStateFlow()

    // 删除失败的原因：落在确认框内而不是 Snackbar——Snackbar 挂在页面 Scaffold 上，
    // 会被 AlertDialog 的独立窗口 + 遮罩压住，用户什么都看不到
    private val _deleteError = MutableStateFlow<Int?>(null)
    val deleteError: StateFlow<Int?> = _deleteError.asStateFlow()

    init {
        loadHistoryData()
    }

    /**
     * 订阅历史数据。
     *
     * 失败必须落到 [HistoryUiState.Error]：没有 catch 时，Room/IO 异常会在
     * viewModelScope 里变成未捕获异常（崩），或者让状态永远停在 Loading（转圈不动）。
     */
    private fun loadHistoryData() {
        _historyData.value = HistoryUiState.Loading
        viewModelScope.launch {
            getHistoryDataUseCase()
                .catch { e ->
                    e.printStackTrace()
                    _historyData.value = HistoryUiState.Error(R.string.error_load_failed)
                }
                .collect { data ->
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

    /** 错误态里的「重试」 */
    fun retry() = loadHistoryData()

    fun selectCycle(cycleId: Long) {
        _selectedCycleId.value = cycleId
    }

    fun deselectCycle() {
        _selectedCycleId.value = null
    }

    fun showDeleteDialog(cycleId: Long) {
        _deleteError.value = null
        _showDeleteDialog.value = cycleId
    }

    fun hideDeleteDialog() {
        _deleteError.value = null
        _showDeleteDialog.value = null
    }

    fun showDeleteRecordDialog(recordId: Long) {
        _deleteError.value = null
        _showDeleteRecordDialog.value = recordId
    }

    fun hideDeleteRecordDialog() {
        _deleteError.value = null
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
        if (_isDeleting.value) return
        viewModelScope.launch {
            _isDeleting.value = true
            _deleteError.value = null
            try {
                getHistoryDataUseCase.deleteCycle(cycleId)
                _showDeleteDialog.value = null
                if (_selectedCycleId.value == cycleId) {
                    _selectedCycleId.value = null
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // 对话框保持打开：原因写在框内（Snackbar 会被对话框窗口压住），用户可原地重试
                _deleteError.value = R.string.error_delete_failed
            } finally {
                _isDeleting.value = false
            }
        }
    }

    fun deleteDailyRecord(recordId: Long) {
        if (_isDeleting.value) return
        viewModelScope.launch {
            _isDeleting.value = true
            _deleteError.value = null
            try {
                getHistoryDataUseCase.deleteDailyRecord(recordId)
                _showDeleteRecordDialog.value = null
            } catch (e: Exception) {
                e.printStackTrace()
                _deleteError.value = R.string.error_delete_failed
            } finally {
                _isDeleting.value = false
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
        _deleteError.value = null
        _showDeleteSelectedDialog.value = true
    }

    fun hideDeleteSelectedDialog() {
        _deleteError.value = null
        _showDeleteSelectedDialog.value = false
    }

    fun deleteSelectedCycles() {
        if (_isDeleting.value) return
        viewModelScope.launch {
            val targets = _selectedCycles.value
            // 这一轮会不会把历史删空：删空时"退出编辑态"要和"数据变空"落在同一帧，
            // 否则历史页的退场层会先退回浏览态列表，读作"先到有数据再到无数据"
            val willEmpty = historyData.value
                .let { it is HistoryUiState.Success && it.cycles.isNotEmpty() && it.cycles.size == targets.size }
            _isDeleting.value = true
            _deleteError.value = null
            val deleted = try {
                getHistoryDataUseCase.deleteCycles(targets.toList())
                true
            } catch (e: Exception) {
                e.printStackTrace()
                // 失败时**保留**选择与编辑态：清空会让用户重新勾一遍
                _deleteError.value = R.string.error_delete_failed
                false
            } finally {
                _isDeleting.value = false
            }
            if (!deleted) return@launch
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

    /** 补记对话框的默认开始日（往前看 30 天）：口径留在状态层，屏幕不再写魔法天数 */
    fun defaultBackfillStartDate(): LocalDate = LocalDate.now().minusDays(DefaultBackfillLookbackDays)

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

    /**
     * 读取失败。M3 要求错误态必须给出恢复路径：错误体提供「重试」
     * （[HistoryViewModel.retry]）+「补记过去的经期」备用出口。
     */
    data class Error(val messageRes: Int) : HistoryUiState()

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

/** 补记经期的默认回看天数（对话框初始开始日 = 今天 − 本值） */
private const val DefaultBackfillLookbackDays = 30L
