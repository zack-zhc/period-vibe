package com.example.periodvibe.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.domain.usecase.GetHistoryDataUseCase
import com.example.periodvibe.domain.usecase.UpdatePeriodDatesUseCase
import com.example.periodvibe.ui.components.OccupiedPeriodRange
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * 单次经期详情页的状态与动作。
 *
 * 数据只按 [cycleId] 从历史数据流里取：详情页不接收序列化传参的整对象，
 * 进程被杀后重建、或列表侧已改动数据，详情仍能自洽刷新。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryDetailViewModel @Inject constructor(
    private val getHistoryDataUseCase: GetHistoryDataUseCase,
    private val updatePeriodDatesUseCase: UpdatePeriodDatesUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val cycleId = MutableStateFlow<Long?>(null)

    private val _uiState =
        MutableStateFlow<HistoryDetailUiState>(HistoryDetailUiState.Loading)
    val uiState: StateFlow<HistoryDetailUiState> = _uiState.asStateFlow()

    // ---------------- 删除这次经期 ----------------
    private val _showDeleteCycleDialog = MutableStateFlow(false)
    val showDeleteCycleDialog: StateFlow<Boolean> = _showDeleteCycleDialog.asStateFlow()

    // ---------------- 删除单条每日记录 ----------------
    private val _showDeleteRecordDialog = MutableStateFlow<Long?>(null)
    val showDeleteRecordDialog: StateFlow<Long?> = _showDeleteRecordDialog.asStateFlow()

    // ---------------- 编辑单条每日记录 ----------------
    private val _editRecord = MutableStateFlow<DailyRecord?>(null)
    val editRecord: StateFlow<DailyRecord?> = _editRecord.asStateFlow()

    // ---------------- 调整经期起止日 ----------------
    private val _showEditPeriod = MutableStateFlow(false)
    val showEditPeriod: StateFlow<Boolean> = _showEditPeriod.asStateFlow()

    // ---------------- 通用 ----------------
    private val _isDeleting = MutableStateFlow(false)
    val isDeleting: StateFlow<Boolean> = _isDeleting.asStateFlow()

    private val _deleteError = MutableStateFlow<Int?>(null)
    val deleteError: StateFlow<Int?> = _deleteError.asStateFlow()

    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    private val _isDeleted = MutableStateFlow(false)
    val isDeleted: StateFlow<Boolean> = _isDeleted.asStateFlow()

    init {
        viewModelScope.launch {
            cycleId
                .filterNotNull()
                .flatMapLatest { id ->
                    getHistoryDataUseCase().map { data -> id to data }
                }
                .catch { e ->
                    e.printStackTrace()
                    _uiState.value = HistoryDetailUiState.Error(R.string.error_load_failed)
                }
                .collect { (id, data) ->
                    val cycle = data.cycles.firstOrNull { it.cycle.id == id }
                    _uiState.value = if (cycle == null) {
                        HistoryDetailUiState.NotFound
                    } else {
                        HistoryDetailUiState.Success(
                            cycle = cycle,
                            occupiedRanges = data.cycles
                                .filterNot { it.cycle.id == id }
                                .map {
                                    OccupiedPeriodRange(
                                        start = it.cycle.startDate,
                                        end = it.cycle.endDate ?: LocalDate.now()
                                    )
                                },
                            totalCycles = data.totalCycles
                        )
                    }
                }
        }
    }

    /** 导航参数只负责"看哪一次经期"；重复调用同一 id 不重建数据流。 */
    fun bind(id: Long) {
        if (cycleId.value == id) return
        _uiState.value = HistoryDetailUiState.Loading
        cycleId.value = id
    }

    /** 读取失败后的重试：置空再放回同一个 id，重新订阅数据流 */
    fun retry() {
        val id = cycleId.value ?: return
        cycleId.value = null
        _uiState.value = HistoryDetailUiState.Loading
        cycleId.value = id
    }

    // ==================== 删除这次经期 ====================

    fun requestDeleteCycle() {
        _deleteError.value = null
        _showDeleteCycleDialog.value = true
    }

    fun hideDeleteCycleDialog() {
        _deleteError.value = null
        _showDeleteCycleDialog.value = false
    }

    fun confirmDeleteCycle() {
        if (_isDeleting.value) return
        val id = cycleId.value ?: return
        viewModelScope.launch {
            _isDeleting.value = true
            _deleteError.value = null
            try {
                getHistoryDataUseCase.deleteCycle(id)
                _showDeleteCycleDialog.value = false
                // 由屏幕消费：返回列表/回到详情栏占位
                _isDeleted.value = true
            } catch (e: Exception) {
                e.printStackTrace()
                _deleteError.value = R.string.error_delete_failed
            } finally {
                _isDeleting.value = false
            }
        }
    }

    // ==================== 每日记录 ====================

    fun requestDeleteRecord(recordId: Long) {
        _deleteError.value = null
        _showDeleteRecordDialog.value = recordId
    }

    fun hideDeleteRecordDialog() {
        _deleteError.value = null
        _showDeleteRecordDialog.value = null
    }

    fun confirmDeleteRecord(recordId: Long) {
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

    fun requestEditRecord(record: DailyRecord) {
        _editRecord.value = record
    }

    fun hideEditRecord() {
        _editRecord.value = null
    }

    fun saveEditedRecord(
        record: DailyRecord,
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom>,
        mood: Mood?,
        note: String?
    ) {
        viewModelScope.launch {
            try {
                getHistoryDataUseCase.updateDailyRecord(
                    record.copy(
                        date = date,
                        flowLevel = flowLevel,
                        symptoms = symptoms,
                        mood = mood,
                        note = note
                    )
                )
                _editRecord.value = null
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = periodEditErrorRes(e)
            }
        }
    }

    // ==================== 调整起止日 ====================

    fun requestEditPeriod() {
        _showEditPeriod.value = true
    }

    fun hideEditPeriod() {
        _showEditPeriod.value = false
    }

    fun confirmEditPeriod(startDate: LocalDate, endDate: LocalDate?) {
        val id = cycleId.value ?: return
        viewModelScope.launch {
            updatePeriodDatesUseCase(id, startDate, endDate)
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

    fun consumeError() {
        _errorMessage.value = null
    }
}

sealed interface HistoryDetailUiState {

    data object Loading : HistoryDetailUiState

    data class Error(val messageRes: Int) : HistoryDetailUiState

    /** 这次经期已不存在（在别处被删除 / 外部导入覆盖）：页面给出返回出口，不空白。 */
    data object NotFound : HistoryDetailUiState

    data class Success(
        val cycle: CycleWithRecords,
        /** 其它经期的占用区间：调整起止日时做重叠校验（自己的区间不算重叠） */
        val occupiedRanges: List<OccupiedPeriodRange>,
        val totalCycles: Int
    ) : HistoryDetailUiState
}
