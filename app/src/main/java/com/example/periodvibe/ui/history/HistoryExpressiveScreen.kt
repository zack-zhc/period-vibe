package com.example.periodvibe.ui.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.ui.components.ConfirmDialog
import com.example.periodvibe.ui.components.EmptyStateLabel
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.isCompactHeightWindow
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val LoadingIndicatorDelayMillis = 200L

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun HistoryExpressiveScreen(
    onNavigateBack: () -> Unit,
    onCycleClick: (Long) -> Unit,
    onRequestExitDetail: () -> Unit = {},
    listDetailPane: Boolean = false,
    selectedCycleId: Long? = null,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val historyData by viewModel.historyData.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val deleteErrorRes by viewModel.deleteError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    val historyState = historyData as? HistoryUiState.Success
    val compactHeight = isCompactHeightWindow()
    val useLargeTopBar = !compactHeight && !listDetailPane
    val largeScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    val pinnedScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val activeScrollBehavior: TopAppBarScrollBehavior =
        if (useLargeTopBar) largeScrollBehavior else pinnedScrollBehavior

    val motion = MaterialTheme.motionScheme
    val reducedMotion = rememberReducedMotion()
    val showBackAction = !listDetailPane

    var autoSelectionRequested by rememberSaveable { mutableStateOf(false) }
    var deletingSelectedCycleId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(listDetailPane, historyState?.cycles, selectedCycleId) {
        if (!listDetailPane) return@LaunchedEffect
        val cycles = historyState?.cycles ?: return@LaunchedEffect
        if (cycles.isEmpty()) {
            autoSelectionRequested = false
            deletingSelectedCycleId = null
            return@LaunchedEffect
        }
        val deletingId = deletingSelectedCycleId
        if (deletingId != null) {
            if (cycles.any { it.cycle.id == deletingId }) return@LaunchedEffect
            deletingSelectedCycleId = null
            if (selectedCycleId == null) {
                onCycleClick(cycles.first().cycle.id)
            }
            return@LaunchedEffect
        }
        if (autoSelectionRequested) return@LaunchedEffect
        autoSelectionRequested = true
        if (selectedCycleId == null) {
            onCycleClick(cycles.first().cycle.id)
        }
    }

    val emptyWash = animateFloatAsState(
        targetValue = if (historyState?.hasData == false) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "historyEmptyWash"
    )
    val washColor = MaterialTheme.colorScheme.primary
    val pageSurfaceColor = MaterialTheme.colorScheme.surface

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(activeScrollBehavior.nestedScrollConnection)
            .drawBehind {
                drawRect(pageSurfaceColor)
                if (emptyWash.value > 0f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                washColor.copy(alpha = 0.11f * emptyWash.value),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, 0f),
                            radius = size.width * 1.05f
                        )
                    )
                }
            },
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = bottomBarContentWindowInsets(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val appBarColors = TopAppBarDefaults.topAppBarColors(
                containerColor = pageSurfaceColor,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            val topBarFadeSpec = motion.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = useLargeTopBar,
                transitionSpec = {
                    (fadeIn(topBarFadeSpec) togetherWith fadeOut(topBarFadeSpec)).using(
                        if (reducedMotion) {
                            null
                        } else {
                            SizeTransform(clip = false) { _, _ ->
                                motion.defaultSpatialSpec<IntSize>()
                            }
                        }
                    )
                },
                label = "historyTopBar"
            ) { large ->
                if (large) {
                    LargeFlexibleTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.history_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                        },
                        subtitle = {
                            Text(
                                text = historySubtitle(historyState),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            if (showBackAction) {
                                BackIconButton(onClick = onNavigateBack)
                            }
                        },
                        actions = {
                            BackfillAction(onClick = { viewModel.showBackfillDialog() })
                        },
                        colors = appBarColors,
                        scrollBehavior = largeScrollBehavior
                    )
                } else {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.history_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                        },
                        navigationIcon = {
                            if (showBackAction) {
                                BackIconButton(onClick = onNavigateBack)
                            }
                        },
                        actions = {
                            BackfillAction(onClick = { viewModel.showBackfillDialog() })
                        },
                        colors = appBarColors,
                        scrollBehavior = pinnedScrollBehavior
                    )
                }
            }
        }
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = historyData) {
                is HistoryUiState.Loading -> HistoryLoading(
                    topInset = topInset,
                    modifier = Modifier.fillMaxSize()
                )

                is HistoryUiState.Error -> HistoryErrorState(
                    message = stringResource(state.messageRes),
                    topInset = topInset,
                    bottomInset = bottomInset,
                    onRetry = { viewModel.retry() },
                    onBackfillClick = { viewModel.showBackfillDialog() }
                )

                is HistoryUiState.Success -> {
                    Crossfade(
                        targetState = state.hasData,
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>(),
                        label = "historyBody"
                    ) { hasDataNow ->
                        if (hasDataNow) {
                            HistoryListBody(
                                state = state,
                                selectedPaneCycleId = selectedCycleId,
                                compactHeight = compactHeight,
                                topInset = topInset,
                                bottomInset = bottomInset,
                                onRowClick = onCycleClick,
                                onRowDelete = { cycleId ->
                                    if (cycleId == selectedCycleId) {
                                        onRequestExitDetail()
                                        deletingSelectedCycleId = cycleId
                                    }
                                    viewModel.requestDeleteCycle(cycleId)
                                }
                            )
                        } else {
                            HistoryEmptyState(
                                topInset = topInset,
                                bottomInset = bottomInset,
                                onRecordClick = { viewModel.showRecordSheet() },
                                onBackfillClick = { viewModel.showBackfillDialog() }
                            )
                        }
                    }
                }
            }
        }
    }

    val deleteErrorText = deleteErrorRes?.let { stringResource(it) }
    val deleteErrorContent: (@Composable ColumnScope.() -> Unit)? = if (deleteErrorText != null) {
        {
            Text(
                text = deleteErrorText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    } else {
        null
    }
    val isDeleting = screenState.isDeleting
    screenState.pendingDeleteCycleId?.let { pendingId ->
        ConfirmDialog(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(R.string.history_delete_cycle_message),
            confirmText = stringResource(R.string.history_delete),
            cancelText = stringResource(R.string.history_cancel),
            onConfirm = { viewModel.confirmDeleteCycle() },
            onDismiss = {
                if (isDeleting) return@ConfirmDialog
                viewModel.hideDeleteCycleDialog()
                if (deletingSelectedCycleId == pendingId) {
                    deletingSelectedCycleId = null
                    onCycleClick(pendingId)
                }
            },
            destructive = true,
            content = deleteErrorContent
        )
    }

    if (screenState.showRecordSheet) {
        RecordSheetM3(
            hasCurrentCycle = false,
            onDismiss = { viewModel.hideRecordSheet() },
            onSave = { date, flowLevel, symptoms, mood, note ->
                viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
            }
        )
    }

    if (screenState.showBackfillDialog) {
        val occupiedRanges = remember(historyState) {
            historyState?.cycles.orEmpty().map {
                com.example.periodvibe.ui.components.OccupiedPeriodRange(
                    start = it.cycle.startDate,
                    end = it.cycle.endDate ?: java.time.LocalDate.now()
                )
            }
        }
        com.example.periodvibe.ui.components.BackfillPeriodDialog(
            initialDate = viewModel.defaultBackfillStartDate(),
            occupiedRanges = occupiedRanges,
            onConfirm = { start, end -> viewModel.backfillPeriod(start, end) },
            onDismiss = { viewModel.hideBackfillDialog() }
        )
    }
}

@Composable
private fun BackIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.history_back),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun historySubtitle(state: HistoryUiState.Success?): String {
    val cycles = state?.cycles.orEmpty()
    if (cycles.isEmpty()) return stringResource(R.string.history_large_sub)
    val locale = LocalConfiguration.current.locales[0]
    val formatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.yearMonthFormatter(locale) }
    val first = cycles.minOf { it.cycle.startDate }
    val last = cycles.maxOf { it.cycle.startDate }
    val firstText = first.format(formatter)
    val lastText = last.format(formatter)
    if (firstText == lastText) return firstText
    return stringResource(R.string.history_span_format, firstText, lastText)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackfillAction(onClick: () -> Unit) {
    val label = stringResource(R.string.history_backfill_action)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            TooltipAnchorPosition.Above
        ),
        tooltip = { PlainTooltip { Text(text = label) } },
        state = rememberTooltipState()
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Rounded.EditCalendar,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private val ListHorizontalPadding = 16.dp

