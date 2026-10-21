package com.example.periodvibe.ui.setup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.glass.rememberPressState
import com.example.periodvibe.ui.setup.components.DetentSlider
import com.example.periodvibe.ui.setup.components.PredictionHeroCard
import com.example.periodvibe.ui.setup.components.SetupDateSheet
import com.example.periodvibe.ui.setup.components.formatSetupDate
import com.example.periodvibe.ui.setup.components.rememberPopScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.glass.rememberPressScale
import com.example.periodvibe.ui.glass.FilledGlassWashAlpha
import com.example.periodvibe.ui.glass.GlassButton
import com.example.periodvibe.ui.glass.GlassButtonTone
import com.example.periodvibe.ui.glass.NavGlassActionSize
import com.example.periodvibe.ui.glass.GlassButtonSize
import com.example.periodvibe.ui.glass.GlassButtonVariant
import com.example.periodvibe.ui.glass.GlassTextButton
import com.example.periodvibe.ui.glass.LocalPageHazeState
import androidx.compose.foundation.layout.PaddingValues
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

// ============================================================================
// 初始设置（design-preview/setup-adaptive-preview.html 同源重设计）
//
// 表单改为「直接操纵」：detent 滑杆 1:1 跟手 + 刻度触觉脉冲 + 松手速度投射
// 弹簧归位；顶部预测环在拖拽过程中每帧重组更新——反馈发生在交互中而非
// 交互后（apple-design §1）。日期用可拖拽底部 sheet（1:1 + 橡皮筋 + 投射
// 关闭判据）。滑杆未触碰前只展示建议默认值、不写 VM，保留「不设置则按历史
// 记录自动计算」语义。入场交错弹簧浮现；滚动过界橡皮筋复用全站组件。
//
// 骨架（与全站页面同构）：一个内容层当**采样源**（页面底色 + 光斑 + 表单），
// 浮动导航层（跳过）与 CTA 浮在其上——玻璃件据此取背后材质（见下方 pageHaze）。
// - 顶栏只有「跳过」一枚玻璃文字钮，浮动在内容之上：内容在它下方滚动，
//   玻璃片把背后卡片糊开，不会出现内容压住按钮的读法。
// - **CTA 永远是滚动内容的最后一项**（竖屏与宽屏同构）：不钉屏底、不盖内容。
//
// 横屏与大屏自适应（预览三机位方案，SetupMetrics 度量驱动）：
// - 竖屏 <600dp：单列瀑布流（大标题 → 预测环 → 日期 → 滑杆 → 弱提示 → 完成）+ 底部日期 sheet
// - 宽屏 ≥600dp：双列分工——左列大标题 + 预测环常驻（反馈主角不随表单滚动），
//   右列表单独立滚动 + 完成收在表单末尾；横屏矮高度两滑杆同行并排一屏放尽
// - 平板 ≥840dp 且高 ≥600dp：880dp 限宽居中双列、右列表单垂直安全居中，
//   日期 sheet 升级为 iPad 式居中 form sheet
// 重排不改内容顺序（§16 Familiarity）：标题永远先于预测环，CTA 永远是最后一步。
// ============================================================================

private const val DEFAULT_CYCLE = 28
private const val DEFAULT_PERIOD = 5

