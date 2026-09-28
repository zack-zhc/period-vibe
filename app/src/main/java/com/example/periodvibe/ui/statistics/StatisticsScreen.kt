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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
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
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.ui.components.FrostedTopBar
import com.example.periodvibe.ui.components.NavBarRoundButton
import com.example.periodvibe.ui.components.IosRubberBandState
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

// 卡片统一圆角：预览 .card 22dp / .stat-tile 20dp / .segmented 14dp
private val StatCardShape = RoundedCornerShape(22.dp)
private val StatTileShape = RoundedCornerShape(20.dp)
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
        Box(
            // edge-to-edge：底部 inset 交给滚动体 padding；横向挖孔在滚动体外消费
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) {
            when (val state = uiState) {
                is StatisticsUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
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
                            rubberBand = rubberBand,
                            scrollState = scrollState,
                            topInset = topInset,
                            // edge-to-edge：底部 inset 进滚动体 padding，内容可滑到屏幕底边
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        StatisticsEmptyState(
                            onNavigateHomeToRecord = onNavigateHomeToRecord,
                            scrollState = scrollState,
                            band = rubberBand,
                            contentTopInset = topInset,
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // 顶栏（共享组件）：不透明纯色材质 + 返回圆钮 + 滚动渐显居中标题
            FrostedTopBar(
                scrollState = scrollState,
                topInset = topInset,
                rubberBand = rubberBand,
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
    topInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .iosRubberBandSource(rubberBand)
            .verticalScroll(scrollState)
            .widthIn(max = 720.dp)
            .padding(horizontal = 20.dp)
            // 顶部让出状态栏 + 悬浮导航（46dp）+ 8dp 呼吸；底部 inset 进滚动体
            .padding(top = topInset + 54.dp, bottom = contentBottomInset + 34.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // iOS 大标题：随滚动收缩、淡出（预览 .large-title-wrap）
        LargeTitle(scrollState = scrollState, rubberBand = rubberBand)

        // 1. 规律性 hero 卡：主色轻染洗色 + 评分 + 5 分圆点
        RegularityHeroCard(state = state)

        // 2. 2×2 指标瓷砖（与历史页同款）
        StatsGrid(state = state, isDark = isDark)

        // 3. 范围切换（点数不足 6 个时无切换意义，隐藏）：作用于趋势图与症状/情绪统计
        if (state.trendPoints.size > MIN_POINTS_FOR_RANGE_SWITCH) {
            RangeSegmentedControl(
                range = range,
                onRangeChange = { range = it },
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            )
        }

        // 4. 趋势折线图（擦洗交互）+ 读数 + 图例
        if (visiblePoints.isNotEmpty()) {
            TrendCard(points = visiblePoints, averageCycleLength = state.statistics.averageCycleLength)
        } else {
            // 只有 1 个周期：无趋势可显，引导文案
            Surface(
                shape = StatCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.stat_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
                )
            }
        }

        // 5. 症状统计 + 情绪分布（与趋势图共用同一区间：取第 N 新周期起始日为下限）
        SymptomStatsCard(records = visibleRecords)
        MoodStatsCard(records = visibleRecords, isDark = isDark)
    }
}

// iOS 大标题 + 副标题：视差上移 + 收缩 + 淡出，由滚动量逐帧驱动（§1/§7，预览 chromeTick）
@Composable
private fun LargeTitle(scrollState: ScrollState, rubberBand: IosRubberBandState) {
    val density = LocalDensity.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 18.dp, bottom = 6.dp)
            .graphicsLayer {
                val y = scrollState.value.toFloat()
                val px64 = with(density) { 64.dp.toPx() }
                val px20 = with(density) { 20.dp.toPx() }
                val px52 = with(density) { 52.dp.toPx() }
                val t = (y / px64).coerceIn(0f, 1f)
                translationY = y * 0.35f - y * t * 0.55f
                scaleX = 1f - t * 0.22f
                scaleY = 1f - t * 0.22f
                alpha = 1f - ((y - px20) / px52).coerceIn(0f, 1f)
            }
    ) {
        Text(
            text = stringResource(R.string.stat_title),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 34.sp,
                lineHeight = 37.sp,
                letterSpacing = (-0.75).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.stat_large_sub),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 14.sp,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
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
private fun RegularityHeroCard(state: StatisticsUiState.Success) {
    val primary = MaterialTheme.colorScheme.primary
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sufficient = state.validCycleCount >= MIN_POINTS_FOR_REGULARITY

    Surface(
        shape = StatCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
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
                .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 20.dp)
        ) {
            StatCardLabel(text = stringResource(R.string.stat_regularity_title))
            if (sufficient) {
                Text(
                    text = stringResource(state.statistics.regularityScore.displayNameRes()),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        letterSpacing = (-0.6).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
                // 平均 ± 标准差 作为"通常范围"
                val avg = state.avgCycleLength
                    ?: state.statistics.averageCycleLength.roundToInt()
                val std = state.statistics.cycleLengthStandardDeviation
                Text(
                    text = stringResource(
                        R.string.stat_regularity_meta,
                        avg,
                        (avg - std).roundToInt().coerceAtLeast(1),
                        (avg + std).roundToInt()
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                RegularityDots(filled = REGULARITY_DOTS[state.statistics.regularityScore] ?: 3)
            } else {
                // 数据不足态：主文案降级为次级色，弱化"评分"存在感
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        letterSpacing = (-0.6).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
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
private fun RegularityDots(filled: Int) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = Modifier.padding(top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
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
                    .size(10.dp)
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
private fun StatsGrid(state: StatisticsUiState.Success, isDark: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val shortColor = if (isDark) SysOrangeDark else SysOrangeLight
    val longColor = if (isDark) SysIndigoDark else SysIndigoLight
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val unitDays = stringResource(R.string.history_unit_days)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StatTile(
                label = stringResource(R.string.history_total_cycles),
                chipColor = primary,
                value = "${state.totalCycles}",
                valueColor = primary,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = stringResource(R.string.history_avg_cycle),
                chipColor = shortColor,
                value = state.avgCycleLength?.toString() ?: "--",
                unit = unitDays,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StatTile(
                label = stringResource(R.string.history_avg_period),
                chipColor = longColor,
                value = state.avgPeriodLength?.toString() ?: "--",
                unit = unitDays,
                modifier = Modifier.weight(1f)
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
                valueSize = 22.sp,
                modifier = Modifier.weight(1f)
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
    valueSize: androidx.compose.ui.unit.TextUnit = 27.sp
) {
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    Surface(
        shape = StatTileShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = faint
                )
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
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
                            fontSize = 13.sp,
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
            .padding(horizontal = 8.dp)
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
                    .height(34.dp)
                    .shadow(2.dp, SegmentedPillShape)
                    .clip(SegmentedPillShape)
                    .background(if (isDark) SegPillDark else SegPillLight)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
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
                                fontSize = 13.5.sp,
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
    averageCycleLength: Double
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
        shape = StatCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp)
        ) {
            StatCardLabel(text = stringResource(R.string.stat_trend_title))

            // 选中点读数：日期（正文色） · 天数（主色），20sp Bold 负字距
            Row(modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    text = displayPoint.startDate.format(dateFormatter),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 20.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = " · ",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.stat_selected_days, displayPoint.cycleLength),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 20.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.stat_trend_hint),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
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
                modifier = Modifier.padding(top = 10.dp)
            )

            // 图例：正常 / 偏短 / 偏长 / 平均虚线
            FlowRow(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val normal = MaterialTheme.colorScheme.primary
                val short = if (isDark) SysOrangeDark else SysOrangeLight
                val long = if (isDark) SysIndigoDark else SysIndigoLight
                LegendDot(color = normal, label = stringResource(R.string.stat_legend_normal))
                LegendDot(color = short, label = stringResource(R.string.stat_legend_short))
                LegendDot(color = long, label = stringResource(R.string.stat_legend_long))
                LegendDash(label = stringResource(R.string.stat_legend_average))
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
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
                fontSize = 11.5.sp,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendDash(label: String) {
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
                fontSize = 11.5.sp,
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
            .onSizeChanged { viewportHeight = with(density) { it.height.toDp() } }
            // 与有数据页同一套：接橡皮筋，内容不足一屏时仍可拖拽过滚回弹
            .iosRubberBandSource(band)
            .verticalScroll(scrollState)
            // edge-to-edge：顶部预留顶栏高度（状态栏 + 46dp），卡片不钻到顶栏下；
            // 底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
            .padding(
                start = 20.dp,
                end = 20.dp,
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
            shape = StatCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .alpha(cardRise)
                .offset(y = 18.dp * (1f - cardRise))
        ) {
            Column(
                modifier = Modifier.padding(start = 32.dp, end = 32.dp, top = 40.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // tint-soft 圆底 + 主色三柱图标（iOS 色彩语言：色彩承载在实底上）；圆底轻过冲落位
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer { scaleX = iconPop; scaleY = iconPop }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        EmptyStatBars(
                            progress = barProgress.map { it.value },
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.stat_empty_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        letterSpacing = (-0.44).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .alpha(titleRise)
                        .offset(y = 16.dp * (1f - titleRise))
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.stat_empty_message),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .alpha(messageRise)
                        .offset(y = 16.dp * (1f - messageRise))
                )
                Spacer(modifier = Modifier.height(26.dp))
                // CTA：260×54 主色胶囊 + 粉色光晕（与历史页空态 CTA 同款，预览 .empty-cta）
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
                        .width(260.dp)
                        .graphicsLayer { scaleX = ctaScale; scaleY = ctaScale }
                        .shadow(
                            elevation = 6.dp,
                            shape = PillShape,
                            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                            spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                            clip = false
                        )
                        .height(54.dp)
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
                            fontSize = 15.5.sp,
                            letterSpacing = (-0.15).sp
                        ),
                        fontWeight = FontWeight.Bold
                    )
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
