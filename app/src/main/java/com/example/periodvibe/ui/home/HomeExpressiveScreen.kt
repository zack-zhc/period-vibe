@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.example.periodvibe.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.HOME_CHART_SCROLL_FUTURE_DAYS
import com.example.periodvibe.domain.model.HOME_CHART_SCROLL_PAST_DAYS
import com.example.periodvibe.domain.model.HomeWeekBar
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.buildHomeWeekBars
import com.example.periodvibe.domain.model.phaseWindowForDay
import com.example.periodvibe.ui.components.AdaptiveSheet
import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.ConfirmDialog
import com.example.periodvibe.ui.components.EndPeriodDialog
import com.example.periodvibe.ui.components.EmptyStateActionButton
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.components.SimpleAppFormFactorMetrics
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.PhaseData
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeExpressiveScreen(
    onSettingsClick: () -> Unit,
    onOpenCalendar: () -> Unit,
    isCurrent: Boolean = true,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val homeData by viewModel.homeData.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val showRecordSheet = screenState.showRecordSheet
    val showNewCycleSheet = screenState.showNewCycleSheet
    val endPeriodInfo = screenState.endPeriodInfo
    val showNewCycleConfirmation = screenState.showNewCycleConfirmation
    val selectedDate = screenState.selectedDate
    val existingRecord = screenState.existingRecord
    val isSaving = screenState.isSaving

    var showOverflowMenu by remember { mutableStateOf(false) }
    var phaseGuideEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(isCurrent) {
        if (!isCurrent) showOverflowMenu = false
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    val messageRes by viewModel.messageRes.collectAsStateWithLifecycle()
    val successText = messageRes?.let { stringResource(it) }
    LaunchedEffect(successText) {
        if (successText != null) {
            snackbarHostState.showSnackbar(successText, duration = SnackbarDuration.Short)
            viewModel.consumeMessage()
        }
    }

    val bottomBarInset = LocalBottomBarInset.current
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = if (bottomBarInset > 0.dp) bottomBarInset else navBarInset

    val successState = homeData as? HomeUiState.Success
    val reducedMotion = rememberReducedMotion()
    val motion = MaterialTheme.motionScheme

    // 逻辑层的跨零点定时刷新在设备深睡时会被推迟（delay 走 uptime，睡眠期不前进）：
    // 回到前台再补一次取数，保证页头日期 / 贴士 / "补记昨天" / 相位天数不滞留在昨天
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    val screenToday = when (val state = homeData) {
        is HomeUiState.Success -> state.today
        is HomeUiState.NoData -> state.today
        else -> selectedDate
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomInset)
            )
        }
    ) { _ ->
        AnimatedContent(
            targetState = homeData,
            modifier = Modifier.fillMaxSize(),
            contentKey = { state ->
                if (state is HomeUiState.NoData || state is HomeUiState.Success) {
                    "homeScene"
                } else {
                    state::class
                }
            },
            transitionSpec = {
                if (reducedMotion) {
                    (fadeIn(motion.defaultEffectsSpec<Float>()) togetherWith
                        fadeOut(motion.fastEffectsSpec<Float>()))
                        .using(null)
                } else {
                    (fadeIn(motion.defaultEffectsSpec<Float>()) +
                        scaleIn(
                            animationSpec = motion.defaultSpatialSpec<Float>(),
                            initialScale = 0.96f
                        ))
                        .togetherWith(fadeOut(motion.fastEffectsSpec<Float>()))
                        .using(
                            SizeTransform(clip = false) { _, _ ->
                                motion.defaultSpatialSpec<IntSize>()
                            }
                        )
                }
            },
            label = "homeState"
        ) { state ->
            when (state) {
                is HomeUiState.Loading -> HomeLoading()

                is HomeUiState.Error -> HomeErrorBody(
                    message = stringResource(state.messageRes),
                    onRetry = { viewModel.refresh() },
                    onOpenCalendar = onOpenCalendar
                )

                is HomeUiState.NoData, is HomeUiState.Success -> {
                    val today = when (state) {
                        is HomeUiState.NoData -> state.today
                        is HomeUiState.Success -> state.today
                        else -> return@AnimatedContent
                    }
                    PhaseSkyHomeBody(
                        homeState = state,
                        bottomInset = bottomInset,
                        isSaving = isSaving,
                        showOverflowMenu = showOverflowMenu,
                        onOverflowChange = { showOverflowMenu = it },
                        onSettingsClick = onSettingsClick,
                        onStartCycleClick = { viewModel.showNewCycleSheet() },
                        onEndCycleClick = { viewModel.showEndCycleDialog() },
                        onBackfillClick = { viewModel.showRecordSheet(today.minusDays(1)) },
                        onPhaseClick = { date -> phaseGuideEpochDay = date.toEpochDay() },
                        onRecordDate = { date -> viewModel.showRecordSheet(date) }
                    )
                }
            }
        }
    }

    if (showRecordSheet || showNewCycleSheet) {
        RecordSheetM3(
            initialDate = selectedDate,
            today = screenToday,
            hasCurrentCycle = successState?.hasCurrentCycle == true,
            existingRecord = existingRecord,
            onDismiss = {
                if (showRecordSheet) viewModel.hideRecordSheet()
                else viewModel.hideNewCycleSheet()
            },
            onSave = { date, flowLevel, symptoms, mood, note ->
                if (showNewCycleSheet) {
                    viewModel.saveNewCycle(date, flowLevel, symptoms, mood, note)
                } else {
                    viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
                }
            }
        )
    }

    if (endPeriodInfo != null) {
        EndPeriodDialog(
            info = endPeriodInfo!!,
            onConfirm = { endDate -> viewModel.endCycle(endDate) },
            onDismiss = { viewModel.hideEndCycleDialog() }
        )
    }

    if (showNewCycleConfirmation) {
        ConfirmDialog(
            title = stringResource(R.string.home_new_cycle_title),
            message = stringResource(R.string.home_new_cycle_message),
            confirmText = stringResource(R.string.cal_start_cycle),
            cancelText = stringResource(R.string.home_cancel),
            onConfirm = { viewModel.confirmNewCycle() },
            onDismiss = { viewModel.cancelNewCycle() }
        )
    }

    val guideBar = guideBarFor(successState?.weekBars.orEmpty(), phaseGuideEpochDay)
    if (guideBar != null) {
        PhaseDetailSheet(
            phase = guideBar.phase,
            phaseDayIndex = guideBar.phaseDayIndex,
            phaseLength = guideBar.phaseLength,
            onDismiss = { phaseGuideEpochDay = null }
        )
    }
}

@Immutable
private data class HomeHeroModel(
    val success: HomeUiState.Success?,
    val today: LocalDate,
    val weekBars: List<HomeWeekBar>,
    val subjectDate: LocalDate,
    val subjectPhase: CyclePhase,
    val focusedBar: HomeWeekBar?,
    val isTodayFocused: Boolean,
    val isFutureFocused: Boolean,
    val info: PhaseData,
    val cta: FocusedDayCta,
    val countdown: CountdownUi?,
    val isWheelScrolling: Boolean,
    val onWheelScrollChange: (Boolean) -> Unit,
    val backToToday: () -> Unit,
    val onCenterDayChange: ((LocalDate) -> Unit)?,
    val onCenterDayClick: ((LocalDate) -> Unit)?
)

