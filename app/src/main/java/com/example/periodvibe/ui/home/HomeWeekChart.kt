package com.example.periodvibe.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.HOME_CHART_VISIBLE_BARS
import com.example.periodvibe.domain.model.HomeWeekBar
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.theme.heroBadgeSurface
import com.example.periodvibe.ui.theme.heroBarNeutral
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

// ============================================================================
// 首页 Hero · 「滚轮」式柱状图（M3 Expressive）
// ----------------------------------------------------------------------------
// 视口永远只露 7 根柱子：正中 = 聚焦日，左右各 3 天。左右拨动时整条日期带像转盘
// 一样滚动，松手后吸附到最近的一天；离中心越远的柱子越淡、越小，形成"滚轮"的透视感。
// 滚到正中的那天就是当前聚焦日（下方纸面换成它的当日记录/贴士）。
//
// 造型语言：
//   · 宽胶囊柱（两端全圆）站在同一条隐形基线上；
//   · 横向一条很淡的「量中」参考线（柱区 70% 高度，右端 9sp 小字）；
//   · 有经量记录的日子在柱顶内部嵌一枚花形印章（14 瓣 scalloped seal + 对勾）；
//   · 预测经期只描边不填实色，与"实红柱 + 印章"的已记录态一眼分开；
//   · 聚焦列背后浮起浅色焦点胶囊（淡入 + 展开），柱子同时轻微抬升。
// ============================================================================

private val BarWidthFraction = 0.66f
private val GuideLineFraction = 0.70f
private val BadgeHeightFraction = 0.28f
private val BadgeWidthFactor = 0.82f
private val BadgeInsetFactor = 0.12f
private val SelectionCapsuleWidthFraction = 0.86f
private val BarLabelGap = 8.dp
private val BarLabelRowHeight = 20.dp
private val TodayCaptionRowHeight = 12.dp

// 滚轮边缘的淡出/缩放幅度：正中最实最大，两侧逐渐退后
private const val EdgeFade = 0.42f
private const val EdgeScale = 0.10f
private const val CenterColumnOffset = HOME_CHART_VISIBLE_BARS / 2

/** 柱高占绘图区的比例：唯一的高度映射（经量 > 预测 > 相位提示 > 无记录） */
private fun HomeWeekBar.heightFraction(): Float = when {
    flowLevel == FlowLevel.HEAVY -> 0.88f
    flowLevel == FlowLevel.MEDIUM -> 0.70f
    flowLevel == FlowLevel.LIGHT -> 0.50f
    isPredictedPeriod -> 0.32f
    phase == CyclePhase.OVULATION || phase == CyclePhase.FERTILE -> 0.24f
    isRecorded -> 0.34f
    else -> 0.18f
}

private fun HomeWeekBar.barColor(
    menstrualAccent: Color,
    ovulationAccent: Color,
    heroContainer: Color,
    neutral: Color,
    ink: Color
): Color = when {
    flowLevel != null -> menstrualAccent
    isPredictedPeriod -> lerp(menstrualAccent, heroContainer, 0.42f)
    phase == CyclePhase.OVULATION || phase == CyclePhase.FERTILE ->
        lerp(ovulationAccent, heroContainer, 0.52f)
    isRecorded -> lerp(neutral, ink, 0.30f)
    else -> neutral
}

/**
 * 首页「滚轮」柱状图。
 *
 * @param bars 可滚动的每日事实（升序；视口只露 [HOME_CHART_VISIBLE_BARS] 根）
 * @param selectedDate 当前聚焦日（居中并带焦点胶囊）
 * @param initialCenterDate 初始居中的日期（默认今天；恢复选择时传选中日）
 * @param onCenterDayChange 居中日期实时变化（滚动跨过半格就回报，不等松手吸附）
 * @param onCenterDayClick 点击正中那一天（调用方做选中/取消选中）
 * @param onScrollInProgressChange 用户/程序触发的滚动进行状态（页面据此关掉重排版动画）
 * @param chartHeight 柱区高度（不含星期标签）
 * @param showLegend 是否在下方显示图例
 * @param showTodayCaption 矮窗可关掉「今天」小字，省一行
 */
