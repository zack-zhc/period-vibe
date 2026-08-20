package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.home.FeaturePreviewCard
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.HomeCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.PillShape
import kotlinx.coroutines.launch
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCalendarClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    showRecordSheetOnStart: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val homeData by viewModel.homeData.collectAsState()
    val showRecordSheet by viewModel.showRecordSheet.collectAsState()
    val showNewCycleSheet by viewModel.showNewCycleSheet.collectAsState()
    val showEndCycleMenu by viewModel.showEndCycleMenu.collectAsState()
    val showNewCycleConfirmation by viewModel.showNewCycleConfirmation.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val existingRecord by viewModel.existingRecord.collectAsState()
    val errorMessageRes by viewModel.errorMessage.collectAsState()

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
        modifier = modifier.fillMaxSize()
    ) {
        when (val state = homeData) {
            is HomeUiState.Loading -> {
                LoadingState()
            }
            is HomeUiState.NoData -> {
                NoDataState(
                    darkTheme = darkTheme,
                    onStartClick = { viewModel.showNewCycleSheet() }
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
                    onPhaseClick = { showPhaseDetail = true },
                    onRecordClick = {
                        if (hasCurrentCycle) {
                            viewModel.showRecordSheet()
                        } else {
                            viewModel.showNewCycleSheet()
                        }
                    }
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
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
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
                onSave = { date, flowLevel ->
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (showNewCycleSheet) {
                            viewModel.saveNewCycle(date, flowLevel)
                        } else {
                            viewModel.saveDailyRecord(date, flowLevel)
                        }
                    }
                }
            )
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
    onPhaseClick: () -> Unit = {},
    onRecordClick: () -> Unit = {}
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
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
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
    val locale = LocalLocale.current.platformLocale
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
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = dateText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(greetingSubtitleRes(phase)),
            style = MaterialTheme.typography.bodyMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = AppSpacing.xs)
        )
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
    onPhaseClick: () -> Unit,
    onRecordClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 预测模式且预测日期已过时，不再显示误导性的"第 X 天"
    val showPredictedCountdown = !hasCurrentCycle && daysUntilPeriod > 0
    val mainText = when {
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

    // Hero 背景阶段色晕染：随相位平滑过渡（色调分层表达深度，无阴影）
    val heroTint by animateColorAsState(
        targetValue = phaseData.accent,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "heroTint"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = HomeCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // 顶部相位色光晕：中性底色上的色彩呼吸，Expressive 用局部强调而非整片铺色
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                heroTint.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height * 0.28f),
                            radius = size.width * 0.9f
                        ),
                        radius = size.width * 0.9f,
                        center = Offset(size.width / 2f, size.height * 0.28f)
                    )
                }
                .padding(vertical = AppSpacing.lg, horizontal = AppSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            // 阶段轮盘（Material 3 Expressive）：随可用宽度自适应，成为视觉中心
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CyclePhaseWheel(
                    cycleDay = cycleDay,
                    cycleLength = cycleLength,
                    periodLength = periodLength,
                    currentPhase = phase,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    size = (maxWidth * 0.92f).coerceAtMost(300.dp),
                    contentDescription = if (hasCurrentCycle) {
                        stringResource(R.string.home_cd_cycle_progress, cycleDay)
                    } else {
                        stringResource(R.string.home_cd_predicted, daysUntilPeriod)
                    }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (hasCurrentCycle) {
                            // 顶部小标签：周期进度（低强调，作为大数字的语义锚点）
                            Text(
                                text = stringResource(R.string.home_ring_day_prefix),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // 中心大数字：当日变化时 spring 弹跳
                            Text(
                                text = "$cycleDay",
                                style = MaterialTheme.typography.displayLargeEmphasized,
                                color = phaseData.accent,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = numberScale.value
                                    scaleY = numberScale.value
                                }
                            )
                            // 底部标题：第 X 天 · 共 N 天（明确"今天是第几天"）
                            Text(
                                text = stringResource(
                                    R.string.home_ring_day_unit,
                                    cycleDay,
                                    cycleLength
                                ),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else if (showPredictedCountdown) {
                            Text(
                                text = stringResource(R.string.home_ring_left_prefix),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$daysUntilPeriod",
                                style = MaterialTheme.typography.displayLargeEmphasized,
                                color = phaseData.accent,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = numberScale.value
                                    scaleY = numberScale.value
                                }
                            )
                            Text(
                                text = stringResource(
                                    R.string.home_ring_left_unit,
                                    daysUntilPeriod
                                ),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.home_ring_today_label),
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.home_ring_today),
                                style = MaterialTheme.typography.displayLargeEmphasized,
                                color = phaseData.accent,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = numberScale.value
                                    scaleY = numberScale.value
                                }
                            )
                        }
                    }
                }
            }

            // 状态按钮 + 记录按钮：Material Expressive 主次层次
            // 宽屏（rail 模式，卡片宽）同一行并排；窄屏（底部导航栏）各占一行
            // 记录按钮（filled 强调色）为主操作，状态按钮（outlined）为次操作
            val buttonHeight = ButtonDefaults.LargeContainerHeight
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 480.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = onPhaseClick,
                            shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight)
                                .graphicsLayer {
                                    scaleX = badgeScale.value
                                    scaleY = badgeScale.value
                                },
                            contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                        ) {
                            Text(
                                text = mainText,
                                style = ButtonDefaults.textStyleFor(buttonHeight),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onRecordClick,
                            shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = phaseData.accent,
                                contentColor = phaseData.onAccent
                            ),
                            contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                        ) {
                            Text(
                                text = stringResource(
                                    if (hasCurrentCycle) R.string.home_fab_record else R.string.home_fab_start
                                ),
                                style = ButtonDefaults.textStyleFor(buttonHeight),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Button(
                            onClick = onRecordClick,
                            shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(buttonHeight),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = phaseData.accent,
                                contentColor = phaseData.onAccent
                            ),
                            contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                        ) {
                            Text(
                                text = stringResource(
                                    if (hasCurrentCycle) R.string.home_fab_record else R.string.home_fab_start
                                ),
                                style = ButtonDefaults.textStyleFor(buttonHeight),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onPhaseClick,
                            shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(buttonHeight)
                                .graphicsLayer {
                                    scaleX = badgeScale.value
                                    scaleY = badgeScale.value
                                },
                            contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                        ) {
                            Text(
                                text = mainText,
                                style = ButtonDefaults.textStyleFor(buttonHeight),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 预计排卵日：tonal 光环 + emphasized 文本的元数据行
            if (ovulationDate != null) {
                val locale = LocalLocale.current.platformLocale
                val isChinese = locale.language == java.util.Locale.CHINESE.language
                val formatter = remember(locale) {
                    java.time.format.DateTimeFormatter.ofPattern(
                        if (isChinese) "M月d日" else "MMM d",
                        locale
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // tonal 光环：外圈 primaryContainer + 内圈 accent，Expressive 分层强调
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(phaseData.accent)
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_ovulation_date, ovulationDate.format(formatter)),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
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
            LoadingIndicator(modifier = Modifier.size(96.dp))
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
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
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
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.home_welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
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
            shape = HomeCardShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            // 光晕色在组合侧捕获，drawBehind 的 DrawScope 非 @Composable
            val haloColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        // 顶部 primary 色光晕：中性底色上的色彩呼吸（空状态无 phase，用 primary）
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    haloColor,
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height * 0.28f),
                                radius = size.width * 0.9f
                            ),
                            radius = size.width * 0.9f,
                            center = Offset(size.width / 2f, size.height * 0.28f)
                        )
                    }
                    .padding(vertical = AppSpacing.xxl, horizontal = AppSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                // 圆形图：保留本地图片，spring 缩放入场
                Box(
                    modifier = Modifier
                        .size(192.dp)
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

                // 标题：升级为 emphasized，与有数据态字体节奏对齐
                Text(
                    text = stringResource(R.string.home_empty_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // 描述
                Text(
                    text = stringResource(R.string.home_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // 开始按钮：PillShape 大尺寸 Expressive 按钮（与 MainStatusCard 状态按钮同款）
                val buttonHeight = ButtonDefaults.ExtraLargeContainerHeight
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
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                ) {
                    Text(
                        text = stringResource(R.string.home_fab_start),
                        style = ButtonDefaults.textStyleFor(buttonHeight),
                        fontWeight = FontWeight.Bold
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
    val phaseAccent = phaseData(phase).accent
    val tips = stringArrayResource(getTodayTipResArray(phase))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.lg)
                .padding(bottom = AppSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            // 头部：tonal 容器承载标题+描述，形成强调区
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Text(
                        text = stringResource(phase.displayNameRes()),
                        style = MaterialTheme.typography.displaySmallEmphasized,
                        color = phaseAccent,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(phaseDescriptionRes(phase)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 贴士区：surfaceContainer 容器分组，与头部 tonal 容器形成层次
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(AppSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = phaseAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.home_phase_dialog_tips),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(AppSpacing.xs))
                    tips.forEachIndexed { index, tip ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                            verticalAlignment = Alignment.Top
                        ) {
                            // 序号 tonal 光环：外圈 primaryContainer + 内圈 accent 数字
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(phaseAccent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = phaseAccent
                                )
                            }
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            // 关闭按钮：全宽大尺寸 Expressive 按钮
            val closeButtonHeight = ButtonDefaults.LargeContainerHeight
            Button(
                onClick = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        onDismiss()
                    }
                },
                shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(closeButtonHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(closeButtonHeight)
            ) {
                Text(
                    text = stringResource(R.string.record_close),
                    style = ButtonDefaults.textStyleFor(closeButtonHeight),
                    fontWeight = FontWeight.Bold
                )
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

private data class PhaseData(
    val container: Color,
    val onContainer: Color,
    val accent: Color,
    val onAccent: Color,
    val icon: ImageVector
)

// 阶段颜色映射到 colorScheme role，随主题明暗自动适配
@Composable
private fun phaseData(phase: CyclePhase): PhaseData {
    val scheme = MaterialTheme.colorScheme
    return when (phase) {
        CyclePhase.MENSTRATION -> PhaseData(
            container = scheme.errorContainer,
            onContainer = scheme.onErrorContainer,
            accent = scheme.error,
            onAccent = scheme.onError,
            icon = PhaseIcons.Menstruation
        )
        CyclePhase.OVULATION -> PhaseData(
            container = scheme.tertiaryContainer,
            onContainer = scheme.onTertiaryContainer,
            accent = scheme.tertiary,
            onAccent = scheme.onTertiary,
            icon = PhaseIcons.Ovulation
        )
        CyclePhase.FERTILE -> PhaseData(
            container = scheme.primaryContainer,
            onContainer = scheme.onPrimaryContainer,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            icon = PhaseIcons.Fertile
        )
        CyclePhase.SAFE -> PhaseData(
            container = scheme.secondaryContainer,
            onContainer = scheme.onSecondaryContainer,
            accent = scheme.secondary,
            onAccent = scheme.onSecondary,
            icon = PhaseIcons.Safe
        )
        CyclePhase.FOLLICULAR -> PhaseData(
            container = scheme.secondaryContainer,
            onContainer = scheme.onSecondaryContainer,
            accent = scheme.secondary,
            onAccent = scheme.onSecondary,
            icon = PhaseIcons.Follicular
        )
        CyclePhase.LUTEAL -> PhaseData(
            container = scheme.tertiaryContainer,
            onContainer = scheme.onTertiaryContainer,
            accent = scheme.tertiary,
            onAccent = scheme.onTertiary,
            icon = PhaseIcons.Luteal
        )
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
