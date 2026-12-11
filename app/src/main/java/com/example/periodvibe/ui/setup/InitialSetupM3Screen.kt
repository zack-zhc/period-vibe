package com.example.periodvibe.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.FlowTopActions
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.settings.components.M3SettingRow
import com.example.periodvibe.ui.settings.components.M3SettingsSection
import com.example.periodvibe.ui.settings.components.M3SliderRow
import com.example.periodvibe.ui.settings.components.SettingsIconTone
import com.example.periodvibe.ui.setup.components.formatSetupDate
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InitialSetupM3Screen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InitialSetupViewModel = hiltViewModel()
) {
    val setupData by viewModel.setupData.collectAsStateWithLifecycle()
    val onCompleteEvent by viewModel.onComplete.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val saveError by viewModel.error.collectAsStateWithLifecycle()
    LaunchedEffect(onCompleteEvent) {
        if (onCompleteEvent) onComplete()
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        val metrics = LocalAppFormFactorMetrics.current
        val twoColumn = metrics.isTabletForm || metrics.isCompactHeight
        val compactHeight = metrics.isCompactHeight
        var cycle by rememberSaveable {
            mutableIntStateOf(setupData.cycleLength ?: SetupLimits.DEFAULT_CYCLE)
        }
        var period by rememberSaveable {
            mutableIntStateOf(setupData.periodLength ?: SetupLimits.DEFAULT_PERIOD)
        }
        val selectedDate = setupData.lastPeriodStartDate
        val dateText = selectedDate?.let {
            formatSetupDate(it, LocalConfiguration.current.locales[0])
        }

        if (twoColumn) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                FlowTopActions(
                    skipLabel = stringResource(R.string.setup_skip),
                    onSkip = viewModel::skip,
                    skipEnabled = !isSaving
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                SetupHeader()
                                Spacer(modifier = Modifier.height(24.dp))
                                PredictionSummary(
                                    startDate = selectedDate,
                                    cycleLength = cycle,
                                    periodLength = period,
                                    compact = compactHeight
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                SetupForm(
                                    dateText = dateText,
                                    hasDate = selectedDate != null,
                                    cycle = cycle,
                                    period = period,
                                    onDateClick = { showDatePicker = true },
                                    onClearDate = { viewModel.clearLastPeriodStartDate() },
                                    onCycleChange = { cycle = it },
                                    onCycleCommit = viewModel::updateCycleLength,
                                    onPeriodChange = { period = it },
                                    onPeriodCommit = viewModel::updatePeriodLength
                                )
                                if (!compactHeight) {
                                    SetupError(errorRes = saveError)
                                    SetupCta(
                                        onComplete = viewModel::onComplete,
                                        isSaving = isSaving
                                    )
                                }
                            }
                        }
                    }
                    if (compactHeight) {
                        SetupError(errorRes = saveError, modifier = Modifier.fillMaxWidth())
                        SetupCtaBar(onComplete = viewModel::onComplete, isSaving = isSaving)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                FlowTopActions(
                    skipLabel = stringResource(R.string.setup_skip),
                    onSkip = viewModel::skip,
                    skipEnabled = !isSaving
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                    ) {
                        SetupHeader()
                        Spacer(modifier = Modifier.height(20.dp))
                        PredictionSummary(
                            startDate = selectedDate,
                            cycleLength = cycle,
                            periodLength = period
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        SetupForm(
                            dateText = dateText,
                            hasDate = selectedDate != null,
                            cycle = cycle,
                            period = period,
                            onDateClick = { showDatePicker = true },
                            onClearDate = { viewModel.clearLastPeriodStartDate() },
                            onCycleChange = { cycle = it },
                            onCycleCommit = viewModel::updateCycleLength,
                            onPeriodChange = { period = it },
                            onPeriodCommit = viewModel::updatePeriodLength
                        )
                        SetupError(errorRes = saveError)
                        SetupCta(onComplete = viewModel::onComplete, isSaving = isSaving)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        SetupDatePickerDialog(
            selected = setupData.lastPeriodStartDate,
            onSelect = {
                viewModel.updateLastPeriodStartDate(it)
                showDatePicker = false
            },
            onClear = {
                viewModel.clearLastPeriodStartDate()
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun SetupHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.setup_title),
            style = AppType.setupPageTitle(),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.setup_subtitle),
            style = AppType.setupPageSubtitle(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun PredictionSummary(
    startDate: LocalDate?,
    cycleLength: Int,
    periodLength: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(modifier = Modifier.padding(if (compact) 18.dp else 24.dp)) {
            Text(
                text = stringResource(R.string.setup_hero_kicker),
                style = AppType.setupHeroKicker(),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            if (startDate == null) {
                Text(
                    text = stringResource(R.string.setup_hero_no_date),
                    style = AppType.setupHeroEmpty(compact),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = if (compact) 8.dp else 12.dp)
                )
                Text(
                    text = stringResource(R.string.setup_no_date_hint),
                    style = AppType.setupFootnote(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                val nextStart = startDate.plusDays(cycleLength.toLong())
                val today = LocalDate.now()
                val daysUntil = ChronoUnit.DAYS.between(today, nextStart)
                Text(
                    text = formatSetupDate(nextStart, LocalConfiguration.current.locales[0]),
                    style = AppType.setupHeroDate(compact),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = if (daysUntil >= 0) {
                        stringResource(
                            R.string.setup_hero_note_days,
                            daysUntil.toInt(),
                            periodLength
                        )
                    } else {
                        stringResource(R.string.setup_hero_note_general)
                    },
                    style = AppType.setupHeroNote(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SetupForm(
    dateText: String?,
    hasDate: Boolean,
    cycle: Int,
    period: Int,
    onDateClick: () -> Unit,
    onClearDate: () -> Unit,
    onCycleChange: (Int) -> Unit,
    onCycleCommit: (Int) -> Unit,
    onPeriodChange: (Int) -> Unit,
    onPeriodCommit: (Int) -> Unit
) {
    val unit = stringResource(R.string.setup_unit_days)
    M3SettingsSection {
        item {
            M3SettingRow(
                title = stringResource(R.string.setup_last_period_label),
                supporting = dateText ?: stringResource(R.string.setup_date_placeholder),
                icon = Icons.Rounded.CalendarMonth,
                tone = SettingsIconTone.Cycle,
                onClick = onDateClick
            )
        }
        item {
            M3SliderRow(
                label = stringResource(R.string.setup_cycle_length_label),
                value = cycle,
                range = SetupLimits.CYCLE_RANGE,
                valueText = "$cycle $unit",
                description = "${SetupLimits.CYCLE_RANGE.first}–${SetupLimits.CYCLE_RANGE.last} $unit",
                onValueChange = onCycleChange,
                onValueChangeFinished = { onCycleCommit(cycle) }
            )
        }
        item {
            M3SliderRow(
                label = stringResource(R.string.setup_period_length_label),
                value = period,
                range = SetupLimits.PERIOD_RANGE,
                valueText = "$period $unit",
                description = "${SetupLimits.PERIOD_RANGE.first}–${SetupLimits.PERIOD_RANGE.last} $unit",
                onValueChange = onPeriodChange,
                onValueChangeFinished = { onPeriodCommit(period) }
            )
        }
    }
    Text(
        text = stringResource(R.string.setup_optional_hint),
        style = AppType.setupFootnote(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
    if (hasDate) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onClearDate,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(text = stringResource(R.string.setup_sheet_clear))
            }
        }
    }
}

@Composable
private fun SetupError(errorRes: Int?, modifier: Modifier = Modifier) {
    if (errorRes == null) return
    Text(
        text = stringResource(errorRes),
        style = AppType.setupFootnote(),
        color = MaterialTheme.colorScheme.error,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun SetupCta(
    onComplete: () -> Unit,
    isSaving: Boolean,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onComplete,
        enabled = !isSaving,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp)
            .heightIn(min = 56.dp)
    ) {
        SetupCtaLabel(isSaving)
    }
}

@Composable
private fun SetupCtaBar(onComplete: () -> Unit, isSaving: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Button(
            onClick = onComplete,
            enabled = !isSaving,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            SetupCtaLabel(isSaving)
        }
    }
}

@Composable
private fun SetupCtaLabel(isSaving: Boolean) {
    if (isSaving) {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = LocalContentColor.current
        )
    } else {
        Text(
            text = stringResource(R.string.setup_done),
            style = AppType.flowCta()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupDatePickerDialog(
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val todayUtcMillis = remember {
        LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val selectableDates = remember(todayUtcMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= todayUtcMillis

            override fun isSelectableYear(year: Int): Boolean =
                year <= LocalDate.now().year
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli(),
        selectableDates = selectableDates
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onSelect(LocalDate.ofEpochDay(millis / 86_400_000L))
                    }
                }
            ) {
                Text(text = stringResource(R.string.set_confirm))
            }
        },
        dismissButton = {
            Row {
                if (selected != null) {
                    TextButton(onClick = onClear) {
                        Text(text = stringResource(R.string.setup_sheet_clear))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.set_cancel))
                }
            }
        }
    ) {
        DatePicker(
            state = state,
            title = {
                Text(
                    text = stringResource(R.string.setup_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                )
            }
        )
    }
}

@Preview(showBackground = true, name = "初始设置 · M3E")
@Composable
private fun InitialSetupM3Preview() {
    PeriodVibeTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(20.dp)) {
                SetupHeader()
                Spacer(modifier = Modifier.height(20.dp))
                PredictionSummary(
                    startDate = LocalDate.now().minusDays(10),
                    cycleLength = SetupLimits.DEFAULT_CYCLE,
                    periodLength = SetupLimits.DEFAULT_PERIOD
                )
            }
        }
    }
}
