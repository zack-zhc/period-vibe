package com.example.periodvibe.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import java.time.LocalDate

// region Preview Data Helpers

private fun previewTrendPoints(lengths: List<Int>, base: LocalDate): List<CycleTrendPoint> {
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

// 与 design-preview/statistics-apple-preview.html 同源口径的样例序列
private val RICH_LENGTHS = listOf(28, 30, 26, 33, 28, 20, 29, 31, 27, 28, 37, 29)
private val LOW_LENGTHS = listOf(29, 31)

/** 构造样例每日记录：给症状/情绪卡提供非空统计 */
private fun previewDailyRecords(base: LocalDate, days: Int): List<DailyRecord> {
    val symptoms = listOf(
        Symptom.CRAMPS, Symptom.FATIGUE, Symptom.HEADACHE,
        Symptom.BLOATING, Symptom.INSOMNIA, Symptom.BACKACHE
    )
    val moods = Mood.entries
    var id = 0L
    return (0 until days).map { offset ->
        val date = base.plusDays(offset.toLong())
        id += 1
        DailyRecord(
            id = id,
            date = date,
            cycleId = (offset / 28 + 1).toLong(),
            isPeriod = offset % 28 < 5,
            flowLevel = if (offset % 28 < 5) FlowLevel.MEDIUM else null,
            symptoms = if (offset % 3 == 0) {
                setOf(symptoms[offset % symptoms.size])
            } else {
                emptySet()
            },
            mood = if (offset % 2 == 0) moods[offset % moods.size] else null,
            note = null
        )
    }
}

private fun previewState(
    lengths: List<Int>,
    base: LocalDate,
    recordDays: Int
): StatisticsUiState.Success {
    val points = previewTrendPoints(lengths, base)
    return StatisticsUiState.Success(
        trendPoints = points,
        statistics = CycleStatistics.fromCycleLengths(
            cycleLengths = lengths,
            periodLengths = lengths.map { 5 }
        ),
        totalCycles = lengths.size + 1,
        hasData = true,
        avgCycleLength = lengths.average().toInt(),
        longestCycle = lengths.max(),
        shortestCycle = lengths.min(),
        avgPeriodLength = 5,
        validCycleCount = lengths.size,
        dailyRecords = previewDailyRecords(base, recordDays)
    )
}

// endregion

// region Preview

@Preview(showBackground = true, name = "分析页 - 数据充足")
@Composable
private fun StatisticsScreenPreview_WithData() {
    PeriodVibeTheme {
        PreviewScaffoldShell(isDark = false) {
            StatisticsContent(
                rubberBand = rememberIosRubberBand(androidx.compose.foundation.rememberScrollState()),
                state = previewState(RICH_LENGTHS, LocalDate.of(2026, 3, 12), 346),
                isDark = false,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(showBackground = true, name = "分析页 - 数据不足")
@Composable
private fun StatisticsScreenPreview_Insufficient() {
    PeriodVibeTheme {
        PreviewScaffoldShell(isDark = false) {
            StatisticsContent(
                rubberBand = rememberIosRubberBand(androidx.compose.foundation.rememberScrollState()),
                state = previewState(LOW_LENGTHS, LocalDate.of(2026, 5, 10), 60),
                isDark = false,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(showBackground = true, name = "分析页 - 暗色")
@Composable
private fun StatisticsScreenPreview_Dark() {
    PeriodVibeTheme(darkTheme = true) {
        PreviewScaffoldShell(isDark = true) {
            StatisticsContent(
                rubberBand = rememberIosRubberBand(androidx.compose.foundation.rememberScrollState()),
                state = previewState(RICH_LENGTHS, LocalDate.of(2026, 3, 12), 346),
                isDark = true,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(showBackground = true, name = "分析页 - 空状态")
@Composable
private fun StatisticsScreenPreview_Empty() {
    PeriodVibeTheme {
        PreviewScaffoldShell(isDark = false) {
            StatisticsEmptyState(
                onNavigateHomeToRecord = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=844dp,height=390dp,dpi=420",
    name = "分析页 - 横屏双列（矮高度）"
)
@Composable
private fun StatisticsScreenPreview_Landscape() {
    PeriodVibeTheme {
        PreviewScaffoldShell(isDark = false) {
            StatisticsContent(
                rubberBand = rememberIosRubberBand(androidx.compose.foundation.rememberScrollState()),
                state = previewState(RICH_LENGTHS, LocalDate.of(2026, 3, 12), 346),
                isDark = false,
                metrics = StatisticsMetrics.forWindowSize(DpSize(844.dp, 390.dp)),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=1180dp,height=820dp,dpi=280",
    name = "分析页 - 平板限宽双列"
)
@Composable
private fun StatisticsScreenPreview_Tablet() {
    PeriodVibeTheme {
        PreviewScaffoldShell(isDark = false) {
            StatisticsContent(
                rubberBand = rememberIosRubberBand(androidx.compose.foundation.rememberScrollState()),
                state = previewState(RICH_LENGTHS, LocalDate.of(2026, 3, 12), 346),
                isDark = false,
                metrics = StatisticsMetrics.forWindowSize(DpSize(1180.dp, 820.dp)),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=844dp,height=390dp,dpi=420",
    name = "分析页 - 空态横屏横排"
)
@Composable
private fun StatisticsScreenPreview_Empty_Landscape() {
    PeriodVibeTheme {
        PreviewScaffoldShell(isDark = false) {
            StatisticsEmptyState(
                onNavigateHomeToRecord = {},
                metrics = StatisticsMetrics.forWindowSize(DpSize(844.dp, 390.dp)),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** 预览外壳：模拟页面背景 + 顶部悬浮导航占位（真实页面由 Scaffold inset 提供） */
@Composable
private fun PreviewScaffoldShell(isDark: Boolean, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        content()
    }
}

// endregion