@Composable
fun InitialSetupScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InitialSetupViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.resetState() }
    val setupData by viewModel.setupData.collectAsStateWithLifecycle()
    val onCompleteEvent by viewModel.onComplete.collectAsStateWithLifecycle()
    LaunchedEffect(onCompleteEvent) {
        if (onCompleteEvent) onComplete()
    }

    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var showSheet by rememberSaveable { mutableStateOf(false) }

    // 滑杆显示值：触碰才写 VM（autoCalculateCycle 语义不变）
    var cycleDisplay by remember { mutableIntStateOf(setupData.cycleLength ?: DEFAULT_CYCLE) }
    var periodDisplay by remember { mutableIntStateOf(setupData.periodLength ?: DEFAULT_PERIOD) }
    val (cyclePopScale, popCycle) = rememberPopScale()
    val (periodPopScale, popPeriod) = rememberPopScale()
    val (datePopScale, popDate) = rememberPopScale()

    val scrollState = rememberScrollState()
    val band = rememberIosRubberBand(scrollState)
    // 本页的玻璃采样源 = 内容层（页面底色 + 光斑 + 表单）。源必须与玻璃件**同级**：
    // Haze 2 的 Behind 选择会排除「玻璃件的祖先源」，而 NavHost 下发的整页源
    // （见 PeriodVibeNavHost 的 LocalPageHazeState）正是页内玻璃件的祖先——本页此前
    // 取不到任何材质，浮动跳过因此渲染成一枚实底片（读不出玻璃）。
    // 浮动跳过与源同级、浮在内容层之上：表单从它下方滚过时被糊开，正是玻璃的读法；
    // 文档流里的「完成」（Filled 档、85% 实底）仍在源内部，走材质自身的降级档——
    // 与首页空态 CTA 同档，实底按钮上看不出差别。
    val pageHaze = rememberHazeState()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // 机位度量（design-preview/setup-adaptive-preview.html 三机位方案）：
        // 设置页是进入主导航前的全屏流程，宽屏无顶栏，内容区宽 = 窗口宽扣横向挖孔 inset
        val insetsDensity = LocalDensity.current
        val insetsLayoutDir = LocalLayoutDirection.current
        val hInsetLeft = WindowInsets.safeDrawing.getLeft(insetsDensity, insetsLayoutDir)
        val hInsetRight = WindowInsets.safeDrawing.getRight(insetsDensity, insetsLayoutDir)
        val hStart = with(insetsDensity) { hInsetLeft.toDp() }
        val hEnd = with(insetsDensity) { hInsetRight.toDp() }
        val metrics = SetupMetrics.forSize(
            width = maxWidth - hStart - hEnd,
            height = maxHeight
        )
        val insets = WindowInsets.safeDrawing.asPaddingValues()
        val insetsTop = insets.calculateTopPadding()
        val insetsBottom = insets.calculateBottomPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalPageHazeState provides pageHaze) {
                // 背景层（采样源，zIndex = -1）：底色 + 光斑。单独成层是为了让**页内**的玻璃件
                // （文档流里的「完成」）也有背后内容可采——Haze 2 的 Behind 选择取不到"玻璃件
                // 自己的祖先源"，页内件只能取比内容层更靠后登记的层。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(pageHaze, zIndex = -1f)
                        .background(cs.surface)
                ) {
                    SetupGlow()
                }
                // 内容层（采样源，zIndex = 0）：滚动的表单。浮动跳过在它之上，采它取形
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(pageHaze)
                ) {
                    if (metrics.isWide) {
                        SetupWideContent(
                            metrics = metrics,
                            hStart = hStart,
                            hEnd = hEnd,
                            insetsTop = insetsTop,
                            insetsBottom = insetsBottom,
                            scrollState = scrollState,
                            band = band,
                            lastPeriodStart = setupData.lastPeriodStartDate,
                            selectedText = setupData.lastPeriodStartDate?.let {
                                formatSetupDate(it, LocalConfiguration.current.locales[0])
                            },
                            datePopScale = datePopScale,
                            onDateClick = { showSheet = true },
                            cycleDisplay = cycleDisplay,
                            periodDisplay = periodDisplay,
                            cyclePopScale = cyclePopScale,
                            periodPopScale = periodPopScale,
                            onCycleChange = { v ->
                                cycleDisplay = v
                                viewModel.updateCycleLength(v)
                                popCycle(2.4f)
                            },
                            onPeriodChange = { v ->
                                periodDisplay = v
                                viewModel.updatePeriodLength(v)
                                popPeriod(2.4f)
                            },
                            onDetent = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                            onCompleteClick = viewModel::onComplete
                        )
                    } else {
                        SetupPortraitContent(
                            metrics = metrics,
                            hStart = hStart,
                            hEnd = hEnd,
                            insetsTop = insetsTop,
                            insetsBottom = insetsBottom,
                            scrollState = scrollState,
                            band = band,
                            lastPeriodStart = setupData.lastPeriodStartDate,
                            selectedText = setupData.lastPeriodStartDate?.let {
                                formatSetupDate(it, LocalConfiguration.current.locales[0])
                            },
                            datePopScale = datePopScale,
                            onDateClick = { showSheet = true },
                            cycleDisplay = cycleDisplay,
                            periodDisplay = periodDisplay,
                            cyclePopScale = cyclePopScale,
                            periodPopScale = periodPopScale,
                            onCycleChange = { v ->
                                cycleDisplay = v
                                viewModel.updateCycleLength(v)
                                popCycle(2.4f)
                            },
                            onPeriodChange = { v ->
                                periodDisplay = v
                                viewModel.updatePeriodLength(v)
                                popPeriod(2.4f)
                            },
                            onDetent = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
                            onCompleteClick = viewModel::onComplete
                        )
                    }
                }

                // 浮动导航层：跳过——导航层玻璃件（Plain / Accent 档，与引导页 / 各页返回钮
                // 同一物件）。浮在内容层之上、自己不属于任何滚动体：内容在它下方滚过，
                // 玻璃把背后卡片糊开（不会出现内容压住按钮的读法），横向让开挖孔 inset
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = insetsTop)
                        .padding(end = hEnd + 14.dp)
                        .height(metrics.topBarHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassTextButton(
                        text = stringResource(R.string.setup_skip),
                        onClick = { viewModel.skip() },
                        variant = GlassButtonVariant.Plain,
                        tone = GlassButtonTone.Accent,
                        // 与引导页 Skip / 日期 sheet 的 Clear 同档：44dp 文字胶囊 + Large 内边距 + 16sp
                        size = GlassButtonSize.Large,
                        height = NavGlassActionSize,
                        fontSize = 16.sp
                    )
                }
            }
        }

        // 日期 sheet 与页面同级：面板是不透明容器色（不透背后），
        // 平板 form sheet 形态是独立窗口，两者都不需要页面采样源
        SetupDateSheet(
            visible = showSheet,
            selected = setupData.lastPeriodStartDate,
            metrics = metrics,
            onSelect = { date ->
                viewModel.updateLastPeriodStartDate(date)
                popDate(3.6f)
                scope.launch {
                    delay(160)   // 选中短驻留，让选择被看见再收起
                    showSheet = false
                }
            },
            onClear = { viewModel.clearLastPeriodStartDate() },
            onDismiss = { showSheet = false }
        )
    }
}