@Composable
internal fun HistoryListBody(
    state: HistoryUiState.Success,
    selectedPaneCycleId: Long?,
    compactHeight: Boolean,
    topInset: Dp,
    bottomInset: Dp,
    onRowClick: (Long) -> Unit,
    onRowDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val locale = LocalConfiguration.current.locales[0]
    val entries = remember(state.cycles, locale) {
        buildHistoryListEntries(state.cycles, locale)
    }
    var revealedCycleId by remember { mutableStateOf<Long?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = HistoryContentMaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = ListHorizontalPadding,
                end = ListHorizontalPadding,
                top = topInset + 8.dp,
                bottom = bottomInset + 24.dp
            )
        ) {
            item(key = "overview", contentType = "overview") {
                HistoryOverviewCard(
                    state = state,
                    compactHeight = compactHeight,
                    showRhythm = !compactHeight,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(
                items = entries,
                key = { it.key },
                contentType = { it.contentType }
            ) { entry ->
                when (entry) {
                    is HistoryListEntry.YearHeader -> YearGroupHeader(
                        year = entry.year,
                        cycleCount = entry.cycleCount,
                        compactHeight = compactHeight
                    )

                    is HistoryListEntry.Cycle -> {
                        val row = entry.row
                        val cycleId = row.cycleId
                        val isSelected = selectedPaneCycleId == cycleId
                        HistoryCycleRow(
                            row = row,
                            isSelected = isSelected,
                            shape = historySegmentShape(
                                index = row.positionInGroup,
                                lastIndex = row.lastPositionInGroup,
                                selected = isSelected
                            ),
                            compactHeight = compactHeight,
                            revealed = revealedCycleId == cycleId,
                            onRevealedChange = { isRevealed ->
                                revealedCycleId = when {
                                    isRevealed -> cycleId
                                    revealedCycleId == cycleId -> null
                                    else -> revealedCycleId
                                }
                            },
                            onClick = {
                                revealedCycleId = null
                                onRowClick(cycleId)
                            },
                            onDeleteClick = {
                                revealedCycleId = null
                                onRowDelete(cycleId)
                            },
                            modifier = Modifier.padding(
                                bottom = if (row.positionInGroup == row.lastPositionInGroup) {
                                    0.dp
                                } else {
                                    HistorySegmentGap
                                }
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCycleRow(
    row: HistoryCycleRowModel,
    isSelected: Boolean,
    shape: Shape,
    compactHeight: Boolean,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deleteLabel = stringResource(R.string.history_delete)
    val currentDeleteClick by rememberUpdatedState(onDeleteClick)
    val containerColor = MaterialTheme.colorScheme.error
    val contentColor = MaterialTheme.colorScheme.onError
    val actions = remember(deleteLabel, containerColor, contentColor) {
        listOf(
            HistorySwipeAction(
                icon = Icons.Rounded.Delete,
                label = deleteLabel,
                containerColor = containerColor,
                contentColor = contentColor,
                onClick = { currentDeleteClick() }
            )
        )
    }
    HistorySwipeRow(
        shape = shape,
        revealed = revealed,
        onRevealedChange = onRevealedChange,
        onContentClick = onClick,
        onDismissed = onDeleteClick,
        actions = actions,
        modifier = modifier
    ) { contentModifier, rowClick ->
        CycleRowSurface(
            row = row,
            isSelected = isSelected,
            shape = shape,
            compactHeight = compactHeight,
            onClick = rowClick,
            modifier = contentModifier
        )
    }
}

@Composable
private fun CycleRowSurface(
    row: HistoryCycleRowModel,
    isSelected: Boolean,
    shape: Shape,
    compactHeight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cycleLength = row.cycleLengthText
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val flowText = when (row.averageFlowLevel) {
        FlowLevel.LIGHT -> stringResource(R.string.history_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.history_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.history_flow_heavy)
        null -> ""
    }
    val periodDays = row.periodDaysCount
    val supporting = listOfNotNull(
        if (periodDays > 0) {
            pluralStringResource(R.plurals.history_period_days_chip, periodDays, periodDays)
        } else {
            null
        },
        flowText.takeIf { it.isNotEmpty() }
    ).joinToString(" · ")

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>(),
        label = "historyRowColor"
    )

    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.history_view_detail),
                    onClick = onClick
                )
                .semantics(mergeDescendants = true) {
                    if (isSelected) selected = true
                }
                .padding(
                    start = 16.dp,
                    end = 24.dp,
                    top = if (compactHeight) 8.dp else 10.dp,
                    bottom = if (compactHeight) 8.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.dateRange,
                    style = AppType.historyRowLabel(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (supporting.isNotEmpty()) {
                    Text(
                        text = supporting,
                        style = AppType.historyRowSupporting(),
                        color = supportingColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            if (cycleLength != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = cycleLength,
                            style = AppType.historyRowTrailing(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.history_unit_days),
                            style = MaterialTheme.typography.labelSmall,
                            color = supportingColor,
                            modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.history_cycle_length_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = supportingColor
                    )
                }
            } else if (row.isInProgress) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = stringResource(R.string.history_cycle_in_progress),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = supportingColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun overviewDigest(state: HistoryUiState.Success): String {
    val locale = LocalConfiguration.current.locales[0]
    val parts = mutableListOf<String>()
    parts += pluralStringResource(
        R.plurals.history_cycles_count,
        state.totalCycles,
        state.totalCycles
    )
    state.avgPeriodLength?.let {
        parts += pluralStringResource(R.plurals.history_avg_period_value_format, it, it)
    }
    val shortest = state.shortestCycle
    val longest = state.longestCycle
    if (shortest != null && longest != null) {
        parts += stringResource(
            R.string.history_range_value_format,
            "${localizedNumber(shortest, locale)}–${localizedNumber(longest, locale)}"
        )
    }
    return parts.joinToString(" · ")
}

@Composable
private fun HistoryOverviewCard(
    state: HistoryUiState.Success,
    compactHeight: Boolean,
    showRhythm: Boolean,
    modifier: Modifier = Modifier
) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    val supportingColor = extendedColors.onPrimaryContainerSupporting
    val locale = LocalConfiguration.current.locales[0]
    val recentLengths = remember(state.cycles) {
        state.cycles
            .sortedBy { it.cycle.startDate }
            .mapNotNull { item -> item.cycleLengthDays }
            .takeLast(8)
    }
    val avgText = state.avgCycleLength?.let { localizedNumber(it, locale) }

    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compactHeight) 20.dp else 24.dp,
                vertical = if (compactHeight) 14.dp else 20.dp
            )
        ) {
            if (avgText == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = supportingColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.history_need_more_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = contentColor
                    )
                }
                Text(
                    text = stringResource(R.string.history_need_more_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 6.dp)
                )
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = avgText,
                        style = AppType.historyAverageValue(if (compactHeight) 38.sp else 46.sp),
                        color = contentColor
                    )
                    Text(
                        text = stringResource(R.string.history_unit_days),
                        style = MaterialTheme.typography.titleMedium,
                        color = supportingColor,
                        modifier = Modifier.padding(
                            start = 4.dp,
                            bottom = if (compactHeight) 6.dp else 8.dp
                        )
                    )
                }
                Text(
                    text = stringResource(R.string.history_avg_cycle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor
                )
                Text(
                    text = overviewDigest(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 8.dp)
                )
                if (showRhythm && recentLengths.size >= 3) {
                    Text(
                        text = stringResource(
                            R.string.history_rhythm_recent_format,
                            recentLengths.size
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = supportingColor,
                        modifier = Modifier.padding(top = if (compactHeight) 12.dp else 18.dp)
                    )
                    CycleRhythmBars(
                        lengths = recentLengths,
                        color = contentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compactHeight) 34.dp else 48.dp)
                            .padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun YearGroupHeader(
    year: Int,
    cycleCount: Int,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (compactHeight) 16.dp else 24.dp, bottom = 8.dp)
    ) {
        Text(
            text = localizedNumber(year, locale),
            style = AppType.historyYearHeader(if (compactHeight) 22.sp else 26.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = pluralStringResource(R.plurals.history_cycles_count, cycleCount, cycleCount),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HistoryEmptyState(
    topInset: Dp,
    bottomInset: Dp,
    onRecordClick: () -> Unit,
    onBackfillClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enter = rememberEmptyStateEnter()
    val sizing = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]
    val monthDayFormatter = AppDateFormats.rememberMonthDayFormatter()
    val todayLabel = stringResource(R.string.history_empty_today, today.format(monthDayFormatter))
    val dayNumber = localizedNumber(today.dayOfMonth, locale)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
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
                    top = topInset + 20.dp,
                    bottom = bottomInset + 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = EmptyStateContentMaxWidth)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                EmptyStateLabel(text = stringResource(R.string.history_empty_status))
                Spacer(modifier = Modifier.height(12.dp))
                EmptyHeadline()
                Spacer(modifier = Modifier.height(30.dp))
                HistoryEmptyLedger(
                    enter = enter,
                    sizing = sizing,
                    todayLabel = todayLabel,
                    dayNumber = dayNumber
                )
                Spacer(modifier = Modifier.height(26.dp))
                Button(
                    onClick = onRecordClick,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_cta_record),
                        style = AppType.flowCta()
                    )
                }
                TextButton(
                    onClick = onBackfillClick,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditCalendar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.history_backfill_empty_action))
                }
            }
        }
    }
}

