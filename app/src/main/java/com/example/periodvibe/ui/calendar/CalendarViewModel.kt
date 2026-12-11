package com.example.periodvibe.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.ActivePeriod
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.BackfillPeriodUseCase
import com.example.periodvibe.domain.usecase.GetActivePeriodUseCase
import com.example.periodvibe.domain.usecase.GetCalendarDataUseCase
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.periodEditErrorRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val getCalendarDataUseCase: GetCalendarDataUseCase,
    private val getHistoryDataUseCase: com.example.periodvibe.domain.usecase.GetHistoryDataUseCase,
    private val cycleRepository: CycleRepository,
    private val saveRecordUseCase: com.example.periodvibe.domain.usecase.SaveRecordUseCase,
    private val endCycleUseCase: com.example.periodvibe.domain.usecase.EndCycleUseCase,
    private val getActivePeriodUseCase: GetActivePeriodUseCase,
    private val backfillPeriodUseCase: BackfillPeriodUseCase
) : ViewModel() {

    private val _calendarPages = MutableStateFlow<Map<YearMonth, CalendarUiState>>(emptyMap())
    val calendarPages: StateFlow<Map<YearMonth, CalendarUiState>> = _calendarPages.asStateFlow()

    private val _screenState = MutableStateFlow(CalendarScreenState())
    val screenState: StateFlow<CalendarScreenState> = _screenState.asStateFlow()

    private var pendingNewCycleDate: LocalDate? = null
    private var pendingNewCycleFlowLevel: FlowLevel? = null
    private var pendingNewCycleSymptoms: Set<Symptom> = emptySet()
    private var pendingNewCycleMood: Mood? = null
    private var pendingNewCycleNote: String? = null

    private val _activeCycle = MutableStateFlow<com.example.periodvibe.domain.model.Cycle?>(null)
    val activeCycle: StateFlow<com.example.periodvibe.domain.model.Cycle?> = _activeCycle.asStateFlow()

    val historyCycles: StateFlow<List<CycleWithRecords>> = getHistoryDataUseCase()
        .map { it.cycles }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    private var activeCycleJob: Job? = null

    private val preloadCount = 2

    private val maxCachedDistance = preloadCount + 2

    private val loadJobs = ConcurrentHashMap<YearMonth, Job>()

    init {
        loadActiveCycle()
        loadMonthsAround(YearMonth.now())
    }

    private fun monthDistance(from: YearMonth, to: YearMonth): Int =
        (from.year - to.year) * 12 + (from.monthValue - to.monthValue)

    private fun isWithinCacheWindow(yearMonth: YearMonth): Boolean =
        kotlin.math.abs(monthDistance(yearMonth, _screenState.value.currentYearMonth)) <= maxCachedDistance

    private fun loadMonthsAround(centerMonth: YearMonth) {
        val monthsToLoad = mutableListOf<YearMonth>()
        for (i in -preloadCount..preloadCount) {
            monthsToLoad.add(centerMonth.plusMonths(i.toLong()))
        }
        monthsToLoad.forEach { yearMonth ->
            loadMonthData(yearMonth)
        }
    }

    private fun loadMonthData(yearMonth: YearMonth, forceReload: Boolean = false) {
        if (loadJobs.containsKey(yearMonth)) {
            return
        }
        if (!forceReload && _calendarPages.value.containsKey(yearMonth)) {
            return
        }
        if (_calendarPages.value[yearMonth] !is CalendarUiState.Success) {
            _calendarPages.update { it + (yearMonth to CalendarUiState.Loading) }
        }
        val job = viewModelScope.launch {
            getCalendarDataUseCase(yearMonth).collect { data ->
                if (!isWithinCacheWindow(yearMonth)) {
                    loadJobs[yearMonth]?.cancel()
                    _calendarPages.update { it - yearMonth }
                    return@collect
                }
                _calendarPages.update {
                    it + (yearMonth to CalendarUiState.Success(
                        yearMonth = data.yearMonth,
                        days = data.days,
                        prediction = data.prediction,
                        hasData = data.hasData
                    ))
                }
            }
        }
        loadJobs[yearMonth] = job
        job.invokeOnCompletion {
            if (loadJobs[yearMonth] == job) {
                loadJobs.remove(yearMonth)
            }
        }
    }

    private fun evictFarMonths() {
        val staleMonths = _calendarPages.value.keys
            .filter { !isWithinCacheWindow(it) }
        if (staleMonths.isEmpty()) return
        staleMonths.forEach { yearMonth ->
            loadJobs.remove(yearMonth)?.cancel()
        }
        _calendarPages.update { pages -> pages.filterKeys { isWithinCacheWindow(it) } }
    }

    fun onPageChanged(yearMonth: YearMonth) {
        if (_screenState.value.currentYearMonth != yearMonth) {
            _screenState.update { it.copy(currentYearMonth = yearMonth, selectedDate = null) }
            loadMonthsAround(yearMonth)
            evictFarMonths()
        }
    }

    private fun loadActiveCycle() {
        activeCycleJob?.cancel()
        activeCycleJob = viewModelScope.launch {
            val cycle = cycleRepository.getActiveCycle()
            _activeCycle.value = cycle
        }
    }

    private fun loadActiveCycleForDate(date: LocalDate) {
        activeCycleJob?.cancel()
        activeCycleJob = viewModelScope.launch {
            val cycle = cycleRepository.getActiveCycleBeforeDate(date)
            _activeCycle.value = cycle
        }
    }

    fun selectDate(date: LocalDate) {
        _screenState.update { it.copy(selectedDate = date) }
        loadActiveCycleForDate(date)
    }

    fun clearSelectedDate() {
        _screenState.update { it.copy(selectedDate = null) }
    }

    fun navigateToToday() {
        val today = LocalDate.now()
        _screenState.update {
            it.copy(currentYearMonth = YearMonth.from(today), selectedDate = today)
        }
        loadMonthsAround(YearMonth.from(today))
        evictFarMonths()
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
        viewModelScope.launch {
            endCycleUseCase(endDate)
                .onSuccess {
                    hideEndCycleDialog()
                    clearSelectedDate()
                    loadActiveCycle()
                    refreshAllCachedMonths()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = com.example.periodvibe.R.string.error_end_cycle_failed
                }
        }
    }

    fun showBackfillDialog(date: LocalDate) {
        _screenState.update { it.copy(backfillDate = date) }
    }

    fun hideBackfillDialog() {
        _screenState.update { it.copy(backfillDate = null) }
    }

    fun backfillPeriod(startDate: LocalDate, endDate: LocalDate) {
        viewModelScope.launch {
            backfillPeriodUseCase(startDate, endDate)
                .onSuccess {
                    hideBackfillDialog()
                    loadActiveCycle()
                    refreshAllCachedMonths()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        }
    }

    fun saveRecord(
        date: LocalDate,
        mode: RecordMode,
        flowLevel: FlowLevel?,
        existingRecord: DailyRecord? = null,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        viewModelScope.launch {
            if (mode == RecordMode.NEW_CYCLE && cycleRepository.getActiveCycle() != null) {
                pendingNewCycleDate = date
                pendingNewCycleFlowLevel = flowLevel
                pendingNewCycleSymptoms = symptoms
                pendingNewCycleMood = mood
                pendingNewCycleNote = note
                _screenState.update { it.copy(showNewCycleConfirmation = true) }
                return@launch
            }
            doSaveRecord(date, mode, flowLevel, existingRecord, symptoms, mood, note)
        }
    }

    fun confirmNewCycle() {
        val date = pendingNewCycleDate ?: return
        val flowLevel = pendingNewCycleFlowLevel
        val symptoms = pendingNewCycleSymptoms
        val mood = pendingNewCycleMood
        val note = pendingNewCycleNote
        viewModelScope.launch {
            doSaveRecord(date, RecordMode.NEW_CYCLE, flowLevel, null, symptoms, mood, note)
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

    private suspend fun doSaveRecord(
        date: LocalDate,
        mode: RecordMode,
        flowLevel: FlowLevel?,
        existingRecord: DailyRecord?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        saveRecordUseCase(date, mode, flowLevel, symptoms, mood, note, existingRecord)
            .onSuccess {
                loadActiveCycle()
                refreshAllCachedMonths()
            }
            .onFailure { e ->
                e.printStackTrace()
                _errorMessage.value = periodEditErrorRes(e)
            }
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    fun refreshAllCachedMonths() {
        val monthsToReload = _calendarPages.value.keys.toList()
        val jobsToCancel = loadJobs.values.toList()
        loadJobs.clear()
        jobsToCancel.forEach { it.cancel() }
        monthsToReload.forEach { yearMonth ->
            loadMonthData(yearMonth, forceReload = true)
        }
    }
}

sealed class CalendarUiState {
    object Loading : CalendarUiState()
    data class Success(
        val yearMonth: java.time.YearMonth,
        val days: List<com.example.periodvibe.domain.usecase.CalendarDay>,
        val prediction: com.example.periodvibe.domain.model.Prediction?,
        val hasData: Boolean
    ) : CalendarUiState()
}

data class CalendarScreenState(
    val currentYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = LocalDate.now(),
    val endPeriodInfo: ActivePeriod? = null,
    val backfillDate: LocalDate? = null,
    val showNewCycleConfirmation: Boolean = false
)
