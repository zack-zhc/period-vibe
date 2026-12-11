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
import com.example.periodvibe.domain.usecase.HistoryData
import com.example.periodvibe.domain.usecase.UpdatePeriodDatesUseCase
import com.example.periodvibe.ui.components.OccupiedPeriodRange
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    private val refreshTrigger = MutableStateFlow(0)

    val uiState: StateFlow<HistoryDetailUiState> = combine(cycleId, refreshTrigger) { id, _ -> id }
        .filterNotNull()
        .flatMapLatest { id ->
            getHistoryDataUseCase()
                .map { data -> data.toUiState(id) }
                .onStart { emit(HistoryDetailUiState.Loading) }
                .catch { e ->
                    e.printStackTrace()
                    emit(HistoryDetailUiState.Error(R.string.error_load_failed))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryDetailUiState.Loading
        )

    private val _screenState = MutableStateFlow(HistoryDetailScreenState())
    val screenState: StateFlow<HistoryDetailScreenState> = _screenState.asStateFlow()

    private val _deleteError = MutableStateFlow<Int?>(null)
    val deleteError: StateFlow<Int?> = _deleteError.asStateFlow()

    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    /** 导航参数只负责"看哪一次经期"；重复调用同一 id 不重建数据流。 */
    fun bind(id: Long) {
        if (cycleId.value == id) return
        cycleId.value = id
    }

    /** 读取失败后的重试：递增触发器，重新订阅同一条数据流 */
    fun retry() {
        refreshTrigger.update { it + 1 }
    }

    // ==================== 删除这次经期 ====================

    fun requestDeleteCycle() {
        _deleteError.value = null
        _screenState.update { it.copy(showDeleteCycleDialog = true) }
    }

    fun hideDeleteCycleDialog() {
        _deleteError.value = null
        _screenState.update { it.copy(showDeleteCycleDialog = false) }
    }

    fun confirmDeleteCycle() {
        val id = cycleId.value ?: return
        if (_screenState.value.isDeleting) return
        viewModelScope.launch {
            _screenState.update { it.copy(isDeleting = true) }
            _deleteError.value = null
            try {
                getHistoryDataUseCase.deleteCycle(id)
                _screenState.update {
                    it.copy(showDeleteCycleDialog = false, isDeleting = false, isDeleted = true)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _screenState.update { it.copy(isDeleting = false) }
                _deleteError.value = R.string.error_delete_failed
            }
        }
    }

    // ==================== 每日记录 ====================

    fun requestDeleteRecord(recordId: Long) {
        _deleteError.value = null
        _screenState.update { it.copy(showDeleteRecordDialog = recordId) }
    }

    fun hideDeleteRecordDialog() {
        _deleteError.value = null
        _screenState.update { it.copy(showDeleteRecordDialog = null) }
    }

    fun confirmDeleteRecord(recordId: Long) {
        if (_screenState.value.isDeleting) return
        viewModelScope.launch {
            _screenState.update { it.copy(isDeleting = true) }
            _deleteError.value = null
            try {
                getHistoryDataUseCase.deleteDailyRecord(recordId)
                _screenState.update {
                    it.copy(showDeleteRecordDialog = null, isDeleting = false)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _screenState.update { it.copy(isDeleting = false) }
                _deleteError.value = R.string.error_delete_failed
            }
        }
    }

    fun requestEditRecord(record: DailyRecord) {
        _screenState.update { it.copy(editRecord = record) }
    }

    fun hideEditRecord() {
        _screenState.update { it.copy(editRecord = null) }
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
                hideEditRecord()
            } catch (e: Exception) {
                e.printStackTrace()
                _errorMessage.value = periodEditErrorRes(e)
            }
        }
    }

    // ==================== 调整起止日 ====================

    fun requestEditPeriod() {
        _screenState.update { it.copy(showEditPeriod = true) }
    }

    fun hideEditPeriod() {
        _screenState.update { it.copy(showEditPeriod = false) }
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

    private fun HistoryData.toUiState(id: Long): HistoryDetailUiState {
        val cycle = cycles.firstOrNull { it.cycle.id == id }
            ?: return HistoryDetailUiState.NotFound
        return HistoryDetailUiState.Success(
            cycle = cycle,
            occupiedRanges = cycles
                .filterNot { it.cycle.id == id }
                .map {
                    OccupiedPeriodRange(
                        start = it.cycle.startDate,
                        end = it.cycle.endDate ?: LocalDate.now()
                    )
                },
            totalCycles = totalCycles
        )
    }
}

data class HistoryDetailScreenState(
    val showDeleteCycleDialog: Boolean = false,
    val showDeleteRecordDialog: Long? = null,
    val editRecord: DailyRecord? = null,
    val showEditPeriod: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false
)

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