/* ---------------- 竖屏：单列瀑布流，CTA 收在文档流末尾 ---------------- */
@Composable
private fun SetupPortraitContent(
    metrics: SetupMetrics,
    hStart: androidx.compose.ui.unit.Dp,
    hEnd: androidx.compose.ui.unit.Dp,
    insetsTop: androidx.compose.ui.unit.Dp,
    insetsBottom: androidx.compose.ui.unit.Dp,
    scrollState: androidx.compose.foundation.ScrollState,
    band: IosRubberBandState,
    lastPeriodStart: java.time.LocalDate?,
    selectedText: String?,
    datePopScale: Float,
    onDateClick: () -> Unit,
    cycleDisplay: Int,
    periodDisplay: Int,
    cyclePopScale: Float,
    periodPopScale: Float,
    onCycleChange: (Int) -> Unit,
    onPeriodChange: (Int) -> Unit,
    onDetent: () -> Unit,
    onCompleteClick: () -> Unit
) {
    // 滚动内容：大标题 → 预测环 → 日期组 → 滑杆组 → 弱提示 → 完成
    Column(
        modifier = Modifier
            .fillMaxSize()
            // 状态栏带不进内容：本页顶栏没有材质带可托底，文字从时钟底下滚过会读成脏
            // （浮动的跳过是独立玻璃片，正文从它下方穿过）
            .padding(top = insetsTop)
            .iosRubberBandSource(band)
            .verticalScroll(scrollState)
            .padding(start = hStart + 20.dp, end = hEnd + 20.dp)
            // 顶部让开浮动跳过栏：静止时第一行落在玻璃片下方（滚动时才从片下穿过）
            .padding(top = metrics.topBarHeight + 4.dp)
            // 底部：系统手势 inset + 一档呼吸位。CTA 已在文档流末尾，不再为浮动层预留高度
            .padding(bottom = insetsBottom + 22.dp)
    ) {
        SetupLeftColumnBlocks(
            metrics = metrics,
            lastPeriodStart = lastPeriodStart,
            cycleDisplay = cycleDisplay,
            periodDisplay = periodDisplay
        )
        Spacer(modifier = Modifier.height(metrics.groupSpacing))
        SetupRightColumnBlocks(
            metrics = metrics,
            selectedText = selectedText,
            datePopScale = datePopScale,
            onDateClick = onDateClick,
            cycleDisplay = cycleDisplay,
            periodDisplay = periodDisplay,
            cyclePopScale = cyclePopScale,
            periodPopScale = periodPopScale,
            onCycleChange = onCycleChange,
            onPeriodChange = onPeriodChange,
            onDetent = onDetent
        )
        Spacer(modifier = Modifier.height(metrics.ctaTopGap))
        SetupCta(metrics = metrics, onClick = onCompleteClick)
    }
}

