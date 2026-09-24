package com.example.periodvibe.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.graphics.layer.GraphicsLayer
import com.example.periodvibe.ui.components.IosRubberBandState
import androidx.compose.ui.unit.Density
import com.example.periodvibe.ui.components.FrostedTopBar
import com.example.periodvibe.ui.components.frostedBackdropSource
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberFrostedBackdrop
import com.example.periodvibe.ui.components.rememberIosRubberBand
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.LocalizedAppContent
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.HomeHeroShape
import com.example.periodvibe.ui.theme.HomeListShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.PhaseData
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.phaseData
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCalendarClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    showRecordSheetOnStart: Boolean = false,
    darkTheme: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
    // edge-to-edge：顶部/底部系统 inset 交给滚动体 padding，横屏无底栏时内容可滑到手势条后方
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val homeData by viewModel.homeData.collectAsStateWithLifecycle()
    val showRecordSheet by viewModel.showRecordSheet.collectAsStateWithLifecycle()
    val showNewCycleSheet by viewModel.showNewCycleSheet.collectAsStateWithLifecycle()
    val showEndCycleMenu by viewModel.showEndCycleMenu.collectAsStateWithLifecycle()
    val showNewCycleConfirmation by viewModel.showNewCycleConfirmation.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val existingRecord by viewModel.existingRecord.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()

    var showPhaseDetail by remember { mutableStateOf(false) }

    val hasCurrentCycle = when (val state = homeData) {
        is HomeUiState.Success -> state.hasCurrentCycle
        else -> false
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val snackbarHostState = remember { SnackbarHostState() }
    // 磨砂顶栏三件套（与统计/历史/设置/日历同源）
    val homeScroll = rememberScrollState()
    val homeBackdrop = rememberFrostedBackdrop()
    val homeBand = rememberIosRubberBand(homeScroll)
    val homeDensity = LocalDensity.current
    val errorMessageText = errorMessageRes?.let { stringResource(it) }
    LaunchedEffect(errorMessageText) {
        errorMessageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeError()
        }
    }

    // 如果需要在启动时显示记录弹窗
    LaunchedEffect(showRecordSheetOnStart) {
        if (showRecordSheetOnStart) {
            if (hasCurrentCycle) {
                viewModel.showRecordSheet()
            } else {
                viewModel.showNewCycleSheet()
            }
        }
    }

    Box(
        // edge-to-edge：横向挖孔/系统栏为永久遮挡，在滚动体外消费；纵向 inset 交给滚动体
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        when (val state = homeData) {
            is HomeUiState.Loading -> {
                LoadingState()
            }
            is HomeUiState.NoData -> {
                NoDataState(
                    darkTheme = darkTheme,
                    onStartClick = { viewModel.showNewCycleSheet() },
                    scrollState = homeScroll,
                    backdrop = homeBackdrop,
                    band = homeBand,
                    contentTopInset = contentTopInset,
                    contentBottomInset = contentBottomInset
                )
            }
            is HomeUiState.Success -> {
                HomeContent(
                    scrollState = homeScroll,
                    backdrop = homeBackdrop,
                    band = homeBand,
                    collapseDensity = homeDensity,
                    cycleDay = state.cycleDay,
                    daysUntilPeriod = state.daysUntilPeriod,
                    phase = state.phase,
                    hasCurrentCycle = state.hasCurrentCycle,
                    cycleLength = state.cycleLength,
                    periodLength = state.periodLength,
                    ovulationDate = state.ovulationDate,
                    overdueDays = state.overdueDays,
                    onPhaseClick = { showPhaseDetail = true },
                    onRecordClick = {
                        if (hasCurrentCycle) {
                            viewModel.showRecordSheet()
                        } else {
                            viewModel.showNewCycleSheet()
                        }
                    },
                    contentTopInset = contentTopInset,
                    contentBottomInset = contentBottomInset
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // 磨砂顶栏：滚动时渐显，居中标题接替收缩的大标题
        FrostedTopBar(
            backdrop = homeBackdrop,
            scrollState = homeScroll,
            topInset = contentTopInset,
            rubberBand = homeBand,
            modifier = Modifier.align(Alignment.TopCenter),
            title = {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        letterSpacing = (-0.17).sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        )
    }

    if (showRecordSheet || showNewCycleSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                if (showRecordSheet) viewModel.hideRecordSheet()
                else viewModel.hideNewCycleSheet()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { SheetDragHandle() }
        ) {
            LocalizedAppContent {
                RecordBottomSheetContent(
                    initialDate = selectedDate,
                    hasCurrentCycle = hasCurrentCycle,
                    existingRecord = existingRecord,
                    onDismiss = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (showRecordSheet) viewModel.hideRecordSheet()
                            else viewModel.hideNewCycleSheet()
                        }
                    },
                    onSave = { date, flowLevel, symptoms, mood, note ->
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (showNewCycleSheet) {
                                viewModel.saveNewCycle(date, flowLevel, symptoms, mood, note)
                            } else {
                                viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
                            }
                        }
                    }
                )
            }
        }
    }

    if (showEndCycleMenu) {
        EndCycleConfirmationDialog(
            onDismiss = { viewModel.hideEndCycleMenu() },
            onConfirm = { viewModel.endCycle() }
        )
    }

    if (showNewCycleConfirmation) {
        NewCycleConfirmationDialog(
            onDismiss = { viewModel.cancelNewCycle() },
            onConfirm = { viewModel.confirmNewCycle() }
        )
    }

    val currentPhase = when (val state = homeData) {
        is HomeUiState.Success -> state.phase
        else -> null
    }
    if (showPhaseDetail && currentPhase != null) {
        PhaseDetailSheet(
            phase = currentPhase,
            onDismiss = { showPhaseDetail = false }
        )
    }
}