private val EmptyStateContentMaxWidth = 480.dp
private val EmptyNodeColumnWidth = 56.dp
private val EmptyAnchorNodeSize = 56.dp
private val EmptyGhostNodeSize = 38.dp
private val EmptyRailWidth = 3.dp
private val EmptyLedgerShapeRadius = 32.dp

@Composable
private fun EmptyHeadline() {
    val firstLine = stringResource(R.string.history_empty_headline)
    val accentLine = stringResource(R.string.history_empty_headline_accent)
    val accentColor = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            append(firstLine)
            append('\n')
            withStyle(SpanStyle(color = accentColor)) { append(accentLine) }
        },
        style = AppType.historyPageTitle(34.sp),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun HistoryEmptyLedger(
    enter: EmptyStateEnter,
    sizing: Float,
    todayLabel: String,
    dayNumber: String,
    modifier: Modifier = Modifier
) {
    val luteal = phaseData(CyclePhase.LUTEAL)
    val ovulation = phaseData(CyclePhase.OVULATION)
    val accent = MaterialTheme.colorScheme.primary
    val connector = MaterialTheme.colorScheme.outlineVariant
    val anchorSize = EmptyAnchorNodeSize * sizing
    val anchorInnerSize = (EmptyAnchorNodeSize - 12.dp) * sizing
    val ghostSize = EmptyGhostNodeSize * sizing
    val nodeColumnWidth = EmptyNodeColumnWidth * sizing
    val ledgerShape = RoundedCornerShape(EmptyLedgerShapeRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    rotationZ = -2.4f * enter.spatial.value
                    translationY = 10.dp.toPx() * enter.spatial.value
                }
                .clip(ledgerShape)
                .background(luteal.container)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    rotationZ = 1.3f * enter.spatial.value
                    translationY = 5.dp.toPx() * enter.spatial.value
                }
                .clip(ledgerShape)
                .background(ovulation.container)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = enter.effects.value
                    translationY = (1f - enter.spatial.value) * 24.dp.toPx()
                },
            shape = ledgerShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)
            ) {
                EmptyAnchorRow(
                    todayLabel = todayLabel,
                    dayNumber = dayNumber,
                    accent = accent,
                    connector = connector,
                    anchorSize = anchorSize,
                    anchorInnerSize = anchorInnerSize,
                    nodeColumnWidth = nodeColumnWidth
                )
                EmptyGhostRow(
                    title = stringResource(R.string.history_empty_next_period),
                    supporting = stringResource(R.string.history_empty_next_period_supporting),
                    icon = Icons.Rounded.CalendarMonth,
                    showConnector = true,
                    ghostSize = ghostSize,
                    nodeColumnWidth = nodeColumnWidth,
                    sizing = sizing
                )
                EmptyGhostRow(
                    title = stringResource(R.string.history_empty_cycle_length),
                    supporting = stringResource(R.string.history_empty_cycle_length_supporting),
                    icon = Icons.Rounded.Insights,
                    showConnector = false,
                    ghostSize = ghostSize,
                    nodeColumnWidth = nodeColumnWidth,
                    sizing = sizing
                )
            }
        }
    }
}