/* ---------------- 宽屏：双列分工（左列常驻 / 右列表单 + CTA 收尾） ---------------- */
@Composable
private fun SetupWideContent(
    metrics: SetupMetrics,
    hStart: androidx.compose.ui.unit.Dp,
    hEnd: androidx.compose.ui.unit.Dp,
    insetsTop: androidx.compose.ui.unit.Dp,
    insetsBottom: androidx.compose.ui.unit.Dp,
    scrollState: androidx.compose.foundation.ScrollState,
    band: IosRubberBandState,
    lastPeriodStart: java.time.LocalDate?,
    selectedText: String?,
    datePopScale: Float,
    onDateClick: () -> Unit,
    cycleDisplay: Int,
    periodDisplay: Int,
    cyclePopScale: Float,
    periodPopScale: Float,
    onCycleChange: (Int) -> Unit,
    onPeriodChange: (Int) -> Unit,
    onDetent: () -> Unit,
    onCompleteClick: () -> Unit
) {
    // 平板限宽 880 居中：外层 Box 居中承载被 widthIn 封顶的 Row（§16 留白即层级）。
    // 顶部让开浮动跳过栏（状态栏 + 栏高）：宽屏两列都不从栏下穿过（矮高度档一屏放尽，
    // 内容与栏同屏时压栏会读成"按钮被盖住"）
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = insetsTop + metrics.topBarHeight),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = hStart + metrics.screenHPadding, end = hEnd + metrics.screenHPadding)
                .widthIn(max = metrics.contentMaxWidth),
            horizontalArrangement = Arrangement.spacedBy(metrics.columnGap)
        ) {
            // 左列：大标题 + 实时预测环常驻，垂直居中（反馈主角不随表单滚动）
            Column(
                modifier = Modifier.width(metrics.sideColumnWidth),
                verticalArrangement = Arrangement.Center
            ) {
                SetupLeftColumnBlocks(
                    metrics = metrics,
                    lastPeriodStart = lastPeriodStart,
                    cycleDisplay = cycleDisplay,
                    periodDisplay = periodDisplay
                )
            }

            // 右列：表单 + CTA 同组，整体垂直安全居中（超高回退顶对齐可滚动）
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                var areaHeightPx by remember { mutableIntStateOf(0) }
                var formHeightPx by remember { mutableIntStateOf(0) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .onSizeChanged { areaHeightPx = it.height }
                ) {
                    Column(
                        modifier = Modifier
                            // 安全居中：表单矮于可视区时整体居中，超高回退顶对齐可滚动
                            .align(
                                if (areaHeightPx > 0 && formHeightPx in 1..areaHeightPx) {
                                    Alignment.Center
                                } else {
                                    Alignment.TopCenter
                                }
                            )
                            .iosRubberBandSource(band)
                            .verticalScroll(scrollState)
                            .onSizeChanged { formHeightPx = it.height }
                            // edge-to-edge：底部 inset 挂进滚动体之后的 padding，
                            // CTA 不会压在手势条上（竖屏同样由滚动体末尾的 padding 自消费）
                            .padding(bottom = insetsBottom)
                    ) {
                        SetupRightColumnBlocks(
                            metrics = metrics,
                            selectedText = selectedText,
                            datePopScale = datePopScale,
                            onDateClick = onDateClick,
                            cycleDisplay = cycleDisplay,
                            periodDisplay = periodDisplay,
                            cyclePopScale = cyclePopScale,
                            periodPopScale = periodPopScale,
                            onCycleChange = onCycleChange,
                            onPeriodChange = onPeriodChange,
                            onDetent = onDetent
                        )
                        Spacer(modifier = Modifier.height(metrics.ctaTopGap))
                        SetupCta(metrics = metrics, onClick = onCompleteClick)
                    }
                }
            }
        }
    }
}

