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
import com.example.periodvibe.domain.usecase.HistoryData
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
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
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val getHistoryDataUseCase: GetHistoryDataUseCase,
    private val saveRecordUseCase: SaveRecordUseCase,
    private val backfillPeriodUseCase: BackfillPeriodUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)

    val historyData: StateFlow<HistoryUiState> = refreshTrigger
        .flatMapLatest { refreshCount ->
            getHistoryDataUseCase()
                .map { data -> data.toUiState() }
                .onStart { if (refreshCount > 0) emit(HistoryUiState.Loading) }
                .catch { e ->
                    e.printStackTrace()
                    emit(HistoryUiState.Error(R.string.error_load_failed))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState.Loading
        )

    private val _screenState = MutableStateFlow(HistoryScreenState())
    val screenState: StateFlow<HistoryScreenState> = _screenState.asStateFlow()

    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    private val _deleteError = MutableStateFlow<Int?>(null)
    val deleteError: StateFlow<Int?> = _deleteError.asStateFlow()

    fun retry() {
        refreshTrigger.update { it + 1 }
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

    fun requestDeleteCycle(cycleId: Long) {
        _deleteError.value = null
        _screenState.update { it.copy(pendingDeleteCycleId = cycleId) }
    }

    fun hideDeleteCycleDialog() {
        _deleteError.value = null
        _screenState.update { it.copy(pendingDeleteCycleId = null) }
    }

    fun confirmDeleteCycle() {
        val state = _screenState.value
        if (state.isDeleting) return
        val cycleId = state.pendingDeleteCycleId ?: return
        viewModelScope.launch {
            _screenState.update { it.copy(isDeleting = true) }
            _deleteError.value = null
            try {
                getHistoryDataUseCase.deleteCycle(cycleId)
                _screenState.update { it.copy(pendingDeleteCycleId = null) }
            } catch (e: Exception) {
                e.printStackTrace()
                _deleteError.value = R.string.error_delete_failed
            } finally {
                _screenState.update { it.copy(isDeleting = false) }
            }
        }
    }

    fun showBackfillDialog() {
        _screenState.update { it.copy(showBackfillDialog = true) }
    }

    fun hideBackfillDialog() {
        _screenState.update { it.copy(showBackfillDialog = false) }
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

    fun defaultBackfillStartDate(): LocalDate = LocalDate.now().minusDays(DefaultBackfillLookbackDays)

    fun consumeError() {
        _errorMessage.value = null
    }

    private fun HistoryData.toUiState(): HistoryUiState = HistoryUiState.Success(
        cycles = cycles,
        totalCycles = totalCycles,
        hasData = hasData,
        avgCycleLength = avgCycleLength,
        longestCycle = longestCycle,
        shortestCycle = shortestCycle,
        avgPeriodLength = avgPeriodLength
    )
}

data class HistoryScreenState(
    val pendingDeleteCycleId: Long? = null,
    val showBackfillDialog: Boolean = false,
    val showRecordSheet: Boolean = false,
    val isDeleting: Boolean = false
)

sealed class HistoryUiState {
    object Loading : HistoryUiState()

    data class Error(val messageRes: Int) : HistoryUiState()

    data class Success(
        val cycles: List<CycleWithRecords>,
        val totalCycles: Int,
        val hasData: Boolean,
        val avgCycleLength: Int? = null,
        val longestCycle: Int? = null,
        val shortestCycle: Int? = null,
        val avgPeriodLength: Int? = null
    ) : HistoryUiState()
}

private const val DefaultBackfillLookbackDays = 30L
