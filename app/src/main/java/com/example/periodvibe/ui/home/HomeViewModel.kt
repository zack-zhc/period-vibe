package com.example.periodvibe.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.ActivePeriod
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.HomeWeekBar
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.EndCycleUseCase
import com.example.periodvibe.domain.usecase.GetActivePeriodUseCase
import com.example.periodvibe.domain.usecase.GetDailyRecordByDateUseCase
import com.example.periodvibe.domain.usecase.GetHomeDataUseCase
import com.example.periodvibe.domain.usecase.GetHomeDataUseCase.HomeData
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getHomeDataUseCase: GetHomeDataUseCase,
    private val getDailyRecordByDateUseCase: GetDailyRecordByDateUseCase,
    private val saveRecordUseCase: SaveRecordUseCase,
    private val endCycleUseCase: EndCycleUseCase,
    private val getActivePeriodUseCase: GetActivePeriodUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val refreshRequests = MutableStateFlow(0L)

    val homeData: StateFlow<HomeUiState> = refreshRequests
        .flatMapLatest {
            getHomeDataUseCase()
                .map { data -> data.toUiState() }
                .catch { e ->
                    e.printStackTrace()
                    emit(HomeUiState.Error(R.string.error_load_failed))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    private val _screenState = MutableStateFlow(HomeScreenState())
    val screenState: StateFlow<HomeScreenState> = _screenState.asStateFlow()

    private var pendingNewCycleDate: LocalDate? = null
    private var pendingNewCycleFlowLevel: FlowLevel? = null
    private var pendingNewCycleSymptoms: Set<Symptom> = emptySet()
    private var pendingNewCycleMood: Mood? = null
    private var pendingNewCycleNote: String? = null

    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    private val _messageRes = MutableStateFlow<Int?>(null)
    val messageRes: StateFlow<Int?> = _messageRes.asStateFlow()

    init {
        scheduleDateRolloverRefresh()
    }

    private fun HomeData.toUiState(): HomeUiState = if (cycleInfo != null) {
        HomeUiState.Success(
            today = today,
            cycleDay = cycleInfo.dayInCycle,
            daysUntilPeriod = cycleInfo.daysUntilNextPeriod ?: 0,
            phase = cycleInfo.phase,
            hasCurrentCycle = cycleInfo.cycle.isCurrentCycle,
            cycleLength = cycleLength,
            periodLength = periodLength,
            phaseStartDay = phaseStartDay,
            phaseLength = (phaseEndDay - phaseStartDay + 1).coerceAtLeast(1),
            lutealPhase = lutealPhase,
            ovulationDate = ovulationDate,
            overdueDays = overdueDays,
            hasTodayRecord = hasTodayRecord,
            weekBars = weekBars,
            weekRecords = weekRecords,
            confidence = confidence,
            confidenceSampleCount = confidenceSampleCount,
            suggestEndPeriod = suggestEndPeriod
        )
    } else {
        HomeUiState.NoData(today = today)
    }

    private fun requestHomeData() {
        refreshRequests.update { it + 1 }
    }

    private fun scheduleDateRolloverRefresh() {
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.now()
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                val waitMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
                delay(waitMillis)
                requestHomeData()
            }
        }
    }

    fun showRecordSheet(date: LocalDate = LocalDate.now()) {
        _screenState.update {
            it.copy(
                selectedDate = date,
                showRecordSheet = true,
                existingRecord = null,
                recordMode = RecordMode.AUTO
            )
        }
        viewModelScope.launch {
            val record = getDailyRecordByDateUseCase(date)
            _screenState.update { current ->
                if (current.showRecordSheet && current.selectedDate == date) {
                    current.copy(
                        existingRecord = record,
                        recordMode = if (record != null) RecordMode.EDIT else RecordMode.AUTO
                    )
                } else {
                    current
                }
            }
        }
    }

    fun hideRecordSheet() {
        _screenState.update { it.copy(showRecordSheet = false, existingRecord = null) }
    }

    fun showNewCycleSheet(date: LocalDate = LocalDate.now()) {
        _screenState.update {
            it.copy(selectedDate = date, existingRecord = null, showNewCycleSheet = true)
        }
    }

    fun hideNewCycleSheet() {
        _screenState.update { it.copy(showNewCycleSheet = false, existingRecord = null) }
    }

    fun saveDailyRecord(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        if (_screenState.value.isSaving) return
        _screenState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val current = _screenState.value
                saveRecordUseCase(
                    date,
                    current.recordMode,
                    flowLevel,
                    symptoms,
                    mood,
                    note,
                    current.existingRecord
                )
                    .onSuccess {
                        hideRecordSheet()
                        refresh()
                        notificationScheduler.rescheduleAllNotifications()
                        _messageRes.value = R.string.home_record_saved
                    }
                    .onFailure { e ->
                        e.printStackTrace()
                        _errorMessage.value = periodEditErrorRes(e)
                    }
            } finally {
                _screenState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun saveNewCycle(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        if (_screenState.value.isSaving) return
        viewModelScope.launch {
            val hasActiveCycle = getActivePeriodUseCase() != null
            if (hasActiveCycle) {
                pendingNewCycleDate = date
                pendingNewCycleFlowLevel = flowLevel
                pendingNewCycleSymptoms = symptoms
                pendingNewCycleMood = mood
                pendingNewCycleNote = note
                _screenState.update { it.copy(showNewCycleConfirmation = true) }
            } else {
                saveNewCycleInternal(date, flowLevel, symptoms, mood, note)
            }
        }
    }

    fun confirmNewCycle() {
        if (_screenState.value.isSaving) return
        val date = pendingNewCycleDate ?: return
        val flowLevel = pendingNewCycleFlowLevel
        val symptoms = pendingNewCycleSymptoms
        val mood = pendingNewCycleMood
        val note = pendingNewCycleNote
        viewModelScope.launch {
            saveNewCycleInternal(date, flowLevel, symptoms, mood, note)
            _screenState.update { it.copy(showNewCycleConfirmation = false) }
            pendingNewCycleDate = null
            pendingNewCycleFlowLevel = null
            pendingNewCycleSymptoms = emptySet()
            pendingNewCycleMood = null
            pendingNewCycleNote = null
        }
    }

    fun cancelNewCycle() {
        _screenState.update { it.copy(showNewCycleConfirmation = false) }
        pendingNewCycleDate = null
        pendingNewCycleFlowLevel = null
        pendingNewCycleSymptoms = emptySet()
        pendingNewCycleMood = null
        pendingNewCycleNote = null
    }

    private suspend fun saveNewCycleInternal(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        _screenState.update { it.copy(isSaving = true) }
        try {
            saveRecordUseCase(date, RecordMode.NEW_CYCLE, flowLevel, symptoms, mood, note)
                .onSuccess {
                    hideNewCycleSheet()
                    refresh()
                    notificationScheduler.rescheduleAllNotifications()
                    _messageRes.value = R.string.home_cycle_started
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        } finally {
            _screenState.update { it.copy(isSaving = false) }
        }
    }

    fun showEndCycleDialog() {
        viewModelScope.launch {
            val info = getActivePeriodUseCase()
            _screenState.update { it.copy(endPeriodInfo = info) }
        }
    }

    fun hideEndCycleDialog() {
        _screenState.update { it.copy(endPeriodInfo = null) }
    }

    fun endCycle(endDate: LocalDate) {
        if (_screenState.value.isSaving) return
        _screenState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                endCycleUseCase(endDate)
                    .onSuccess {
                        hideEndCycleDialog()
                        refresh()
                        notificationScheduler.rescheduleAllNotifications()
                        _messageRes.value = R.string.home_cycle_ended
                    }
                    .onFailure { e ->
                        e.printStackTrace()
                        _errorMessage.value = R.string.error_end_cycle_failed
                    }
            } finally {
                _screenState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun refresh() {
        requestHomeData()
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    fun consumeMessage() {
        _messageRes.value = null
    }
}

data class HomeScreenState(
    val showRecordSheet: Boolean = false,
    val showNewCycleSheet: Boolean = false,
    val showNewCycleConfirmation: Boolean = false,
    val selectedDate: LocalDate = LocalDate.now(),
    val recordMode: RecordMode = RecordMode.AUTO,
    val existingRecord: DailyRecord? = null,
    val endPeriodInfo: ActivePeriod? = null,
    val isSaving: Boolean = false
)

sealed class HomeUiState {
    object Loading : HomeUiState()

    data class Error(val messageRes: Int) : HomeUiState()

    data class NoData(val today: LocalDate) : HomeUiState()

    data class Success(
        val today: LocalDate,
        val cycleDay: Int,
        val daysUntilPeriod: Int,
        val phase: CyclePhase,
        val hasCurrentCycle: Boolean,
        val cycleLength: Int,
        val periodLength: Int,
        val phaseStartDay: Int,
        val phaseLength: Int,
        val lutealPhase: Int,
        val ovulationDate: LocalDate?,
        val overdueDays: Int? = null,
        val hasTodayRecord: Boolean = false,
        val weekBars: List<HomeWeekBar> = emptyList(),
        val weekRecords: Map<LocalDate, DailyRecord> = emptyMap(),
        val confidence: Prediction.ConfidenceLevel? = null,
        val confidenceSampleCount: Int = 0,
        val suggestEndPeriod: Boolean = false
    ) : HomeUiState()
}