@Composable
private fun EmptyAnchorRow(
    todayLabel: String,
    dayNumber: String,
    accent: Color,
    connector: Color,
    anchorSize: Dp,
    anchorInnerSize: Dp,
    nodeColumnWidth: Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(nodeColumnWidth)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(anchorSize)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.24f),
                                    accent.copy(alpha = 0f)
                                ),
                                center = center,
                                radius = size.minDimension / 2f
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(anchorInnerSize),
                    shape = CircleShape,
                    color = accent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = dayNumber,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .width(EmptyRailWidth)
                    .weight(1f)
                    .padding(top = 4.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.55f), connector)
                        ),
                        shape = CircleShape
                    )
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 10.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = todayLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.history_empty_day_one),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.history_empty_today_supporting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun EmptyGhostRow(
    title: String,
    supporting: String,
    icon: ImageVector,
    showConnector: Boolean,
    ghostSize: Dp,
    nodeColumnWidth: Dp,
    sizing: Float,
    modifier: Modifier = Modifier
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(nodeColumnWidth)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(ghostSize)
                    .drawBehind {
                        drawCircle(
                            color = outline,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(5.dp.toPx(), 4.dp.toPx())
                                )
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp * sizing)
                )
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(top = 4.dp)
                        .drawBehind {
                            drawLine(
                                color = outline,
                                start = Offset(size.width / 2f, 0f),
                                end = Offset(size.width / 2f, size.height),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(5.dp.toPx(), 6.dp.toPx())
                                )
                            )
                        }
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = if (showConnector) 20.dp else 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

