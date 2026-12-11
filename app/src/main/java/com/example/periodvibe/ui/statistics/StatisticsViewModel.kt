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

    /** 空态顶栏那枚"去记录"的抽屉：就地弹，不再跳回首页（与历史页空态同一路径） */
    private val _screenState = MutableStateFlow(StatisticsScreenState())
    val screenState: StateFlow<StatisticsScreenState> = _screenState.asStateFlow()

    /** 保存失败提示（共享 ErrorSnackbarEffect 消费） */
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    private fun HistoryData.toStatisticsUiState(): StatisticsUiState.Success {
        val trendPoints = cycles.toTrendPoints()
        // 规律性评分复用预测引擎同款统计口径（周期长度变异系数）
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

    /**
     * 空态"去记录"保存：AUTO 模式——分析页空态必然还没有周期，use case 会先开新周期再落记录
     * （与首页/历史空态同一条路径）。统计是 Flow 订阅，落库后本页自动从空态切到有数据。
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

    fun consumeError() {
        _errorMessage.value = null
    }
}

/** 分析页的非数据型 UI 状态（空态"去记录"抽屉） */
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
        /** 有长度值的周期数（进行中的最新周期除外），不足 3 个时规律性评分显示"数据不足" */
        val validCycleCount: Int = 0,
        /** 全量每日记录（按日期升序），症状/情绪统计在 UI 层按区间过滤 */
        val dailyRecords: List<DailyRecord> = emptyList()
    ) : StatisticsUiState()
}