/* ---------------- 表单块（两列形态共用，顺序不变 §16） ----------------
   左列块：大标题 + 预测环（竖屏单列的前半段 / 宽屏左列常驻）
   右列块：日期组 + 滑杆组 + 弱提示（竖屏单列的后半段 / 宽屏右列表单） */
@Composable
private fun SetupLeftColumnBlocks(
    metrics: SetupMetrics,
    lastPeriodStart: java.time.LocalDate?,
    cycleDisplay: Int,
    periodDisplay: Int
) {
    EnterReveal(index = 0) {
        SetupTitleBlock(metrics = metrics)
    }
    Spacer(modifier = Modifier.height(metrics.titleHeroGap))
    EnterReveal(index = 1) {
        PredictionHeroCard(
            lastPeriodStart = lastPeriodStart,
            cycleDays = cycleDisplay,
            periodDays = periodDisplay,
            metrics = metrics,
            modifier = Modifier
                .fillMaxWidth()
                .clip(metrics.heroShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
        )
    }
}

@Composable
private fun SetupRightColumnBlocks(
    metrics: SetupMetrics,
    selectedText: String?,
    datePopScale: Float,
    onDateClick: () -> Unit,
    cycleDisplay: Int,
    periodDisplay: Int,
    cyclePopScale: Float,
    periodPopScale: Float,
    onCycleChange: (Int) -> Unit,
    onPeriodChange: (Int) -> Unit,
    onDetent: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    EnterReveal(index = 2) {
        DateGroupCard(
            selectedText = selectedText,
            valueScale = datePopScale,
            metrics = metrics,
            onClick = onDateClick
        )
    }

    Spacer(modifier = Modifier.height(metrics.groupSpacing))

    EnterReveal(index = 3) {
        SliderGroupCard(
            metrics = metrics,
            cycleDisplay = cycleDisplay,
            periodDisplay = periodDisplay,
            cyclePopScale = cyclePopScale,
            periodPopScale = periodPopScale,
            onCycleChange = onCycleChange,
            onPeriodChange = onPeriodChange,
            onDetent = onDetent
        )
    }

    Spacer(modifier = Modifier.height(10.dp))

    EnterReveal(index = 4) {
        Text(
            text = stringResource(R.string.setup_optional_hint),
            fontSize = metrics.optionalHintFontSize,
            lineHeight = metrics.optionalHintLineHeight,
            color = cs.onSurface.copy(alpha = 0.40f),
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

/* ---------------- 大标题块 ---------------- */
@Composable
private fun SetupTitleBlock(metrics: SetupMetrics) {
    Column(modifier = Modifier.padding(top = 8.dp, start = 4.dp)) {
        Text(
            text = stringResource(R.string.setup_title),
            fontSize = metrics.titleFontSize,
            lineHeight = metrics.titleLineHeight,
            letterSpacing = (-0.022).em,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.setup_subtitle),
            fontSize = metrics.subFontSize,
            lineHeight = metrics.subLineHeight,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = metrics.subMaxWidth)
        )
    }
}

/* ---------------- 滑杆组卡：横屏两滑杆同行并排，其余纵向堆叠 ---------------- */
@Composable
private fun SliderGroupCard(
    metrics: SetupMetrics,
    cycleDisplay: Int,
    periodDisplay: Int,
    cyclePopScale: Float,
    periodPopScale: Float,
    onCycleChange: (Int) -> Unit,
    onPeriodChange: (Int) -> Unit,
    onDetent: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val cycleCell = @Composable { cellModifier: Modifier ->
        SliderCell(
            label = stringResource(R.string.setup_cycle_length_label),
            display = cycleDisplay,
            popScale = cyclePopScale,
            range = 21..35,
            metrics = metrics,
            onValueChange = onCycleChange,
            onDetent = onDetent,
            modifier = cellModifier
        )
    }
    val periodCell = @Composable { cellModifier: Modifier ->
        SliderCell(
            label = stringResource(R.string.setup_period_length_label),
            display = periodDisplay,
            popScale = periodPopScale,
            range = 3..7,
            metrics = metrics,
            onValueChange = onPeriodChange,
            onDetent = onDetent,
            modifier = cellModifier
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(metrics.groupShape)
            .background(cs.surfaceContainerLow)
            .padding(vertical = metrics.groupContentVPad)
    ) {
        if (metrics.slidersSideBySide) {
            // 矮高度：同一行并排（各占一半 + 竖分隔线），省一整组纵向高度
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                cycleCell(Modifier.weight(1f))
                Box(
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(cs.onSurface.copy(alpha = 0.12f))
                )
                periodCell(Modifier.weight(1f))
            }
        } else {
            cycleCell(Modifier.fillMaxWidth())
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(cs.onSurface.copy(alpha = 0.12f))
            )
            periodCell(Modifier.fillMaxWidth())
        }
    }
}

/* ---------------- 日期分组卡：瓷贴图标 + 值 + 披露箭头 ---------------- */
@Composable
private fun DateGroupCard(
    selectedText: String?,
    valueScale: Float,
    metrics: SetupMetrics,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interactionSource)
    val rowScale = rememberPressScale(interactionSource, 0.985f, true, spring(dampingRatio = 1f, stiffness = 700f))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(metrics.groupShape)
            .background(cs.surfaceContainerLow)
            .padding(vertical = metrics.groupContentVPad)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = rowScale
                    scaleY = rowScale
                }
                .background(if (pressed) cs.surfaceContainerHigh else Color.Transparent)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(
                    horizontal = metrics.dateRowHPadding,
                    vertical = metrics.dateRowVPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(metrics.dateIconSize)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(listOf(cs.inversePrimary, cs.primary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(metrics.dateIconInnerSize)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.setup_last_period_label),
                    fontSize = metrics.dateLabelFontSize,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurface.copy(alpha = 0.62f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = selectedText ?: stringResource(R.string.setup_date_placeholder),
                    fontSize = metrics.dateValueFontSize,
                    lineHeight = metrics.dateValueLineHeight,
                    fontWeight = if (selectedText != null) FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = (-0.01).em,
                    color = if (selectedText != null) cs.onSurface else cs.onSurface.copy(alpha = 0.40f),
                    modifier = Modifier.graphicsLayer {
                        scaleX = valueScale
                        scaleY = valueScale
                    }
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = cs.onSurface.copy(alpha = 0.40f),
                modifier = Modifier.size(16.dp)
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = metrics.dateDividerStart)
                .height(1.dp)
                .background(cs.onSurface.copy(alpha = 0.12f))
        )
        Text(
            text = stringResource(R.string.setup_no_date_hint),
            fontSize = metrics.dateHintFontSize,
            lineHeight = metrics.dateHintLineHeight,
            color = cs.onSurface.copy(alpha = 0.40f),
            modifier = Modifier.padding(
                start = metrics.dateRowHPadding,
                end = metrics.dateRowHPadding,
                top = metrics.dateHintTopPadding,
                bottom = metrics.dateHintBottomPadding
            )
        )
    }
}

