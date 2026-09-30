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
import com.example.periodvibe.ui.components.IosConfirmAlert
import com.example.periodvibe.ui.components.rememberPressState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.periodvibe.ui.components.IosRubberBandState
import androidx.compose.ui.unit.Density
import com.example.periodvibe.ui.components.FrostedTopBar
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.railContentStartInset
import com.example.periodvibe.ui.components.railSheetCenterOffset
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.components.windowDpSizeWithRail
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.LocalizedAppContent
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.components.IosFormSheet
import com.example.periodvibe.ui.components.rememberIosFormSheetState
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.AppSpacing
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
    // 悬浮顶栏 + iOS 橡皮筋过滚（与统计/历史/设置/日历同源）
    val homeScroll = rememberScrollState()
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

    // 机位形态由内容区（Rail 之外）宽高决定：竖屏单列 / 横屏双列压缩 / 平板双列放大
    BoxWithConstraints(
        // edge-to-edge：横向挖孔 inset 下移到各内容分支消费（horizontalCutoutInsets），
        // 顶栏材质层得以通栏贴齐 Rail/屏边；纵向 inset 交给滚动体
        modifier = modifier
            .fillMaxSize()
    ) {
        val metrics = remember(maxWidth, maxHeight) { HomeMetrics.forSize(maxWidth, maxHeight) }
        // 抽屉形态分档按整窗（布局驱动：内容区 + Rail = 整窗宽，Rail 在场无底栏时
        // maxHeight 即整窗高）；配置链路在 Activity 自处理 configChanges 不重建时
        // 不保证刷新，不可用。页面内容排布仍按内容区分档（metrics 不变）
        val windowSize = windowDpSizeWithRail()
        val sheetMetrics = remember(windowSize) { HomeMetrics.forSize(windowSize.width, windowSize.height) }
        when (val state = homeData) {
            is HomeUiState.Loading -> {
                LoadingState()
            }
            is HomeUiState.NoData -> {
                NoDataState(
                    darkTheme = darkTheme,
                    onStartClick = { viewModel.showNewCycleSheet() },
                    scrollState = homeScroll,
                    band = homeBand,
                    contentTopInset = contentTopInset,
                    contentBottomInset = contentBottomInset,
                    metrics = metrics,
                    viewportHeight = maxHeight
                )
            }
            is HomeUiState.Success -> {
                HomeContent(
                    scrollState = homeScroll,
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
                    contentBottomInset = contentBottomInset,
                    metrics = metrics,
                    viewportHeight = maxHeight
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // 悬浮顶栏：滚动时渐显不透明纯色材质，居中标题接替收缩的大标题
        FrostedTopBar(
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

        if (showRecordSheet || showNewCycleSheet) {
            val hideSheetState: () -> Unit = {
                if (showRecordSheet) viewModel.hideRecordSheet()
                else viewModel.hideNewCycleSheet()
            }
            if (sheetMetrics.useCenteredFormSheet) {
                // 平板/大屏：底部抽屉升级为 iPad 式居中 form sheet（480dp、四角圆角、
                // 遮罩渐暗、materialize 进出、拖拽条可抓取中断）
                val formState = rememberIosFormSheetState()
                IosFormSheet(
                    state = formState,
                    onDismissRequest = hideSheetState,
                    // 遮罩盖满全窗，卡片居中在内容区（Rail 之外，由 LocalRailVisible 表达在场）
                    contentStartInset = railContentStartInset()
                ) {
                    RecordBottomSheetContent(
                        initialDate = selectedDate,
                        hasCurrentCycle = hasCurrentCycle,
                        existingRecord = existingRecord,
                        onDismiss = {
                            scope.launch { formState.hide() }.invokeOnCompletion {
                                if (formState.isClosed) hideSheetState()
                            }
                        },
                        onSave = { date, flowLevel, symptoms, mood, note ->
                            scope.launch { formState.hide() }.invokeOnCompletion {
                                if (formState.isClosed) {
                                    if (showNewCycleSheet) {
                                        viewModel.saveNewCycle(date, flowLevel, symptoms, mood, note)
                                    } else {
                                        viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
                                    }
                                }
                            }
                        }
                    )
                }
            } else {
                ModalBottomSheet(
                    onDismissRequest = hideSheetState,
                    sheetState = sheetState,
                    // 宽屏：限宽 600 并居中在内容区（补偿左侧 Rail 宽度的一半）
                    sheetMaxWidth = sheetMetrics.bottomSheetMaxWidth,
                    modifier = wideSheetCenterOffset(sheetMetrics),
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
                                    hideSheetState()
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
                onDismiss = { showPhaseDetail = false },
                sheetMetrics = sheetMetrics
            )
        }
    }
}

/**
 * 宽屏底部抽屉的水平补偿：抽屉窗口盖满全窗（含 Rail），默认按全窗居中；
 * 预览稿要求居中在内容区（Rail 之外），因此向内容区方向偏移 Rail 宽度的一半。
 * 常驻 Rail 现由 LocalRailVisible 表达在场（导航栏不再按页面隐藏），限宽形态才偏移。
 */
@Composable
private fun wideSheetCenterOffset(metrics: HomeMetrics): Modifier {
    if (!metrics.isWide) return Modifier
    return Modifier.railSheetCenterOffset()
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
    band: IosRubberBandState = rememberIosRubberBand(scrollState),
    collapseDensity: Density = LocalDensity.current,
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    metrics: HomeMetrics = HomeMetrics.Default,
    viewportHeight: Dp = Dp.Unspecified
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

    val topPad = metrics.contentTopPadding(contentTopInset)
    val bottomPad = metrics.contentBottomPadding(contentBottomInset)
    // 宽屏双列的可用高度：内容区（扣除上下留白）的净高
    val availHeight = if (viewportHeight == Dp.Unspecified) {
        Dp.Unspecified
    } else {
        (viewportHeight - topPad - bottomPad).coerceAtLeast(0.dp)
    }
    // 宽屏：环形取机位固定尺寸（208/260/300），不再按列宽百分比；
    // 矮高度机位再按可用高度压缩（扣除卡片纵向内距与"回到今天"按钮余量）
    val wideRingSize = if (metrics.isWide) {
        var cap = metrics.ringSizeCap
        if (metrics.isCompactHeight && availHeight != Dp.Unspecified) {
            cap = minOf(cap, availHeight - 72.dp)
        }
        cap.coerceAtLeast(140.dp)
    } else {
        null
    }
    val heroEnterModifier = Modifier.graphicsLayer {
        scaleX = heroScale
        scaleY = heroScale
        alpha = heroAlpha
    }
    // 横屏矮高度：双列块撑到可用高度（Hero 垂直居中、CTA 钉右列底部 = 拇指热区，零滚动）；
    // heightIn(min) + IntrinsicSize.Min：块高 = max(自然高, 可用高)，内容超高自然长高可滚。
    // 平板 / 折叠宽屏：块取自然高度，在垂直富余时安全居中（超高回退顶对齐可滚动）
    val stretchColumns = metrics.isCompactHeight && availHeight != Dp.Unspecified
    val centerBlock = metrics.isWide && !metrics.isCompactHeight && availHeight != Dp.Unspecified
    val rowHeightModifier = if (stretchColumns) {
        Modifier
            .heightIn(min = availHeight)
            .height(IntrinsicSize.Min)
    } else {
        Modifier.height(IntrinsicSize.Min)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                // 竖屏限宽 560（现状）；宽屏不限宽，限宽交给内层（对齐预览：
                // .content padding 32 在 .cols max-width 920 之外）
                .widthIn(max = if (metrics.isWide) Dp.Unspecified else metrics.contentMaxWidth)
                .fillMaxWidth()
                // 横向挖孔在滚动体消费：顶栏材质通栏（有 Rail 时只让开深于 Rail 的部分）
                .horizontalCutoutInsets()
                .iosRubberBandSource(band)
                .verticalScroll(scrollState)
                // edge-to-edge：底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
                .padding(
                    start = metrics.screenStartPadding,
                    top = topPad,
                    end = metrics.screenEndPadding,
                    bottom = bottomPad
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // iOS 大标题收缩：随滚动视差上移 + 缩小 + 淡出，收进磨砂顶栏
            val greetingParallax = Modifier.graphicsLayer {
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

            if (metrics.isWide) {
                // ---------------- 宽屏双列（预览 .cols row）：
                // 相位环 Hero 左（主角先出场）/ 问候·概览·CTA 右，CTA 钉底。
                // 顺序不变（§16）：竖 ↔ 横切换用户不需要重新找东西。
                // Row 取 intrinsic 高，两列 fillMaxHeight 等高拉伸（预览 align-items:stretch）：
                // Hero 卡在左列内垂直居中，右列用 weight 撑把 CTA 钉到块底（margin-top:auto）；
                // 横屏时 heightIn(min) 把块撑到可用高，CTA 真正贴近视口底部。
                val twoColumn = @Composable {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(rowHeightModifier),
                        horizontalArrangement = Arrangement.spacedBy(metrics.columnGap)
                    ) {
                        // 左列：环形 Hero 撑满列高、内容垂直居中；
                        // 卡片定宽 = 环形 + 两侧内距，右列 weight 吃剩余宽度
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
                            metrics = metrics,
                            ringSize = wideRingSize,
                            fillWidth = false,
                            fillHeight = true,
                            modifier = Modifier
                                .width(wideRingSize!! + metrics.heroPadH * 2)
                                .fillMaxHeight()
                                .then(heroEnterModifier)
                        )
                        // 右列：问候 / 相位胶囊 / 今日概览 / CTA（weight 撑底）
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(metrics.infoGap)
                        ) {
                            GreetingSection(
                                phase = phase,
                                displayDay = displayDay,
                                previewing = previewing,
                                cycleLength = cycleLength,
                                periodLength = periodLength,
                                metrics = metrics,
                                modifier = greetingParallax
                            )
                            TodayOverviewCard(
                                phase = phase,
                                cycleDay = cycleDay,
                                cycleLength = cycleLength,
                                periodLength = periodLength,
                                daysUntilPeriod = daysUntilPeriod,
                                overdueDays = overdueDays,
                                ovulationDate = ovulationDate,
                                onPhaseClick = onPhaseClick,
                                metrics = metrics
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            RecordCta(
                                hasCurrentCycle = hasCurrentCycle,
                                onRecordClick = onRecordClick,
                                metrics = metrics
                            )
                        }
                    }
                }
                // 平板 / 折叠宽屏：限宽 920 居中，整块在垂直富余时安全居中（超高回退顶对齐可滚动）
                Box(
                    modifier = Modifier
                        .widthIn(max = metrics.contentMaxWidth)
                        .fillMaxWidth()
                        .then(
                            if (centerBlock) {
                                Modifier.defaultMinSize(minHeight = availHeight)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) { twoColumn() }
            } else {
                // ---------------- 竖屏单列瀑布流（现状不变） ----------------
                GreetingSection(
                    phase = phase,
                    displayDay = displayDay,
                    previewing = previewing,
                    cycleLength = cycleLength,
                    periodLength = periodLength,
                    metrics = metrics,
                    modifier = greetingParallax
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
                    metrics = metrics,
                    modifier = heroEnterModifier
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
                    onPhaseClick = onPhaseClick,
                    metrics = metrics
                )

                Spacer(modifier = Modifier.height(AppSpacing.lg))

                RecordCta(
                    hasCurrentCycle = hasCurrentCycle,
                    onRecordClick = onRecordClick,
                    metrics = metrics
                )
            }

            // 横屏撑满 / 居中构图：块已占满（或安全居中于）可用高度，
            // 不留尾部大间距，避免刚好放尽时多出滚动量
            if (!stretchColumns && !centerBlock) {
                Spacer(modifier = Modifier.height(AppSpacing.xxl))
            }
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
    modifier: Modifier = Modifier,
    metrics: HomeMetrics = HomeMetrics.Default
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
        // iOS 大标题：Bold 负字距（宽屏降到 25sp 让位双列高度）
        Text(
            text = greeting,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = metrics.greetingFontSize,
                lineHeight = metrics.greetingFontSize * 1.12f,
                letterSpacing = metrics.greetingFontSize * -0.022f
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = metrics.greetingDateFontSize),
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
                modifier = Modifier.padding(horizontal = metrics.pillPadH, vertical = metrics.pillPadV)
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
                        fontSize = metrics.pillFontSize,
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
    modifier: Modifier = Modifier,
    metrics: HomeMetrics = HomeMetrics.Default,
    // 宽屏：环形取机位固定尺寸；竖屏仍按列宽 92% 收缩
    ringSize: Dp? = null,
    fillWidth: Boolean = true,
    // 宽屏左列：卡片撑满列高、内容垂直居中（预览 .col-hero > .hero flex:1 justify-center）
    fillHeight: Boolean = false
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
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier,
        shape = metrics.heroShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(top = metrics.heroPadTop, bottom = metrics.heroPadBottom)
                .padding(horizontal = metrics.heroPadH),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (fillHeight) Arrangement.Center else Arrangement.Top
        ) {
            // 阶段轮盘：分段相位环 + 可擦洗当日标记。
            // 宽屏（ringSize 已定）不再套 BoxWithConstraints：它是 SubcomposeLayout，
            // 不支持固有测量，会在双列 Row(height(IntrinsicSize.Min)) 的 intrinsic 查询中崩溃；
            // 竖屏仍按列宽 92% 收缩（竖屏无固有测量路径，安全）
            val wheel = @Composable { size: Dp ->
                CyclePhaseWheel(
                    cycleDay = cycleDay,
                    cycleLength = cycleLength,
                    periodLength = periodLength,
                    currentPhase = phase,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    size = size,
                    strokeWidth = metrics.ringStroke,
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
                            scale = numberScale.value,
                            metrics = metrics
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
                            scale = numberScale.value,
                            metrics = metrics
                        )
                    } else {
                        RingCenter(
                            label = stringResource(R.string.home_ring_today_label),
                            big = bigDayLine("", stringResource(R.string.home_ring_today), "", ringAccent),
                            sub = null,
                            subHighlighted = false,
                            accent = ringAccent,
                            scale = numberScale.value,
                            metrics = metrics
                        )
                    }
                }
            }
            if (ringSize != null) {
                Box(contentAlignment = Alignment.Center) {
                    wheel(ringSize)
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    wheel((maxWidth * 0.92f).coerceAtMost(metrics.ringSizeCap))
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
                    modifier = Modifier.padding(top = metrics.backToTodayTopPad)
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
    modifier: Modifier = Modifier,
    metrics: HomeMetrics = HomeMetrics.Default
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 小标签：Bold 正字距（iOS eyebrow）
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = metrics.ringLabelFontSize,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
        )
        Spacer(modifier = Modifier.height(AppSpacing.xxs))
        Text(
            text = big,
            style = MaterialTheme.typography.displayMedium.copy(
                fontSize = metrics.bigNumberFontSize,
                lineHeight = metrics.bigNumberFontSize * 1.036f,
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
                    fontSize = metrics.ringSubFontSize,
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

// 构建「第 X 天」风格的大号文本：数字特粗放大（随外层 RingCenter 字号、取相位强调色），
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
    modifier: Modifier = Modifier,
    metrics: HomeMetrics = HomeMetrics.Default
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
        shape = metrics.listShape,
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
                modifier = Modifier.padding(
                    start = metrics.listHeaderPadH,
                    end = metrics.listHeaderPadH,
                    top = metrics.listHeaderPadTop,
                    bottom = metrics.listHeaderPadBottom
                )
            )
            GroupedRow(
                icon = Icons.Rounded.WaterDrop,
                iconTint = phaseData(CyclePhase.MENSTRATION).accent,
                title = stringResource(R.string.home_next_period),
                value = nextPeriodValue,
                minHeight = metrics.rowMinHeight,
                textSize = metrics.rowTextSize,
                iconTileSize = metrics.rowIconTileSize,
                horizontalPadding = metrics.rowHPadding,
                verticalPadding = metrics.rowVPadding,
                contentSpacing = metrics.rowSpacing
            )
            if (ovulationDate != null) {
                GroupedRowDivider()
                GroupedRow(
                    icon = PhaseIcons.Ovulation,
                    iconTint = phaseData(CyclePhase.OVULATION).accent,
                    title = stringResource(R.string.home_ovulation_day),
                    value = ovulationDate.format(dateFormatter),
                    minHeight = metrics.rowMinHeight,
                    textSize = metrics.rowTextSize,
                    iconTileSize = metrics.rowIconTileSize,
                    horizontalPadding = metrics.rowHPadding,
                    verticalPadding = metrics.rowVPadding,
                    contentSpacing = metrics.rowSpacing
                )
            }
            GroupedRowDivider()
            GroupedRow(
                icon = phaseData(phase).icon,
                iconTint = phaseData(phase).accent,
                title = stringResource(R.string.home_current_phase),
                value = phaseValue,
                showChevron = true,
                onClick = onPhaseClick,
                minHeight = metrics.rowMinHeight,
                textSize = metrics.rowTextSize,
                iconTileSize = metrics.rowIconTileSize,
                horizontalPadding = metrics.rowHPadding,
                verticalPadding = metrics.rowVPadding,
                contentSpacing = metrics.rowSpacing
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
    modifier: Modifier = Modifier,
    metrics: HomeMetrics = HomeMetrics.Default
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(100),
        label = "ctaScale"
    )
    val buttonHeight = metrics.ctaHeight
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
            style = MaterialTheme.typography.titleMedium.copy(fontSize = metrics.ctaFontSize),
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
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets(),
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
    band: IosRubberBandState = rememberIosRubberBand(scrollState),
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
    metrics: HomeMetrics = HomeMetrics.Default,
    viewportHeight: Dp = Dp.Unspecified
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

    // 宽屏：可用高度供平板垂直安全居中（内容超高自动回退顶对齐可滚动）；
    // 横屏矮高度：双列块撑满可用高度（Hero 垂直居中）
    val availHeight = if (viewportHeight == Dp.Unspecified) {
        Dp.Unspecified
    } else {
        (viewportHeight -
            metrics.contentTopPadding(contentTopInset) -
            metrics.contentBottomPadding(contentBottomInset)).coerceAtLeast(0.dp)
    }
    // 横屏矮高度：双列块撑到可用高度（Hero 垂直居中，零滚动）；
    // 平板 / 折叠宽屏：块取自然高度，垂直富余时安全居中
    val stretchColumns = metrics.isCompactHeight && availHeight != Dp.Unspecified
    val centerBlock = metrics.isWide && !metrics.isCompactHeight && availHeight != Dp.Unspecified
    val rowHeightModifier = if (stretchColumns) {
        Modifier
            .heightIn(min = availHeight)
            .height(IntrinsicSize.Min)
    } else {
        Modifier.height(IntrinsicSize.Min)
    }

    // 光环 Hero 卡（呼吸光环插画 + 标题 + 文案 + 开始 CTA）
    // 宽屏左列取固定自然宽（描述限宽 + 两侧内距），对齐预览 col-hero flex:none
    val heroPadH = if (metrics.isCompactHeight) AppSpacing.lg else AppSpacing.xl
    val wideHeroWidth = metrics.emptyMsgMaxWidth + heroPadH * 2
    val heroCard = @Composable { fillWidth: Boolean ->
        Card(
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(wideHeroWidth))
                .graphicsLayer {
                    scaleX = heroScale
                    scaleY = heroScale
                    alpha = heroAlpha
                },
            shape = metrics.heroShape,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            EmptyHaloHero(
                darkTheme = darkTheme,
                onStartClick = onStartClick,
                buttonScale = buttonScale,
                metrics = metrics
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // 横向挖孔在滚动体消费：顶栏材质通栏（有 Rail 时只让开深于 Rail 的部分）
            .horizontalCutoutInsets()
            // 与有数据页同一套：接橡皮筋，内容不足一屏时仍可拖拽过滚回弹
            .iosRubberBandSource(band)
            .verticalScroll(scrollState)
            // edge-to-edge：底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边；
            // 顶部预留顶栏高度（状态栏 + 46dp），大标题不钻到顶栏材质下方
            .padding(
                start = metrics.screenStartPadding,
                top = metrics.contentTopPadding(contentTopInset),
                end = metrics.screenEndPadding,
                bottom = metrics.contentBottomPadding(contentBottomInset)
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (metrics.isWide) {
            // ---------------- 宽屏双列：光环 Hero 左 / 欢迎 + 功能预告右 ----------------
            val twoColumn = @Composable {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(rowHeightModifier),
                    horizontalArrangement = Arrangement.spacedBy(metrics.columnGap)
                ) {
                    // 左列：光环 Hero 撑满列高、垂直居中（与有数据页左列同构）
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        heroCard(false)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(metrics.infoGap)
                    ) {
                        EmptyGreetingBlock(metrics = metrics, alpha = heroAlpha)
                        Box(
                            modifier = Modifier.graphicsLayer { alpha = featureAlpha }
                        ) {
                            FeaturePreviewCard(metrics = metrics)
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .fillMaxWidth()
                    .then(
                        if (centerBlock) {
                            Modifier.defaultMinSize(minHeight = availHeight)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) { twoColumn() }
        } else {
            // ---------------- 竖屏单列（现状不变） ----------------
            EmptyGreetingBlock(metrics = metrics, alpha = heroAlpha)
            Spacer(modifier = Modifier.height(AppSpacing.lg))
            heroCard(true)
            Spacer(modifier = Modifier.height(AppSpacing.lg))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = featureAlpha }
            ) {
                FeaturePreviewCard(metrics = metrics)
            }
        }

        // 横屏撑满 / 居中构图：块已占满（或安全居中于）可用高度，不留尾部大间距
        if (!stretchColumns && !centerBlock) {
            Spacer(modifier = Modifier.height(AppSpacing.xxl))
        }
    }
}

// 空状态欢迎区：iOS 大标题「欢迎！」+ 副标题
@Composable
private fun EmptyGreetingBlock(metrics: HomeMetrics, alpha: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha },
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.home_welcome),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = metrics.greetingFontSize,
                lineHeight = metrics.greetingFontSize * 1.12f,
                letterSpacing = metrics.greetingFontSize * -0.022f
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.home_welcome_subtitle),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = metrics.greetingDateFontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = AppSpacing.xs)
        )
    }
}

// 空状态光环 Hero 卡内容：呼吸光环插画 + 标题 + 描述 + 开始 CTA
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyHaloHero(
    darkTheme: Boolean,
    onStartClick: () -> Unit,
    buttonScale: Animatable<Float, *>,
    metrics: HomeMetrics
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
            .padding(horizontal = if (metrics.isCompactHeight) AppSpacing.lg else AppSpacing.xl)
            .padding(
                top = if (metrics.isCompactHeight) AppSpacing.lg else AppSpacing.xl + AppSpacing.sm,
                bottom = if (metrics.isCompactHeight) AppSpacing.lg else AppSpacing.xl
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 圆形图：保留本地图片；外层呼吸光环（径向渐变）
        Box(
            modifier = Modifier
                .size(metrics.haloSize)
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
                    .size(metrics.haloImageSize)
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

        // 标题：Bold 负字距（横屏压缩）
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = metrics.emptyTitleFontSize,
                lineHeight = metrics.emptyTitleFontSize * 1.27f,
                letterSpacing = (-0.4).sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = metrics.emptyTitleTopPad)
        )

        // 描述：二级文字
        Text(
            text = stringResource(R.string.home_empty_message),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = metrics.emptyMsgFontSize,
                lineHeight = metrics.emptyMsgFontSize * 1.54f
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = AppSpacing.sm)
                .widthIn(max = metrics.emptyMsgMaxWidth)
        )

        // 开始按钮：主题色全宽胶囊 CTA，与有数据页同规格
        val buttonHeight = metrics.ctaHeight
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
                style = MaterialTheme.typography.titleMedium.copy(fontSize = metrics.ctaFontSize),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EndCycleConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    IosConfirmAlert(
        title = stringResource(R.string.home_end_cycle_title),
        message = stringResource(R.string.home_end_cycle_message),
        confirmText = stringResource(R.string.home_confirm),
        cancelText = stringResource(R.string.home_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier
    )
}

@Composable
internal fun NewCycleConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    IosConfirmAlert(
        title = stringResource(R.string.home_new_cycle_title),
        message = stringResource(R.string.home_new_cycle_message),
        confirmText = stringResource(R.string.home_confirm),
        cancelText = stringResource(R.string.home_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PhaseDetailSheet(
    phase: CyclePhase,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    // 抽屉形态度量：按整窗分档（调用处传 sheetMetrics），非页面内容区度量
    sheetMetrics: HomeMetrics = HomeMetrics.Default
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Apple 风格：阶段详情强调色取相位色（预览 phaseSheetHTML title/tip 同色）
    val phaseAccent = phaseData(phase).accent
    val tips = stringArrayResource(getTodayTipResArray(phase))

    // 面板内容（预览 phaseSheetHTML 的扁平结构）：标题/描述/贴士小节/按钮直接铺在面板上
    val detailContent = @Composable { hideThenDismiss: () -> Unit ->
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
            val pressed = rememberPressState(interaction)
            val buttonScale by animateFloatAsState(
                targetValue = if (pressed) 0.97f else 1f,
                animationSpec = tween(100),
                label = "sheetBtnScale"
            )
            Button(
                onClick = hideThenDismiss,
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

    if (sheetMetrics.useCenteredFormSheet) {
        // 平板：居中 form sheet（与记录面板同壳，480dp 限宽 + materialize + 拖拽条中断）
        val formState = rememberIosFormSheetState()
        IosFormSheet(
            state = formState,
            onDismissRequest = onDismiss,
            // 居中在内容区（Rail 之外，由 LocalRailVisible 表达在场）
            contentStartInset = railContentStartInset()
        ) {
            detailContent {
                scope.launch { formState.hide() }.invokeOnCompletion {
                    if (formState.isClosed) onDismiss()
                }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            sheetMaxWidth = sheetMetrics.bottomSheetMaxWidth,
            modifier = wideSheetCenterOffset(sheetMetrics),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = { SheetDragHandle() }
        ) {
            LocalizedAppContent {
                detailContent {
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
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

@Preview(
    showBackground = true,
    device = "spec:width=844dp,height=390dp,dpi=420",
    name = "首页 - 横屏双列（矮高度）"
)
@Composable
private fun HomeScreenPreview_Landscape() {
    PeriodVibeTheme {
        HomeContent(
            cycleDay = 22,
            daysUntilPeriod = 6,
            phase = CyclePhase.LUTEAL,
            cycleLength = 28,
            periodLength = 5,
            hasCurrentCycle = true,
            ovulationDate = LocalDate.now().minusDays(8),
            metrics = HomeMetrics.forSize(844.dp, 390.dp),
            viewportHeight = 390.dp
        )
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=1180dp,height=820dp,dpi=280",
    name = "首页 - 平板双列（920 限宽居中）"
)
@Composable
private fun HomeScreenPreview_Tablet() {
    PeriodVibeTheme {
        HomeContent(
            cycleDay = 22,
            daysUntilPeriod = 6,
            phase = CyclePhase.LUTEAL,
            cycleLength = 28,
            periodLength = 5,
            hasCurrentCycle = true,
            ovulationDate = LocalDate.now().minusDays(8),
            metrics = HomeMetrics.forSize(1180.dp, 820.dp),
            viewportHeight = 820.dp
        )
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=844dp,height=390dp,dpi=420",
    name = "首页 - 空状态横屏双列"
)
@Composable
private fun HomeScreenPreview_NoData_Landscape() {
    PeriodVibeTheme {
        NoDataState(
            darkTheme = false,
            onStartClick = {},
            metrics = HomeMetrics.forSize(844.dp, 390.dp),
            viewportHeight = 390.dp
        )
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=1180dp,height=820dp,dpi=280",
    name = "首页 - 空状态平板双列"
)
@Composable
private fun HomeScreenPreview_NoData_Tablet() {
    PeriodVibeTheme {
        NoDataState(
            darkTheme = false,
            onStartClick = {},
            metrics = HomeMetrics.forSize(1180.dp, 820.dp),
            viewportHeight = 820.dp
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