@Composable
private fun HomeContent(
    cycleDay: Int,
    daysUntilPeriod: Int,
    phase: CyclePhase,
    hasCurrentCycle: Boolean,
    cycleLength: Int,
    periodLength: Int,
    ovulationDate: LocalDate?,
    overdueDays: Int? = null,
    onPhaseClick: () -> Unit = {},
    onRecordClick: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    backdrop: GraphicsLayer = rememberFrostedBackdrop(),
    band: IosRubberBandState = rememberIosRubberBand(scrollState),
    collapseDensity: Density = LocalDensity.current,
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp
) {
    // 相位环擦洗（仅当前周期存在时可擦洗；预测模式退回静态环）
    val scrubState = rememberCycleRingScrubState(
        todayDay = cycleDay,
        cycleLength = cycleLength,
        enabled = hasCurrentCycle
    )
    val displayDay = scrubState?.previewDay ?: cycleDay
    val previewing = scrubState?.isPreviewing == true

    // Hero 入场动效：淡入 + 轻微缩放（tween 淡入，spring 弹性收尾）
    var heroEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { heroEntered = true }
    val heroAlpha by animateFloatAsState(
        targetValue = if (heroEntered) 1f else 0f,
        animationSpec = tween(
            durationMillis = 350,
            easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
        ),
        label = "heroAlpha"
    )
    val heroScale by animateFloatAsState(
        targetValue = if (heroEntered) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "heroScale"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .frostedBackdropSource(backdrop)
                .iosRubberBandSource(band)
                .verticalScroll(scrollState)
                // edge-to-edge：底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
                .padding(
                    start = AppSpacing.lg + AppSpacing.xs,
                    top = contentTopInset + 46.dp + AppSpacing.lg,
                    end = AppSpacing.lg + AppSpacing.xs,
                    bottom = AppSpacing.md + contentBottomInset
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GreetingSection(
                phase = phase,
                displayDay = displayDay,
                previewing = previewing,
                cycleLength = cycleLength,
                periodLength = periodLength,
                // iOS 大标题收缩：随滚动视差上移 + 缩小 + 淡出，收进磨砂顶栏
                modifier = Modifier.graphicsLayer {
                    val y = scrollState.value.toFloat()
                    val px64 = with(collapseDensity) { 64.dp.toPx() }
                    val px20 = with(collapseDensity) { 20.dp.toPx() }
                    val px52 = with(collapseDensity) { 52.dp.toPx() }
                    val t = (y / px64).coerceIn(0f, 1f)
                    translationY = y * 0.35f - y * t * 0.55f
                    scaleX = 1f - t * 0.22f
                    scaleY = 1f - t * 0.22f
                    alpha = 1f - ((y - px20) / px52).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
            )

            Spacer(modifier = Modifier.height(AppSpacing.lg + AppSpacing.xxs))

            MainStatusCard(
                displayDay = displayDay,
                cycleDay = cycleDay,
                daysUntilPeriod = daysUntilPeriod,
                phase = phase,
                hasCurrentCycle = hasCurrentCycle,
                cycleLength = cycleLength,
                periodLength = periodLength,
                previewing = previewing,
                scrubState = scrubState,
                modifier = Modifier.graphicsLayer {
                    scaleX = heroScale
                    scaleY = heroScale
                    alpha = heroAlpha
                }
            )

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            TodayOverviewCard(
                phase = phase,
                cycleDay = cycleDay,
                cycleLength = cycleLength,
                periodLength = periodLength,
                daysUntilPeriod = daysUntilPeriod,
                overdueDays = overdueDays,
                ovulationDate = ovulationDate,
                onPhaseClick = onPhaseClick
            )

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            RecordCta(
                hasCurrentCycle = hasCurrentCycle,
                onRecordClick = onRecordClick
            )

            Spacer(modifier = Modifier.height(AppSpacing.xxl))
        }
    }
}

// ---------------------------------------------------------------------------
// 问候区：iOS 大标题 + 日期 + 主题切换圆钮 + 相位胶囊
// ---------------------------------------------------------------------------

@Composable
private fun GreetingSection(
    phase: CyclePhase,
    displayDay: Int,
    previewing: Boolean,
    cycleLength: Int,
    periodLength: Int,
    modifier: Modifier = Modifier
) {
    val greeting = stringResource(getGreetingRes())
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == java.util.Locale.CHINESE.language
    val dateText = remember(locale) {
        LocalDate.now().format(
            DateTimeFormatter.ofPattern(
                if (isChinese) "M月d日 · EEEE" else "MMM d · EEEE",
                locale
            )
        )
    }
    // 胶囊跟随所处相位（擦洗预览时按预览日所属相位）换色
    val pillPhase = if (previewing) {
        phaseForDay(displayDay, cycleLength, periodLength)
    } else {
        phase
    }
    val pillAccent by animateColorAsState(
        targetValue = phaseData(pillPhase).accent,
        animationSpec = tween(300),
        label = "pillAccent"
    )
    val pillText = if (previewing) {
        stringResource(
            R.string.home_pill_preview,
            stringResource(pillPhase.displayNameRes()),
            displayDay
        )
    } else {
        // 与预览一致：相位名 · 贴士
        stringResource(pillPhase.displayNameRes()) + " · " +
            stringResource(greetingSubtitleRes(phase))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        // iOS 大标题：34sp Bold 负字距
        Text(
            text = greeting,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 34.sp,
                lineHeight = 38.sp,
                letterSpacing = (-0.75).sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = AppSpacing.xs)
        )
        // 相位胶囊：相位色 12% tint 底 + 相位色文字 + 圆点
        Surface(
            shape = PillShape,
            color = pillAccent.copy(alpha = 0.12f),
            contentColor = pillAccent,
            modifier = Modifier.padding(top = AppSpacing.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm - 2.dp),
                modifier = Modifier.padding(horizontal = AppSpacing.lg - 2.dp, vertical = 7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(pillAccent)
                )
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.13.sp
                    )
                )
            }
        }
    }
}

