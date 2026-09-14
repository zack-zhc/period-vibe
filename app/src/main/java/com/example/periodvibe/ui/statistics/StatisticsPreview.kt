package com.example.periodvibe.ui.statistics

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import java.time.LocalDate

// region Preview Data Helpers

private fun previewTrendPoints(): List<CycleTrendPoint> {
    val base = LocalDate.of(2026, 3, 12)
    val lengths = listOf(28, 30, 26, 33, 28, 20, 29, 31, 27, 28, 37, 29)
    return lengths.mapIndexed { index, length ->
        // 从第二个点起，起始日 = 上一点起始日 + 上一个周期长度，构造贴近真实节奏的数据
        val start = if (index == 0) {
            base
        } else {
            base.plusDays(lengths.subList(0, index).sum().toLong())
        }
        CycleTrendPoint(
            startDate = start,
            cycleLength = length,
            category = classifyCycleLength(length)
        )
    }
}

private fun previewState(
    points: List<CycleTrendPoint>,
    totalCycles: Int = points.size + 1
): StatisticsUiState.Success {
    return StatisticsUiState.Success(
        trendPoints = points,
        statistics = CycleStatistics.fromCycleLengths(
            cycleLengths = points.map { it.cycleLength },
            periodLengths = points.map { 5 }
        ),
        totalCycles = totalCycles,
        hasData = true,
        avgCycleLength = points.map { it.cycleLength }.average().toInt(),
        longestCycle = points.maxOf { it.cycleLength },
        shortestCycle = points.minOf { it.cycleLength },
        avgPeriodLength = 5,
        validCycleCount = points.size
    )
}

// endregion

// region Preview

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, name = "统计页面 - 有数据")
@Composable
private fun StatisticsScreenPreview_WithData() {
    PeriodVibeTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("统计") },
                    navigationIcon = { }
                )
            }
        ) { paddingValues ->
            StatisticsContent(
                state = previewState(previewTrendPoints()),
                isDark = false,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, name = "统计页面 - 空状态")
@Composable
private fun StatisticsScreenPreview_Empty() {
    PeriodVibeTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("统计") },
                    navigationIcon = { }
                )
            }
        ) { paddingValues ->
            StatisticsEmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, name = "统计页面 - 暗色")
@Composable
private fun StatisticsScreenPreview_Dark() {
    PeriodVibeTheme(darkTheme = true) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("统计") },
                    navigationIcon = { }
                )
            }
        ) { paddingValues ->
            StatisticsContent(
                state = previewState(previewTrendPoints()),
                isDark = true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
    }
}

// endregion
