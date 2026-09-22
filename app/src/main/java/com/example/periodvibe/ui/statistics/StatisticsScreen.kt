package com.example.periodvibe.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.components.StatCard
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.CalendarLutealDark
import com.example.periodvibe.ui.theme.CalendarLutealLight
import com.example.periodvibe.ui.theme.CalendarOvulationDark
import com.example.periodvibe.ui.theme.CalendarOvulationLight
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import com.example.periodvibe.ui.theme.PhaseFollicularDark
import com.example.periodvibe.ui.theme.PhaseFollicularLight
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.displayNameRes
import java.time.format.DateTimeFormatter
import java.util.Locale

// 统计页卡片统一圆角：与历史页 HistoryCardShape（48dp）一致
private val StatCardShape = RoundedCornerShape(48.dp)

// 数据点最小间距与图表范围默认档位
private const val DEFAULT_RANGE_COUNT = 12
private const val MIN_POINTS_FOR_REGULARITY = 3

// 规律性评分（五级）映射到 1-5 的实心圆点数
private val REGULARITY_DOTS = mapOf(
    com.example.periodvibe.domain.model.CycleStatistics.RegularityScore.VERY_REGULAR to 5,
    com.example.periodvibe.domain.model.CycleStatistics.RegularityScore.REGULAR to 4,
    com.example.periodvibe.domain.model.CycleStatistics.RegularityScore.SOMEWHAT_REGULAR to 3,
    com.example.periodvibe.domain.model.CycleStatistics.RegularityScore.IRREGULAR to 2,
    com.example.periodvibe.domain.model.CycleStatistics.RegularityScore.VERY_IRREGULAR to 1
)

