package com.example.periodvibe.ui.home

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
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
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
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.foundation.layout.PaddingValues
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
import com.example.periodvibe.ui.home.FeaturePreviewCard
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.AuraCardShape
import com.example.periodvibe.ui.theme.HomeHeroShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.PhaseData
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.phaseData
import kotlinx.coroutines.launch
import java.time.LocalTime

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
                    contentTopInset = contentTopInset,
                    contentBottomInset = contentBottomInset
                )
            }
            is HomeUiState.Success -> {
                HomeContent(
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
    }

    if (showRecordSheet || showNewCycleSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                if (showRecordSheet) viewModel.hideRecordSheet()
                else viewModel.hideNewCycleSheet()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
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
    ovulationDate: java.time.LocalDate?,
    overdueDays: Int? = null,
    onPhaseClick: () -> Unit = {},
    onRecordClick: () -> Unit = {},
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp
) {
    val phaseData = phaseData(phase)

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
                .verticalScroll(rememberScrollState())
                // edge-to-edge：底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
                .padding(
                    start = AppSpacing.lg,
                    top = contentTopInset + AppSpacing.md,
                    end = AppSpacing.lg,
                    bottom = AppSpacing.md + contentBottomInset
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            GreetingSection(phase = phase)

            MainStatusCard(
                cycleDay = cycleDay,
                phase = phase,
                phaseData = phaseData,
                hasCurrentCycle = hasCurrentCycle,
                cycleLength = cycleLength,
                periodLength = periodLength,
                daysUntilPeriod = daysUntilPeriod,
                ovulationDate = ovulationDate,
                overdueDays = overdueDays,
                onPhaseClick = onPhaseClick,
                onRecordClick = onRecordClick,
                modifier = Modifier.graphicsLayer {
                    scaleX = heroScale
                    scaleY = heroScale
                    alpha = heroAlpha
                }
            )

            Spacer(modifier = Modifier.height(AppSpacing.xxl))
        }
    }
}

