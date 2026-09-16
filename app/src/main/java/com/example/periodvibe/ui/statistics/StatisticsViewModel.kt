package com.example.periodvibe.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.usecase.GetHistoryDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val getHistoryDataUseCase: GetHistoryDataUseCase
) : ViewModel() {

    private val _statisticsData = MutableStateFlow<StatisticsUiState>(StatisticsUiState.Loading)
    val statisticsData: StateFlow<StatisticsUiState> = _statisticsData.asStateFlow()

    init {
        loadStatisticsData()
    }

    private fun loadStatisticsData() {
        viewModelScope.launch {
            getHistoryDataUseCase().collect { data ->
                val trendPoints = data.cycles.toTrendPoints()
                // 规律性评分复用预测引擎同款统计口径（周期长度变异系数）
                val periodLengths = data.cycles
                    .map { it.periodDaysCount }
                    .filter { it > 0 }
                val statistics = CycleStatistics.fromCycleLengths(
                    cycleLengths = trendPoints.map { it.cycleLength },
                    periodLengths = periodLengths
                )
                _statisticsData.value = StatisticsUiState.Success(
                    trendPoints = trendPoints,
                    statistics = statistics,
                    totalCycles = data.totalCycles,
                    hasData = data.hasData,
                    avgCycleLength = data.avgCycleLength,
                    longestCycle = data.longestCycle,
                    shortestCycle = data.shortestCycle,
                    avgPeriodLength = data.avgPeriodLength,
                    validCycleCount = trendPoints.size,
                    dailyRecords = data.dailyRecords
                )
            }
        }
    }
}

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