private fun emptyWeekBars(today: LocalDate): List<HomeWeekBar> =
    (-HOME_CHART_SCROLL_PAST_DAYS..HOME_CHART_SCROLL_FUTURE_DAYS).map { offset ->
        HomeWeekBar(
            date = today.plusDays(offset.toLong()),
            phase = CyclePhase.LUTEAL,
            isToday = offset == 0,
            canRecord = offset <= 0
        )
    }

@Composable
private fun emptySkyInfo(): PhaseData {
    val surface = MaterialTheme.colorScheme.surface
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    return PhaseData(
        container = surface,
        onContainer = ink,
        accent = accent,
        onAccent = MaterialTheme.colorScheme.onPrimary,
        accentText = accent,
        heroContainer = surface,
        ink = ink,
        icon = Icons.Rounded.Add
    )
}

@Composable
private fun rememberHomeHeroModel(
    success: HomeUiState.Success?,
    today: LocalDate,
    initialFocusedDate: LocalDate?
): HomeHeroModel {
    var isWheelScrolling by remember { mutableStateOf(false) }
    val onWheelScrollChange: (Boolean) -> Unit = remember {
        { scrolling -> isWheelScrolling = scrolling }
    }
    val weekBars = remember(success, today) {
        success?.weekBars ?: emptyWeekBars(today)
    }

    var focusedEpochDay by rememberSaveable {
        mutableStateOf((initialFocusedDate ?: today).toEpochDay())
    }
    val focusedDate = LocalDate.ofEpochDay(focusedEpochDay)
    val weekDates = remember(weekBars) { weekBars.map { it.date } }
    LaunchedEffect(weekDates, today) {
        if (weekBars.none { it.date.toEpochDay() == focusedEpochDay }) {
            focusedEpochDay = today.toEpochDay()
        }
    }
    val focusedBar = weekBars.firstOrNull { it.date == focusedDate }
        ?: weekBars.firstOrNull { it.isToday }
    val subjectDate = focusedBar?.date ?: focusedDate
    val subjectPhase = focusedBar?.phase ?: success?.phase ?: CyclePhase.LUTEAL
    val isTodayFocused = subjectDate == today
    val isFutureFocused = subjectDate.isAfter(today)

    val targetInfo = if (success == null) emptySkyInfo() else phaseData(subjectPhase)
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val heroColor by animateColorAsState(targetInfo.heroContainer, effectsSpec, label = "skyHero")
    val accentColor by animateColorAsState(targetInfo.accent, effectsSpec, label = "skyAccent")
    val inkColor by animateColorAsState(targetInfo.ink, effectsSpec, label = "skyInk")
    val info = targetInfo.copy(
        heroContainer = heroColor,
        accent = accentColor,
        ink = inkColor
    )

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val countdown = if (success != null) {
        if (isTodayFocused) {
            rememberCountdown(success, today, dateFormatter)
        } else {
            rememberFocusedCountdown(focusedBar)
        }
    } else {
        null
    }

    val hasRecord = success?.weekRecords?.get(subjectDate) != null
    val cta = if (success != null) {
        resolveFocusedDayCta(
            focusedDate = subjectDate,
            today = today,
            hasRecord = hasRecord,
            hasCurrentCycle = success.hasCurrentCycle,
            canRecord = focusedBar?.canRecord ?: false
        )
    } else {
        FocusedDayCta.StartCycle
    }

    val backToToday: () -> Unit = remember(today) {
        { focusedEpochDay = today.toEpochDay() }
    }
    val onCenterDayChange: ((LocalDate) -> Unit)? = remember(success == null) {
        if (success == null) {
            null
        } else {
            { date -> focusedEpochDay = date.toEpochDay() }
        }
    }
    val currentIsTodayFocused by rememberUpdatedState(isTodayFocused)
    val onCenterDayClick: ((LocalDate) -> Unit)? = remember(success == null, backToToday) {
        if (success == null) {
            null
        } else {
            { _ -> if (!currentIsTodayFocused) backToToday() }
        }
    }
    return HomeHeroModel(
        success = success,
        today = today,
        weekBars = weekBars,
        subjectDate = subjectDate,
        subjectPhase = subjectPhase,
        focusedBar = focusedBar,
        isTodayFocused = isTodayFocused,
        isFutureFocused = isFutureFocused,
        info = info,
        cta = cta,
        countdown = countdown,
        isWheelScrolling = isWheelScrolling,
        onWheelScrollChange = onWheelScrollChange,
        backToToday = backToToday,
        onCenterDayChange = onCenterDayChange,
        onCenterDayClick = onCenterDayClick
    )
}