/* ---------------- 滑杆单元：标签 + 弹跳数值 + detent 滑杆 ---------------- */
@Composable
private fun SliderCell(
    label: String,
    display: Int,
    popScale: Float,
    range: IntRange,
    metrics: SetupMetrics,
    onValueChange: (Int) -> Unit,
    onDetent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .padding(horizontal = metrics.sliderCellHPadding)
            .padding(
                top = metrics.sliderCellTopPadding,
                bottom = metrics.sliderCellBottomPadding
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = label,
                fontSize = metrics.sliderLabelFontSize,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface.copy(alpha = 0.62f),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = display.toString(),
                fontSize = metrics.sliderValueFontSize,
                lineHeight = metrics.sliderValueLineHeight,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.015).em,
                color = cs.onSurface,
                modifier = Modifier.graphicsLayer {
                    scaleX = popScale
                    scaleY = popScale
                }
            )
            Text(
                text = stringResource(R.string.setup_unit_days),
                fontSize = metrics.sliderLabelFontSize,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface.copy(alpha = 0.62f),
                modifier = Modifier.padding(start = 2.dp, bottom = 1.dp)
            )
        }
        DetentSlider(
            value = display,
            valueRange = range,
            onValueChange = onValueChange,
            onDetent = onDetent,
            metrics = metrics
        )
    }
}