@Composable
internal fun HomeWeekChart(
    bars: List<HomeWeekBar>,
    heroContainer: Color,
    accent: Color,
    onAccent: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 132.dp,
    showLegend: Boolean = true,
    selectedDate: LocalDate? = null,
    initialCenterDate: LocalDate? = null,
    onCenterDayChange: ((LocalDate) -> Unit)? = null,
    onCenterDayClick: ((LocalDate) -> Unit)? = null,
    onScrollInProgressChange: ((Boolean) -> Unit)? = null,
    showTodayCaption: Boolean = true
) {
    if (bars.isEmpty()) return

    val locale = LocalConfiguration.current.locales[0]
    val monthDayFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val weekdayFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEEEE", locale) }
    val shortWeekdayFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE", locale) }
    val reducedMotion = rememberReducedMotion()
    val openDayLabel = stringResource(R.string.home_week_chart_open_day)

    val menstrualAccent = phaseData(CyclePhase.MENSTRATION).accent
    val ovulationAccent = phaseData(CyclePhase.OVULATION).accent
    val neutral = heroBarNeutral()
    val badgeSurface = heroBadgeSurface()
    val guideLineColor = lerp(heroContainer, ink, 0.32f)
    val predictedBorder = lerp(menstrualAccent, heroContainer, 0.20f)
    val selectionColor = lerp(heroContainer, ink, 0.13f)
    val barShape = RoundedCornerShape(percent = 50)
    val todayIndex = bars.indexOfFirst { it.isToday }

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    // 标签行高随系统字号放大：固定高度在 2× 字号下会把星期字裁掉
    val fontScale = LocalDensity.current.fontScale.coerceIn(1f, 2f)
    val barLabelRowHeight = BarLabelRowHeight * fontScale
    val todayCaptionRowHeight = TodayCaptionRowHeight * fontScale
    val labelRowHeight = barLabelRowHeight + if (showTodayCaption) todayCaptionRowHeight else 0.dp
    val itemHeight = chartHeight + BarLabelGap + labelRowHeight

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
        ) {
            val cellWidth = maxWidth / HOME_CHART_VISIBLE_BARS
            val density = LocalDensity.current
            val cellPx = with(density) { cellWidth.toPx() }
            val maxFirstVisible = (bars.size - HOME_CHART_VISIBLE_BARS).coerceAtLeast(0)

            val initialCenterIndex = remember(bars, initialCenterDate) {
                val target = initialCenterDate
                    ?: bars.firstOrNull { it.isToday }?.date
                    ?: bars[bars.size / 2].date
                bars.indexOfFirst { it.date == target }.takeIf { it >= 0 } ?: (bars.size / 2)
            }
            val listState = rememberLazyListState(
                initialFirstVisibleItemIndex = (initialCenterIndex - CenterColumnOffset)
                    .coerceIn(0, maxFirstVisible)
            )
            val scope = rememberCoroutineScope()
            val currentOnCenterDayChange = rememberUpdatedState(onCenterDayChange)
            val currentOnScrollInProgressChange = rememberUpdatedState(onScrollInProgressChange)
            // 程序驱动的滚动（点侧边柱 / 外部聚焦日）期间先不回报：页面主语已经是目标日，
            // 别让中间路过的那几天把页头日期来回刷。
            var programmaticScroll by remember { mutableStateOf(false) }
            var reportedCenter by remember { mutableStateOf<LocalDate?>(null) }

            fun centerIndexNow(): Int = (listState.firstVisibleItemIndex + CenterColumnOffset +
                listState.firstVisibleItemScrollOffset / cellPx)
                .roundToInt()
                .coerceIn(0, bars.lastIndex)

            fun reportCenter() {
                val date = bars[centerIndexNow()].date
                if (date != reportedCenter) {
                    reportedCenter = date
                    currentOnCenterDayChange.value?.invoke(date)
                }
            }

            // 滚动过程中连续回报"离视口正中最近的那天"：跨过半格就换，不等松手吸附完成
            // （初始布局不回报，避免一进首页就切成当日记录）
            LaunchedEffect(listState, bars, cellPx) {
                var initialEmission = true
                snapshotFlow { centerIndexNow() }
                    .distinctUntilChanged()
                    .collect {
                        if (initialEmission) {
                            initialEmission = false
                            return@collect
                        }
                        if (!programmaticScroll) reportCenter()
                    }
            }

            var scrolling by remember { mutableStateOf(false) }
            LaunchedEffect(listState) {
                snapshotFlow { listState.isScrollInProgress }
                    .distinctUntilChanged()
                    .collect {
                        scrolling = it
                        currentOnScrollInProgressChange.value?.invoke(it)
                    }
            }

            // 外部聚焦日变化（点今天 / 「回到今天」/ 未来日期回今天）时，把轮盘滚到那一天；
            // 轮盘自身回报的聚焦日不再反向滚动，否则会和手指抢滚动
            LaunchedEffect(selectedDate, bars) {
                val target = selectedDate ?: return@LaunchedEffect
                if (target == reportedCenter) return@LaunchedEffect
                val targetIndex = bars.indexOfFirst { it.date == target }
                if (targetIndex < 0) return@LaunchedEffect
                val desiredFirst = (targetIndex - CenterColumnOffset).coerceIn(0, maxFirstVisible)
                val centered = listState.firstVisibleItemIndex + CenterColumnOffset == targetIndex &&
                    listState.firstVisibleItemScrollOffset == 0
                if (!centered) {
                    programmaticScroll = true
                    try {
                        listState.animateScrollToItem(desiredFirst)
                    } finally {
                        programmaticScroll = false
                        reportCenter()
                    }
                }
            }

            // 量中参考线：压在柱子下面（柱子不透明，会盖住自己那一小段）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = chartHeight * (1f - GuideLineFraction))
                    .height(1.dp)
                    .background(guideLineColor)
            )

            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                flingBehavior = rememberSnapFlingBehavior(listState),
                userScrollEnabled = onCenterDayChange != null
            ) {
                itemsIndexed(
                    items = bars,
                    key = { _, bar -> bar.date.toEpochDay() }
                ) { index, bar ->
                    val isSelected = selectedDate != null && bar.date == selectedDate
                    val description = dayDescription(
                        bar = bar,
                        weekdayFormatter = shortWeekdayFormatter,
                        monthDayFormatter = monthDayFormatter
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    // 按下缩放只传给图层：列表项本身不在 composition 里读动画值，避免每帧重组
                    val pressScale = animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 120),
                        label = "weekBarPress$index"
                    )

                    // 是否正中在点击时才读滚动位置：滚动过程中不必为每根柱子重组
                    fun centerThisDay() {
                        val centered = index == centerIndexNow()
                        if (centered) {
                            // 正中那天：点一下 = 选中 / 取消选中
                            onCenterDayClick?.invoke(bar.date)
                        } else {
                            // 侧边那天：像拨轮子一样把它转到正中，平稳后自动聚焦
                            scope.launch {
                                programmaticScroll = true
                                try {
                                    listState.animateScrollToItem(
                                        (index - CenterColumnOffset).coerceIn(0, maxFirstVisible)
                                    )
                                } finally {
                                    programmaticScroll = false
                                    reportCenter()
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(cellWidth)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClickLabel = openDayLabel
                            ) { centerThisDay() }
                            .clearAndSetSemantics {
                                contentDescription = description
                                role = Role.Button
                                selected = isSelected
                                onClick(label = openDayLabel) {
                                    centerThisDay()
                                    true
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // 滚轮透视（淡出/缩小）只在图层里读滚动位置：
                                    // 滚动时只更新图层参数，不触发每根柱子的重组
                                    val centerFloat = listState.firstVisibleItemIndex +
                                        CenterColumnOffset +
                                        listState.firstVisibleItemScrollOffset / cellPx
                                    val edge = (abs(index - centerFloat) / CenterColumnOffset)
                                        .coerceIn(0f, 1f)
                                    alpha = 1f - EdgeFade * edge
                                    val scale = 1f - EdgeScale * edge
                                    scaleX = scale
                                    scaleY = scale
                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            WheelBar(
                                bar = bar,
                                chartHeight = chartHeight,
                                cellWidth = cellWidth,
                                badgeSize = minOf(
                                    cellWidth * BarWidthFraction * BadgeWidthFactor,
                                    chartHeight * BadgeHeightFraction
                                ),
                                barShape = barShape,
                                barColor = bar.barColor(
                                    menstrualAccent = menstrualAccent,
                                    ovulationAccent = ovulationAccent,
                                    heroContainer = heroContainer,
                                    neutral = neutral,
                                    ink = ink
                                ),
                                predictedBorder = predictedBorder,
                                badgeSurface = badgeSurface,
                                selectionColor = selectionColor,
                                isSelected = isSelected,
                                revealed = revealed,
                                reducedMotion = reducedMotion,
                                animateSelection = !scrolling,
                                pressScale = pressScale,
                                index = index
                            )
                            Spacer(Modifier.height(BarLabelGap))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barLabelRowHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                if (bar.isToday) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = barLabelRowHeight, minHeight = barLabelRowHeight)
                                            .clip(CircleShape)
                                            .background(accent)
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = bar.date.format(weekdayFormatter),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.sp
                                            ),
                                            color = onAccent,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    Text(
                                        text = bar.date.format(weekdayFormatter),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            letterSpacing = 0.sp
                                        ),
                                        color = ink,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            if (showTodayCaption) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(todayCaptionRowHeight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (bar.isToday) {
                                        Text(
                                            text = stringResource(R.string.home_ring_today),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 0.sp
                                            ),
                                            color = ink,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Visible,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 参考线标签压在最上层：滚动时不会被柱子压住
            Text(
                text = stringResource(R.string.home_week_chart_guide_medium),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 0.sp
                ),
                color = ink,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = chartHeight * (1f - GuideLineFraction) - 13.dp)
                    .padding(end = 2.dp)
            )
        }

        if (showLegend) {
            WeekChartLegend(
                menstrualAccent = menstrualAccent,
                predictedColor = lerp(menstrualAccent, heroContainer, 0.42f),
                predictedBorder = predictedBorder,
                neutral = neutral,
                ink = ink,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

/** 单根柱 + 选中焦点 + 柱顶印章；横向尺寸由滚轮单元格决定 */
@Composable
private fun WheelBar(
    bar: HomeWeekBar,
    chartHeight: Dp,
    cellWidth: Dp,
    badgeSize: Dp,
    barShape: RoundedCornerShape,
    barColor: Color,
    predictedBorder: Color,
    badgeSurface: Color,
    selectionColor: Color,
    isSelected: Boolean,
    revealed: Boolean,
    reducedMotion: Boolean,
    /** 滚轮正在滚动：焦点胶囊直接跳到当前柱，不做缓动，否则会明显落后于轮盘 */
    animateSelection: Boolean,
    pressScale: State<Float>,
    index: Int
) {
    val fraction = bar.heightFraction()
    // 柱高 / 选中态 / 印章都只在布局与绘制 lambda 里读动画值：揭示与滚动期间只失效对应阶段，
    // 不在 composition 里逐帧重组 7 根柱子
    val animatedFraction = animateFloatAsState(
        targetValue = if (revealed) fraction else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 360,
            delayMillis = if (reducedMotion) 0 else abs(index) * 8,
            easing = FastOutSlowInEasing
        ),
        label = "weekBar$index"
    )
    val selectionProgress = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (reducedMotion || !animateSelection) {
            tween(durationMillis = 0)
        } else {
            MaterialTheme.motionScheme.defaultSpatialSpec()
        },
        label = "weekBarSelection$index"
    )
    // 显隐只看阈值是否跨过：跨过时重组一次，动画中间帧只更新图层
    val selectionVisible by remember { derivedStateOf { selectionProgress.value > 0.001f } }
    val badgeInset = badgeSize * BadgeInsetFactor
    // 印章是否已长到能整枚装下：派生布尔只在翻转时重组
    val badgeFits by remember(revealed, chartHeight, badgeSize) {
        derivedStateOf {
            revealed && chartHeight * animatedFraction.value >= badgeSize + badgeInset
        }
    }
    val badgeScale = animateFloatAsState(
        targetValue = if (badgeFits) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(
                dampingRatio = 0.55f,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "weekBadge$index"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(chartHeight),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 选中焦点：比柱子宽一圈的浅色胶囊，从底部展开并淡入
        if (selectionVisible) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(SelectionCapsuleWidthFraction)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val progress = selectionProgress.value
                        alpha = progress
                        scaleX = 0.62f + 0.38f * progress
                        scaleY = 0.88f + 0.12f * progress
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .clip(barShape)
                    .background(selectionColor)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val selectedLift = 1f + 0.03f * selectionProgress.value
                    scaleX = pressScale.value * selectedLift
                    scaleY = pressScale.value * selectedLift
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(BarWidthFraction)
                    .animatedBarHeight(animatedFraction)
                    .background(barColor, barShape)
                    .then(
                        if (bar.isPredictedPeriod) {
                            Modifier.border(1.5.dp, predictedBorder, barShape)
                        } else {
                            Modifier
                        }
                    )
            )
            if (bar.flowLevel != null) {
                RecordBadge(
                    size = badgeSize,
                    sealColor = badgeSurface,
                    checkColor = barColor,
                    scale = badgeScale,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset {
                            IntOffset(
                                x = 0,
                                y = (badgeSize - chartHeight * animatedFraction.value + badgeInset)
                                    .roundToPx()
                            )
                        }
                )
            }
        }
    }
}

/** 柱高：动画值在 measure 阶段读，柱高变化只重新布局 / 绘制，不触发重组 */
private fun Modifier.animatedBarHeight(fraction: State<Float>): Modifier =
    layout { measurable, constraints ->
        val height = (constraints.maxHeight * fraction.value.coerceIn(0f, 1f)).roundToInt()
        val placeable = measurable.measure(
            constraints.copy(minHeight = height, maxHeight = height)
        )
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/**
 * 柱顶「已记录」印章：14 瓣花形底 + 对勾，整枚嵌在胶囊柱内部。
 *
 * 花形不用路径算正弦波，而是 14 个同色小圆环着中心叠一圈、再用一个中心圆补实：
 * 同色不透明圆叠出来就是圆润的证章边，比手工贝塞尔更稳、任意尺寸都不走形。
 */
@Composable
private fun RecordBadge(
    size: Dp,
    sealColor: Color,
    checkColor: Color,
    scale: State<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
    ) {
        val radius = this.size.minDimension / 2f
        val center = androidx.compose.ui.geometry.Offset(this.size.width / 2f, this.size.height / 2f)
        val petalCount = 14
        repeat(petalCount) { i ->
            val angle = i * 2f * PI.toFloat() / petalCount
            drawCircle(
                color = sealColor,
                radius = radius * 0.38f,
                center = androidx.compose.ui.geometry.Offset(
                    center.x + radius * 0.62f * cos(angle),
                    center.y + radius * 0.62f * sin(angle)
                )
            )
        }
        drawCircle(color = sealColor, radius = radius * 0.74f, center = center)

        val check = Path().apply {
            moveTo(center.x - radius * 0.30f, center.y + radius * 0.02f)
            lineTo(center.x - radius * 0.06f, center.y + radius * 0.26f)
            lineTo(center.x + radius * 0.34f, center.y - radius * 0.22f)
        }
        drawPath(
            path = check,
            color = checkColor,
            style = Stroke(
                width = radius * 0.18f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun dayDescription(
    bar: HomeWeekBar,
    weekdayFormatter: DateTimeFormatter,
    monthDayFormatter: DateTimeFormatter
): String {
    val date = bar.date.format(monthDayFormatter) + " " + bar.date.format(weekdayFormatter)
    val spelledDate = if (bar.isToday) {
        stringResource(R.string.home_selected_day_today) + " · " + date
    } else {
        date
    }
    return when {
        bar.flowLevel != null -> stringResource(
            R.string.home_week_chart_day_flow,
            spelledDate,
            stringResource(flowLabelRes(bar.flowLevel))
        )
        bar.isPredictedPeriod -> stringResource(R.string.home_week_chart_day_predicted, spelledDate)
        bar.isRecorded -> stringResource(R.string.home_week_chart_day_recorded, spelledDate)
        else -> stringResource(R.string.home_week_chart_day_empty, spelledDate)
    }
}

private fun flowLabelRes(flowLevel: FlowLevel): Int = when (flowLevel) {
    FlowLevel.LIGHT -> R.string.flow_label_light
    FlowLevel.MEDIUM -> R.string.flow_label_medium
    FlowLevel.HEAVY -> R.string.flow_label_heavy
}

@Composable
private fun WeekChartLegend(
    menstrualAccent: Color,
    predictedColor: Color,
    predictedBorder: Color,
    neutral: Color,
    ink: Color,
    modifier: Modifier = Modifier
) {
    val legendStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 11.sp,
        letterSpacing = 0.sp
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(color = menstrualAccent, label = stringResource(R.string.home_week_chart_legend_flow), ink = ink, style = legendStyle)
        Spacer(Modifier.width(14.dp))
        LegendItem(
            color = predictedColor,
            label = stringResource(R.string.home_week_chart_legend_predicted),
            ink = ink,
            style = legendStyle,
            outlineColor = predictedBorder
        )
        Spacer(Modifier.width(14.dp))
        LegendItem(color = neutral, label = stringResource(R.string.home_week_chart_legend_empty), ink = ink, style = legendStyle)
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    ink: Color,
    style: TextStyle,
    outlineColor: Color? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (outlineColor != null) {
                        Modifier.border(1.dp, outlineColor, CircleShape)
                    } else {
                        Modifier
                    }
                )
        )
        Spacer(Modifier.width(5.dp))
        Text(text = label, style = style, color = ink, maxLines = 1)
    }
}