@Composable
private fun PhaseSkyHomeBody(
    homeState: HomeUiState,
    bottomInset: Dp,
    isSaving: Boolean,
    showOverflowMenu: Boolean,
    onOverflowChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onPhaseClick: (LocalDate) -> Unit,
    onRecordDate: (LocalDate) -> Unit = {},
    initialFocusedDate: LocalDate? = null
) {
    val form = LocalAppFormFactorMetrics.current
    val today = when (homeState) {
        is HomeUiState.NoData -> homeState.today
        is HomeUiState.Success -> homeState.today
        else -> return
    }
    val success = homeState as? HomeUiState.Success
    val model = rememberHomeHeroModel(success, today, initialFocusedDate)

    val onCtaClick: () -> Unit = {
        when (model.cta) {
            FocusedDayCta.EditRecord, FocusedDayCta.LogRecord -> onRecordDate(model.subjectDate)
            FocusedDayCta.StartCycle -> onStartCycleClick()
            FocusedDayCta.BackToToday -> model.backToToday()
        }
    }

    val header = @Composable { modifier: Modifier ->
        HomeHeader(
            focusedDate = model.subjectDate,
            isToday = model.isTodayFocused,
            showBackToToday = !model.isTodayFocused && !model.isFutureFocused && success != null,
            onBackToToday = model.backToToday,
            showOverflowMenu = showOverflowMenu,
            onOverflowChange = onOverflowChange,
            onSettingsClick = onSettingsClick,
            modifier = modifier
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(model.info.heroContainer)
    ) {
        if (success == null) {
            EmptyRecordCanvas(
                model = model,
                bottomInset = bottomInset,
                header = header,
                onStartCycleClick = onStartCycleClick,
            )
        } else {
            PhaseCanvasBackdrop(accent = model.info.accent)
            RecordCanvas(
                model = model,
                state = success,
                header = header,
                isSaving = isSaving,
                bottomInset = bottomInset,
                onCtaClick = onCtaClick,
                onEndCycleClick = onEndCycleClick,
                onBackfillClick = onBackfillClick,
                onPhaseClick = onPhaseClick,
            )
        }
    }
}

@Composable
private fun RecordCanvas(
    model: HomeHeroModel,
    state: HomeUiState.Success,
    header: @Composable (Modifier) -> Unit,
    isSaving: Boolean,
    bottomInset: Dp,
    onCtaClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onPhaseClick: (LocalDate) -> Unit
) {
    val info = model.info
    val form = LocalAppFormFactorMetrics.current
    val fontScale = LocalDensity.current.fontScale
    val tablet = form.isTabletForm
    val maxContentWidth = if (tablet) 640.dp else 560.dp
    val ctaMaxWidth = if (tablet) 460.dp else 420.dp
    val onGuideClick: () -> Unit = { model.focusedBar?.let { onPhaseClick(it.date) } }

    if (form.isCompactHeight) {
        CompactRecordCanvas(
            model = model,
            state = state,
            header = header,
            isSaving = isSaving,
            bottomInset = bottomInset,
            maxContentWidth = 560.dp,
            ctaMaxWidth = 420.dp,
            onCtaClick = onCtaClick,
            onEndCycleClick = onEndCycleClick,
            onBackfillClick = onBackfillClick,
            onGuideClick = onGuideClick
        )
        return
    }

    val largeText = fontScale > 1.15f
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .horizontalCutoutInsets()
    ) {
        val availableHeight = maxHeight - bottomInset
        val scrollable = largeText || availableHeight < 575.dp
        val chartHeight = (availableHeight - 300.dp).coerceIn(
            minimumValue = 220.dp,
            maximumValue = if (tablet) 430.dp else 390.dp
        )

        if (!scrollable) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = bottomInset)
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                ) {
                    header(Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    FocusedPhaseStatus(
                        model = model,
                        compact = true,
                        showGuide = model.focusedBar != null,
                        onGuideClick = onGuideClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    HomeWeekChart(
                        bars = model.weekBars,
                        heroContainer = info.heroContainer,
                        accent = info.accent,
                        onAccent = info.onAccent,
                        ink = info.ink,
                        modifier = Modifier
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth(),
                        chartHeight = chartHeight,
                        showLegend = true,
                        selectedDate = model.subjectDate,
                        initialCenterDate = model.subjectDate,
                        onCenterDayChange = model.onCenterDayChange,
                        onCenterDayClick = model.onCenterDayClick,
                        onScrollInProgressChange = model.onWheelScrollChange,
                        showTodayCaption = true
                    )
                }
                HeroPrimaryActions(
                    cta = model.cta,
                    focusedDate = model.subjectDate,
                    today = model.today,
                    isTodayFocused = model.isTodayFocused,
                    isFutureFocused = model.isFutureFocused,
                    hasCurrentCycle = state.hasCurrentCycle,
                    isSaving = isSaving,
                    onCtaClick = onCtaClick,
                    onEndCycleClick = onEndCycleClick,
                    onBackfillClick = onBackfillClick,
                    onBackToToday = model.backToToday,
                    modifier = Modifier
                        .widthIn(max = ctaMaxWidth)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(if (tablet) 24.dp else 18.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                ) {
                    header(Modifier.fillMaxWidth())
                    Spacer(Modifier.height(if (largeText) 4.dp else 8.dp))
                    FocusedPhaseStatus(
                        model = model,
                        compact = true,
                        showGuide = model.focusedBar != null,
                        onGuideClick = onGuideClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(if (largeText) 14.dp else 20.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    HomeWeekChart(
                        bars = model.weekBars,
                        heroContainer = info.heroContainer,
                        accent = info.accent,
                        onAccent = info.onAccent,
                        ink = info.ink,
                        modifier = Modifier
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth(),
                        chartHeight = chartHeight,
                        showLegend = true,
                        selectedDate = model.subjectDate,
                        initialCenterDate = model.subjectDate,
                        onCenterDayChange = model.onCenterDayChange,
                        onCenterDayClick = model.onCenterDayClick,
                        onScrollInProgressChange = model.onWheelScrollChange,
                        showTodayCaption = true
                    )
                }
                Spacer(Modifier.height(if (largeText) 16.dp else 20.dp))
                HeroPrimaryActions(
                    cta = model.cta,
                    focusedDate = model.subjectDate,
                    today = model.today,
                    isTodayFocused = model.isTodayFocused,
                    isFutureFocused = model.isFutureFocused,
                    hasCurrentCycle = state.hasCurrentCycle,
                    isSaving = isSaving,
                    onCtaClick = onCtaClick,
                    onEndCycleClick = onEndCycleClick,
                    onBackfillClick = onBackfillClick,
                    onBackToToday = model.backToToday,
                    modifier = Modifier
                        .widthIn(max = ctaMaxWidth)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(bottomInset + 24.dp))
            }
        }
    }
}

@Composable
private fun CompactRecordCanvas(
    model: HomeHeroModel,
    state: HomeUiState.Success,
    header: @Composable (Modifier) -> Unit,
    isSaving: Boolean,
    bottomInset: Dp,
    maxContentWidth: Dp,
    ctaMaxWidth: Dp,
    onCtaClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onGuideClick: () -> Unit
) {
    val info = model.info
    val largeText = LocalDensity.current.fontScale > 1.15f
    val chartHeight = 96.dp

    if (!largeText) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .horizontalCutoutInsets()
                .padding(horizontal = 20.dp)
                .padding(bottom = bottomInset + 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
            ) {
                header(Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                FocusedPhaseStatus(
                    model = model,
                    compact = true,
                    showGuide = model.focusedBar != null,
                    onGuideClick = onGuideClick,
                    showSub = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                HomeWeekChart(
                    bars = model.weekBars,
                    heroContainer = info.heroContainer,
                    accent = info.accent,
                    onAccent = info.onAccent,
                    ink = info.ink,
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth(),
                    chartHeight = chartHeight,
                    showLegend = false,
                    selectedDate = model.subjectDate,
                    initialCenterDate = model.subjectDate,
                    onCenterDayChange = model.onCenterDayChange,
                    onCenterDayClick = model.onCenterDayClick,
                    onScrollInProgressChange = model.onWheelScrollChange,
                    showTodayCaption = false
                )
            }
            HeroPrimaryActions(
                cta = model.cta,
                focusedDate = model.subjectDate,
                today = model.today,
                isTodayFocused = model.isTodayFocused,
                isFutureFocused = model.isFutureFocused,
                hasCurrentCycle = state.hasCurrentCycle,
                isSaving = isSaving,
                onCtaClick = onCtaClick,
                onEndCycleClick = onEndCycleClick,
                onBackfillClick = onBackfillClick,
                onBackToToday = model.backToToday,
                modifier = Modifier
                    .widthIn(max = ctaMaxWidth)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .horizontalCutoutInsets()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
            ) {
                header(Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                FocusedPhaseStatus(
                    model = model,
                    compact = true,
                    showGuide = model.focusedBar != null,
                    onGuideClick = onGuideClick,
                    showSub = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                HomeWeekChart(
                    bars = model.weekBars,
                    heroContainer = info.heroContainer,
                    accent = info.accent,
                    onAccent = info.onAccent,
                    ink = info.ink,
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth(),
                    chartHeight = chartHeight,
                    showLegend = false,
                    selectedDate = model.subjectDate,
                    initialCenterDate = model.subjectDate,
                    onCenterDayChange = model.onCenterDayChange,
                    onCenterDayClick = model.onCenterDayClick,
                    onScrollInProgressChange = model.onWheelScrollChange,
                    showTodayCaption = false
                )
            }
            Spacer(Modifier.height(12.dp))
            HeroPrimaryActions(
                cta = model.cta,
                focusedDate = model.subjectDate,
                today = model.today,
                isTodayFocused = model.isTodayFocused,
                isFutureFocused = model.isFutureFocused,
                hasCurrentCycle = state.hasCurrentCycle,
                isSaving = isSaving,
                onCtaClick = onCtaClick,
                onEndCycleClick = onEndCycleClick,
                onBackfillClick = onBackfillClick,
                onBackToToday = model.backToToday,
                modifier = Modifier
                    .widthIn(max = ctaMaxWidth)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(bottomInset + 16.dp))
        }
    }
}

@Composable
private fun EmptyRecordCanvas(
    model: HomeHeroModel,
    bottomInset: Dp,
    header: @Composable (Modifier) -> Unit,
    onStartCycleClick: () -> Unit
) {
    val growth = rememberFirstBarsGrowth()
    val form = LocalAppFormFactorMetrics.current
    val compact = form.isCompactHeight
    val tablet = form.isTabletForm

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .horizontalCutoutInsets()
            .padding(bottom = bottomInset)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (tablet) 640.dp else 520.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 24.dp)
        ) {
            header(Modifier.fillMaxWidth())
        }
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
                        top = if (compact) 4.dp else 12.dp,
                        bottom = if (compact) 4.dp else 12.dp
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
                    FirstBarsIllustration(
                        growth = growth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 148.dp else 256.dp)
                    )
                    Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
                    Text(
                        text = stringResource(R.string.home_empty_status),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
                    Text(
                        text = stringResource(R.string.home_empty_message),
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
                .padding(horizontal = 24.dp, vertical = if (compact) 8.dp else 12.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            EmptyStartButton(onClick = onStartCycleClick)
        }
    }
}

private data class FirstBarSpec(
    val info: PhaseData,
    val centerX: Float,
    val width: Float,
    val height: Float,
    val tilt: Float,
    val delay: Float
)

@Composable
private fun FirstBarsIllustration(
    growth: State<Float>,
    modifier: Modifier = Modifier
) {
    val menstrual = phaseData(CyclePhase.MENSTRATION)
    val follicular = phaseData(CyclePhase.FOLLICULAR)
    val ovulation = phaseData(CyclePhase.OVULATION)
    val luteal = phaseData(CyclePhase.LUTEAL)
    val dark = isDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val badgeColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val bars = remember(menstrual, follicular, ovulation, luteal) {
        listOf(
            FirstBarSpec(follicular, centerX = 102f, width = 37f, height = 92f, tilt = -8f, delay = 0.10f),
            FirstBarSpec(luteal, centerX = 141f, width = 40f, height = 130f, tilt = -4f, delay = 0.05f),
            FirstBarSpec(ovulation, centerX = 223f, width = 42f, height = 148f, tilt = 6f, delay = 0.08f),
            FirstBarSpec(menstrual, centerX = 180f, width = 58f, height = 176f, tilt = 0f, delay = 0f)
        )
    }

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
        val baseline = 222f * d
        val topLift = if (dark) 0.12f else 0.20f

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            drawCircle(
                color = ovulation.container.copy(alpha = backdrop),
                radius = 56f * d * (0.84f + 0.16f * backdrop),
                center = Offset(120f * d, 158f * d)
            )
            drawCircle(
                color = follicular.container.copy(alpha = backdrop),
                radius = 96f * d * (0.82f + 0.18f * backdrop),
                center = Offset(206f * d, 108f * d)
            )
            drawCircle(
                color = primary.copy(alpha = 0.62f * backdrop),
                radius = 11f * d * (0.7f + 0.3f * backdrop),
                center = Offset(288f * d, 73f * d),
                style = Stroke(width = 3f * d)
            )
            drawCircle(
                color = ovulation.accent.copy(alpha = 0.9f * backdrop),
                radius = 5.5f * d * backdrop,
                center = Offset(59f * d, 86f * d)
            )
            drawCircle(
                color = follicular.accent.copy(alpha = 0.9f * backdrop),
                radius = 6f * d * backdrop,
                center = Offset(293f * d, 174f * d)
            )
            drawOval(
                color = luteal.accent.copy(alpha = 0.10f * backdrop),
                topLeft = Offset(78f * d, 210f * d),
                size = Size(194f * d, 22f * d)
            )

            bars.forEach { bar ->
                val barProgress = ((progress - bar.delay) / (1f - bar.delay))
                    .coerceIn(0f, 1.12f)
                if (barProgress <= 0.001f) return@forEach
                val accent = bar.info.accent
                val topColor = lerp(accent, Color.White, topLift)
                val centerX = bar.centerX * d
                val barWidth = bar.width * d
                val barHeight = bar.height * d * minOf(barProgress, 1.08f)
                val barTop = baseline - barHeight
                val corner = minOf(barWidth, barHeight) / 2f
                rotate(
                    degrees = bar.tilt * minOf(1f, barProgress * 1.4f),
                    pivot = Offset(centerX, baseline)
                ) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topColor, accent),
                            startY = barTop,
                            endY = baseline
                        ),
                        topLeft = Offset(centerX - barWidth / 2f, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(corner)
                    )
                }
            }

            val hero = bars.last()
            val heroProgress = progress.coerceIn(0f, 1.08f)
            val appear = ((progress - 0.18f) / 0.28f).coerceIn(0f, 1f)
            if (appear > 0f) {
                val badgeCenter = Offset(
                    hero.centerX * d,
                    baseline - hero.height * d * heroProgress + 25f * d
                )
                drawCircle(
                    color = badgeColor.copy(alpha = appear),
                    radius = 21f * d * (0.88f + 0.12f * appear),
                    center = badgeCenter
                )
                drawSparkle(
                    center = badgeCenter,
                    radius = 9f * d * appear,
                    color = menstrual.accent.copy(alpha = appear)
                )
            }
        }
    }
}