private class EmptyStateEnter(
    val spatial: Animatable<Float, AnimationVector1D>,
    val effects: Animatable<Float, AnimationVector1D>
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberEmptyStateEnter(): EmptyStateEnter {
    val reducedMotion = rememberReducedMotion()
    val spatial = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val effects = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            spatial.snapTo(1f)
        } else {
            spatial.animateTo(1f, spatialSpec)
        }
    }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            effects.snapTo(1f)
        } else {
            effects.animateTo(1f, effectsSpec)
        }
    }
    return EmptyStateEnter(spatial = spatial, effects = effects)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HistoryLoading(
    topInset: Dp,
    modifier: Modifier = Modifier
) {
    var showIndicator by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(LoadingIndicatorDelayMillis)
        showIndicator = true
    }
    Box(
        modifier = modifier
            .horizontalCutoutInsets()
            .padding(top = topInset),
        contentAlignment = Alignment.Center
    ) {
        if (showIndicator) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LoadingIndicator(
                    modifier = Modifier.size(48.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.history_loading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HistoryErrorState(
    message: String,
    topInset: Dp,
    bottomInset: Dp,
    onRetry: () -> Unit,
    onBackfillClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .padding(top = topInset, bottom = bottomInset)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = stringResource(R.string.history_error_title),
                style = AppType.cardTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            FilledTonalButton(
                onClick = onRetry,
                shape = CircleShape,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.history_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            TextButton(onClick = onBackfillClick) {
                Text(text = stringResource(R.string.history_backfill_empty_action))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryListPreviewContent(
    state: HistoryUiState.Success,
    compactHeight: Boolean = false
) {
    Scaffold(
        contentWindowInsets = bottomBarContentWindowInsets(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.history_title)) },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.history_back)
                        )
                    }
                }
            )
        }
    ) { inner ->
        HistoryListBody(
            state = state,
            selectedPaneCycleId = null,
            compactHeight = compactHeight,
            topInset = inner.calculateTopPadding(),
            bottomInset = inner.calculateBottomPadding(),
            onRowClick = {},
            onRowDelete = {}
        )
    }
}