@Composable
private fun GreetingSection(phase: CyclePhase, modifier: Modifier = Modifier) {
    val greeting = stringResource(getGreetingRes())
    val phaseData = phaseData(phase)
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == java.util.Locale.CHINESE.language
    val dateText = remember(locale) {
        java.time.LocalDate.now().format(
            java.time.format.DateTimeFormatter.ofPattern(
                if (isChinese) "M月d日 · EEEE" else "MMM d · EEEE",
                locale
            )
        )
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = AppSpacing.xs)
        )
        // 阶段副标题：tonal 胶囊徽章（主题主色文字 + 主题主色 10% 底）
        Surface(
            shape = PillShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = AppSpacing.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                modifier = Modifier.padding(
                    start = AppSpacing.md,
                    end = AppSpacing.lg,
                    top = AppSpacing.sm,
                    bottom = AppSpacing.sm
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(greetingSubtitleRes(phase)),
                    style = MaterialTheme.typography.labelLarge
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainStatusCard(
    cycleDay: Int,
    phase: CyclePhase,
    phaseData: PhaseData,
    hasCurrentCycle: Boolean,
    cycleLength: Int,
    periodLength: Int,
    daysUntilPeriod: Int,
    ovulationDate: java.time.LocalDate?,
    overdueDays: Int? = null,
    onPhaseClick: () -> Unit,
    onRecordClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 预测模式且预测日期已过时，不再显示误导性的"第 X 天"
    val showPredictedCountdown = !hasCurrentCycle && daysUntilPeriod > 0
    // 环心文字色与轮盘高亮弧一致：按当日所处弧段取色（预测模式下安全期/易孕期无独立弧段）
    val ringAccent = phaseData(emphasisPhaseFor(cycleDay, cycleLength, periodLength, phase)).accent
    val isDarkScheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // 预测已过经期开始日（推迟）时优先降级为"已推迟 X 天"提示
    val overdue = overdueDays?.takeIf { it > 0 }
    val mainText = when {
        overdue != null -> stringResource(R.string.home_status_overdue, overdue)
        !hasCurrentCycle && daysUntilPeriod == 0 -> stringResource(R.string.home_status_period_approaching)
        !hasCurrentCycle -> stringResource(R.string.home_status_predicted)
        daysUntilPeriod == 0 -> stringResource(R.string.home_status_today)
        daysUntilPeriod == 1 -> stringResource(R.string.home_status_one_day)
        phase == CyclePhase.MENSTRATION -> stringResource(R.string.home_status_period_day)
        else -> stringResource(R.string.home_status_days_left, daysUntilPeriod)
    }

    // 状态按钮：阶段切换时弹性入场
    val badgeScale = remember(phase) { Animatable(0.85f) }
    LaunchedEffect(phase) {
        badgeScale.snapTo(0.85f)
        badgeScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    // 中心大数字：当日变化时 spring 弹跳
    val popKey = when {
        hasCurrentCycle -> cycleDay
        showPredictedCountdown -> daysUntilPeriod
        else -> 0
    }
    val numberScale = remember { Animatable(1f) }
    LaunchedEffect(popKey) {
        numberScale.snapTo(1f)
        numberScale.animateTo(
            targetValue = 1.08f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
        numberScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = HomeHeroShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            // 阶段轮盘：分段相位环 + 中心三段式文案（周期进度 / 第 X 天 / 共 N 天）
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CyclePhaseWheel(
                    cycleDay = cycleDay,
                    cycleLength = cycleLength,
                    periodLength = periodLength,
                    currentPhase = phase,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    size = (maxWidth * 0.9f).coerceAtMost(256.dp),
                    contentDescription = if (hasCurrentCycle) {
                        stringResource(R.string.home_cd_cycle_progress, cycleDay)
                    } else {
                        stringResource(R.string.home_cd_predicted, daysUntilPeriod)
                    }
                ) {
                    if (hasCurrentCycle) {
                        RingCenter(
                            label = stringResource(R.string.home_ring_day_prefix),
                            big = bigDayLine(
                                stringResource(R.string.home_ring_day_prefix_short),
                                "$cycleDay",
                                stringResource(R.string.home_ring_day_suffix_short)
                            ),
                            sub = stringResource(R.string.home_ring_day_sub, cycleLength),
                            accent = ringAccent,
                            scale = numberScale.value
                        )
                    } else if (showPredictedCountdown) {
                        RingCenter(
                            label = stringResource(R.string.home_ring_left_prefix),
                            big = bigDayLine(
                                stringResource(R.string.home_ring_left_prefix_short),
                                "$daysUntilPeriod",
                                stringResource(R.string.home_ring_left_suffix_short)
                            ),
                            sub = stringResource(R.string.home_ring_left_sub),
                            accent = ringAccent,
                            scale = numberScale.value
                        )
                    } else {
                        RingCenter(
                            label = stringResource(R.string.home_ring_today_label),
                            big = bigDayLine("", stringResource(R.string.home_ring_today), ""),
                            sub = null,
                            accent = ringAccent,
                            scale = numberScale.value
                        )
                    }
                }
            }

            // 操作按钮：记录（填充主色胶囊）在上，状态按钮（阶段色 tonal 胶囊）在下
            val buttonHeight = 58.dp
            val statusHeight = 50.dp
            val recordTextStyle = MaterialTheme.typography.labelLarge
            val recordIconSize = with(LocalDensity.current) { recordTextStyle.fontSize.toDp() }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                Button(
                    onClick = onRecordClick,
                    shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                    modifier = Modifier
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
                        modifier = Modifier.size(recordIconSize)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (hasCurrentCycle) R.string.home_fab_record else R.string.home_fab_start
                        ),
                        style = recordTextStyle,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onPhaseClick,
                    shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(statusHeight)
                        .graphicsLayer {
                            scaleX = badgeScale.value
                            scaleY = badgeScale.value
                        },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDarkScheme) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryFixed
                        },
                        contentColor = if (isDarkScheme) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryFixed
                        }
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(statusHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = if (isDarkScheme) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            ringAccent
                        },
                        modifier = Modifier.size(recordIconSize)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = mainText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            // 预计排卵日：浅蓝光点 + label 元数据行（设计稿）
            if (ovulationDate != null) {
                val locale = LocalConfiguration.current.locales[0]
                val isChinese = locale.language == java.util.Locale.CHINESE.language
                val formatter = remember(locale) {
                    java.time.format.DateTimeFormatter.ofPattern(
                        if (isChinese) "M月d日" else "MMM d",
                        locale
                    )
                }
                // 预计排卵日：薰衣草 tonal 胶囊（与排卵期相位色呼应）
                Surface(
                    shape = PillShape,
                    color = if (isDarkScheme) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.tertiaryFixed.copy(alpha = 0.75f)
                    },
                    contentColor = if (isDarkScheme) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onTertiaryFixedVariant
                    }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(
                            horizontal = AppSpacing.lg,
                            vertical = AppSpacing.sm
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(phaseData(CyclePhase.OVULATION).accent)
                        )
                        Text(
                            text = stringResource(R.string.home_ovulation_date, ovulationDate.format(formatter)),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
        }
    }
}