private fun DrawScope.drawSparkle(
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
private fun rememberFirstBarsGrowth(): State<Float> {
    val reducedMotion = rememberReducedMotion()
    val motion = MaterialTheme.motionScheme
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    return animateFloatAsState(
        targetValue = if (entered || reducedMotion) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            motion.defaultSpatialSpec()
        },
        label = "homeFirstBars"
    )
}

@Composable
private fun FocusedPhaseStatus(
    model: HomeHeroModel,
    compact: Boolean,
    showGuide: Boolean,
    onGuideClick: () -> Unit,
    showSub: Boolean = true,
    modifier: Modifier = Modifier
) {
    val info = model.info
    val showLate = model.isTodayFocused && (model.success?.overdueDays ?: 0) > 0
    val eyebrowColor = if (showLate) MaterialTheme.colorScheme.error else info.ink
    val reducedMotion = rememberReducedMotion()
    val motion = MaterialTheme.motionScheme
    val fontScale = LocalDensity.current.fontScale
    val stackedGuide = fontScale > 1.3f

    val eyebrow: @Composable (Modifier) -> Unit = { eyebrowModifier ->
        AnimatedContent(
            targetState = focusedEyebrow(model.subjectPhase, showLate),
            transitionSpec = {
                if (reducedMotion) {
                    (fadeIn(motion.defaultEffectsSpec<Float>()) togetherWith
                        fadeOut(motion.fastEffectsSpec<Float>()))
                        .using(null)
                } else {
                    ((fadeIn(motion.defaultEffectsSpec<Float>()) +
                        slideInVertically(
                            animationSpec = motion.defaultSpatialSpec<IntOffset>(),
                            initialOffsetY = { -it / 4 }
                        )) togetherWith
                        (fadeOut(motion.fastEffectsSpec<Float>()) +
                            slideOutVertically(
                                animationSpec = motion.defaultSpatialSpec<IntOffset>(),
                                targetOffsetY = { it / 4 }
                            )))
                        .using(
                            SizeTransform(clip = true) { _, _ ->
                                motion.defaultSpatialSpec<IntSize>()
                            }
                        )
                }
            },
            label = "homeEyebrow",
            contentAlignment = Alignment.CenterStart,
            modifier = eyebrowModifier
        ) { text ->
            Text(
                text = text,
                style = AppType.eyebrow(),
                color = eyebrowColor
            )
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start
    ) {
        if (stackedGuide && showGuide) {
            eyebrow(Modifier.fillMaxWidth())
            Spacer(Modifier.height(4.dp))
            PhaseGuideButton(info = info, onClick = onGuideClick)
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                eyebrow(Modifier.weight(1f))
                if (showGuide) {
                    PhaseGuideButton(info = info, onClick = onGuideClick)
                }
            }
        }
        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
        CountdownBlock(
            countdown = model.countdown!!,
            info = info,
            compact = compact,
            showSub = showSub && !(compact && fontScale > 1.3f),
            horizontalAlignment = Alignment.Start
        )
    }
}

