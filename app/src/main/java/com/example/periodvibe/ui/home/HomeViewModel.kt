package com.example.periodvibe.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.ActivePeriod
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.GetActivePeriodUseCase
import com.example.periodvibe.domain.usecase.GetHomeDataUseCase
import com.example.periodvibe.utils.NotificationScheduler
import com.example.periodvibe.ui.periodEditErrorRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getHomeDataUseCase: GetHomeDataUseCase,
    private val cycleRepository: CycleRepository,
    private val saveRecordUseCase: com.example.periodvibe.domain.usecase.SaveRecordUseCase,
    private val endCycleUseCase: com.example.periodvibe.domain.usecase.EndCycleUseCase,
    private val getActivePeriodUseCase: GetActivePeriodUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val _homeData = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val homeData: StateFlow<HomeUiState> = _homeData.asStateFlow()

    private val _showRecordSheet = MutableStateFlow(false)
    val showRecordSheet: StateFlow<Boolean> = _showRecordSheet.asStateFlow()

    private val _showNewCycleSheet = MutableStateFlow(false)
    val showNewCycleSheet: StateFlow<Boolean> = _showNewCycleSheet.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _recordMode = MutableStateFlow<RecordMode>(RecordMode.AUTO)
    val recordMode: StateFlow<RecordMode> = _recordMode.asStateFlow()

    private val _existingRecord = MutableStateFlow<com.example.periodvibe.domain.model.DailyRecord?>(null)
    val existingRecord: StateFlow<com.example.periodvibe.domain.model.DailyRecord?> = _existingRecord.asStateFlow()

    /** 结束经期对话框的上下文（开始日 + 已记录经期日）；非空即显示对话框 */
    private val _endPeriodInfo = MutableStateFlow<ActivePeriod?>(null)
    val endPeriodInfo: StateFlow<ActivePeriod?> = _endPeriodInfo.asStateFlow()

    private val _showNewCycleConfirmation = MutableStateFlow(false)
    val showNewCycleConfirmation: StateFlow<Boolean> = _showNewCycleConfirmation.asStateFlow()

    private var pendingNewCycleDate: LocalDate? = null
    private var pendingNewCycleFlowLevel: FlowLevel? = null
    private var pendingNewCycleSymptoms: Set<Symptom> = emptySet()
    private var pendingNewCycleMood: Mood? = null
    private var pendingNewCycleNote: String? = null

    private var loadJob: Job? = null

    // 错误消息资源 ID，用于 Snackbar 反馈
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    init {
        loadHomeData()
    }

    private fun loadHomeData() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            getHomeDataUseCase().collect { data ->
                _homeData.value = if (data.cycleInfo != null) {
                    HomeUiState.Success(
                        cycleDay = data.cycleInfo.dayInCycle,
                        daysUntilPeriod = data.cycleInfo.daysUntilNextPeriod ?: 0,
                        phase = data.cycleInfo.phase,
                        totalCycles = data.totalCycles,
                        hasData = data.hasData,
                        hasCurrentCycle = data.cycleInfo.cycle.isCurrentCycle,
                        cycleLength = data.cycleLength,
                        periodLength = data.periodLength,
                        daysUntilNextPhase = data.daysUntilNextPhase,
                        nextPhase = data.nextPhase,
                        ovulationDate = data.ovulationDate,
                        overdueDays = data.overdueDays,
                        hasTodayRecord = data.hasTodayRecord,
                        confidence = data.confidence,
                        confidenceSampleCount = data.confidenceSampleCount,
                        suggestEndPeriod = data.suggestEndPeriod
                    )
                } else {
                    HomeUiState.NoData
                }
            }
        }
    }

    fun showRecordSheet(date: LocalDate = LocalDate.now()) {
        _selectedDate.value = date
        viewModelScope.launch {
            val record = cycleRepository.getDailyRecordByDate(date)
            _existingRecord.value = record
            _recordMode.value = if (record != null) RecordMode.EDIT else RecordMode.AUTO
        }
        _showRecordSheet.value = true
    }

    fun hideRecordSheet() {
        _showRecordSheet.value = false
        _existingRecord.value = null
    }

    fun showNewCycleSheet(date: LocalDate = LocalDate.now()) {
        _selectedDate.value = date
        _existingRecord.value = null // 新周期不应该显示为编辑记录
        _showNewCycleSheet.value = true
    }

    fun hideNewCycleSheet() {
        _showNewCycleSheet.value = false
        _existingRecord.value = null
    }

    fun saveDailyRecord(
        date: LocalDate,
        flowLevel: com.example.periodvibe.domain.model.FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        viewModelScope.launch {
            saveRecordUseCase(date, _recordMode.value, flowLevel, symptoms, mood, note, _existingRecord.value)
                .onSuccess {
                    hideRecordSheet()
                    refresh()
                    notificationScheduler.rescheduleAllNotifications()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        }
    }

    fun saveNewCycle(
        date: LocalDate,
        flowLevel: com.example.periodvibe.domain.model.FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        viewModelScope.launch {
            val hasActiveCycle = cycleRepository.getActiveCycle() != null
            if (hasActiveCycle) {
                pendingNewCycleDate = date
                pendingNewCycleFlowLevel = flowLevel
                pendingNewCycleSymptoms = symptoms
                pendingNewCycleMood = mood
                pendingNewCycleNote = note
                _showNewCycleConfirmation.value = true
            } else {
                saveNewCycleInternal(date, flowLevel, symptoms, mood, note)
            }
        }
    }

    fun confirmNewCycle() {
        val date = pendingNewCycleDate ?: return
        val flowLevel = pendingNewCycleFlowLevel
        val symptoms = pendingNewCycleSymptoms
        val mood = pendingNewCycleMood
        val note = pendingNewCycleNote
        viewModelScope.launch {
            saveNewCycleInternal(date, flowLevel, symptoms, mood, note)
            _showNewCycleConfirmation.value = false
            pendingNewCycleDate = null
            pendingNewCycleFlowLevel = null
            pendingNewCycleSymptoms = emptySet()
            pendingNewCycleMood = null
            pendingNewCycleNote = null
        }
    }

    fun cancelNewCycle() {
        _showNewCycleConfirmation.value = false
        pendingNewCycleDate = null
        pendingNewCycleFlowLevel = null
        pendingNewCycleSymptoms = emptySet()
        pendingNewCycleMood = null
        pendingNewCycleNote = null
    }

    private suspend fun saveNewCycleInternal(
        date: LocalDate,
        flowLevel: com.example.periodvibe.domain.model.FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        saveRecordUseCase(date, RecordMode.NEW_CYCLE, flowLevel, symptoms, mood, note)
            .onSuccess {
                hideNewCycleSheet()
                refresh()
                notificationScheduler.rescheduleAllNotifications()
            }
            .onFailure { e ->
                e.printStackTrace()
                _errorMessage.value = periodEditErrorRes(e)
            }
    }

    fun showEndCycleDialog() {
        viewModelScope.launch {
            _endPeriodInfo.value = getActivePeriodUseCase()
        }
    }

    fun hideEndCycleDialog() {
        _endPeriodInfo.value = null
    }

    /** @param endDate 用户选定的经期结束日（默认今天，最晚今天） */
    fun endCycle(endDate: LocalDate) {
        viewModelScope.launch {
            endCycleUseCase(endDate)
                .onSuccess {
                    hideEndCycleDialog()
                    refresh()
                    notificationScheduler.rescheduleAllNotifications()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = com.example.periodvibe.R.string.error_end_cycle_failed
                }
        }
    }

    fun refresh() {
        loadHomeData()
    }

    fun consumeError() {
        _errorMessage.value = null
    }
}

sealed class HomeUiState {
    object Loading : HomeUiState()
    object NoData : HomeUiState()
    data class Success(
        val cycleDay: Int,
        val daysUntilPeriod: Int,
        val phase: com.example.periodvibe.domain.model.CyclePhase,
        val totalCycles: Int,
        val hasData: Boolean,
        val hasCurrentCycle: Boolean,
        val cycleLength: Int,
        val periodLength: Int,
        val daysUntilNextPhase: Int,
        val nextPhase: com.example.periodvibe.domain.model.CyclePhase?,
        val ovulationDate: java.time.LocalDate?,
        // 预测已过经期开始日的推迟天数（>0 有效）
        val overdueDays: Int? = null,
        // 今天是否已有记录（记录入口的图标据此在 + / 铅笔之间换形）
        val hasTodayRecord: Boolean = false,
        // 预测可信度（样本不足时为 null，首页不展示）
        val confidence: com.example.periodvibe.domain.model.Prediction.ConfidenceLevel? = null,
        val confidenceSampleCount: Int = 0,
        // 经期已超过预测长度 +2 天：首页提示"是否已结束"
        val suggestEndPeriod: Boolean = false
    ) : HomeUiState()
}
