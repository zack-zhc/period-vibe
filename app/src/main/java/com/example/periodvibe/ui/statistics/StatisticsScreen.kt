package com.example.periodvibe.ui.statistics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.ui.components.FrostedTopBar
import com.example.periodvibe.ui.components.NavBarRoundButton
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.LocalRailVisible
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.SegPillDark
import com.example.periodvibe.ui.theme.SegPillLight
import com.example.periodvibe.ui.theme.SegTrackDark
import com.example.periodvibe.ui.theme.SegTrackLight
import com.example.periodvibe.ui.theme.SysIndigoDark
import com.example.periodvibe.ui.theme.SysIndigoLight
import com.example.periodvibe.ui.theme.SysOrangeDark
import com.example.periodvibe.ui.theme.SysOrangeLight
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// ============================================================================
// 分析页（Apple 风格重设计，design-preview/statistics-apple-preview.html）：
// 悬浮材质导航 + iOS 大标题收缩、规律性 hero 卡（主色洗色渐变 + 错峰弹出圆点）、
// 2×2 指标瓷砖、弹簧滑块分段控件、可擦洗趋势图、弹簧数据条症状/情绪卡。
// ============================================================================

// 卡片圆角随 StatisticsMetrics 机位变化（预览 .card 22 / .stat-tile 20 / .segmented 14）
private val SegmentedShape = RoundedCornerShape(14.dp)
private val SegmentedPillShape = RoundedCornerShape(11.dp)

// 数据点最小间距与图表范围默认档位
private const val DEFAULT_RANGE_COUNT = 12
private const val MIN_POINTS_FOR_REGULARITY = 3
private const val MIN_POINTS_FOR_RANGE_SWITCH = 6

// 规律性评分（五级）映射到 1-5 的实心圆点数
private val REGULARITY_DOTS = mapOf(
    CycleStatistics.RegularityScore.VERY_REGULAR to 5,
    CycleStatistics.RegularityScore.REGULAR to 4,
    CycleStatistics.RegularityScore.SOMEWHAT_REGULAR to 3,
    CycleStatistics.RegularityScore.IRREGULAR to 2,
    CycleStatistics.RegularityScore.VERY_IRREGULAR to 1
)

/** 趋势图显示范围 */
enum class TrendRange(val count: Int?) {
    LAST_6(6),
    LAST_12(12),
    ALL(null)
}