@Composable
private fun PhaseGuideButton(
    info: PhaseData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = Color.Transparent,
        contentColor = info.ink,
        border = BorderStroke(1.dp, info.ink.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = info.icon,
                contentDescription = null,
                tint = info.ink,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.home_phase_guide),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CountdownBlock(
    countdown: CountdownUi,
    info: PhaseData,
    compact: Boolean,
    modifier: Modifier = Modifier,
    showSub: Boolean = true,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally
) {
    val numberSize = if (compact) 28.sp else 40.sp
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = horizontalAlignment
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.clearAndSetSemantics { contentDescription = countdown.a11y }
        ) {
            Text(
                text = countdown.label,
                style = AppType.ringCaption(),
                color = info.ink,
                modifier = Modifier
                    .alignByBaseline()
                    .padding(end = 6.dp)
            )
            Text(
                text = countdown.number,
                style = AppType.ringNumber(numberSize),
                color = info.ink,
                maxLines = 1,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                text = countdown.suffix,
                style = AppType.ringUnit(numberSize * 0.34f),
                color = info.ink,
                modifier = Modifier
                    .padding(start = 2.dp)
                    .alignByBaseline()
            )
        }
        if (showSub) {
            Text(
                text = countdown.sub,
                style = AppType.ringCaption(),
                color = info.ink,
                textAlign = TextAlign.Start
            )
        }
    }
}

private data class CountdownUi(
    val label: String,
    val number: String,
    val suffix: String,
    val sub: String,
    val a11y: String
)

@Composable
private fun rememberFocusedCountdown(bar: HomeWeekBar?): CountdownUi {
    val phase = bar?.phase ?: CyclePhase.LUTEAL
    val phaseDay = bar?.phaseDayIndex ?: 1
    val phaseLength = bar?.phaseLength ?: 1
    val remaining = (phaseLength - phaseDay).coerceAtLeast(0)
    return CountdownUi(
        label = stringResource(R.string.home_remaining_label),
        number = "$remaining",
        suffix = dayUnit(remaining),
        sub = stringResource(R.string.home_ring_day_unit, phaseDay, phaseLength),
        a11y = pluralStringResource(
            R.plurals.home_ring_a11y_v2,
            remaining,
            stringResource(phase.displayNameRes()),
            remaining,
            phaseLength
        )
    )
}

@Composable
private fun focusedEyebrow(phase: CyclePhase, showLate: Boolean): String =
    if (showLate) {
        stringResource(R.string.home_ring_late_label)
    } else {
        stringResource(phase.displayNameRes())
    }

@Composable
private fun focusedCtaLabel(
    cta: FocusedDayCta,
    focusedDate: LocalDate,
    today: LocalDate
): String {
    val locale = LocalConfiguration.current.locales[0]
    val dayText = remember(focusedDate, locale) {
        focusedDate.format(AppDateFormats.monthDayFormatter(locale))
    }
    val isToday = focusedDate == today
    return when (cta) {
        FocusedDayCta.EditRecord -> if (isToday) {
            stringResource(R.string.home_edit_today_cta)
        } else {
            stringResource(R.string.home_edit_day_cta, dayText)
        }

        FocusedDayCta.LogRecord -> if (isToday) {
            stringResource(R.string.home_record_today_cta)
        } else {
            stringResource(R.string.home_record_day_cta, dayText)
        }

        FocusedDayCta.StartCycle -> stringResource(R.string.home_start_period_cta)
        FocusedDayCta.BackToToday -> stringResource(R.string.home_back_to_today)
    }
}

private fun focusedCtaIcon(cta: FocusedDayCta): ImageVector = when (cta) {
    FocusedDayCta.EditRecord -> Icons.Rounded.Edit
    FocusedDayCta.LogRecord -> Icons.Rounded.Add
    FocusedDayCta.StartCycle -> Icons.Rounded.PlayArrow
    FocusedDayCta.BackToToday -> Icons.Rounded.Today
}

@Composable
private fun rememberCountdown(
    state: HomeUiState.Success,
    today: LocalDate,
    dateFormatter: DateTimeFormatter
): CountdownUi {
    val overdue = state.overdueDays?.takeIf { it > 0 }
    if (overdue != null) {
        val expected = today.minusDays(overdue.toLong()).format(dateFormatter)
        return CountdownUi(
            label = stringResource(R.string.home_ring_late_label),
            number = "$overdue",
            suffix = dayUnit(overdue),
            sub = stringResource(R.string.home_expected_date, expected),
            a11y = pluralStringResource(R.plurals.home_ring_a11y_late, overdue, overdue)
        )
    }
    if (!state.hasCurrentCycle) {
        val expected = today.plusDays(state.daysUntilPeriod.toLong()).format(dateFormatter)
        return CountdownUi(
            label = stringResource(R.string.home_countdown_to_period),
            number = "${state.daysUntilPeriod}",
            suffix = dayUnit(state.daysUntilPeriod),
            sub = stringResource(R.string.home_expected_date, expected),
            a11y = pluralStringResource(R.plurals.home_ring_a11y_countdown, state.daysUntilPeriod, state.daysUntilPeriod)
        )
    }
    val phaseDay = (state.cycleDay - state.phaseStartDay + 1).coerceIn(1, state.phaseLength)
    val remaining = (state.phaseLength - phaseDay).coerceAtLeast(0)
    return CountdownUi(
        label = stringResource(R.string.home_remaining_label),
        number = "$remaining",
        suffix = dayUnit(remaining),
        sub = stringResource(R.string.home_ring_day_unit, phaseDay, state.phaseLength),
        a11y = pluralStringResource(
            R.plurals.home_ring_a11y_v2,
            remaining,
            stringResource(state.phase.displayNameRes()),
            remaining,
            state.phaseLength
        )
    )
}