private fun greetingSubtitleRes(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRATION -> R.string.home_sub_menstruation
    CyclePhase.FOLLICULAR -> R.string.home_sub_follicular
    CyclePhase.OVULATION -> R.string.home_sub_ovulation
    CyclePhase.FERTILE -> R.string.home_sub_fertile
    CyclePhase.LUTEAL -> R.string.home_sub_luteal
    CyclePhase.SAFE -> R.string.home_sub_safe
}

// ---------------------------------------------------------------------------
// Hero 卡：可擦洗相位环 + 环心文案 + 回到今天
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainStatusCard(
    displayDay: Int,
    cycleDay: Int,
    daysUntilPeriod: Int,
    phase: CyclePhase,
    hasCurrentCycle: Boolean,
    cycleLength: Int,
    periodLength: Int,
    previewing: Boolean,
    scrubState: CycleRingScrubState?,
    modifier: Modifier = Modifier
) {
    val phaseData = phaseData(phase)
    // 预测模式且预测日期已过时，不再显示误导性的"第 X 天"
    val showPredictedCountdown = !hasCurrentCycle && daysUntilPeriod > 0
    // 环心强调色随擦洗日所属弧段取色（预测模式下安全期/易孕期无独立弧段）
    val ringAccentPhase = if (scrubState != null) {
        phaseForDay(displayDay, cycleLength, periodLength)
    } else {
        emphasisPhaseFor(cycleDay, cycleLength, periodLength, phase)
    }
    val ringAccent by animateColorAsState(
        targetValue = phaseData(ringAccentPhase).accent,
        animationSpec = tween(300),
        label = "ringAccent"
    )

    // 中心大数字：settle 日变化时 spring 弹跳（拖拽途中 settledDay 为 null，不反复重启动画）
    val scrubbing = scrubState?.isScrubbing == true
    val settledDay = if (scrubbing) null else displayDay
    val numberScale = remember { Animatable(1f) }
    LaunchedEffect(settledDay) {
        if (settledDay != null) {
            numberScale.snapTo(1.1f)
            numberScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = HomeHeroShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AppSpacing.xl + AppSpacing.xxs, bottom = AppSpacing.lg + AppSpacing.xxs)
                .padding(horizontal = AppSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 阶段轮盘：分段相位环 + 可擦洗当日标记
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CyclePhaseWheel(
                    cycleDay = cycleDay,
                    cycleLength = cycleLength,
                    periodLength = periodLength,
                    currentPhase = phase,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    size = (maxWidth * 0.92f).coerceAtMost(260.dp),
                    scrubState = scrubState,
                    contentDescription = if (hasCurrentCycle) {
                        stringResource(R.string.home_cd_cycle_progress, displayDay)
                    } else {
                        stringResource(R.string.home_cd_predicted, displayDay)
                    }
                ) {
                    if (hasCurrentCycle) {
                        RingCenter(
                            label = stringResource(R.string.home_ring_day_prefix),
                            big = bigDayLine(
                                stringResource(R.string.home_ring_day_prefix_short),
                                "$displayDay",
                                stringResource(R.string.home_ring_day_suffix_short),
                                ringAccent
                            ),
                            sub = if (previewing) {
                                stringResource(phaseForDay(displayDay, cycleLength, periodLength).displayNameRes())
                            } else {
                                stringResource(R.string.home_ring_day_sub, cycleLength)
                            },
                            subHighlighted = previewing,
                            accent = ringAccent,
                            scale = numberScale.value
                        )
                    } else if (showPredictedCountdown) {
                        RingCenter(
                            label = stringResource(R.string.home_ring_left_prefix),
                            big = bigDayLine(
                                stringResource(R.string.home_ring_left_prefix_short),
                                "$daysUntilPeriod",
                                stringResource(R.string.home_ring_left_suffix_short),
                                ringAccent
                            ),
                            sub = stringResource(R.string.home_ring_left_sub),
                            subHighlighted = false,
                            accent = ringAccent,
                            scale = numberScale.value
                        )
                    } else {
                        RingCenter(
                            label = stringResource(R.string.home_ring_today_label),
                            big = bigDayLine("", stringResource(R.string.home_ring_today), "", ringAccent),
                            sub = null,
                            subHighlighted = false,
                            accent = ringAccent,
                            scale = numberScale.value
                        )
                    }
                }
            }

            // 回到今天：偏离今天时弹簧入场（scale 0.8→1 + 淡入）
            AnimatedVisibility(
                visible = previewing && scrubState != null,
                enter = fadeIn(tween(200)) + scaleIn(
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                    initialScale = 0.8f
                ),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.8f)
            ) {
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    onClick = { scrubState?.backToToday() },
                    modifier = Modifier.padding(top = AppSpacing.md + AppSpacing.xxs)
                ) {
                    Text(
                        text = stringResource(R.string.home_back_to_today),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm)
                    )
                }
            }
        }
    }
}

