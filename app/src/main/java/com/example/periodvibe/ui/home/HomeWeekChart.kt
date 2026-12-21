package com.example.periodvibe.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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

private val BarWidthFraction = 0.66f
private val GuideLineFraction = 0.70f
private val BadgeHeightFraction = 0.28f
private val BadgeWidthFactor = 0.82f
private val BadgeInsetFactor = 0.12f
private val SelectionCapsuleWidthFraction = 0.86f
private val BarLabelGap = 8.dp
private val BarLabelRowHeight = 20.dp
private val TodayCaptionRowHeight = 12.dp

private const val EdgeFade = 0.42f
private const val EdgeScale = 0.10f
private const val CenterColumnOffset = HOME_CHART_VISIBLE_BARS / 2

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

            LaunchedEffect(selectedDate, bars, reducedMotion) {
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
                        if (reducedMotion) {
                            listState.scrollToItem(desiredFirst)
                        } else {
                            listState.animateScrollToItem(desiredFirst)
                        }
                    } finally {
                        programmaticScroll = false
                        reportCenter()
                    }
                }
            }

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
                    val pressScale = animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = if (reducedMotion) {
                            snap()
                        } else {
                            MaterialTheme.motionScheme.fastSpatialSpec()
                        },
                        label = "weekBarPress$index"
                    )

                    fun centerThisDay() {
                        val centered = index == centerIndexNow()
                        if (centered) {
                            onCenterDayClick?.invoke(bar.date)
                        } else {
                            scope.launch {
                                programmaticScroll = true
                                try {
                                    val target = (index - CenterColumnOffset).coerceIn(0, maxFirstVisible)
                                    if (reducedMotion) {
                                        listState.scrollToItem(target)
                                    } else {
                                        listState.animateScrollToItem(target)
                                    }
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
                                    val centerFloat = listState.firstVisibleItemIndex +
                                        CenterColumnOffset +
                                        listState.firstVisibleItemScrollOffset / cellPx
                                    val edge = (abs(index - centerFloat) / CenterColumnOffset)
                                        .coerceIn(0f, 1f)
                                    alpha = 1f - EdgeFade * edge
                                    val scale = if (reducedMotion) 1f else 1f - EdgeScale * edge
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
    animateSelection: Boolean,
    pressScale: State<Float>,
    index: Int
) {
    val fraction = bar.heightFraction()
    val animatedFraction = animateFloatAsState(
        targetValue = if (revealed) fraction else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.defaultSpatialSpec()
        },
        label = "weekBar$index"
    )
    val selectionProgress = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (reducedMotion || !animateSelection) {
            snap()
        } else {
            MaterialTheme.motionScheme.defaultSpatialSpec()
        },
        label = "weekBarSelection$index"
    )
    val selectionOpacity by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = if (!animateSelection) {
            snap()
        } else {
            MaterialTheme.motionScheme.fastEffectsSpec()
        },
        label = "weekBarSelectionAlpha$index"
    )
    val selectionVisible by remember {
        derivedStateOf { selectionProgress.value > 0.001f || selectionOpacity > 0.001f }
    }
    val badgeInset = badgeSize * BadgeInsetFactor
    val badgeFits by remember(revealed, chartHeight, badgeSize) {
        derivedStateOf {
            revealed && chartHeight * animatedFraction.value >= badgeSize + badgeInset
        }
    }
    val badgeScale = animateFloatAsState(
        targetValue = if (badgeFits) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            MaterialTheme.motionScheme.fastSpatialSpec()
        },
        label = "weekBadge$index"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(chartHeight),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (selectionVisible) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(SelectionCapsuleWidthFraction)
                    .fillMaxHeight()
                    .graphicsLayer {
                        val progress = selectionProgress.value
                        alpha = selectionOpacity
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

private fun Modifier.animatedBarHeight(fraction: State<Float>): Modifier =
    layout { measurable, constraints ->
        val height = (constraints.maxHeight * fraction.value.coerceIn(0f, 1f)).roundToInt()
        val placeable = measurable.measure(
            constraints.copy(minHeight = height, maxHeight = height)
        )
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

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