@Composable
private fun dayUnit(count: Int): String = stringResource(
    if (count == 1) R.string.home_expressive_day_unit else R.string.home_expressive_days_unit
)

@Composable
private fun PhaseCanvasBackdrop(
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val glowCenter = androidx.compose.ui.geometry.Offset(size.width * 0.88f, size.height * 0.06f)
        val glowRadius = maxOf(size.width, size.height) * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.18f),
                    accent.copy(alpha = 0f)
                ),
                center = glowCenter,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = glowCenter
        )
        val lowerCenter = androidx.compose.ui.geometry.Offset(size.width * 0.06f, size.height * 0.92f)
        val lowerRadius = size.width * 0.9f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.07f),
                    accent.copy(alpha = 0f)
                ),
                center = lowerCenter,
                radius = lowerRadius
            ),
            radius = lowerRadius,
            center = lowerCenter
        )
    }
}

@Composable
private fun HomeHeader(
    focusedDate: LocalDate,
    isToday: Boolean,
    showBackToToday: Boolean,
    onBackToToday: () -> Unit,
    showOverflowMenu: Boolean,
    onOverflowChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateText = remember(focusedDate, locale) {
        focusedDate.format(AppDateFormats.monthDayWeekdayFormatter(locale))
    }
    val title = if (isToday) {
        stringResource(R.string.home_page_title) + " · " + dateText
    } else {
        dateText
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (showBackToToday) {
            IconButton(onClick = onBackToToday) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = stringResource(R.string.home_back_to_today),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Box {
            IconButton(onClick = { onOverflowChange(true) }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.home_more),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            AppMenu(expanded = showOverflowMenu, onDismissRequest = { onOverflowChange(false) }) {
                AppMenuItem(
                    text = stringResource(R.string.set_title),
                    leadingIcon = Icons.Rounded.Settings,
                    onClick = {
                        onOverflowChange(false)
                        onSettingsClick()
                    }
                )
            }
        }
    }
}
@Composable
private fun HeroPrimaryActions(
    cta: FocusedDayCta,
    focusedDate: LocalDate,
    today: LocalDate,
    isTodayFocused: Boolean,
    isFutureFocused: Boolean,
    hasCurrentCycle: Boolean,
    isSaving: Boolean,
    onCtaClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onBackfillClick: () -> Unit,
    onBackToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val motion = MaterialTheme.motionScheme
    val target = if (isFutureFocused) 1f else 0f
    val spatialProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            motion.defaultSpatialSpec<Float>()
        },
        label = "heroActionsSpatial"
    )
    val effectsProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = motion.defaultEffectsSpec<Float>(),
        label = "heroActionsEffects"
    )
    val morphOrigin = TransformOrigin(0.5f, 0.5f)
    val singleEnabled by remember(isSaving) { derivedStateOf { !isSaving && spatialProgress < 0.5f } }
    val dualEnabled by remember(isSaving) { derivedStateOf { !isSaving && spatialProgress >= 0.5f } }
    val singleSemanticsCleared by remember { derivedStateOf { spatialProgress > 0.3f } }
    val dualSemanticsCleared by remember { derivedStateOf { spatialProgress < 0.7f } }
    // 两层在动画期间叠加；非激活层仍带 pointerInput（禁用态 Button 也会参与命中测试），
    // 会把点击从下面的激活层抢走。用 zIndex 保证"视觉上在上"的那层同时是命中测试的最上层。
    val singleZ = if (isFutureFocused) 0f else 1f
    val dualZ = if (isFutureFocused) 1f else 0f

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(singleZ)
                .graphicsLayer {
                    val singleSpatialProgress = (spatialProgress * 2f).coerceIn(0f, 1f)
                    val singleEffectsProgress = (effectsProgress * 2f).coerceIn(0f, 1f)
                    alpha = 1f - singleEffectsProgress
                    scaleX = if (reducedMotion) 1f else 1f - 0.45f * singleSpatialProgress
                    transformOrigin = morphOrigin
                }
                .then(if (singleSemanticsCleared) Modifier.clearAndSetSemantics { } else Modifier)
        ) {
            SplitPrimaryButton(
                label = focusedCtaLabel(cta, focusedDate, today),
                icon = focusedCtaIcon(cta),
                enabled = singleEnabled,
                hasCurrentCycle = hasCurrentCycle,
                isSaving = isSaving,
                onMainClick = onCtaClick,
                onEndPeriod = onEndCycleClick,
                secondaryLabel = if (isTodayFocused) {
                    stringResource(R.string.home_backfill_yesterday)
                } else {
                    stringResource(R.string.home_back_to_today)
                },
                secondaryIcon = if (isTodayFocused) Icons.Rounded.Edit else Icons.Rounded.Today,
                onSecondary = if (isTodayFocused) onBackfillClick else onBackToToday,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(dualZ)
                .graphicsLayer {
                    val dualSpatialProgress = ((spatialProgress - 0.5f) * 2f).coerceIn(0f, 1f)
                    val dualEffectsProgress = ((effectsProgress - 0.5f) * 2f).coerceIn(0f, 1f)
                    alpha = dualEffectsProgress
                    scaleX = if (reducedMotion) 1f else 0.55f + 0.45f * dualSpatialProgress
                    transformOrigin = morphOrigin
                }
                .then(if (dualSemanticsCleared) Modifier.clearAndSetSemantics { } else Modifier)
        ) {
            FutureDualActions(
                enabled = dualEnabled,
                hasCurrentCycle = hasCurrentCycle,
                onBackToToday = onBackToToday,
                onEndCycleClick = onEndCycleClick
            )
        }
    }
}

@Composable
private fun FutureDualActions(
    enabled: Boolean,
    hasCurrentCycle: Boolean,
    onBackToToday: () -> Unit,
    onEndCycleClick: () -> Unit
) {
    val stacked = LocalDensity.current.fontScale > 1.5f
    if (!stacked) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroDualButton(
                label = stringResource(R.string.home_back_to_today),
                icon = Icons.Rounded.Today,
                filled = true,
                enabled = enabled,
                onClick = onBackToToday,
                modifier = Modifier.weight(1f)
            )
            HeroDualButton(
                label = stringResource(R.string.home_end_cycle_cta),
                icon = Icons.Rounded.EventAvailable,
                filled = false,
                enabled = enabled && hasCurrentCycle,
                onClick = onEndCycleClick,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HeroDualButton(
                label = stringResource(R.string.home_back_to_today),
                icon = Icons.Rounded.Today,
                filled = true,
                enabled = enabled,
                onClick = onBackToToday,
                modifier = Modifier.fillMaxWidth()
            )
            HeroDualButton(
                label = stringResource(R.string.home_end_cycle_cta),
                icon = Icons.Rounded.EventAvailable,
                filled = false,
                enabled = enabled && hasCurrentCycle,
                onClick = onEndCycleClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
@Composable
private fun HeroDualButton(
    label: String,
    icon: ImageVector,
    filled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val height = 56.dp
    val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(height))
        )
        Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
        Text(
            text = label,
            style = if (filled) {
                MaterialTheme.typography.labelLargeEmphasized
            } else {
                MaterialTheme.typography.labelLarge
            },
            maxLines = 1
        )
    }
    val buttonModifier = modifier.heightIn(min = height)
    val contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true)
    if (filled) {
        Button(
            onClick = onClick,
            shapes = ButtonDefaults.shapesFor(height),
            enabled = enabled,
            modifier = buttonModifier,
            contentPadding = contentPadding,
            content = content
        )
    } else {
        FilledTonalButton(
            onClick = onClick,
            shapes = ButtonDefaults.shapesFor(height),
            enabled = enabled,
            modifier = buttonModifier,
            contentPadding = contentPadding,
            content = content
        )
    }
}