// 圆环中心三段式文案：周期进度 / 「第 X 天」(数字加粗放大) / 共 N 天
@Composable
private fun RingCenter(
    label: String,
    big: AnnotatedString,
    sub: String?,
    subHighlighted: Boolean,
    accent: Color,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 小标签：11sp Bold 正字距（iOS eyebrow）
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
        )
        Spacer(modifier = Modifier.height(AppSpacing.xxs))
        Text(
            text = big,
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = 56.sp,
                lineHeight = 58.sp,
                letterSpacing = (-1.4).sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        )
        if (sub != null) {
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            Text(
                text = sub,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (subHighlighted) {
                    accent
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

// 构建「第 X 天」风格的大号文本：数字特粗放大（56sp 随外层样式、取相位强调色），
// 前后缀半粗缩小（20sp、正文色），形成 iOS 风格尺度对比
private fun bigDayLine(prefix: String, number: String, suffix: String, numberColor: Color): AnnotatedString =
    buildAnnotatedString {
        withStyle(
            SpanStyle(
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp
            )
        ) { append(prefix) }
        withStyle(
            SpanStyle(
                fontWeight = FontWeight.Bold,
                color = numberColor
            )
        ) { append(number) }
        withStyle(
            SpanStyle(
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp
            )
        ) { append(suffix) }
    }

// ---------------------------------------------------------------------------
// 今日概览：iOS 分组列表卡
// ---------------------------------------------------------------------------

@Composable
private fun TodayOverviewCard(
    phase: CyclePhase,
    cycleDay: Int,
    cycleLength: Int,
    periodLength: Int,
    daysUntilPeriod: Int,
    overdueDays: Int?,
    ovulationDate: LocalDate?,
    onPhaseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == java.util.Locale.CHINESE.language
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(if (isChinese) "M月d日" else "MMM d", locale)
    }

    // 下次经期值：优先推迟提示，其次今天，再次日期 + 倒计时
    val overdue = overdueDays?.takeIf { it > 0 }
    val nextPeriodValue = when {
        overdue != null -> stringResource(R.string.home_next_period_overdue, overdue)
        daysUntilPeriod <= 0 -> stringResource(R.string.home_next_period_today)
        else -> {
            val nextDate = remember(daysUntilPeriod) {
                LocalDate.now().plusDays(daysUntilPeriod.toLong())
            }
            stringResource(
                R.string.home_next_period_value,
                nextDate.format(dateFormatter),
                daysUntilPeriod
            )
        }
    }

    // 当前阶段值：相位名 · 相位内第 N 天（按轮盘弧段边界计算）
    val segment = remember(cycleDay, cycleLength, periodLength) {
        buildPhaseSegments(cycleLength, periodLength)
            .firstOrNull { cycleDay in it.startDay..it.endDay }
    }
    val phaseDayIndex = segment?.let { cycleDay - it.startDay + 1 } ?: cycleDay
    val phaseValue = stringResource(
        R.string.home_current_phase_value,
        stringResource(phase.displayNameRes()),
        phaseDayIndex
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = HomeListShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column {
            Text(
                text = stringResource(R.string.home_overview_title),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp)
            )
            GroupedRow(
                icon = Icons.Rounded.WaterDrop,
                iconTint = phaseData(CyclePhase.MENSTRATION).accent,
                title = stringResource(R.string.home_next_period),
                value = nextPeriodValue
            )
            if (ovulationDate != null) {
                GroupedRowDivider()
                GroupedRow(
                    icon = PhaseIcons.Ovulation,
                    iconTint = phaseData(CyclePhase.OVULATION).accent,
                    title = stringResource(R.string.home_ovulation_day),
                    value = ovulationDate.format(dateFormatter)
                )
            }
            GroupedRowDivider()
            GroupedRow(
                icon = phaseData(phase).icon,
                iconTint = phaseData(phase).accent,
                title = stringResource(R.string.home_current_phase),
                value = phaseValue,
                showChevron = true,
                onClick = onPhaseClick
            )
        }
    }
}

// ---------------------------------------------------------------------------
// CTA：全宽主色胶囊（iOS 按下缩放 0.97）
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecordCta(
    hasCurrentCycle: Boolean,
    onRecordClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(100),
        label = "ctaScale"
    )
    val buttonHeight = 54.dp
    Button(
        onClick = onRecordClick,
        interactionSource = interaction,
        shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .fillMaxWidth()
            .height(buttonHeight),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
    ) {
        Icon(
            imageVector = Icons.Rounded.WaterDrop,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(
                if (hasCurrentCycle) R.string.home_cta_record else R.string.home_fab_start
            ),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

// 面板拖拽条（iOS grabber：36x5 半透明灰胶囊）
@Composable
private fun SheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = AppSpacing.md, bottom = AppSpacing.sm)
            .width(36.dp)
            .height(5.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            BloomLoadingIndicator()
            Text(
                text = stringResource(R.string.home_loading),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 空状态：欢迎语 + 呼吸光环插画 Hero + 功能预告分组列表
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NoDataState(
    darkTheme: Boolean,
    onStartClick: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    backdrop: GraphicsLayer = rememberFrostedBackdrop(),
    band: IosRubberBandState = rememberIosRubberBand(scrollState),
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    // Hero 入场动效：淡入 + 轻微缩放（与 HomeContent 同款 tween 淡入 + spring 收尾）
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val heroAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = 350,
            easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
        ),
        label = "noDataAlpha"
    )
    val heroScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "noDataScale"
    )
    // 功能预告卡错峰入场：比 hero 稍晚，形成层次节奏
    val featureAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = 350,
            delayMillis = 120,
            easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
        ),
        label = "featureAlpha"
    )
    // 开始按钮：弹性入场
    val buttonScale = remember { Animatable(0.85f) }
    LaunchedEffect(Unit) {
        buttonScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // 与有数据页同一套磨砂三件套：空状态也录制 backdrop、接橡皮筋，
            // 内容不足一屏时仍可拖拽过滚回弹
            .frostedBackdropSource(backdrop)
            .iosRubberBandSource(band)
            .verticalScroll(scrollState)
            // edge-to-edge：底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边；
            // 顶部预留磨砂顶栏高度（状态栏 + 46dp），大标题不钻到顶栏材质下方
            .padding(
                start = AppSpacing.lg + AppSpacing.xs,
                top = contentTopInset + 46.dp + AppSpacing.lg,
                end = AppSpacing.lg + AppSpacing.xs,
                bottom = AppSpacing.md + contentBottomInset
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
    ) {
        // 问候语区域：iOS 大标题
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = heroAlpha
                },
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = stringResource(R.string.home_welcome),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 34.sp,
                    lineHeight = 38.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.home_welcome_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = AppSpacing.xs)
            )
        }

        // 主 Hero 卡片：呼吸光环插画 + 标题 + CTA
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = heroScale
                    scaleY = heroScale
                    alpha = heroAlpha
                },
            shape = HomeHeroShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            // 光晕色在组合侧捕获，drawBehind 的 DrawScope 非 @Composable；空状态用主题主色
            val haloColor = MaterialTheme.colorScheme.primary
            // 插画外呼吸光环：无限循环反向补间，平滑往复
            val haloTransition = rememberInfiniteTransition(label = "illoHalo")
            val haloPhase by haloTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "haloPhase"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.xl)
                    .padding(top = AppSpacing.xl + AppSpacing.sm, bottom = AppSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 圆形图：保留本地图片；外层呼吸光环（径向渐变）
                Box(
                    modifier = Modifier
                        .size(176.dp)
                        .drawBehind {
                            val baseRadius = size.minDimension / 2f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        haloColor.copy(alpha = 0.14f * (0.8f + 0.2f * haloPhase)),
                                        haloColor.copy(alpha = 0f)
                                    ),
                                    center = center,
                                    radius = baseRadius
                                ),
                                radius = baseRadius * (1f + 0.08f * haloPhase),
                                center = center
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(148.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(
                                id = if (darkTheme) R.drawable.welcome_image_dark else R.drawable.welcome_image
                            ),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                // 标题：22sp Bold 负字距
                Text(
                    text = stringResource(R.string.home_empty_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        letterSpacing = (-0.4).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = AppSpacing.lg)
                )

                // 描述：13sp 二级文字
                Text(
                    text = stringResource(R.string.home_empty_message),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = AppSpacing.sm)
                        .widthIn(max = 250.dp)
                )

                // 开始按钮：主题色全宽胶囊 CTA，与有数据页同规格
                val buttonHeight = 54.dp
                Button(
                    onClick = onStartClick,
                    shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                    modifier = Modifier
                        .padding(top = AppSpacing.lg + AppSpacing.xxs)
                        .fillMaxWidth()
                        .height(buttonHeight)
                        .graphicsLayer {
                            scaleX = buttonScale.value
                            scaleY = buttonScale.value
                        },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_fab_start),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 功能预告：eyebrow + 分组列表卡，错峰淡入
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = featureAlpha }
        ) {
            FeaturePreviewCard()
        }

        Spacer(modifier = Modifier.height(AppSpacing.xxl))
    }
}

