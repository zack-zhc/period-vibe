package com.example.periodvibe.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.HomeWeekBar
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.phaseData
import java.time.LocalDate

// ============================================================================
// 首页 Hero 柱状图的独立预览页：把五种柱态（无记录 / 有记录无经量 / 量少中多 /
// 预测经期 / 排卵提示）铺在同一条 7 天轴上，方便在 Compose Preview 里逐个核对
// 高度映射、颜色与今天焦点，不需要跑整页。
// ============================================================================

private fun galleryBars(today: LocalDate): List<HomeWeekBar> {
    val flows = mapOf(
        -1 to FlowLevel.LIGHT,
        0 to FlowLevel.HEAVY,
        1 to FlowLevel.MEDIUM
    )
    val recordedOnly = setOf(-2)
    val predictedPeriod = setOf(2)
    val ovulation = 3
    return (-3..3).map { offset ->
        HomeWeekBar(
            date = today.plusDays(offset.toLong()),
            phase = when (offset) {
                ovulation -> CyclePhase.OVULATION
                else -> CyclePhase.LUTEAL
            },
            flowLevel = flows[offset],
            isRecorded = recordedOnly.contains(offset) || flows.containsKey(offset),
            isPredictedPeriod = predictedPeriod.contains(offset),
            isToday = offset == 0
        )
    }
}

@Preview(showBackground = true, name = "柱状图 · 状态总览（浅色）", widthDp = 393, heightDp = 300)
@Composable
private fun HomeWeekChartStatesLightPreview() {
    val info = phaseData(CyclePhase.LUTEAL)
    PeriodVibeTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(info.heroContainer)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            HomeWeekChart(
                bars = galleryBars(LocalDate.now()),
                heroContainer = info.heroContainer,
                accent = info.accent,
                onAccent = info.onAccent,
                ink = info.ink,
                chartHeight = 168.dp
            )
        }
    }
}

@Preview(showBackground = true, name = "柱状图 · 状态总览（深色）", widthDp = 393, heightDp = 300)
@Composable
private fun HomeWeekChartStatesDarkPreview() {
    val info = phaseData(CyclePhase.MENSTRATION)
    PeriodVibeTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(info.heroContainer)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            HomeWeekChart(
                bars = galleryBars(LocalDate.now()),
                heroContainer = info.heroContainer,
                accent = info.accent,
                onAccent = info.onAccent,
                ink = info.ink,
                chartHeight = 168.dp
            )
        }
    }
}

@Preview(showBackground = true, name = "柱状图 · 只有灰色柱（无记录）", widthDp = 393, heightDp = 300)
@Composable
private fun HomeWeekChartEmptyDataPreview() {
    val info = phaseData(CyclePhase.FOLLICULAR)
    val today = LocalDate.now()
    val bars = (-3..3).map { offset ->
        HomeWeekBar(
            date = today.plusDays(offset.toLong()),
            phase = CyclePhase.FOLLICULAR,
            isToday = offset == 0
        )
    }
    PeriodVibeTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(info.heroContainer)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            HomeWeekChart(
                bars = bars,
                heroContainer = info.heroContainer,
                accent = info.accent,
                onAccent = info.onAccent,
                ink = info.ink,
                chartHeight = 168.dp
            )
        }
    }
}

@Preview(showBackground = true, name = "柱状图 · 选中昨天", widthDp = 393, heightDp = 320)
@Composable
private fun HomeWeekChartSelectedPreview() {
    val info = phaseData(CyclePhase.MENSTRATION)
    PeriodVibeTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(info.heroContainer)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            HomeWeekChart(
                bars = galleryBars(LocalDate.now()),
                heroContainer = info.heroContainer,
                accent = info.accent,
                onAccent = info.onAccent,
                ink = info.ink,
                chartHeight = 168.dp,
                selectedDate = LocalDate.now().minusDays(1),
                initialCenterDate = LocalDate.now().minusDays(1),
                onCenterDayChange = {},
                onCenterDayClick = {}
            )
        }
    }
}