@Composable
private fun SplitPrimaryButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    hasCurrentCycle: Boolean,
    isSaving: Boolean,
    onMainClick: () -> Unit,
    onEndPeriod: () -> Unit,
    secondaryLabel: String,
    secondaryIcon: ImageVector,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val minHeight = with(LocalDensity.current) {
        MaterialTheme.typography.labelLargeEmphasized.lineHeight.toDp() + 32.dp
    }
    val height = maxOf(56.dp, minHeight)
    var menuOpen by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val motion = MaterialTheme.motionScheme
    val iconRotation by animateFloatAsState(
        targetValue = if (menuOpen) 180f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            motion.defaultSpatialSpec<Float>()
        },
        label = "menuIconRotation"
    )
    val colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SplitButtonDefaults.LeadingButton(
            onClick = onMainClick,
            modifier = Modifier
                .weight(1f)
                .height(height),
            enabled = enabled,
            shapes = SplitButtonDefaults.leadingButtonShapesFor(height),
            colors = colors,
            contentPadding = SplitButtonDefaults.leadingButtonContentPaddingFor(height)
        ) {
            if (isSaving) {
                LoadingIndicator(
                    modifier = Modifier.size(20.dp),
                    color = LocalContentColor.current
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(SplitButtonDefaults.leadingButtonIconSizeFor(height))
                )
            }
            Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
            AnimatedContent(
                targetState = label,
                transitionSpec = {
                    if (reducedMotion) {
                        (fadeIn(motion.defaultEffectsSpec<Float>()) togetherWith
                            fadeOut(motion.fastEffectsSpec<Float>()))
                            .using(null)
                    } else {
                        ((fadeIn(motion.defaultEffectsSpec<Float>()) +
                            slideInVertically(
                                animationSpec = motion.defaultSpatialSpec<IntOffset>(),
                                initialOffsetY = { it / 3 }
                            )) togetherWith
                            (fadeOut(motion.fastEffectsSpec<Float>()) +
                                slideOutVertically(
                                    animationSpec = motion.defaultSpatialSpec<IntOffset>(),
                                    targetOffsetY = { -it / 3 }
                                )))
                            .using(
                                SizeTransform(clip = true) { _, _ ->
                                    motion.defaultSpatialSpec<IntSize>()
                                }
                            )
                    }
                },
                label = "ctaLabel"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box {
            SplitButtonDefaults.TrailingButton(
                checked = menuOpen,
                onCheckedChange = { menuOpen = it },
                modifier = Modifier.size(height),
                colors = colors,
                contentPadding = SplitButtonDefaults.trailingButtonContentPaddingFor(height)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (menuOpen) R.string.home_split_more_expanded else R.string.home_split_more
                    ),
                    modifier = Modifier
                        .size(SplitButtonDefaults.trailingButtonIconSizeFor(height))
                        .graphicsLayer { rotationZ = iconRotation }
                )
            }
            AppMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                offset = DpOffset(x = 0.dp, y = 4.dp)
            ) {
                AppMenuItem(
                    text = stringResource(R.string.home_end_cycle_cta),
                    leadingIcon = Icons.Rounded.EventAvailable,
                    enabled = hasCurrentCycle,
                    onClick = {
                        menuOpen = false
                        onEndPeriod()
                    }
                )
                AppMenuItem(
                    text = secondaryLabel,
                    leadingIcon = secondaryIcon,
                    enabled = true,
                    onClick = {
                        menuOpen = false
                        onSecondary()
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyStartButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    EmptyStateActionButton(
        text = stringResource(R.string.home_empty_cta),
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun HomeLoading() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .windowInsetsPadding(WindowInsets.systemBars),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            LoadingIndicator(
                modifier = Modifier.size(48.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.home_loading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HomeErrorBody(
    message: String,
    onRetry: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = stringResource(R.string.home_error_title),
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
                modifier = Modifier
                    .padding(top = 8.dp)
                    .heightIn(min = 48.dp),
                shape = PillShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.home_error_retry),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            TextButton(onClick = onOpenCalendar) {
                Text(text = stringResource(R.string.home_error_open_calendar))
            }
        }
    }
}

@Composable
private fun PhaseDetailSheet(
    phase: CyclePhase,
    phaseDayIndex: Int,
    phaseLength: Int,
    onDismiss: () -> Unit
) {
    val info = phaseData(phase)
    val tips = stringArrayResource(getTodayTipResArray(phase))
    AdaptiveSheet(onDismissRequest = onDismiss, contentHandlesScrolling = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(info.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = info.icon,
                        contentDescription = null,
                        tint = info.accentText,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(phase.displayNameRes()),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.home_ring_day_unit,
                            phaseDayIndex,
                            phaseLength
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(expressivePhaseDescriptionRes(phase)),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 20.dp)
            )

            Text(
                text = stringResource(R.string.home_phase_dialog_tips),
                style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp)
            )
            tips.forEach { tip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(info.accent)
                    )
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

fun getTodayTipResArray(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRATION -> R.array.home_tips_menstruation
    CyclePhase.FOLLICULAR -> R.array.home_tips_follicular
    CyclePhase.OVULATION -> R.array.home_tips_ovulation
    CyclePhase.FERTILE -> R.array.home_tips_fertile
    CyclePhase.LUTEAL -> R.array.home_tips_luteal
    CyclePhase.SAFE -> R.array.home_tips_safe
}

private fun expressivePhaseDescriptionRes(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRATION -> R.string.phase_desc_menstruation
    CyclePhase.FOLLICULAR -> R.string.phase_desc_follicular
    CyclePhase.OVULATION -> R.string.phase_desc_ovulation
    CyclePhase.FERTILE -> R.string.phase_desc_fertile
    CyclePhase.LUTEAL -> R.string.phase_desc_luteal
    CyclePhase.SAFE -> R.string.phase_desc_safe
}

private fun previewState(
    cycleDay: Int,
    daysUntilPeriod: Int,
    phase: CyclePhase,
    hasTodayRecord: Boolean = false,
    overdueDays: Int? = null,
    hasCurrentCycle: Boolean = true,
    suggestEndPeriod: Boolean = false,
    flows: Map<Int, FlowLevel> = emptyMap(),
    recordedOffsets: Set<Int> = emptySet()
): HomeUiState.Success {
    val cycleLength = 28
    val periodLength = 5
    val lutealPhase = 14
    val today = LocalDate.now()
    val cycleStart = today.minusDays((cycleDay - 1).toLong())
    val window = phaseWindowForDay(cycleDay, cycleLength, periodLength, lutealPhase)
    val cycles = listOf(
        Cycle(
            id = 1,
            startDate = cycleStart.minusDays(cycleLength.toLong()),
            endDate = cycleStart.minusDays(1),
            cycleLength = cycleLength,
            periodLength = periodLength,
            isCompleted = true
        ),
        Cycle(
            id = 2,
            startDate = cycleStart,
            endDate = null,
            cycleLength = null,
            periodLength = null,
            isCompleted = !hasCurrentCycle
        )
    )
    val records = flows.map { (offset, flow) ->
        DailyRecord(
            date = today.plusDays(offset.toLong()),
            cycleId = 2,
            isPeriod = true,
            flowLevel = flow
        )
    } + recordedOffsets.map { offset ->
        DailyRecord(
            date = today.plusDays(offset.toLong()),
            cycleId = 2,
            isPeriod = false
        )
    }
    val weekBars = buildHomeWeekBars(
        today = today,
        cycles = cycles,
        records = records,
        cycleLength = cycleLength,
        periodLength = periodLength,
        lutealPhase = lutealPhase
    )
    return HomeUiState.Success(
        today = today,
        cycleDay = cycleDay,
        daysUntilPeriod = daysUntilPeriod,
        phase = phase,
        hasCurrentCycle = hasCurrentCycle,
        cycleLength = cycleLength,
        periodLength = periodLength,
        phaseStartDay = window?.startDay ?: 1,
        phaseLength = window?.let { it.endDay - it.startDay + 1 } ?: cycleLength,
        lutealPhase = lutealPhase,
        ovulationDate = today.plusDays(19),
        overdueDays = overdueDays,
        hasTodayRecord = hasTodayRecord,
        weekBars = weekBars,
        weekRecords = records.associateBy { it.date },
        confidence = Prediction.ConfidenceLevel.MEDIUM,
        confidenceSampleCount = 8,
        suggestEndPeriod = suggestEndPeriod
    )
}

@Preview(showBackground = true, name = "首页 Phase Sky · 浅色（黄体期）")
@Composable
private fun HomePhaseSkyPreviewLight() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 27,
                daysUntilPeriod = 1,
                phase = CyclePhase.LUTEAL,
                recordedOffsets = setOf(-3)
            ),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 深色（经期）")
@Composable
private fun HomePhaseSkyPreviewDark() {
    PeriodVibeTheme(darkTheme = true) {
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.MEDIUM, -1 to FlowLevel.HEAVY, 0 to FlowLevel.LIGHT)
            ),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 平板横屏（铺满）", widthDp = 1180, heightDp = 820)
@Composable
private fun HomePhaseSkyPreviewTablet() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.Tablet)
        ) {
            PhaseSkyHomeBody(
                homeState = previewState(
                    cycleDay = 27,
                    daysUntilPeriod = 1,
                    phase = CyclePhase.LUTEAL,
                    recordedOffsets = setOf(-3)
                ),
                bottomInset = 0.dp,
                isSaving = false,
                showOverflowMenu = false,
                onOverflowChange = {},
                onSettingsClick = {},
                onStartCycleClick = {},
                onEndCycleClick = {},
                onBackfillClick = {},
                onPhaseClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 浅色（经期 · 三档经量）")
@Composable
private fun HomePhaseSkyPreviewMenstrualLight() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.LIGHT, -1 to FlowLevel.MEDIUM, 0 to FlowLevel.HEAVY)
            ),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 浅色（排卵日）")