/* ---------------- 浮动 CTA：按压即时缩放 + 品牌色投影 ---------------- */
@Composable
private fun SetupCta(metrics: SetupMetrics, onClick: () -> Unit) {
    val pink = MaterialTheme.colorScheme.primary
    val ctaShape = RoundedCornerShape(28.dp)
    // CTA = 通用玻璃按钮的 Filled 主色档（+ 主色光晕）
    GlassButton(
        onClick = onClick,
        variant = GlassButtonVariant.Filled,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = ctaShape,
                ambientColor = pink.copy(alpha = 0.35f),
                spotColor = pink.copy(alpha = 0.35f)
            ),
        shape = ctaShape,
        height = metrics.ctaHeight,
        wash = pink.copy(alpha = FilledGlassWashAlpha),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = stringResource(R.string.setup_done),
            color = Color.White,
            fontSize = metrics.ctaFontSize,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.01).em
        )
    }
}

/* ---------------- 入场：交错弹簧浮现（与预览稿 enter 同源） ---------------- */
@Composable
private fun EnterReveal(index: Int, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 85L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 170f),
            initialVelocity = 0.4f
        )
    }
    // 逐帧值统一在 graphicsLayer 块内读取（draw 阶段），入场期间不重组 Box 内容
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value.coerceIn(0f, 1f)
            translationY = with(density) { ((1f - progress.value.coerceIn(0f, 1.15f)) * 22).dp.toPx() }
        }
    ) { content() }
}

/* ---------------- 氛围光斑（与引导页首屏同色） ---------------- */
@Composable
private fun SetupGlow() {
    val cs = MaterialTheme.colorScheme
    val dark = isDarkTheme()
    val a = cs.primary.copy(alpha = if (dark) 0.26f else 0.16f)
    val b = cs.inversePrimary.copy(alpha = if (dark) 0.14f else 0.24f)
    val density = LocalDensity.current
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(460.dp)
                .offset(x = 130.dp, y = (-120).dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(a, a.copy(alpha = 0f)),
                        radius = with(density) { 230.dp.toPx() }
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(480.dp)
                .offset(x = (-150).dp, y = 140.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(b, b.copy(alpha = 0f)),
                        radius = with(density) { 240.dp.toPx() }
                    ),
                    shape = CircleShape
                )
        )
    }
}