@Composable
private fun EndCycleConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.home_end_cycle_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.home_end_cycle_message),
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.home_confirm))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss
            ) {
                Text(stringResource(R.string.home_cancel))
            }
        },
        modifier = modifier
    )
}

@Composable
internal fun NewCycleConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.home_new_cycle_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.home_new_cycle_message),
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.home_confirm))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss
            ) {
                Text(stringResource(R.string.home_cancel))
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PhaseDetailSheet(
    phase: CyclePhase,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Apple 风格：阶段详情强调色取相位色（预览 phaseSheetHTML title/tip 同色）
    val phaseAccent = phaseData(phase).accent
    val tips = stringArrayResource(getTodayTipResArray(phase))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { SheetDragHandle() }
    ) {
        LocalizedAppContent {
            // 预览 phaseSheetHTML 的扁平结构：标题/描述/贴士小节/按钮直接铺在面板上，无嵌套卡片
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.lg + AppSpacing.sm - 2.dp) // 22dp，对齐 .sheet 水平内边距
                    .padding(bottom = AppSpacing.xxl + AppSpacing.sm)
            ) {
                // 标题：20sp Bold 相位色居中（.sheet-title，负字距）
                Text(
                    text = stringResource(phase.displayNameRes()),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = phaseAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // 描述：14sp 二级文字居中，行高 1.6（.sheet-desc）
                Text(
                    text = stringResource(phaseDescriptionRes(phase)),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                )

                // 小节眉题：今日贴士（.sheet-sec，12sp SemiBold 正字距、浅色、左对齐）
                Text(
                    text = stringResource(R.string.home_phase_dialog_tips),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.padding(top = 18.dp)
                )

                // 贴士列表：7dp 相位色圆点 + 14sp 正文（.tip-row，圆点顶对齐首行）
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
                                .background(phaseAccent)
                        )
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                letterSpacing = 0.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 底部：全宽主色胶囊按钮（.sheet-btn，按压缩放 0.97）
                val closeButtonHeight = 50.dp
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val buttonScale by animateFloatAsState(
                    targetValue = if (pressed) 0.97f else 1f,
                    animationSpec = tween(100),
                    label = "sheetBtnScale"
                )
                Button(
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            onDismiss()
                        }
                    },
                    interactionSource = interaction,
                    shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = buttonScale
                            scaleY = buttonScale
                        }
                        .padding(top = 22.dp)
                        .fillMaxWidth()
                        .height(closeButtonHeight),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(closeButtonHeight)
                ) {
                    Text(
                        text = stringResource(R.string.home_phase_dialog_ok),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun phaseDescriptionRes(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRATION -> R.string.phase_desc_menstruation
    CyclePhase.FOLLICULAR -> R.string.phase_desc_follicular
    CyclePhase.OVULATION -> R.string.phase_desc_ovulation
    CyclePhase.FERTILE -> R.string.phase_desc_fertile
    CyclePhase.LUTEAL -> R.string.phase_desc_luteal
    CyclePhase.SAFE -> R.string.phase_desc_safe
}

private fun getGreetingRes(): Int {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..11 -> com.example.periodvibe.R.string.home_greeting_morning
        in 12..17 -> com.example.periodvibe.R.string.home_greeting_afternoon
        else -> com.example.periodvibe.R.string.home_greeting_evening
    }
}

// region Preview

@Preview(showBackground = true, name = "首页 - 月经期")
@Composable
private fun HomeScreenPreview_Menstruation() {
    PeriodVibeTheme {
        HomeContent(
            cycleDay = 3,
            daysUntilPeriod = 25,
            phase = CyclePhase.MENSTRATION,
            cycleLength = 28,
            periodLength = 5,
            hasCurrentCycle = true,
            ovulationDate = LocalDate.now().plusDays(11)
        )
    }
}

@Preview(showBackground = true, name = "首页 - 排卵期")
@Composable
private fun HomeScreenPreview_Ovulation() {
    PeriodVibeTheme {
        HomeContent(
            cycleDay = 14,
            daysUntilPeriod = 14,
            phase = CyclePhase.OVULATION,
            cycleLength = 28,
            periodLength = 5,
            hasCurrentCycle = true,
            ovulationDate = LocalDate.now()
        )
    }
}

@Preview(showBackground = true, name = "首页 - 卵泡期")
@Composable
private fun HomeScreenPreview_Follicular() {
    PeriodVibeTheme {
        HomeContent(
            cycleDay = 8,
            daysUntilPeriod = 20,
            phase = CyclePhase.FOLLICULAR,
            cycleLength = 28,
            periodLength = 5,
            hasCurrentCycle = true,
            ovulationDate = LocalDate.now().plusDays(6)
        )
    }
}

@Preview(showBackground = true, name = "首页 - 黄体期")
@Composable
private fun HomeScreenPreview_Luteal() {
    PeriodVibeTheme {
        HomeContent(
            cycleDay = 22,
            daysUntilPeriod = 6,
            phase = CyclePhase.LUTEAL,
            cycleLength = 28,
            periodLength = 5,
            hasCurrentCycle = true,
            ovulationDate = LocalDate.now().minusDays(8)
        )
    }
}

@Preview(showBackground = true, name = "首页 - 安全期")
@Composable
private fun HomeScreenPreview_Safe() {
    PeriodVibeTheme {
        HomeContent(
            cycleDay = 26,
            daysUntilPeriod = 2,
            phase = CyclePhase.SAFE,
            cycleLength = 28,
            periodLength = 5,
            hasCurrentCycle = true,
            ovulationDate = LocalDate.now().minusDays(12)
        )
    }
}

@Preview(showBackground = true, name = "首页 - 空状态")
@Composable
private fun HomeScreenPreview_NoData() {
    PeriodVibeTheme {
        NoDataState(
            darkTheme = false,
            onStartClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 - 加载中")
@Composable
private fun HomeScreenPreview_Loading() {
    PeriodVibeTheme {
        LoadingState()
    }
}

// endregion