@Composable
private fun HomePhaseSkyPreviewOvulation() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 14,
                daysUntilPeriod = 14,
                phase = CyclePhase.OVULATION,
                recordedOffsets = setOf(-1)
            ),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 选中昨天（当日记录）")
@Composable
private fun HomePhaseSkyPreviewSelectedRecordedDay() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 3,
                daysUntilPeriod = 26,
                phase = CyclePhase.MENSTRATION,
                hasTodayRecord = true,
                flows = mapOf(-2 to FlowLevel.LIGHT, -1 to FlowLevel.MEDIUM, 0 to FlowLevel.HEAVY)
            ),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {},
            onRecordDate = {},
            initialFocusedDate = LocalDate.now().minusDays(1)
        )
    }
}

@Preview(showBackground = true, name = "首页 Phase Sky · 选中预测经期日")
@Composable
private fun HomePhaseSkyPreviewSelectedPredictedDay() {
    PeriodVibeTheme(darkTheme = true) {
        PhaseSkyHomeBody(
            homeState = previewState(
                cycleDay = 27,
                daysUntilPeriod = 1,
                phase = CyclePhase.LUTEAL,
                recordedOffsets = setOf(-3)
            ),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {},
            onRecordDate = {},
            initialFocusedDate = LocalDate.now().plusDays(2)
        )
    }
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 浅色", widthDp = 393, heightDp = 852)
@Composable
private fun HomeEmptyPreviewLight() {
    PeriodVibeTheme(darkTheme = false) {
        PhaseSkyHomeBody(
            homeState = HomeUiState.NoData(LocalDate.now()),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 深色", widthDp = 393, heightDp = 852)
@Composable
private fun HomeEmptyPreviewDark() {
    PeriodVibeTheme(darkTheme = true) {
        PhaseSkyHomeBody(
            homeState = HomeUiState.NoData(LocalDate.now()),
            bottomInset = 0.dp,
            isSaving = false,
            showOverflowMenu = false,
            onOverflowChange = {},
            onSettingsClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onBackfillClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 平板横屏（铺满）", widthDp = 1180, heightDp = 820)
@Composable
private fun HomeEmptyPreviewTablet() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.Tablet)
        ) {
            PhaseSkyHomeBody(
                homeState = HomeUiState.NoData(LocalDate.now()),
                bottomInset = 0.dp,
                isSaving = false,
                showOverflowMenu = false,
                onOverflowChange = {},
                onSettingsClick = {},
                onStartCycleClick = {},
                onEndCycleClick = {},
                onBackfillClick = {},
                onPhaseClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 平板竖屏（浮卡）", widthDp = 820, heightDp = 1180)
@Composable
private fun HomeEmptyPreviewTabletPortrait() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.Tablet)
        ) {
            PhaseSkyHomeBody(
                homeState = HomeUiState.NoData(LocalDate.now()),
                bottomInset = 0.dp,
                isSaving = false,
                showOverflowMenu = false,
                onOverflowChange = {},
                onSettingsClick = {},
                onStartCycleClick = {},
                onEndCycleClick = {},
                onBackfillClick = {},
                onPhaseClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "首页空态 Phase Sky · 手机横屏", widthDp = 844, heightDp = 390)
@Composable
private fun HomeEmptyPreviewLandscape() {
    PeriodVibeTheme(darkTheme = false) {
        CompositionLocalProvider(
            LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(AppFormFactor.WideCompact)
        ) {
            PhaseSkyHomeBody(
                homeState = HomeUiState.NoData(LocalDate.now()),
                bottomInset = 0.dp,
                isSaving = false,
                showOverflowMenu = false,
                onOverflowChange = {},
                onSettingsClick = {},
                onStartCycleClick = {},
                onEndCycleClick = {},
                onBackfillClick = {},
                onPhaseClick = {}
            )
        }
    }
}