@Preview(showBackground = true, name = "历史列表")
@Composable
private fun HistoryListPreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(previewHistoryState())
    }
}

@Preview(
    showBackground = true,
    name = "历史列表 · 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HistoryListDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryListPreviewContent(previewHistoryState())
    }
}

@Preview(showBackground = true, name = "历史列表 · 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun HistoryListLandscapePreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(
            state = previewHistoryState(),
            compactHeight = true
        )
    }
}

@Preview(showBackground = true, name = "历史列表 · 折叠/宽屏", widthDp = 773, heightDp = 820)
@Composable
private fun HistoryListWidePreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(state = previewHistoryState())
    }
}

@Preview(showBackground = true, name = "历史列表 · 数据不足")
@Composable
private fun HistoryListNeedMorePreview() {
    PeriodVibeTheme {
        HistoryListPreviewContent(
            state = HistoryUiState.Success(
                cycles = previewCycles().take(1),
                totalCycles = 1,
                hasData = true
            )
        )
    }
}

@Preview(showBackground = true, name = "历史列表 · 空态")
@Composable
private fun HistoryListEmptyPreview() {
    PeriodVibeTheme {
        Scaffold(
            contentWindowInsets = bottomBarContentWindowInsets()
        ) { inner ->
            HistoryEmptyState(
                topInset = inner.calculateTopPadding(),
                bottomInset = inner.calculateBottomPadding(),
                onRecordClick = {},
                onBackfillClick = {},
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