@Composable
fun StatisticsScreen(
    onNavigateBack: () -> Unit,
    onNavigateHomeToRecord: () -> Unit = {},
    darkTheme: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.statisticsData.collectAsStateWithLifecycle()
    // 滚动偏移同时驱动大标题收缩与导航材质渐显（预览 chromeTick）
    val scrollState = rememberScrollState()
    // iOS 橡皮筋过滚（共享组件）
    val rubberBand = rememberIosRubberBand(scrollState)

    Scaffold(modifier = modifier) { paddingValues ->
        // 顶部 inset 不再在外层裁掉：材质层与模糊带上延覆盖状态栏区，
        // 屏幕顶部与导航行成为同一条连续材质（消除两段底色之间的接缝）
        val topInset = paddingValues.calculateTopPadding()
        BoxWithConstraints(
            // edge-to-edge：底部 inset 交给滚动体 padding；横向挖孔不在这里消费——
            // 顶栏材质层得以通栏贴齐屏边（与历史页/日历页同款 inset 归属规则），
            // 改由各内容分支（双列 Box / 竖屏滚动列 / 空态 / 加载）自行消费
            modifier = Modifier.fillMaxSize()
        ) {
            // 机位度量（design-preview/statistics-adaptive-preview.html 三机位方案）：
            // 导航 Rail 常驻后统计页宽屏也在内容区（Rail 之外），起始侧挖孔已被 Rail
            // 覆盖、不再计入内容宽，仅扣 Rail 对侧横向 inset；≥600dp 双列分工
            // （左列摘要常驻 / 右列明细独立滚动），平板 924 限宽居中
            val insetsDensity = LocalDensity.current
            val insetsLayoutDir = LocalLayoutDirection.current
            val railVisible = LocalRailVisible.current
            // Rail 在起始侧：LTR = 左，RTL = 右
            val hInsetStart = if (railVisible) 0 else if (insetsLayoutDir == LayoutDirection.Ltr) {
                WindowInsets.safeDrawing.getLeft(insetsDensity, insetsLayoutDir)
            } else {
                WindowInsets.safeDrawing.getRight(insetsDensity, insetsLayoutDir)
            }
            val hInsetEnd = if (insetsLayoutDir == LayoutDirection.Ltr) {
                WindowInsets.safeDrawing.getRight(insetsDensity, insetsLayoutDir)
            } else {
                WindowInsets.safeDrawing.getLeft(insetsDensity, insetsLayoutDir)
            }
            val metrics = StatisticsMetrics.forSize(
                width = maxWidth - with(insetsDensity) { (hInsetStart + hInsetEnd).toDp() },
                height = maxHeight,
                // 矮高度分档按扣除顶栏 inset 后的可用高判定：挖孔深浅不同的真实机型
                // 会落到各自放得下的档位（设计稿 390dp 机位对应 chrome-free ≈360dp）
                topInset = topInset
            )
            // 宽屏右列独立滚动体；左列摘要溢出时的兜底滚动体（竖屏不使用）。
            // 顶栏材质跟随两列中较大的滚动量渐显：任一列滚动都把裁剪线藏进材质带
            val rightScroll = rememberScrollState()
            val sideScroll = rememberScrollState()
            val rightBand = rememberIosRubberBand(rightScroll)
            val drivingScroll = if (metrics.isWide) rightScroll else scrollState
            val drivingBand = if (metrics.isWide) rightBand else rubberBand
            when (val state = uiState) {
                is StatisticsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalCutoutInsets()
                            .padding(top = paddingValues.calculateTopPadding()),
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
                            rubberBand = drivingBand,
                            scrollState = drivingScroll,
                            sideScrollState = sideScroll,
                            topInset = topInset,
                            // edge-to-edge：底部 inset 进滚动体 padding，内容可滑到屏幕底边
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            metrics = metrics,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        StatisticsEmptyState(
                            onNavigateHomeToRecord = onNavigateHomeToRecord,
                            scrollState = scrollState,
                            band = rubberBand,
                            contentTopInset = topInset,
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            metrics = metrics,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // 顶栏（共享组件）：不透明纯色材质 + 返回圆钮 + 滚动渐显居中标题。
            // 宽屏材质跟随两列中较大的滚动量：左列兜底滚动时裁剪线同样藏进材质带
            FrostedTopBar(
                scrollPx = {
                    if (metrics.isWide) {
                        maxOf(rightScroll.value, sideScroll.value).toFloat()
                    } else {
                        scrollState.value.toFloat()
                    }
                },
                topInset = topInset,
                rubberBand = drivingBand,
                leading = {
                    NavBarRoundButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBackIos,
                        iconSize = 20.dp,
                        contentDescription = stringResource(R.string.stat_back),
                        onClick = onNavigateBack
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.stat_title),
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatisticsContent(
    state: StatisticsUiState.Success,
    isDark: Boolean,
    rubberBand: IosRubberBandState,
    scrollState: ScrollState = rememberScrollState(),
    sideScrollState: ScrollState = rememberScrollState(),
    topInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    modifier: Modifier = Modifier
) {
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

    if (metrics.isWide) {
        // 宽屏双列分工（预览 statistics-adaptive-preview.html 横屏/平板机位）：
        // 左列大标题 + 规律性 hero + 指标 2×2 常驻固定，右列范围分段 + 趋势 + 症状 + 情绪
        // 独立滚动——核心结论常驻可见，翻明细时摘要不跟着滚走。
        // 真实机型横屏高度连续变化（不等同设计稿 390dp）：左列度量已按超矮档压缩，
        // 仍放不下时左列自身可滚兜底。注意左列不接橡皮筋：共享橡皮筋会把整个裁剪窗
        // （含顶栏留白区）一起平移，底部过滚将把摘要推进半透明顶栏区；右列因材质
        // 渐显后不透明而天然遮住同款位移，左列没有这层遮盖，故只做普通滚动硬停
        Box(
            modifier = modifier
                .fillMaxSize()
                // 横向挖孔在内容列消费：顶栏材质通栏贴齐屏边（历史页同款）
                .horizontalCutoutInsets()
                .padding(horizontal = metrics.screenHPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .fillMaxSize()
                    .padding(top = topInset + metrics.contentTopReserve),
                horizontalArrangement = Arrangement.spacedBy(metrics.columnGap)
            ) {
                Column(
                    modifier = Modifier
                        .width(metrics.sideColumnWidth)
                        .fillMaxHeight()
                        .verticalScroll(sideScrollState)
                        .padding(bottom = contentBottomInset + 8.dp),
                    verticalArrangement = Arrangement.spacedBy(metrics.columnItemSpacing)
                ) {
                    LargeTitle(metrics = metrics)
                    RegularityHeroCard(state = state, metrics = metrics)
                    StatsGrid(state = state, isDark = isDark, metrics = metrics)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .iosRubberBandSource(rubberBand)
                        .verticalScroll(scrollState)
                        .padding(bottom = contentBottomInset + metrics.contentBottomReserve),
                    verticalArrangement = Arrangement.spacedBy(metrics.columnItemSpacing)
                ) {
                    // 范围切换（点数不足 6 个时无切换意义，隐藏）：作用于趋势图与症状/情绪统计
                    if (state.trendPoints.size > MIN_POINTS_FOR_RANGE_SWITCH) {
                        RangeSegmentedControl(
                            range = range,
                            onRangeChange = { range = it },
                            metrics = metrics,
                            modifier = Modifier.padding(
                                top = metrics.segmentedTopMargin,
                                bottom = metrics.segmentedBottomMargin
                            )
                        )
                    }
                    TrendSection(
                        visiblePoints = visiblePoints,
                        averageCycleLength = state.statistics.averageCycleLength,
                        metrics = metrics
                    )
                    SymptomStatsCard(records = visibleRecords, metrics = metrics)
                    MoodStatsCard(records = visibleRecords, isDark = isDark, metrics = metrics)
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            // 横向挖孔在滚动体消费：顶栏材质通栏贴齐屏边（历史页同款）
            .horizontalCutoutInsets()
            .iosRubberBandSource(rubberBand)
            .verticalScroll(scrollState)
            .widthIn(max = 720.dp)
            .padding(horizontal = metrics.screenHPadding)
            // 顶部让出状态栏 + 悬浮导航（46dp）+ 8dp 呼吸；底部 inset 进滚动体
            .padding(
                top = topInset + metrics.contentTopReserve,
                bottom = contentBottomInset + metrics.contentBottomReserve
            ),
        verticalArrangement = Arrangement.spacedBy(metrics.columnItemSpacing)
    ) {
        // iOS 大标题：随滚动收缩、淡出（预览 .large-title-wrap）
        LargeTitle(scrollState = scrollState, metrics = metrics)

        // 1. 规律性 hero 卡：主色轻染洗色 + 评分 + 5 分圆点
        RegularityHeroCard(state = state, metrics = metrics)

        // 2. 2×2 指标瓷砖（与历史页同款）
        StatsGrid(state = state, isDark = isDark, metrics = metrics)

        // 3. 范围切换（点数不足 6 个时无切换意义，隐藏）：作用于趋势图与症状/情绪统计
        if (state.trendPoints.size > MIN_POINTS_FOR_RANGE_SWITCH) {
            RangeSegmentedControl(
                range = range,
                onRangeChange = { range = it },
                metrics = metrics,
                modifier = Modifier.padding(top = metrics.segmentedTopMargin, bottom = metrics.segmentedBottomMargin)
            )
        }

        // 4. 趋势折线图（擦洗交互）+ 读数 + 图例
        TrendSection(
            visiblePoints = visiblePoints,
            averageCycleLength = state.statistics.averageCycleLength,
            metrics = metrics
        )

        // 5. 症状统计 + 情绪分布（与趋势图共用同一区间：取第 N 新周期起始日为下限）
        SymptomStatsCard(records = visibleRecords, metrics = metrics)
        MoodStatsCard(records = visibleRecords, isDark = isDark, metrics = metrics)
    }
}

// 趋势区：折线卡（擦洗交互）或单周期引导文案卡
@Composable
private fun TrendSection(
    visiblePoints: List<CycleTrendPoint>,
    averageCycleLength: Double,
    metrics: StatisticsMetrics
) {
    if (visiblePoints.isNotEmpty()) {
        TrendCard(points = visiblePoints, averageCycleLength = averageCycleLength, metrics = metrics)
    } else {
        // 只有 1 个周期：无趋势可显，引导文案
        Surface(
            shape = metrics.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.stat_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(
                    horizontal = metrics.cardHPadding + 4.dp,
                    vertical = 32.dp
                )
            )
        }
    }
}

// iOS 大标题 + 副标题：视差上移 + 收缩 + 淡出，由滚动量逐帧驱动（§1/§7，预览 chromeTick）。
// 宽屏左列静态常驻：调用方不传 scrollState 时不做视差（与 HistoryLargeTitle 同款拆分）
@Composable
private fun LargeTitle(
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    scrollState: ScrollState? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 4.dp,
                end = 4.dp,
                top = metrics.largeTitleTopPadding,
                bottom = metrics.largeTitleBottomPadding
            )
            .graphicsLayer {
                if (scrollState == null) return@graphicsLayer
                val y = scrollState.value.toFloat()
                val px64 = with(density) { 64.dp.toPx() }
                val px20 = with(density) { 20.dp.toPx() }
                val px52 = with(density) { 52.dp.toPx() }
                val t = (y / px64).coerceIn(0f, 1f)
                translationY = y * 0.35f - y * t * 0.55f
                scaleX = 1f - t * 0.22f
                scaleY = 1f - t * 0.22f
                alpha = 1f - ((y - px20) / px52).coerceIn(0f, 1f)
            },
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.stat_title),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = metrics.largeTitleFontSize,
                lineHeight = metrics.largeTitleFontSize * 1.09f,
                letterSpacing = (-0.75).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        // 矮高度横屏（含超矮）隐藏装饰性副标题：左列摘要在真实机型横屏高度内完整常驻
        // （§16 Simplicity：紧凑环境先让位给信息本体）；竖屏/平板保留
        if (!metrics.isCompactHeight) {
            Text(
                text = stringResource(R.string.stat_large_sub),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = metrics.largeSubFontSize,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// 卡片小标签（预览 .card-label）：12sp SemiBold 三级色 + 0.04em 正字距（§15）
@Composable
internal fun StatCardLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        modifier = modifier
    )
}

// ============================================================================
// 规律性 hero 卡（预览 .hero）：白卡 + 主色洗色渐变（72% 处淡出），
// 评分 30sp 负字距，5 分圆点错峰弹出（damping 0.55 弹簧）；
// 数据不足态：评分文案降级为次级色、隐藏圆点
// ============================================================================

@Composable
private fun RegularityHeroCard(
    state: StatisticsUiState.Success,
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sufficient = state.validCycleCount >= MIN_POINTS_FOR_REGULARITY

    Surface(
        shape = metrics.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to primary.copy(alpha = if (isDark) 0.10f else 0.07f),
                            0.72f to Color.Transparent
                        )
                    )
                )
                .padding(
                    start = metrics.heroHPadding,
                    end = metrics.heroHPadding,
                    top = metrics.heroTopPadding,
                    bottom = metrics.heroBottomPadding
                )
        ) {
            StatCardLabel(text = stringResource(R.string.stat_regularity_title))
            if (sufficient) {
                Text(
                    text = stringResource(state.statistics.regularityScore.displayNameRes()),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = metrics.heroScoreFontSize,
                        lineHeight = metrics.heroScoreFontSize * 1.13f,
                        letterSpacing = (-0.6).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
                // 平均 ± 标准差 作为"通常范围"（超矮横屏隐藏，为左列让出纵向空间）
                val avg = state.avgCycleLength
                    ?: state.statistics.averageCycleLength.roundToInt()
                val std = state.statistics.cycleLengthStandardDeviation
                if (metrics.showHeroMeta) {
                    Text(
                        text = stringResource(
                            R.string.stat_regularity_meta,
                            avg,
                            (avg - std).roundToInt().coerceAtLeast(1),
                            (avg + std).roundToInt()
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = metrics.heroMetaFontSize,
                            letterSpacing = 0.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                RegularityDots(
                    filled = REGULARITY_DOTS[state.statistics.regularityScore] ?: 3,
                    metrics = metrics
                )
            } else {
                // 数据不足态：主文案降级为次级色，弱化"评分"存在感
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = metrics.heroScoreFontSize,
                        lineHeight = metrics.heroScoreFontSize * 1.13f,
                        letterSpacing = (-0.6).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = metrics.heroMetaFontSize,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

// 5 分圆点：错峰弹出（120ms 起、每颗 +70ms，damping 0.55 弹簧带一次过冲）
@Composable
private fun RegularityDots(
    filled: Int,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = Modifier.padding(top = metrics.dotsTopPadding),
        horizontalArrangement = Arrangement.spacedBy(metrics.dotGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { index ->
            val scale = remember { Animatable(0.3f) }
            LaunchedEffect(filled) {
                kotlinx.coroutines.delay(120L + index * 70L)
                scale.snapTo(0.3f)
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 224f)
                )
            }
            Box(
                modifier = Modifier
                    .size(metrics.dotSize)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .clip(CircleShape)
                    .background(
                        if (index < filled) MaterialTheme.colorScheme.primary else track
                    )
            )
        }
    }
}

// ============================================================================
// 2×2 指标瓷砖（预览 .stats-grid/.stat-tile，与历史页同款）：白卡 20dp 圆角，
// 标签行 = 8dp 彩点 + 12sp SemiBold 浅色；数值 27sp Bold 负字距，单位 13sp 浅色
// ============================================================================

@Composable
private fun StatsGrid(
    state: StatisticsUiState.Success,
    isDark: Boolean,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    val primary = MaterialTheme.colorScheme.primary
    val shortColor = if (isDark) SysOrangeDark else SysOrangeLight
    val longColor = if (isDark) SysIndigoDark else SysIndigoLight
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val unitDays = stringResource(R.string.history_unit_days)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(metrics.statGridGap)
    ) {
        // 行内等高（IntrinsicSize.Max + fillMaxHeight）+ 跨行最小高（statTileMinHeight）：
        // 有无单位、数值字号不同的四块瓷砖视觉高度统一（问题3修复）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(metrics.statGridGap)
        ) {
            StatTile(
                label = stringResource(R.string.history_total_cycles),
                chipColor = primary,
                value = "${state.totalCycles}",
                valueColor = primary,
                metrics = metrics,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatTile(
                label = stringResource(R.string.history_avg_cycle),
                chipColor = shortColor,
                value = state.avgCycleLength?.toString() ?: "--",
                unit = unitDays,
                metrics = metrics,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(metrics.statGridGap)
        ) {
            StatTile(
                label = stringResource(R.string.history_avg_period),
                chipColor = longColor,
                value = state.avgPeriodLength?.toString() ?: "--",
                unit = unitDays,
                metrics = metrics,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatTile(
                label = stringResource(R.string.history_cycle_range),
                chipColor = faint,
                value = if (state.longestCycle != null && state.shortestCycle != null) {
                    "${state.shortestCycle} – ${state.longestCycle}"
                } else {
                    "--"
                },
                unit = unitDays,
                valueSize = metrics.statRangeFontSize,
                metrics = metrics,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    chipColor: Color,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    valueSize: androidx.compose.ui.unit.TextUnit = 27.sp,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    Surface(
        shape = metrics.statTileShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.defaultMinSize(minHeight = metrics.statTileMinHeight)
    ) {
        Column(
            modifier = Modifier.padding(
                start = metrics.statTileHPadding,
                end = metrics.statTileHPadding,
                top = metrics.statTileTopPadding,
                bottom = metrics.statTileBottomPadding
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(chipColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = metrics.statLabelFontSize,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = faint
                )
            }
            Row(
                modifier = Modifier.padding(top = metrics.statValueTopPadding),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = valueSize,
                        lineHeight = valueSize,
                        letterSpacing = (-0.55).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = metrics.statUnitFontSize,
                            letterSpacing = 0.sp
                        ),
                        fontWeight = FontWeight.Medium,
                        color = faint,
                        modifier = Modifier.padding(start = 3.dp, bottom = 1.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// iOS 分段控件（预览 .segmented）：track 底 + 实底弹簧滑块，
// 可在飞行途中重定目标并继承速度（§3/§5）；数据不足（≤6 点）时整条隐藏
// ============================================================================

@Composable
private fun RangeSegmentedControl(
    range: TrendRange,
    onRangeChange: (TrendRange) -> Unit,
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        TrendRange.LAST_6 to R.string.stat_range_last_6,
        TrendRange.LAST_12 to R.string.stat_range_last_12,
        TrendRange.ALL to R.string.stat_range_all
    )
    val selectedIndex = options.indexOfFirst { it.first == range }.coerceAtLeast(0)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val selectedColor = MaterialTheme.colorScheme.onSurface
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant

    // 弹簧滑块（以档位索引为单位）：切档时从当前位置/速度出发（可中断，§3）
    val pillPosition = remember { Animatable(selectedIndex.toFloat()) }
    LaunchedEffect(selectedIndex) {
        pillPosition.animateTo(
            targetValue = selectedIndex.toFloat(),
            // response ≈ 0.32s → stiffness = (2π/0.32)²
            animationSpec = spring(dampingRatio = 1f, stiffness = 385f),
            initialVelocity = pillPosition.velocity
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.segmentedHPadding)
            .clip(SegmentedShape)
            .background(if (isDark) SegTrackDark else SegTrackLight)
            .padding(3.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val pillWidth = maxWidth / options.size
            val density = LocalDensity.current
            val pillWidthPx = with(density) { pillWidth.toPx() }

            // 实底滑块：浅色纯白 / 深色 #48484A + 轻阴影（预览 .seg-pill）
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = pillPosition.value * pillWidthPx
                    }
                    .width(pillWidth)
                    .height(metrics.segmentedHeight)
                    .shadow(2.dp, SegmentedPillShape)
                    .clip(SegmentedPillShape)
                    .background(if (isDark) SegPillDark else SegPillLight)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(metrics.segmentedHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEachIndexed { index, (option, labelRes) ->
                    val interaction = remember { MutableInteractionSource() }
                    val pressed = rememberPressState(interaction)
                    val labelScale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = tween(100),
                        label = "segBtnScale$index"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (index == selectedIndex) selectedColor else unselectedColor,
                        animationSpec = tween(200),
                        label = "segBtnColor$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(SegmentedPillShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onRangeChange(option) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = metrics.segmentedFontSize,
                                letterSpacing = 0.14.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = labelColor,
                            modifier = Modifier.graphicsLayer {
                                scaleX = labelScale
                                scaleY = labelScale
                            }
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 趋势卡（预览 .trend-readout/.chart/.legend）：读数日期黑 · 天数主色 20sp，
// 擦洗提示 12sp，图例 = 三分类彩点 + 平均虚线
// ============================================================================

@Composable
private fun TrendCard(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    var selectedIndex by remember(points) { mutableStateOf(points.lastIndex) }
    var scrubIndex by remember(points) { mutableStateOf<Int?>(null) }
    val displayIndex = (scrubIndex ?: selectedIndex).coerceIn(0, points.lastIndex)
    val displayPoint = points[displayIndex]

    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == Locale.CHINESE.language
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(if (isChinese) "M月d日" else "MMM d", locale)
    }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Surface(
        shape = metrics.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                start = metrics.cardHPadding,
                end = metrics.cardHPadding,
                top = metrics.cardTopPadding,
                bottom = metrics.cardBottomPadding
            )
        ) {
            StatCardLabel(text = stringResource(R.string.stat_trend_title))

            // 选中点读数：日期（正文色） · 天数（主色），20sp Bold 负字距
            Row(modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    text = displayPoint.startDate.format(dateFormatter),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = metrics.trendReadoutFontSize,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = " · ",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = metrics.trendReadoutFontSize
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.stat_selected_days, displayPoint.cycleLength),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = metrics.trendReadoutFontSize,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.stat_trend_hint),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = metrics.trendHintFontSize,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.padding(top = 2.dp)
            )

            CycleTrendChart(
                points = points,
                averageCycleLength = averageCycleLength,
                chartContentDescription = stringResource(R.string.stat_chart_description),
                selectedIndex = selectedIndex,
                onSelectedIndexChange = { selectedIndex = it },
                onScrubIndexChange = { scrubIndex = it },
                chartHeight = metrics.chartHeight,
                chartPadTop = metrics.chartPadTop,
                chartPadBottom = metrics.chartPadBottom,
                modifier = Modifier.padding(top = 10.dp)
            )

            // 图例：正常 / 偏短 / 偏长 / 平均虚线
            FlowRow(
                modifier = Modifier.padding(top = metrics.legendTopPadding),
                horizontalArrangement = Arrangement.spacedBy(metrics.legendGap),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val normal = MaterialTheme.colorScheme.primary
                val short = if (isDark) SysOrangeDark else SysOrangeLight
                val long = if (isDark) SysIndigoDark else SysIndigoLight
                LegendDot(
                    color = normal,
                    label = stringResource(R.string.stat_legend_normal),
                    metrics = metrics
                )
                LegendDot(
                    color = short,
                    label = stringResource(R.string.stat_legend_short),
                    metrics = metrics
                )
                LegendDot(
                    color = long,
                    label = stringResource(R.string.stat_legend_long),
                    metrics = metrics
                )
                LegendDash(label = stringResource(R.string.stat_legend_average), metrics = metrics)
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = metrics.legendFontSize,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendDash(
    label: String,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = metrics.legendFontSize,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun StatisticsEmptyState(
    onNavigateHomeToRecord: () -> Unit,
    scrollState: ScrollState = rememberScrollState(),
    band: IosRubberBandState = rememberIosRubberBand(scrollState),
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    modifier: Modifier = Modifier
) {
    val entered = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered.value = true }

    // 入场编排（历史页空态族语的统计版翻译，预览 statistics-apple-preview）：
    // 卡片 materialize → 图标圆底轻过冲落位 → 三柱从基线依次生长 → 标题/文案/CTA 依次上浮
    val riseEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val growEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f) // back-out：生长带一点过冲
    val cardRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 60, riseEasing),
        label = "statEmptyCardRise"
    )
    val iconPop by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0.6f,
        animationSpec = tween(500, 200, growEasing),
        label = "statEmptyIconPop"
    )
    val barProgress = (0 until 3).map { index ->
        animateFloatAsState(
            targetValue = if (entered.value) 1f else 0f,
            animationSpec = tween(450, 340 + index * 110, growEasing),
            label = "statEmptyBar$index"
        )
    }
    val titleRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 640, riseEasing),
        label = "statEmptyTitleRise"
    )
    val messageRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 790, riseEasing),
        label = "statEmptyMessageRise"
    )
    val ctaRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 940, riseEasing),
        label = "statEmptyCtaRise"
    )

    // 内容不足一屏时保持垂直居中，高于一屏自然滚动（与历史页空状态同款）
    val density = LocalDensity.current
    var viewportHeight by remember { mutableStateOf(0.dp) }
    Column(
        modifier = modifier
            .fillMaxSize()
            // 横向挖孔在内容列消费：顶栏材质通栏贴齐屏边（历史页同款）
            .horizontalCutoutInsets()
            .onSizeChanged { viewportHeight = with(density) { it.height.toDp() } }
            // 与有数据页同一套：接橡皮筋，内容不足一屏时仍可拖拽过滚回弹
            .iosRubberBandSource(band)
            .verticalScroll(scrollState)
            // edge-to-edge：顶部预留顶栏高度（状态栏 + 46dp），卡片不钻到顶栏下；
            // 底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
            .padding(
                start = metrics.screenHPadding,
                end = metrics.screenHPadding,
                top = contentTopInset + 46.dp + 16.dp,
                bottom = 24.dp + contentBottomInset
            )
            .defaultMinSize(
                minHeight = (viewportHeight - contentTopInset - 46.dp - 40.dp - contentBottomInset)
                    .coerceAtLeast(0.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = metrics.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                // 宽屏横排卡抱住内容宽再整体居中（预览 width:auto）；拉满限宽会让
                // 图标+文案靠左堆、右半卡留死空间。竖屏维持通栏限宽 400 居中
                .then(if (metrics.isWide) Modifier else Modifier.fillMaxWidth())
                .widthIn(max = metrics.emptyCardMaxWidth)
                .alpha(cardRise)
                .offset(y = 18.dp * (1f - cardRise))
        ) {
            // 宽屏横排（图标左 / 文案+CTA 右，预览 statistics-adaptive 空态横排卡）；
            // 竖屏维持纵向居中卡——入场编排两形态共用
            val icon: @Composable () -> Unit = {
                // tint-soft 圆底 + 主色三柱图标（iOS 色彩语言：色彩承载在实底上）；圆底轻过冲落位
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    modifier = Modifier
                        .size(metrics.emptyIconSize)
                        .graphicsLayer { scaleX = iconPop; scaleY = iconPop }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        EmptyStatBars(
                            progress = barProgress.map { it.value },
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(metrics.emptyIconInnerSize)
                        )
                    }
                }
            }
            val info: @Composable (Alignment.Horizontal) -> Unit = { align ->
                Column(horizontalAlignment = align) {
                    Text(
                        text = stringResource(R.string.stat_empty_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = metrics.emptyTitleFontSize,
                            letterSpacing = (-0.44).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(top = metrics.emptyTitleTopPadding)
                            .alpha(titleRise)
                            .offset(y = 16.dp * (1f - titleRise))
                    )
                    Spacer(modifier = Modifier.height(metrics.emptyMsgTopPadding))
                    Text(
                        text = stringResource(R.string.stat_empty_message),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = metrics.emptyMsgFontSize,
                            lineHeight = metrics.emptyMsgFontSize * 1.5f,
                            letterSpacing = 0.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (metrics.isWide) TextAlign.Start else TextAlign.Center,
                        modifier = Modifier
                            .widthIn(max = metrics.emptyMsgMaxWidth)
                            .alpha(messageRise)
                            .offset(y = 16.dp * (1f - messageRise))
                    )
                    Spacer(modifier = Modifier.height(metrics.emptyCtaTopPadding))
                    // CTA：主色胶囊 + 粉色光晕（与历史页空态 CTA 同款，预览 .empty-cta）
                    val ctaInteraction = remember { MutableInteractionSource() }
                    val ctaPressed = rememberPressState(ctaInteraction)
                    val ctaScale by animateFloatAsState(
                        targetValue = if (ctaPressed) 0.96f else 1f,
                        animationSpec = tween(100),
                        label = "statEmptyCtaScale"
                    )
                    Button(
                        onClick = onNavigateHomeToRecord,
                        interactionSource = ctaInteraction,
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        modifier = Modifier
                            .width(metrics.emptyCtaWidth)
                            .graphicsLayer { scaleX = ctaScale; scaleY = ctaScale }
                            .shadow(
                                elevation = 6.dp,
                                shape = PillShape,
                                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                                clip = false
                            )
                            .height(metrics.emptyCtaHeight)
                            .alpha(ctaRise)
                            .offset(y = 16.dp * (1f - ctaRise))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.history_go_record),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = metrics.emptyCtaFontSize,
                                letterSpacing = (-0.15).sp
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            if (metrics.isWide) {
                Row(
                    modifier = Modifier.padding(
                        start = metrics.emptyCardHPadding,
                        end = metrics.emptyCardHPadding,
                        top = metrics.emptyCardTopPadding,
                        bottom = metrics.emptyCardBottomPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(metrics.emptyColumnGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    icon()
                    info(Alignment.Start)
                }
            } else {
                Column(
                    modifier = Modifier.padding(
                        start = metrics.emptyCardHPadding,
                        end = metrics.emptyCardHPadding,
                        top = metrics.emptyCardTopPadding,
                        bottom = metrics.emptyCardBottomPadding
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    icon()
                    info(Alignment.CenterHorizontally)
                }
            }
        }
    }
}

/**
 * 空态图标的三根柱条：从基线依次向上"生长"（历史页四弧 draw-in 的统计版翻译）。
 * 几何与预览 .empty-icon 的 svg 同构（24×24 视口：基线 y=20.4，三柱 x/高 = 5.4/6.2、10.3/10.6、15.2/8.4）；
 * 用圆头线绘制，柱底圆帽与基线圆帽底缘对齐，生长过冲时顶部自然越过原位。
 */
@Composable
private fun EmptyStatBars(
    progress: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val u = size.width / 24f
        val stroke = 1.8f * u
        drawLine(
            color = color,
            start = Offset(3.6f * u, 20.4f * u),
            end = Offset(20.4f * u, 20.4f * u),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val bars = listOf(5.4f to 6.2f, 10.3f to 10.6f, 15.2f to 8.4f)
        bars.forEachIndexed { index, (x, height) ->
            val p = progress.getOrElse(index) { 1f }.coerceAtLeast(0f)
            if (p <= 0.01f) return@forEachIndexed
            val bottomY = 19.6f * u // 柱底圆帽底缘与基线圆帽底缘（21.3u）对齐
            drawLine(
                color = color,
                start = Offset((x + 1.7f) * u, bottomY),
                end = Offset((x + 1.7f) * u, bottomY - height * u * p),
                strokeWidth = 3.4f * u,
                cap = StrokeCap.Round
            )
        }
    }
}
