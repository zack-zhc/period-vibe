package com.example.periodvibe.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.GetHistoryDataUseCase
import com.example.periodvibe.domain.usecase.HistoryData
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.utils.NotificationScheduler
import com.example.periodvibe.ui.periodEditErrorRes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val getHistoryDataUseCase: GetHistoryDataUseCase,
    private val saveRecordUseCase: SaveRecordUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    val statisticsData: StateFlow<StatisticsUiState> = getHistoryDataUseCase()
        .map { it.toStatisticsUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsUiState.Loading)

    private val _screenState = MutableStateFlow(StatisticsScreenState())
    val screenState: StateFlow<StatisticsScreenState> = _screenState.asStateFlow()

    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    private fun HistoryData.toStatisticsUiState(): StatisticsUiState.Success {
        val trendPoints = cycles.toTrendPoints()
        val periodLengths = cycles
            .map { it.periodDaysCount }
            .filter { it > 0 }
        val statistics = CycleStatistics.fromCycleLengths(
            cycleLengths = trendPoints.map { it.cycleLength },
            periodLengths = periodLengths
        )
        return StatisticsUiState.Success(
            trendPoints = trendPoints,
            statistics = statistics,
            totalCycles = totalCycles,
            hasData = hasData,
            avgCycleLength = avgCycleLength,
            longestCycle = longestCycle,
            shortestCycle = shortestCycle,
            avgPeriodLength = avgPeriodLength,
            validCycleCount = trendPoints.size,
            dailyRecords = dailyRecords
        )
    }

    fun showRecordSheet() {
        _screenState.update { it.copy(showRecordSheet = true) }
    }

    fun hideRecordSheet() {
        _screenState.update { it.copy(showRecordSheet = false) }
    }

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

    fun consumeError() {
        _errorMessage.value = null
    }
}

data class StatisticsScreenState(
    val showRecordSheet: Boolean = false
)

sealed class StatisticsUiState {
    object Loading : StatisticsUiState()

    data class Success(
        val trendPoints: List<CycleTrendPoint>,
        val statistics: CycleStatistics,
        val totalCycles: Int,
        val hasData: Boolean,
        val avgCycleLength: Int? = null,
        val longestCycle: Int? = null,
        val shortestCycle: Int? = null,
        val avgPeriodLength: Int? = null,
        val validCycleCount: Int = 0,
        val dailyRecords: List<DailyRecord> = emptyList()
    ) : StatisticsUiState()
}