/** 趋势图显示范围 */
enum class TrendRange(val count: Int?) {
    LAST_6(6),
    LAST_12(12),
    ALL(null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    onNavigateBack: () -> Unit,
    darkTheme: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.statisticsData.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stat_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.stat_back)
                        )
                    }
                }
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            // edge-to-edge：底部 inset 交给滚动体 padding；横向挖孔在滚动体外消费
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(top = paddingValues.calculateTopPadding())
        ) {
            when (val state = uiState) {
                is StatisticsUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        BloomLoadingIndicator()
                    }
                }
                is StatisticsUiState.Success -> {
                    if (state.hasData) {
                        StatisticsContent(
                            state = state,
                            isDark = darkTheme,
                            // edge-to-edge：底部 inset 进滚动体 contentPadding，内容可滑到屏幕底边
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        StatisticsEmptyState(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
internal fun StatisticsContent(
    state: StatisticsUiState.Success,
    isDark: Boolean,
    contentBottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == Locale.CHINESE.language
    val dateLabelFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(if (isChinese) "yyyy年M月d日" else "MMM d, yyyy", locale)
    }

    // 范围切换为纯 UI 状态：默认"最近12个"，点数不足时回落到"全部"
    var range by rememberSaveable {
        mutableStateOf(
            if (state.trendPoints.size > DEFAULT_RANGE_COUNT) TrendRange.LAST_12 else TrendRange.ALL
        )
    }
    val visiblePoints = remember(state.trendPoints, range) {
        range.count?.let { state.trendPoints.takeLast(it) } ?: state.trendPoints
    }
    // 症状/情绪统计与趋势图共用区间：以第 N 新周期的起始日为日期下限
    val visibleRecords = remember(state.dailyRecords, state.trendPoints, range) {
        val cutoff = state.trendPoints.symptomRangeStartDate(range)
        if (cutoff == null) {
            state.dailyRecords
        } else {
            state.dailyRecords.filter { !it.date.isBefore(cutoff) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = contentBottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. 2×2 指标卡（与历史页同款）
        StatsGrid(state = state, isDark = isDark)

        // 2. 规律性评分卡
        RegularityCard(state = state)

        // 3. 范围切换（点数不足 6 个时无切换意义，隐藏）：作用于趋势图与症状/情绪统计
        if (state.trendPoints.size > (TrendRange.LAST_6.count ?: 0)) {
            RangeSegmentedButtons(
                range = range,
                onRangeChange = { range = it }
            )
        }

        // 4. 趋势折线图 + 图例
        if (visiblePoints.isNotEmpty()) {
            TrendCard(
                points = visiblePoints,
                averageCycleLength = state.statistics.averageCycleLength,
                dateLabelFormatter = dateLabelFormatter,
                isDark = isDark
            )
        } else {
            // 只有 1 个周期：无趋势可显，引导文案
            Surface(
                shape = StatCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.stat_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
                )
            }
        }

        // 5. 症状统计 + 情绪分布（与趋势图共用同一区间：取第 N 新周期起始日为下限）
        SymptomStatsCard(records = visibleRecords)
        MoodStatsCard(records = visibleRecords, isDark = isDark)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun StatsGrid(state: StatisticsUiState.Success, isDark: Boolean) {
    val follicular = if (isDark) PhaseFollicularDark else PhaseFollicularLight
    val ovulatory = if (isDark) CalendarOvulationDark else CalendarOvulationLight

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatCard(
                icon = Icons.Filled.History,
                iconColor = MaterialTheme.colorScheme.primary,
                label = stringResource(R.string.history_total_cycles),
                value = "${state.totalCycles}",
                valueColor = MaterialTheme.colorScheme.primary,
                valueStyle = MaterialTheme.typography.headlineSmallEmphasized,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = Icons.Rounded.Timelapse,
                iconColor = follicular,
                label = stringResource(R.string.history_avg_cycle),
                value = state.avgCycleLength?.toString() ?: "--",
                valueColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.headlineSmallEmphasized,
                unit = stringResource(R.string.history_unit_days),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatCard(
                icon = Icons.Filled.WaterDrop,
                iconColor = if (isDark) CalendarPeriodDark else CalendarPeriodLight,
                label = stringResource(R.string.history_avg_period),
                value = state.avgPeriodLength?.toString() ?: "--",
                valueColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.headlineSmallEmphasized,
                unit = stringResource(R.string.history_unit_days),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                icon = Icons.Rounded.AllInclusive,
                iconColor = ovulatory,
                label = stringResource(R.string.history_cycle_range),
                value = if (state.longestCycle != null && state.shortestCycle != null) {
                    "${state.shortestCycle} - ${state.longestCycle}"
                } else {
                    "--"
                },
                valueColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                unit = stringResource(R.string.history_unit_days),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RegularityCard(state: StatisticsUiState.Success) {
    Surface(
        shape = StatCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.QueryStats,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.stat_regularity_title),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.validCycleCount >= MIN_POINTS_FOR_REGULARITY) {
                Text(
                    text = stringResource(state.statistics.regularityScore.displayNameRes()),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filled = REGULARITY_DOTS[state.statistics.regularityScore] ?: 3
                    repeat(5) { i ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i < filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RangeSegmentedButtons(
    range: TrendRange,
    onRangeChange: (TrendRange) -> Unit
) {
    val options = listOf(
        TrendRange.LAST_6 to R.string.stat_range_last_6,
        TrendRange.LAST_12 to R.string.stat_range_last_12,
        TrendRange.ALL to R.string.stat_range_all
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (option, labelRes) ->
            SegmentedButton(
                selected = range == option,
                onClick = { onRangeChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
            ) {
                Text(stringResource(labelRes))
            }
        }
    }
}

@Composable
private fun TrendCard(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    dateLabelFormatter: DateTimeFormatter,
    isDark: Boolean
) {
    var selectedIndex by remember(points) { mutableStateOf(points.lastIndex) }
    val selectedPoint = points.getOrNull(selectedIndex)

    Surface(
        shape = StatCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.stat_trend_title),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 选中点信息行：日期 · 天数
            Text(
                text = selectedPoint?.let {
                    stringResource(
                        R.string.stat_selected_point,
                        it.startDate.format(dateLabelFormatter),
                        it.cycleLength
                    )
                } ?: "",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )

            CycleTrendChart(
                points = points,
                averageCycleLength = averageCycleLength,
                chartContentDescription = stringResource(R.string.stat_chart_description),
                initialSelectedIndex = selectedIndex,
                onPointSelected = { selectedIndex = it }
            )

            // 图例：正常 / 偏短 / 偏长 / 平均虚线
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val normal = if (isDark) CalendarPeriodDark else CalendarPeriodLight
                val short = if (isDark) PhaseFollicularDark else PhaseFollicularLight
                val long = if (isDark) CalendarLutealDark else CalendarLutealLight
                LegendDot(color = normal, label = stringResource(R.string.stat_legend_normal))
                LegendDot(color = short, label = stringResource(R.string.stat_legend_short))
                LegendDot(color = long, label = stringResource(R.string.stat_legend_long))
                LegendDash(label = stringResource(R.string.stat_legend_average))
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendDash(label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun StatisticsEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Surface(
            shape = StatCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.stat_empty_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.stat_empty_message),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 260.dp)
                )
            }
        }
    }
}