// 圆环中心三段式文案：周期进度 / 「第 X 天」(数字加粗) / 共 N 天
@Composable
private fun RingCenter(
    label: String,
    big: AnnotatedString,
    sub: String?,
    accent: Color,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = big,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 64.sp,
                lineHeight = 72.sp
            ),
            color = accent,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        )
        if (sub != null) {
            Text(
                text = sub,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

// 构建「第 X 天」风格的大号文本：数字特粗放大，汉字半粗缩小，形成尺度对比
private fun bigDayLine(prefix: String, number: String, suffix: String): AnnotatedString =
    buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp)) { append(prefix) }
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(number) }
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp)) { append(suffix) }
    }

// 面板拖拽条（设计稿统一样式：48x6 surface-variant 胶囊）
@Composable
private fun SheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = AppSpacing.md, bottom = AppSpacing.sm)
            .width(48.dp)
            .height(6.dp)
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NoDataState(
    darkTheme: Boolean,
    onStartClick: () -> Unit,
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
    // 开始按钮：弹性入场（与 MainStatusCard 状态按钮同款 spring）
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
            .verticalScroll(rememberScrollState())
            // edge-to-edge：底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
            .padding(
                start = AppSpacing.lg,
                top = contentTopInset + AppSpacing.md,
                end = AppSpacing.lg,
                bottom = AppSpacing.md + contentBottomInset
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xxl)
    ) {
        // 问候语区域（沿用 GreetingSection 风格，左对齐）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = heroAlpha
                },
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
        ) {
            Text(
                text = stringResource(R.string.home_welcome),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.home_welcome_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 主 Hero 卡片：视觉中心，对齐 MainStatusCard 的 tonal 分层手法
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
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            // 光晕色在组合侧捕获，drawBehind 的 DrawScope 非 @Composable；空状态用配色主题色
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
                    .padding(AppSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                // 圆形图：保留本地图片，spring 缩放入场；tonal 高阶层底 + 外层呼吸光环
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

                // 标题
                Text(
                    text = stringResource(R.string.home_empty_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // 描述
                Text(
                    text = stringResource(R.string.home_empty_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // 开始按钮：主题色全宽胶囊 CTA，与有数据页「记录」同规格
                val buttonHeight = 56.dp
                val buttonTextStyle = MaterialTheme.typography.labelLarge
                // 图标不单独设大小，跟随文本字号（含系统字体缩放）推导
                val buttonIconSize = with(LocalDensity.current) { buttonTextStyle.fontSize.toDp() }
                val buttonContainerColor = MaterialTheme.colorScheme.primary
                val buttonContentColor = MaterialTheme.colorScheme.onPrimary
                Button(
                    onClick = onStartClick,
                    shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(buttonHeight)
                        .graphicsLayer {
                            scaleX = buttonScale.value
                            scaleY = buttonScale.value
                        },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonContainerColor,
                        contentColor = buttonContentColor
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(buttonIconSize)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_fab_start),
                        style = buttonTextStyle,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 功能预告卡片：错峰淡入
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
    val phaseAccent = MaterialTheme.colorScheme.primary
    val tips = stringArrayResource(getTodayTipResArray(phase))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = { SheetDragHandle() }
    ) {
        LocalizedAppContent {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.xl)
                    .padding(bottom = AppSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
            // 顶部：阶段介绍区（浅粉头 + 顶部微光晕 + 大字阶段名 + 描述）
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        phaseAccent.copy(alpha = 0.10f),
                                        phaseAccent.copy(alpha = 0f)
                                    ),
                                    startY = 0f,
                                    endY = 32.dp.toPx()
                                )
                            )
                        }
                        .padding(AppSpacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Text(
                        text = stringResource(phase.displayNameRes()),
                        style = MaterialTheme.typography.headlineMedium,
                        color = phaseAccent,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(phaseDescriptionRes(phase)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 中部：今日小贴士区（白底、灯泡标题、圆点列表，无分隔线）
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.xl),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = phaseAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.home_phase_dialog_tips),
                            style = MaterialTheme.typography.headlineSmall,
                            color = phaseAccent
                        )
                    }
                    tips.forEach { tip ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = AppSpacing.sm)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(phaseAccent)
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

            // 底部：全宽主胶囊按钮（知道了），带主色弱光晕
            val closeButtonHeight = 52.dp
            Button(
                onClick = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        onDismiss()
                    }
                },
                shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(closeButtonHeight)
                    .shadow(
                        elevation = 10.dp,
                        shape = PillShape,
                        ambientColor = phaseAccent.copy(alpha = 0.4f),
                        spotColor = phaseAccent.copy(alpha = 0.4f),
                        clip = false
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = phaseAccent,
                    contentColor = Color.White
                ),
                contentPadding = ButtonDefaults.contentPaddingFor(closeButtonHeight)
            ) {
                Text(
                    text = stringResource(R.string.home_phase_dialog_ok),
                    style = MaterialTheme.typography.labelLarge,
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
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                HomeContent(
                    cycleDay = 3,
                    daysUntilPeriod = 0,
                    phase = CyclePhase.MENSTRATION,
                    cycleLength = 28,
                    periodLength = 5,
                    hasCurrentCycle = true,
                    ovulationDate = null
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "首页 - 排卵期")
@Composable
private fun HomeScreenPreview_Ovulation() {
    PeriodVibeTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                HomeContent(
                    cycleDay = 14,
                    daysUntilPeriod = 14,
                    phase = CyclePhase.OVULATION,
                    cycleLength = 28,
                    periodLength = 5,
                    hasCurrentCycle = true,
                    ovulationDate = null
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "首页 - 卵泡期")
@Composable
private fun HomeScreenPreview_Follicular() {
    PeriodVibeTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                HomeContent(
                    cycleDay = 8,
                    daysUntilPeriod = 20,
                    phase = CyclePhase.FOLLICULAR,
                    cycleLength = 28,
                    periodLength = 5,
                    hasCurrentCycle = true,
                    ovulationDate = null
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "首页 - 黄体期")
@Composable
private fun HomeScreenPreview_Luteal() {
    PeriodVibeTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                HomeContent(
                    cycleDay = 22,
                    daysUntilPeriod = 6,
                    phase = CyclePhase.LUTEAL,
                    cycleLength = 28,
                    periodLength = 5,
                    hasCurrentCycle = true,
                    ovulationDate = null
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "首页 - 安全期")
@Composable
private fun HomeScreenPreview_Safe() {
    PeriodVibeTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                HomeContent(
                    cycleDay = 26,
                    daysUntilPeriod = 2,
                    phase = CyclePhase.SAFE,
                    cycleLength = 28,
                    periodLength = 5,
                    hasCurrentCycle = true,
                    ovulationDate = null
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "首页 - 空状态")
@Composable
private fun HomeScreenPreview_NoData() {
    PeriodVibeTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                NoDataState(
                    darkTheme = false,
                    onStartClick = {}
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "首页 - 加载中")
@Composable
private fun HomeScreenPreview_Loading() {
    PeriodVibeTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                LoadingState()
            }
        }
    }
}

// endregion
