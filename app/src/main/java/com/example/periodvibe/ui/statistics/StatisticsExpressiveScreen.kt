package com.example.periodvibe.ui.statistics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.ConnectedButtonGroup
import com.example.periodvibe.ui.components.ContentWidthPolicy
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.ui.components.EmptyStateActionButton
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.isCompactHeightWindow
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

private const val DEFAULT_RANGE_COUNT = 12
private const val MIN_POINTS_FOR_RANGE_SWITCH = 6
private const val MIN_POINTS_FOR_REGULARITY = 3

private val RegularitySegments = mapOf(
    CycleStatistics.RegularityScore.VERY_REGULAR to 5,
    CycleStatistics.RegularityScore.REGULAR to 4,
    CycleStatistics.RegularityScore.SOMEWHAT_REGULAR to 3,
    CycleStatistics.RegularityScore.IRREGULAR to 2,
    CycleStatistics.RegularityScore.VERY_IRREGULAR to 1
)

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun StatisticsExpressiveScreen(
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.statisticsData.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

        StatisticsExpressiveScaffold(
            uiState = uiState,
            onNavigateBack = onNavigateBack,
            onNavigateToSettings = onNavigateToSettings,
            onRecordClick = { viewModel.showRecordSheet() },
            snackbarHostState = snackbarHostState,
            modifier = modifier
        )

    if (screenState.showRecordSheet) {
        RecordSheetM3(
            hasCurrentCycle = false,
            onDismiss = { viewModel.hideRecordSheet() },
            onSave = { date, flowLevel, symptoms, mood, note ->
                viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatisticsExpressiveScaffold(
    uiState: StatisticsUiState,
    onNavigateBack: (() -> Unit)?,
    onNavigateToSettings: () -> Unit,
    onRecordClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val compactHeight = isCompactHeightWindow()
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior: TopAppBarScrollBehavior = if (compactHeight) {
        TopAppBarDefaults.pinnedScrollBehavior(topAppBarState)
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    }
    val title = stringResource(R.string.stat_title)
    var menuExpanded by remember { mutableStateOf(false) }
    val pageSurfaceColor = MaterialTheme.colorScheme.surface
    val appBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = pageSurfaceColor,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
    )

    val appBarActions: @Composable RowScope.() -> Unit = {
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.home_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                AppMenuItem(
                    text = stringResource(R.string.set_title),
                    leadingIcon = Icons.Rounded.Settings,
                    onClick = {
                        menuExpanded = false
                        onNavigateToSettings()
                    }
                )
            }
        }
    }

    val navigationIcon: @Composable () -> Unit = {
        if (onNavigateBack != null) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.stat_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = pageSurfaceColor,
        contentWindowInsets = bottomBarContentWindowInsets(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (compactHeight) {
                TopAppBar(
                    title = {
                        Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = navigationIcon,
                    actions = appBarActions,
                    colors = appBarColors,
                    scrollBehavior = scrollBehavior
                )
            } else {
                LargeFlexibleTopAppBar(
                    title = {
                        Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    subtitle = {
                        Text(
                            text = stringResource(R.string.stat_large_sub),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = navigationIcon,
                    actions = appBarActions,
                    colors = appBarColors,
                    scrollBehavior = scrollBehavior
                )
            }
        }
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            when (uiState) {
                is StatisticsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalCutoutInsets(),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                is StatisticsUiState.Success -> {
                    if (uiState.hasData) {
                        StatisticsExpressiveContent(
                            state = uiState,
                            topInset = topInset,
                            bottomInset = bottomInset
                        )
                    } else {
                        StatisticsExpressiveEmptyState(
                            topInset = topInset,
                            bottomInset = bottomInset,
                            onRecordClick = onRecordClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticsExpressiveContent(
    state: StatisticsUiState.Success,
    topInset: Dp,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    var range by rememberSaveable {
        mutableStateOf(
            if (state.trendPoints.size > DEFAULT_RANGE_COUNT) TrendRange.LAST_12 else TrendRange.ALL
        )
    }
    val visiblePoints = remember(state.trendPoints, range) {
        range.count?.let { state.trendPoints.takeLast(it) } ?: state.trendPoints
    }
    val visibleRecords = remember(state.dailyRecords, state.trendPoints, range) {
        val cutoff = state.trendPoints.symptomRangeStartDate(range)
        if (cutoff == null) {
            state.dailyRecords
        } else {
            state.dailyRecords.filter { !it.date.isBefore(cutoff) }
        }
    }
    val showRange = state.trendPoints.size > MIN_POINTS_FOR_RANGE_SWITCH

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= ContentWidthPolicy.DashboardWideMinContentWidth
        val twoPane = maxWidth >= ContentWidthPolicy.DashboardTwoPaneMinContentWidth
        val compactHeight = isCompactHeightWindow()
        val horizontalPadding = if (maxWidth >= 600.dp) 24.dp else 16.dp
        val contentWidthModifier = when {
            twoPane -> Modifier.widthIn(max = ContentWidthPolicy.DashboardTwoPaneMaxWidth)
            wide -> Modifier
            else -> Modifier.widthIn(max = ContentWidthPolicy.ReadingMaxWidth)
        }
        val itemSpacing = when {
            compactHeight -> 12.dp
            wide -> 20.dp
            else -> 16.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .horizontalCutoutInsets(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = contentWidthModifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .padding(top = topInset + 8.dp, bottom = bottomInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(itemSpacing)
            ) {
                if (twoPane) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.width(380.dp),
                            verticalArrangement = Arrangement.spacedBy(itemSpacing)
                        ) {
                            RegularityHeroCard(
                                state = state,
                                wide = false,
                                compactHeight = compactHeight
                            )
                            MetricSummaryCard(
                                state = state,
                                columns = 2,
                                compactHeight = compactHeight
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(itemSpacing)
                        ) {
                            TrendSection(
                                points = visiblePoints,
                                averageCycleLength = state.statistics.averageCycleLength,
                                range = range,
                                onRangeChange = { range = it },
                                showRange = showRange,
                                wide = false,
                                compactHeight = compactHeight
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                                verticalAlignment = Alignment.Top
                            ) {
                                SymptomStatsCard(
                                    records = visibleRecords,
                                    modifier = Modifier.weight(1f)
                                )
                                MoodStatsCard(
                                    records = visibleRecords,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    RegularityHeroCard(
                        state = state,
                        wide = wide,
                        compactHeight = compactHeight
                    )

                    MetricSummaryCard(
                        state = state,
                        columns = if (wide) 4 else 2,
                        compactHeight = compactHeight
                    )

                    TrendSection(
                        points = visiblePoints,
                        averageCycleLength = state.statistics.averageCycleLength,
                        range = range,
                        onRangeChange = { range = it },
                        showRange = showRange,
                        wide = wide,
                        compactHeight = compactHeight
                    )

                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                            verticalAlignment = Alignment.Top
                        ) {
                            SymptomStatsCard(
                                records = visibleRecords,
                                modifier = Modifier.weight(1f)
                            )
                            MoodStatsCard(
                                records = visibleRecords,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        SymptomStatsCard(records = visibleRecords)
                        MoodStatsCard(records = visibleRecords)
                    }
                }
            }
        }
    }
}

@Composable
private fun RegularityHeroCard(
    state: StatisticsUiState.Success,
    wide: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val sufficient = state.validCycleCount >= MIN_POINTS_FOR_REGULARITY
    val containerColor = if (sufficient) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (sufficient) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val supportingColor = contentColor.copy(alpha = 0.78f)
    val segments = if (sufficient) RegularitySegments[state.statistics.regularityScore] ?: 3 else 0

    Surface(
        shape = CardShape,
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (wide) 28.dp else 24.dp,
                vertical = when {
                    compactHeight -> 18.dp
                    wide -> 28.dp
                    else -> 24.dp
                }
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stat_regularity_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = supportingColor
                )
                if (sufficient) {
                    Surface(
                        shape = CircleShape,
                        color = contentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.stat_hero_basis_format,
                                state.validCycleCount
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (sufficient) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = when {
                                compactHeight -> 4.dp
                                wide -> 14.dp
                                else -> 10.dp
                            }
                        ),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = stringResource(state.statistics.regularityScore.displayNameRes()),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = when {
                                compactHeight -> 32.sp
                                wide -> 44.sp
                                else -> 40.sp
                            },
                            lineHeight = when {
                                compactHeight -> 36.sp
                                wide -> 50.sp
                                else -> 46.sp
                            },
                            letterSpacing = (-0.8).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = stringResource(
                            R.string.stat_regularity_score_format,
                            segments,
                            5
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = supportingColor
                    )
                }
                val average = state.avgCycleLength
                    ?: state.statistics.averageCycleLength.roundToInt()
                val deviation = state.statistics.cycleLengthStandardDeviation
                Text(
                    text = stringResource(
                        R.string.stat_regularity_meta,
                        average,
                        (average - deviation).roundToInt().coerceAtLeast(1),
                        (average + deviation).roundToInt()
                    ),
                    style = if (compactHeight) {
                        MaterialTheme.typography.bodySmall
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = supportingColor,
                    modifier = Modifier.padding(top = if (compactHeight) 2.dp else 6.dp)
                )
            } else {
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient),
                    style = MaterialTheme.typography.headlineSmall,
                    color = contentColor,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            RegularityMeter(
                filledSegments = segments,
                activeColor = contentColor,
                trackColor = contentColor.copy(alpha = 0.16f),
                modifier = Modifier.padding(
                    top = when {
                        compactHeight -> 10.dp
                        wide -> 22.dp
                        else -> 18.dp
                    }
                )
            )
        }
    }
}

@Composable
private fun RegularityMeter(
    filledSegments: Int,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(5) { index ->
            val target = if (index < filledSegments) activeColor else trackColor
            val color by animateColorAsState(
                targetValue = target,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "regularitySegment$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

private data class MetricItem(
    val label: String,
    val value: String,
    val unit: String?,
    val accent: Color
)

@Composable
private fun MetricSummaryCard(
    state: StatisticsUiState.Success,
    columns: Int,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val unitDays = stringResource(R.string.history_unit_days)
    val unitDay = stringResource(R.string.history_unit_day)
    fun dayUnitFor(count: Int?): String? = count?.let { if (it == 1) unitDay else unitDays }
    val rangeText = if (state.longestCycle != null && state.shortestCycle != null) {
        "${state.shortestCycle}–${state.longestCycle}"
    } else {
        "--"
    }
    val metrics = listOf(
        MetricItem(
            label = stringResource(R.string.history_total_cycles),
            value = "${state.totalCycles}",
            unit = null,
            accent = MaterialTheme.colorScheme.primary
        ),
        MetricItem(
            label = stringResource(R.string.history_avg_cycle),
            value = state.avgCycleLength?.toString() ?: "--",
            unit = dayUnitFor(state.avgCycleLength),
            accent = MaterialTheme.colorScheme.secondary
        ),
        MetricItem(
            label = stringResource(R.string.history_avg_period),
            value = state.avgPeriodLength?.toString() ?: "--",
            unit = dayUnitFor(state.avgPeriodLength),
            accent = MaterialTheme.colorScheme.tertiary
        ),
        MetricItem(
            label = stringResource(R.string.history_cycle_range),
            value = rangeText,
            unit = dayUnitFor(state.longestCycle),
            accent = MaterialTheme.colorScheme.outline
        )
    )
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.stat_metrics_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = if (compactHeight) 16.dp else 20.dp,
                    bottom = 4.dp
                )
            )
            if (columns >= 4) {
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    metrics.forEachIndexed { index, metric ->
                        if (index > 0) {
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                color = dividerColor
                            )
                        }
                        MetricCell(
                            metric = metric,
                            compactHeight = compactHeight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column {
                    metrics.chunked(2).forEachIndexed { rowIndex, rowMetrics ->
                        if (rowIndex > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                color = dividerColor
                            )
                        }
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            rowMetrics.forEachIndexed { index, metric ->
                                if (index > 0) {
                                    VerticalDivider(
                                        modifier = Modifier.fillMaxHeight(),
                                        color = dividerColor
                                    )
                                }
                                MetricCell(
                                    metric = metric,
                                    compactHeight = compactHeight,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCell(
    metric: MetricItem,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = if (compactHeight) 72.dp else 88.dp)
            .padding(
                horizontal = 20.dp,
                vertical = if (compactHeight) 12.dp else 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(metric.accent)
            )
            Text(
                text = metric.label,
                style = MaterialTheme.typography.labelMedium,
                color = supportingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = metric.value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (compactHeight) 26.sp else 30.sp,
                    lineHeight = if (compactHeight) 30.sp else 34.sp,
                    letterSpacing = (-0.6).sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (metric.unit != null) {
                Text(
                    text = metric.unit,
                    style = MaterialTheme.typography.labelLarge,
                    color = supportingColor,
                    modifier = Modifier.padding(start = 4.dp, bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun TrendSection(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    range: TrendRange,
    onRangeChange: (TrendRange) -> Unit,
    showRange: Boolean,
    wide: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 12.dp)
    ) {
        if (wide) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                TrendHeader(modifier = Modifier.weight(1f))
                if (showRange) {
                    RangeSelector(
                        range = range,
                        onRangeChange = onRangeChange,
                        modifier = Modifier.widthIn(max = 420.dp)
                    )
                }
            }
        } else {
            TrendHeader()
            if (showRange) {
                RangeSelector(range = range, onRangeChange = onRangeChange)
            }
        }
        TrendCard(
            points = points,
            averageCycleLength = averageCycleLength,
            wide = wide,
            compactHeight = compactHeight
        )
    }
}

@Composable
private fun TrendHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.stat_trend_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.stat_trend_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun RangeSelector(
    range: TrendRange,
    onRangeChange: (TrendRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        TrendRange.LAST_6 to R.string.stat_range_last_6,
        TrendRange.LAST_12 to R.string.stat_range_last_12,
        TrendRange.ALL to R.string.stat_range_all
    )
    val selectedIndex = options.indexOfFirst { it.first == range }.coerceAtLeast(0)
    Column(modifier = modifier.widthIn(max = 480.dp).fillMaxWidth()) {
        Text(
            text = stringResource(R.string.stat_range_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        ConnectedButtonGroup(
            options = options.map { stringResource(it.second) },
            selectedIndex = selectedIndex,
            onSelect = { index -> onRangeChange(options[index].first) }
        )
    }
}

@Composable
private fun TrendCard(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    wide: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (wide) 24.dp else 20.dp,
                vertical = when {
                    compactHeight -> 16.dp
                    wide -> 24.dp
                    else -> 20.dp
                }
            )
        ) {
            if (points.isEmpty()) {
                Text(
                    text = stringResource(R.string.stat_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
                return@Column
            }

            var selectedIndex by remember(points) { mutableStateOf(points.lastIndex) }
            val displayIndex = selectedIndex.coerceIn(0, points.lastIndex)
            val displayPoint = points[displayIndex]
            val locale = LocalConfiguration.current.locales[0]
            val dateFormatter: DateTimeFormatter =
                remember(locale) { AppDateFormats.monthDayFormatter(locale) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayPoint.startDate.format(dateFormatter),
                        style = MaterialTheme.typography.labelLarge,
                        color = supportingColor
                    )
                    Text(
                        text = stringResource(
                            R.string.stat_selected_days,
                            displayPoint.cycleLength
                        ),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = when {
                                compactHeight -> 30.sp
                                wide -> 38.sp
                                else -> 34.sp
                            },
                            lineHeight = when {
                                compactHeight -> 34.sp
                                wide -> 42.sp
                                else -> 38.sp
                            },
                            letterSpacing = (-0.7).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = stringResource(
                            R.string.stat_trend_avg_format,
                            averageCycleLength.roundToInt()
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = supportingColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            ExpressiveCycleTrendChart(
                points = points,
                averageCycleLength = averageCycleLength,
                selectedIndex = displayIndex,
                onSelectedIndexChange = { selectedIndex = it },
                chartContentDescription = stringResource(R.string.stat_chart_description),
                chartHeight = when {
                    compactHeight -> 170.dp
                    wide -> 240.dp
                    else -> 200.dp
                },
                modifier = Modifier.padding(top = if (compactHeight) 8.dp else 12.dp)
            )

            Text(
                text = stringResource(R.string.stat_chart_band_hint),
                style = MaterialTheme.typography.labelSmall,
                color = supportingColor,
                modifier = Modifier.padding(top = 4.dp)
            )

            TrendLegend(
                modifier = Modifier.padding(top = if (compactHeight) 6.dp else 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendLegend(modifier: Modifier = Modifier) {
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(
            color = MaterialTheme.colorScheme.primary,
            label = stringResource(R.string.stat_legend_normal),
            textColor = supportingColor
        )
        LegendDot(
            color = MaterialTheme.colorScheme.secondary,
            label = stringResource(R.string.stat_legend_short),
            textColor = supportingColor
        )
        LegendDot(
            color = MaterialTheme.colorScheme.tertiary,
            label = stringResource(R.string.stat_legend_long),
            textColor = supportingColor
        )
        LegendDash(
            label = stringResource(R.string.stat_legend_average),
            textColor = supportingColor
        )
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun LegendDash(
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(textColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SymptomStatsCard(
    records: List<DailyRecord>,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val stats = remember(records) { records.toSymptomStats() }
    val daysWithSymptoms = remember(records) { records.count { it.symptoms.isNotEmpty() } }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant

    StatsCard(
        title = stringResource(R.string.stat_symptom_title),
        supporting = if (records.isNotEmpty()) {
            buildString {
                append(pluralStringResource(R.plurals.stat_days_logged, records.size, records.size))
                append(" · ")
                append(
                    pluralStringResource(
                        R.plurals.stat_symptom_days,
                        daysWithSymptoms,
                        daysWithSymptoms
                    )
                )
            }
        } else {
            null
        },
        modifier = modifier
    ) {
        if (stats.isEmpty()) {
            StatsCardEmptyHint(text = stringResource(R.string.stat_symptom_empty))
        } else {
            val maxCount = stats.first().count
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                stats.forEach { stat ->
                    val target = if (maxCount > 0) {
                        (stat.count.toFloat() / maxCount).coerceIn(0.04f, 1f)
                    } else {
                        0f
                    }
                    val fraction by animateFloatAsState(
                        targetValue = target,
                        animationSpec = if (reducedMotion) {
                            snap()
                        } else {
                            MaterialTheme.motionScheme.defaultSpatialSpec()
                        },
                        label = "symptomBar"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = stringResource(stat.symptom.displayNameRes()),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.stat_occurrences_format,
                                    stat.count,
                                    stat.count
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = supportingColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clearAndSetSemantics {},
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodStatsCard(
    records: List<DailyRecord>,
    modifier: Modifier = Modifier
) {
    val stats = remember(records) { records.toMoodStats() }
    val daysWithMood = remember(records) { records.count { it.mood != null } }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant

    StatsCard(
        title = stringResource(R.string.stat_mood_title),
        supporting = if (daysWithMood > 0) {
            pluralStringResource(R.plurals.stat_mood_subtitle, daysWithMood, daysWithMood)
        } else {
            null
        },
        modifier = modifier
    ) {
        if (stats.isEmpty()) {
            StatsCardEmptyHint(text = stringResource(R.string.stat_mood_empty))
        } else {
            MoodDistributionBar(stats = stats)
            Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                stats.forEach { stat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(stat.mood.statsColor())
                        )
                        Text(
                            text = stat.mood.emoji(),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(stat.mood.displayNameRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.stat_mood_legend_format,
                                stat.count,
                                stat.count,
                                (stat.ratio * 100).toInt()
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = supportingColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodDistributionBar(stats: List<MoodStat>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        stats.forEach { stat ->
            Box(
                modifier = Modifier
                    .weight(stat.ratio.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(stat.mood.statsColor())
            )
        }
    }
}

@Composable
private fun StatsCard(
    title: String,
    supporting: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun StatsCardEmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 20.dp)
    )
}

@Composable
private fun StatisticsExpressiveEmptyState(
    topInset: Dp,
    bottomInset: Dp,
    onRecordClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val growth = rememberInsightGrowth()
    val compactHeight = isCompactHeightWindow()

    Column(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val viewportHeight = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = topInset + if (compactHeight) 4.dp else 8.dp,
                        bottom = if (compactHeight) 4.dp else 12.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StatisticsEmptyInsightArtwork(
                        growth = growth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compactHeight) 148.dp else 256.dp)
                    )
                    Spacer(Modifier.height(if (compactHeight) 8.dp else 16.dp))
                    Text(
                        text = stringResource(R.string.stat_empty_status),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(if (compactHeight) 2.dp else 8.dp))
                    Text(
                        text = stringResource(R.string.stat_empty_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    end = 24.dp,
                    bottom = bottomInset + if (compactHeight) 6.dp else 12.dp
                ),
            contentAlignment = Alignment.CenterEnd
        ) {
            EmptyStateActionButton(
                text = stringResource(R.string.home_empty_cta),
                onClick = onRecordClick
            )
        }
    }
}

private data class InsightOrb(
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val delay: Float,
    val sparkle: Boolean = false
)

@Composable
private fun StatisticsEmptyInsightArtwork(
    growth: State<Float>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val warm = MaterialTheme.colorScheme.tertiaryContainer
    val follicular = phaseData(CyclePhase.FOLLICULAR)
    val ovulation = phaseData(CyclePhase.OVULATION)
    val luteal = phaseData(CyclePhase.LUTEAL)
    val dark = isDarkTheme()
    val orbs = listOf(
        InsightOrb(58f, 192f, 19f, follicular.accent, delay = 0.06f),
        InsightOrb(122f, 166f, 25f, luteal.accent, delay = 0.20f),
        InsightOrb(190f, 126f, 31f, ovulation.accent, delay = 0.34f),
        InsightOrb(270f, 76f, 41f, primary, delay = 0.48f, sparkle = true)
    )

    Canvas(
        modifier = modifier.clearAndSetSemantics { }
    ) {
        val d = 1.dp.toPx()
        val designWidth = 340f * d
        val designHeight = 256f * d
        val scale = minOf(size.width / designWidth, size.height / designHeight)
        val offsetX = (size.width - designWidth * scale) / 2f
        val offsetY = (size.height - designHeight * scale) / 2f
        val progress = growth.value
        val backdrop = (progress / 0.55f).coerceIn(0f, 1f)
        val topLift = if (dark) 0.16f else 0.22f

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawCircle(
                color = ovulation.container.copy(alpha = backdrop),
                radius = 58f * d * (0.84f + 0.16f * backdrop),
                center = Offset(108f * d, 158f * d)
            )
            drawCircle(
                color = warm.copy(alpha = backdrop),
                radius = 96f * d * (0.82f + 0.18f * backdrop),
                center = Offset(204f * d, 112f * d)
            )
            drawCircle(
                color = primary.copy(alpha = 0.62f * backdrop),
                radius = 11f * d * (0.7f + 0.3f * backdrop),
                center = Offset(48f * d, 82f * d),
                style = Stroke(width = 3f * d)
            )
            drawCircle(
                color = ovulation.accent.copy(alpha = 0.9f * backdrop),
                radius = 6f * d * backdrop,
                center = Offset(296f * d, 168f * d)
            )
            drawCircle(
                color = luteal.accent.copy(alpha = 0.9f * backdrop),
                radius = 5f * d * backdrop,
                center = Offset(82f * d, 58f * d)
            )

            val nodes = orbs.map { Offset(it.x * d, it.y * d) }
            val ribbon = insightRibbonPath(nodes)
            val revealX = nodes.first().x + (nodes.last().x - nodes.first().x) * progress.coerceIn(0f, 1f)
            clipRect(right = revealX) {
                drawPath(
                    path = ribbon,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            follicular.accent,
                            luteal.accent,
                            ovulation.accent,
                            primary
                        ),
                        start = nodes.first(),
                        end = nodes.last()
                    ),
                    style = Stroke(
                        width = 18f * d,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            orbs.forEach { orb ->
                val appear = ((progress - orb.delay) / (1f - orb.delay)).coerceIn(0f, 1.08f)
                if (appear <= 0.001f) return@forEach
                val radius = orb.radius * d * appear
                val center = Offset(orb.x * d, orb.y * d)
                val highlight = lerp(orb.color, Color.White, topLift)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(highlight, orb.color),
                        center = Offset(center.x - radius * 0.36f, center.y - radius * 0.4f),
                        radius = radius * 1.5f
                    ),
                    radius = radius,
                    center = center
                )
                if (orb.sparkle) {
                    val settled = appear.coerceAtMost(1f)
                    drawInsightSparkle(
                        center = center,
                        radius = 15f * d * settled,
                        color = onPrimary.copy(alpha = settled)
                    )
                }
            }
        }
    }
}

private fun insightRibbonPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (index in 0 until points.lastIndex) {
        val p0 = points[(index - 1).coerceAtLeast(0)]
        val p1 = points[index]
        val p2 = points[index + 1]
        val p3 = points[(index + 2).coerceAtMost(points.lastIndex)]
        val c1x = p1.x + (p2.x - p0.x) / 6f
        val c1y = p1.y + (p2.y - p0.y) / 6f
        val c2x = p2.x - (p3.x - p1.x) / 6f
        val c2y = p2.y - (p3.y - p1.y) / 6f
        path.cubicTo(c1x, c1y, c2x, c2y, p2.x, p2.y)
    }
    return path
}

private fun DrawScope.drawInsightSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    if (radius <= 0f) return
    val inner = radius * 0.16f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
private fun rememberInsightGrowth(): State<Float> {
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    return animateFloatAsState(
        targetValue = if (entered || reducedMotion) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.defaultSpatialSpec()
        },
        label = "statEmptyInsight"
    )
}

private fun expressivePreviewPoints(
    lengths: List<Int>,
    base: LocalDate
): List<CycleTrendPoint> = lengths.mapIndexed { index, length ->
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

private fun expressivePreviewState(): StatisticsUiState.Success {
    val lengths = listOf(28, 30, 26, 33, 28, 22, 29, 31, 27, 28, 34, 29)
    val points = expressivePreviewPoints(lengths, LocalDate.of(2026, 3, 12))
    val symptoms = listOf(
        Symptom.CRAMPS,
        Symptom.FATIGUE,
        Symptom.HEADACHE,
        Symptom.BLOATING,
        Symptom.INSOMNIA
    )
    val moods = Mood.entries
    val records = (0 until 300).map { offset ->
        DailyRecord(
            id = offset.toLong() + 1,
            date = points.first().startDate.plusDays(offset.toLong()),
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
    return StatisticsUiState.Success(
        trendPoints = points,
        statistics = CycleStatistics.fromCycleLengths(
            cycleLengths = lengths,
            periodLengths = lengths.map { 5 }
        ),
        totalCycles = lengths.size + 1,
        hasData = true,
        avgCycleLength = lengths.average().roundToInt(),
        longestCycle = lengths.max(),
        shortestCycle = lengths.min(),
        avgPeriodLength = 5,
        validCycleCount = lengths.size,
        dailyRecords = records
    )
}

@Preview(showBackground = true, name = "分析 · M3E")
@Composable
private fun StatisticsExpressivePreview() {
    PeriodVibeTheme {
        StatisticsExpressiveScaffold(
            uiState = expressivePreviewState(),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(
    showBackground = true,
    name = "分析 · M3E 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun StatisticsExpressiveDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        StatisticsExpressiveScaffold(
            uiState = expressivePreviewState(),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(
    showBackground = true,
    name = "分析 · M3E 宽窗",
    widthDp = 1000,
    heightDp = 800
)
@Composable
private fun StatisticsExpressiveWidePreview() {
    PeriodVibeTheme {
        StatisticsExpressiveScaffold(
            uiState = expressivePreviewState(),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(showBackground = true, name = "分析 · M3E 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun StatisticsExpressiveLandscapePreview() {
    PeriodVibeTheme {
        StatisticsExpressiveScaffold(
            uiState = expressivePreviewState(),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(showBackground = true, name = "分析 · M3E 空态")
@Composable
private fun StatisticsExpressiveEmptyPreview() {
    PeriodVibeTheme {
        StatisticsExpressiveScaffold(
            uiState = StatisticsUiState.Success(
                trendPoints = emptyList(),
                statistics = CycleStatistics.fromCycleLengths(
                    cycleLengths = emptyList(),
                    periodLengths = emptyList()
                ),
                totalCycles = 0,
                hasData = false
            ),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

enum class TrendRange(val count: Int?) {
    LAST_6(6),
    LAST_12(12),
    ALL(null)
}
