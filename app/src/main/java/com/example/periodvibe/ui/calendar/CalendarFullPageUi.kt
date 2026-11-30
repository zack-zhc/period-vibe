package com.example.periodvibe.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.historyDisplayNameRes
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.min

private val HeaderDip = 16.dp

@Composable
internal fun CalendarPageHeader(
    yearMonth: YearMonth,
    phase: CyclePhase?,
    isCurrentMonth: Boolean,
    compact: Boolean,
    reducedMotion: Boolean,
    onToday: () -> Unit,
    overflowExpanded: Boolean,
    onOverflowChange: (Boolean) -> Unit,
    onLegendClick: () -> Unit,
    onMonthRecordsClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val chinese = AppDateFormats.isChinese(locale)
    val phaseInfo = phase?.let { phaseData(it) }
    val motion = MaterialTheme.motionScheme
    val heroColor by animateColorAsState(
        targetValue = phaseInfo?.heroContainer ?: MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = if (reducedMotion) tween(0) else motion.defaultEffectsSpec(),
        label = "calendarHeaderHero"
    )
    val accentColor by animateColorAsState(
        targetValue = phaseInfo?.accent ?: MaterialTheme.colorScheme.primary,
        animationSpec = if (reducedMotion) tween(0) else motion.defaultEffectsSpec(),
        label = "calendarHeaderAccent"
    )
    val phaseLabel = phase?.let { stringResource(it.displayNameRes()) }
        ?: stringResource(R.string.cal_no_data)
    val yearName = remember(yearMonth, locale) {
        yearMonth.format(
            DateTimeFormatter.ofPattern(if (chinese) "yyyy年" else "yyyy", locale)
        )
    }
    val monthName = remember(yearMonth, locale) {
        yearMonth.format(
            DateTimeFormatter.ofPattern(if (chinese) "M月" else "MMMM", locale)
        )
    }
    val titleText = if (chinese) {
        "$yearName$monthName · $phaseLabel"
    } else {
        "$monthName $yearName · $phaseLabel"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val dip = HeaderDip.toPx()
                val baseline = (size.height - dip).coerceAtLeast(0f)
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width, baseline)
                    cubicTo(
                        size.width * 0.72f, size.height,
                        size.width * 0.28f, size.height,
                        0f, baseline
                    )
                    close()
                }
                drawPath(path, color = heroColor)
                val glowCenter = Offset(size.width * 0.86f, dip * 0.3f)
                val glowRadius = size.width * 0.8f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.16f),
                            accentColor.copy(alpha = 0f)
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCenter
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = HeaderDip)
                .height(if (compact) 52.dp else 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = yearMonth,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val forward = targetState > initialState
                        (
                            slideInHorizontally(
                                animationSpec = motion.defaultSpatialSpec(),
                                initialOffsetX = { if (forward) it / 3 else -it / 3 }
                            ) + fadeIn(motion.defaultEffectsSpec())
                            ) togetherWith (
                            slideOutHorizontally(
                                animationSpec = motion.defaultSpatialSpec(),
                                targetOffsetX = { if (forward) -it / 3 else it / 3 }
                            ) + fadeOut(motion.defaultEffectsSpec())
                            )
                    }
                },
                label = "calendarHeaderMonth",
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { heading() }
                )
            }
            Spacer(Modifier.size(8.dp))
            FilledTonalIconButton(
                onClick = onToday,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (isCurrentMonth) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (isCurrentMonth) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = stringResource(R.string.cal_today)
                )
            }
            Spacer(Modifier.size(4.dp))
            Box {
                FilledTonalIconButton(
                    onClick = { onOverflowChange(true) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.home_more)
                    )
                }
                AppMenu(
                    expanded = overflowExpanded,
                    onDismissRequest = { onOverflowChange(false) }
                ) {
                    AppMenuItem(
                        text = stringResource(R.string.cal_legend_title),
                        leadingIcon = Icons.Rounded.Info,
                        onClick = {
                            onOverflowChange(false)
                            onLegendClick()
                        }
                    )
                    AppMenuItem(
                        text = stringResource(R.string.cal_month_records),
                        leadingIcon = Icons.Rounded.EventNote,
                        onClick = {
                            onOverflowChange(false)
                            onMonthRecordsClick()
                        }
                    )
                    AppMenuItem(
                        text = stringResource(R.string.history_title),
                        leadingIcon = Icons.Rounded.History,
                        onClick = {
                            onOverflowChange(false)
                            onHistoryClick()
                        }
                    )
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
}

@Composable
internal fun FullMonthCalendar(
    pagerState: PagerState,
    startMonth: YearMonth,
    currentMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: LocalDate?,
    compactHeight: Boolean,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        FullMonthWeekdayHeader(compactHeight = compactHeight)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Top,
                key = { page -> startMonth.plusMonths(page.toLong()) }
            ) { page ->
                val month = startMonth.plusMonths(page.toLong())
                when (val uiState = calendarPages[month]) {
                    is CalendarUiState.Success -> FullMonthGrid(
                        month = month,
                        days = uiState.days,
                        selectedDate = if (month == currentMonth) selectedDate else null,
                        compactHeight = compactHeight,
                        onDateClick = onDateClick,
                        modifier = Modifier.fillMaxSize()
                    )

                    else -> FullMonthSkeleton(
                        month = month,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun FullMonthWeekdayHeader(compactHeight: Boolean) {
    val locale = LocalConfiguration.current.locales[0]
    val chinese = AppDateFormats.isChinese(locale)
    val weekdays = if (chinese) {
        stringArrayResource(R.array.cal_weekdays_cn).toList()
    } else {
        stringArrayResource(R.array.cal_weekdays_en).toList()
    }
    val mondayFirstWeekdays = weekdays.drop(1) + weekdays.first()
    val sundayIndex = mondayFirstWeekdays.lastIndex
    val sundayColor = MaterialThemeCalendarColors.sundayInk
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compactHeight) 24.dp else 30.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        mondayFirstWeekdays.forEachIndexed { index, label ->
            Text(
                text = label,
                style = AppType.calendarWeekday(if (compactHeight) 10.sp else 11.sp),
                color = if (index == sundayIndex) {
                    sundayColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FullMonthGrid(
    month: YearMonth,
    days: List<CalendarDay>,
    selectedDate: LocalDate?,
    compactHeight: Boolean,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val cells = remember(days, month) { calendarGridCells(days, month) }
    val rows = remember(cells) { cells.chunked(7) }
    val calendarColors = MaterialThemeCalendarColors
    val fertileColor = phaseData(CyclePhase.OVULATION).container
    val predictedColor = calendarColors.predictedPeriod
    val predictedOutline = calendarColors.onPredictedPeriod
    val gridLine = MaterialTheme.colorScheme.outlineVariant
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val rowHeight = maxHeight / rows.size.coerceAtLeast(1).toFloat()
        val cellWidth = maxWidth / 7f
        val showLabels = !compactHeight && rowHeight >= 58.dp && cellWidth >= 40.dp
        val numberBase = minOf(cellWidth.value * 0.38f, rowHeight.value * 0.26f)
            .coerceIn(14f, 32f)
        val numberCap = with(density) { (cellWidth * 0.72f).toSp() }.value
        val numberSize = minOf(numberBase, numberCap).sp
        val cellWidthPx = with(density) { cellWidth.toPx() }
        val inset = 2.dp
        Column(modifier = Modifier.fillMaxSize()) {
            rows.forEachIndexed { rowIndex, rowDays ->
                val prevRow = rows.getOrNull(rowIndex - 1)
                val nextRow = rows.getOrNull(rowIndex + 1)
                fun CalendarDay.isType(type: CalendarDayType): Boolean =
                    this is CalendarDay.Data && dayType == type
                fun continuesFromPrev(type: CalendarDayType): Boolean =
                    rowDays.firstOrNull()?.isType(type) == true &&
                        prevRow?.lastOrNull()?.isType(type) == true
                fun continuesToNext(type: CalendarDayType): Boolean =
                    rowDays.lastOrNull()?.isType(type) == true &&
                        nextRow?.firstOrNull()?.isType(type) == true
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val insetPx = inset.toPx()
                        val tileH = size.height - insetPx * 2
                        if (tileH <= 0f) return@Canvas
                        drawLine(
                            color = gridLine,
                            start = Offset(0f, size.height - 0.5.dp.toPx()),
                            end = Offset(size.width, size.height - 0.5.dp.toPx()),
                            strokeWidth = 0.75.dp.toPx(),
                            alpha = 0.55f
                        )
                        fun band(
                            start: Int,
                            end: Int,
                            color: Color,
                            extendStart: Boolean,
                            extendEnd: Boolean,
                            dashedOutline: Color? = null
                        ) {
                            val x0 = if (extendStart) {
                                0f
                            } else {
                                start * cellWidthPx + insetPx
                            }
                            val x1 = if (extendEnd) {
                                size.width
                            } else {
                                (end + 1) * cellWidthPx - insetPx
                            }
                            if (x1 <= x0) return
                            val radius = min(16.dp.toPx(), (x1 - x0) / 2f)
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x0, insetPx),
                                size = Size(x1 - x0, tileH),
                                cornerRadius = CornerRadius(radius, radius)
                            )
                            if (extendStart || extendEnd) {
                                val square = min(radius, (x1 - x0) / 2f)
                                if (extendStart) {
                                    drawRect(
                                        color = color,
                                        topLeft = Offset(x0, insetPx),
                                        size = Size(square, tileH)
                                    )
                                }
                                if (extendEnd) {
                                    drawRect(
                                        color = color,
                                        topLeft = Offset(x1 - square, insetPx),
                                        size = Size(square, tileH)
                                    )
                                }
                            }
                            if (dashedOutline != null) {
                                drawRoundRect(
                                    color = dashedOutline,
                                    topLeft = Offset(x0 + 1.dp.toPx(), insetPx + 1.dp.toPx()),
                                    size = Size(
                                        (x1 - x0 - 2.dp.toPx()).coerceAtLeast(1f),
                                        (tileH - 2.dp.toPx()).coerceAtLeast(1f)
                                    ),
                                    cornerRadius = CornerRadius((radius - 1.dp.toPx()).coerceAtLeast(1f)),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(3.5.dp.toPx(), 2.5.dp.toPx()),
                                            0f
                                        )
                                    )
                                )
                            }
                        }
                        fun runs(type: CalendarDayType): List<Pair<Int, Int>> {
                            val result = mutableListOf<Pair<Int, Int>>()
                            var start = -1
                            rowDays.forEachIndexed { index, day ->
                                val match = day.isType(type)
                                if (match && start < 0) start = index
                                if (!match && start >= 0) {
                                    result += start to (index - 1)
                                    start = -1
                                }
                            }
                            if (start >= 0) result += start to rowDays.lastIndex
                            return result
                        }
                        runs(CalendarDayType.FERTILE).forEach { (s, e) ->
                            band(
                                s, e, fertileColor,
                                continuesFromPrev(CalendarDayType.FERTILE) && s == 0,
                                continuesToNext(CalendarDayType.FERTILE) && e == 6
                            )
                        }
                        runs(CalendarDayType.OVULATION).forEach { (s, e) ->
                            band(
                                s, e, fertileColor,
                                continuesFromPrev(CalendarDayType.OVULATION) && s == 0,
                                continuesToNext(CalendarDayType.OVULATION) && e == 6
                            )
                        }
                        runs(CalendarDayType.PERIOD).forEach { (s, e) ->
                            band(
                                s, e, calendarColors.period,
                                continuesFromPrev(CalendarDayType.PERIOD) && s == 0,
                                continuesToNext(CalendarDayType.PERIOD) && e == 6
                            )
                        }
                        runs(CalendarDayType.PREDICTED_PERIOD).forEach { (s, e) ->
                            band(
                                s, e, predictedColor,
                                continuesFromPrev(CalendarDayType.PREDICTED_PERIOD) && s == 0,
                                continuesToNext(CalendarDayType.PREDICTED_PERIOD) && e == 6,
                                dashedOutline = predictedOutline
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxSize()) {
                        rowDays.forEachIndexed { columnIndex, day ->
                            DayTile(
                                day = day,
                                isSelected = day is CalendarDay.Data &&
                                    day.date == selectedDate &&
                                    !isCalendarFiller(day, month),
                                numberSize = numberSize,
                                showLabels = showLabels,
                                compactHeight = compactHeight,
                                filler = day is CalendarDay.Data && isCalendarFiller(day, month),
                                rowIndex = rowIndex,
                                columnIndex = columnIndex,
                                onClick = { if (day is CalendarDay.Data) onDateClick(day.date) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isCalendarFiller(day: CalendarDay.Data, month: YearMonth): Boolean =
    YearMonth.from(day.date) != month

private fun calendarGridCells(days: List<CalendarDay>, month: YearMonth): List<CalendarDay> {
    val byDate = days.filterIsInstance<CalendarDay.Data>().associateBy { it.date }
    val first = month.atDay(1)
    val offset = (first.dayOfWeek.value + 6) % 7
    val gridStart = first.minusDays(offset.toLong())
    val rowCount = (offset + month.lengthOfMonth() + 6) / 7
    return (0 until rowCount * 7).map { index ->
        val date = gridStart.plusDays(index.toLong())
        byDate[date] ?: calendarFillerCell(date)
    }
}

private fun calendarFillerCell(date: LocalDate): CalendarDay = CalendarDay.Data(
    date = date,
    dayOfMonth = date.dayOfMonth,
    record = null,
    phase = CyclePhase.SAFE,
    dayType = CalendarDayType.NORMAL,
    isToday = false,
    isPredictedPeriod = false,
    isPredictedOvulation = false,
    isPredictedFertile = false
)

@Composable
private fun DayTile(
    day: CalendarDay,
    isSelected: Boolean,
    numberSize: TextUnit,
    showLabels: Boolean,
    compactHeight: Boolean,
    filler: Boolean,
    rowIndex: Int,
    columnIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (day is CalendarDay.Empty) {
        Box(modifier = modifier)
        return
    }
    day as CalendarDay.Data
    if (filler) {
        Box(
            modifier = modifier.clearAndSetSemantics { },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = AppType.calendarDayNumber(numberSize, FontWeight.Normal),
                color = MaterialTheme.colorScheme.outline
            )
        }
        return
    }
    val calendarColors = MaterialThemeCalendarColors
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val isPeriod = day.dayType == CalendarDayType.PERIOD
    val isPredicted = day.dayType == CalendarDayType.PREDICTED_PERIOD
    val isFertile = day.dayType == CalendarDayType.OVULATION ||
        day.dayType == CalendarDayType.FERTILE
    val inBand = isPeriod || isPredicted || isFertile
    val selectedFilled = isSelected && !inBand
    val tileShape = RoundedCornerShape(14.dp)
    val contentColor = when {
        selectedFilled -> MaterialTheme.colorScheme.inverseOnSurface
        isPeriod -> calendarColors.onPeriod
        isPredicted -> calendarColors.onPredictedPeriod
        else -> onSurface
    }
    val supportingColor = when {
        selectedFilled -> MaterialTheme.colorScheme.inverseOnSurface
        isPeriod -> calendarColors.onPeriod
        isPredicted -> calendarColors.onPredictedPeriod
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val ringColor = when {
        !isSelected -> null
        selectedFilled -> null
        isPeriod -> calendarColors.onPeriod
        else -> primary
    }
    val recordedText = day.record?.let { record ->
        val flow = record.flowLevel
        if (flow != null) {
            stringResource(R.string.cal_recorded_flow, stringResource(flow.historyDisplayNameRes()))
        } else {
            stringResource(R.string.cal_recorded)
        }
    }
    val stateText = listOfNotNull(
        if (day.isToday) stringResource(R.string.cal_today) else null,
        recordedText,
        when (day.dayType) {
            CalendarDayType.PERIOD -> stringResource(R.string.cal_period)
            CalendarDayType.PREDICTED_PERIOD -> stringResource(R.string.cal_predicted_period)
            CalendarDayType.OVULATION -> stringResource(R.string.cal_ovulation_short)
            CalendarDayType.FERTILE -> stringResource(R.string.cal_fertile_short)
            CalendarDayType.LUTEAL -> stringResource(R.string.cal_luteal_short)
            CalendarDayType.NORMAL -> null
        }
    ).joinToString(" · ")
    val locale = LocalConfiguration.current.locales[0]
    val dateLabel = remember(day.date, locale) {
        val full = AppDateFormats.fullDateFormatter(locale).format(day.date)
        val weekday = AppDateFormats.weekdayFormatter(locale).format(day.date)
        "$full $weekday"
    }
    val openDayLabel = stringResource(R.string.cal_open_day)
    val label = when {
        isPeriod -> day.record?.flowLevel?.let { stringResource(it.historyDisplayNameRes()) }
            ?: stringResource(R.string.cal_period)
        isPredicted -> stringResource(R.string.cal_predicted_short)
        day.dayType == CalendarDayType.OVULATION -> stringResource(R.string.cal_ovulation_short)
        day.dayType == CalendarDayType.FERTILE -> stringResource(R.string.cal_fertile_short)
        day.record != null -> stringResource(R.string.cal_recorded)
        else -> null
    }
    val numberWeight = when {
        day.isToday || isSelected -> FontWeight.Bold
        isPeriod -> FontWeight.SemiBold
        else -> FontWeight.Medium
    }
    val dotColor = when {
        selectedFilled -> MaterialTheme.colorScheme.inverseOnSurface
        inBand -> contentColor
        else -> primary
    }
    val checkColor = when {
        selectedFilled -> MaterialTheme.colorScheme.inverseOnSurface
        inBand -> contentColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .clearAndSetSemantics {
                contentDescription = dateLabel
                selected = isSelected
                if (stateText.isNotEmpty()) stateDescription = stateText
                role = Role.Button
                onClick(label = openDayLabel) {
                    onClick()
                    true
                }
                collectionItemInfo = CollectionItemInfo(
                    rowIndex = rowIndex,
                    rowSpan = 1,
                    columnIndex = columnIndex,
                    columnSpan = 1
                )
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            if (selectedFilled) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(2.dp)
                        .clip(tileShape)
                        .background(MaterialTheme.colorScheme.inverseSurface)
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(2.dp)
                        .clip(tileShape)
                        .border(2.5.dp, ringColor ?: primary, tileShape)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = day.dayOfMonth.toString(),
                style = AppType.calendarDayNumber(numberSize, numberWeight),
                color = contentColor
            )
            if (showLabels && label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp
                    ),
                    color = supportingColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.height(if (compactHeight) 8.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (day.isToday) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
                if (day.dayType == CalendarDayType.LUTEAL) {
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(2.dp)
                            .clip(PillShape)
                            .background(calendarColors.luteal)
                    )
                }
                if (day.record != null) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = checkColor,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FullMonthSkeleton(
    month: YearMonth,
    modifier: Modifier = Modifier
) {
    val rows = remember(month) {
        val first = month.atDay(1)
        val offset = (first.dayOfWeek.value + 6) % 7
        (offset + month.lengthOfMonth() + 6) / 7
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val rowHeight = maxHeight / rows.toFloat()
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                repeat(rows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                    ) {
                        repeat(7) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            )
                        }
                    }
                }
            }
            LoadingIndicator(
                modifier = Modifier
                    .size(36.dp)
                    .align(Alignment.Center),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarLegend(
    compactHeight: Boolean,
    showTitle: Boolean = true,
    modifier: Modifier = Modifier
) {
    val calendarColors = MaterialThemeCalendarColors
    val primary = MaterialTheme.colorScheme.primary
    val supporting = MaterialTheme.colorScheme.onSurfaceVariant
    val fertileContainer = phaseData(CyclePhase.OVULATION).container
    val bandHeight = 12.dp
    val leftShape = RoundedCornerShape(
        topStart = bandHeight / 2,
        bottomStart = bandHeight / 2
    )
    val rightShape = RoundedCornerShape(
        topEnd = bandHeight / 2,
        bottomEnd = bandHeight / 2
    )
    Column(modifier = modifier.fillMaxWidth()) {
        if (showTitle) {
            Text(
                text = stringResource(R.string.cal_legend_title),
                style = MaterialTheme.typography.titleSmall,
                color = supporting,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .semantics { heading() }
            )
        }
        Row(modifier = Modifier.fillMaxWidth().height(bandHeight)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(calendarColors.period, leftShape)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(calendarColors.predictedPeriod)
                    .drawBehind {
                        drawRoundRect(
                            color = calendarColors.onPredictedPeriod,
                            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                            size = Size(
                                (size.width - 2.dp.toPx()).coerceAtLeast(0f),
                                (size.height - 2.dp.toPx()).coerceAtLeast(0f)
                            ),
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(3.5.dp.toPx(), 2.5.dp.toPx()),
                                    0f
                                )
                            )
                        )
                    }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(fertileContainer, rightShape)
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 5.dp)) {
            LegendBandLabel(
                text = stringResource(R.string.cal_period),
                compactHeight = compactHeight,
                modifier = Modifier.weight(1f)
            )
            LegendBandLabel(
                text = stringResource(R.string.cal_predicted_period),
                compactHeight = compactHeight,
                modifier = Modifier.weight(1f)
            )
            LegendBandLabel(
                text = stringResource(R.string.cal_legend_ovulation_fertile),
                compactHeight = compactHeight,
                modifier = Modifier.weight(1f)
            )
        }
        FlowRow(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LegendItem(
                label = stringResource(R.string.cal_legend_luteal),
                compactHeight = compactHeight
            ) {
                Box(
                    modifier = Modifier
                        .width(7.dp)
                        .height(2.5.dp)
                        .clip(PillShape)
                        .background(calendarColors.luteal)
                )
            }
            LegendItem(
                label = stringResource(R.string.cal_today),
                compactHeight = compactHeight
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(primary)
                )
            }
            LegendItem(
                label = stringResource(R.string.cal_legend_selected),
                compactHeight = compactHeight
            ) {
                Box(
                    modifier = Modifier
                        .width(14.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface)
                )
            }
            LegendItem(
                label = stringResource(R.string.cal_recorded),
                compactHeight = compactHeight
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = supporting,
                    modifier = Modifier.size(13.dp)
                )
            }
            LegendItem(
                label = stringResource(R.string.cal_legend_other_month),
                compactHeight = compactHeight
            ) {
                Text(
                    text = "1",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun LegendBandLabel(
    text: String,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = AppType.calendarLegendLabel(if (compactHeight) 10.sp else 11.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun LegendItem(
    label: String,
    compactHeight: Boolean,
    swatch: @Composable () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            swatch()
        }
        Text(
            text = label,
            style = AppType.calendarLegendLabel(if (compactHeight) 11.sp else 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
internal fun MonthRecordsSheetContent(
    records: List<CycleWithRecords>,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        records.forEachIndexed { index, record ->
            if (index > 0) Spacer(Modifier.height(10.dp))
            MonthRecordCard(
                cycleWithRecords = record,
                compactHeight = compactHeight
            )
        }
        if (records.isEmpty()) {
            Text(
                text = stringResource(R.string.cal_empty_hint),
                style = AppType.supporting(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonthRecordCard(
    cycleWithRecords: CycleWithRecords,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(cycleWithRecords.cycle.id) { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val yearMonthFormatter = remember(locale) { AppDateFormats.yearMonthFormatter(locale) }
    val monthYear = remember(cycleWithRecords.cycle.startDate, locale) {
        cycleWithRecords.cycle.startDate.format(yearMonthFormatter)
    }
    val dateRange = cycleWithRecords.dateRangeWithoutYear(locale)
    val periodDays = cycleWithRecords.periodDaysCount
    val cycleLength = cycleWithRecords.cycleLengthDays
    val flowText = when (cycleWithRecords.averageFlowLevel) {
        FlowLevel.LIGHT -> stringResource(R.string.history_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.history_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.history_flow_heavy)
        null -> ""
    }
    val supporting = MaterialTheme.colorScheme.onSurfaceVariant
    val expandLabel = stringResource(
        if (expanded) R.string.history_collapse else R.string.history_expand
    )
    val expandedState = stringResource(
        if (expanded) R.string.history_expanded_state else R.string.history_collapsed_state
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "calendarMonthRecordChevron"
    )

    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClickLabel = expandLabel) {
                        expanded = !expanded
                    }
                    .semantics(mergeDescendants = true) {
                        stateDescription = expandedState
                    }
                    .padding(
                        horizontal = if (compactHeight) 14.dp else 16.dp,
                        vertical = if (compactHeight) 12.dp else 14.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(52.dp)
                        .clip(PillShape)
                        .background(MaterialThemeCalendarColors.period)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = monthYear,
                        style = MaterialTheme.typography.labelMedium,
                        color = supporting
                    )
                    Text(
                        text = dateRange,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    if (periodDays > 0) {
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HistoryPill(
                                text = pluralStringResource(
                                    R.plurals.history_period_days_chip,
                                    periodDays,
                                    periodDays
                                ),
                                container = MaterialTheme.colorScheme.primaryContainer,
                                content = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (flowText.isNotEmpty()) {
                                HistoryPill(
                                    text = flowText,
                                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    content = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Text(
                        text = pluralStringResource(
                            R.plurals.history_record_count_format,
                            cycleWithRecords.records.size,
                            cycleWithRecords.records.size
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = supporting,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    if (cycleLength != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$cycleLength",
                                style = AppType.calendarMetricValue(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.history_unit_days),
                                style = MaterialTheme.typography.labelSmall,
                                color = supporting,
                                modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                            )
                        }
                    } else if (cycleWithRecords.cycle.endDate == null) {
                        Text(
                            text = stringResource(R.string.history_cycle_in_progress),
                            style = MaterialTheme.typography.labelMedium,
                            color = supporting
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = supporting,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (compactHeight) 14.dp else 16.dp,
                            end = if (compactHeight) 14.dp else 16.dp,
                            bottom = if (compactHeight) 10.dp else 14.dp
                        )
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    cycleWithRecords.records.forEach { record ->
                        MonthRecordRow(record = record, compactHeight = compactHeight)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthRecordRow(
    record: DailyRecord,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dayFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val supporting = MaterialTheme.colorScheme.onSurfaceVariant
    val symptomText = record.symptoms
        .map { stringResource(it.displayNameRes()) }
        .joinToString(" · ")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(
                    if (record.isPeriod) {
                        MaterialThemeCalendarColors.period
                    } else {
                        Color.Transparent
                    }
                )
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = record.date.format(dayFormatter),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.widthIn(min = 48.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record.isPeriod) {
                    record.flowLevel?.let { level ->
                        Text(
                            text = stringResource(level.historyDisplayNameRes()),
                            style = MaterialTheme.typography.bodySmall,
                            color = supporting
                        )
                    }
                }
                if (symptomText.isNotEmpty()) {
                    Text(
                        text = symptomText,
                        style = MaterialTheme.typography.bodySmall,
                        color = supporting,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                record.mood?.let { mood ->
                    Text(text = mood.emoji(), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (!record.note.isNullOrBlank()) {
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.record_note_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = supporting
                    )
                    Text(
                        text = record.note!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = supporting,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryPill(
    text: String,
    container: Color,
    content: Color
) {
    Surface(shape = PillShape, color = container, contentColor = content) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayDetailsSheetContent(
    day: CalendarDay.Data,
    actions: Set<CalendarTopAction>,
    cycleDay: Int?,
    predictedPeriodStart: LocalDate?,
    compactHeight: Boolean,
    hasData: Boolean,
    loading: Boolean,
    onRecord: (LocalDate) -> Unit,
    onEdit: (LocalDate) -> Unit,
    onNewCycle: (LocalDate) -> Unit,
    onBackfill: (LocalDate) -> Unit,
    onEndCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthDayWeekday = remember(locale) { AppDateFormats.monthDayWeekdayFormatter(locale) }
    val phaseInfo = phaseData(day.phase)
    val isPredicted = day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD
    val statusText = listOfNotNull(
        if (loading) stringResource(R.string.cal_loading) else null,
        if (!loading && day.isToday) stringResource(R.string.cal_today) else null,
        if (!loading && isPredicted) stringResource(R.string.cal_predicted_period) else null,
        if (!loading && day.record != null) stringResource(R.string.cal_recorded) else null
    ).joinToString(" · ")
    val supportingLine = listOfNotNull(
        statusText.takeIf { it.isNotEmpty() },
        cycleDay?.let { stringResource(R.string.cal_cycle_day_count, it) }
    ).joinToString(" · ")
    val bandInk = phaseInfo.onContainer
    val bandPaddingH = if (compactHeight) 16.dp else 20.dp
    val bandPaddingV = if (compactHeight) 10.dp else 14.dp
    val supporting = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(ListCardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(phaseInfo.container)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = bandPaddingH,
                    vertical = bandPaddingV
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.displaySmall,
                                color = bandInk,
                                modifier = Modifier
                                    .alignByBaseline()
                                    .semantics { heading() }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = day.date.format(monthDayWeekday),
                                style = MaterialTheme.typography.titleMedium,
                                color = bandInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(bottom = 5.dp)
                                    .alignByBaseline()
                            )
                        }
                        if (supportingLine.isNotEmpty()) {
                            Text(
                                text = supportingLine,
                                style = AppType.supporting(),
                                color = bandInk,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    if (hasData && !loading) {
                        Surface(
                            shape = PillShape,
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = phaseInfo.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(day.phase.displayNameRes()),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(
                horizontal = bandPaddingH,
                vertical = if (compactHeight) 10.dp else 14.dp
            )
        ) {
            if (predictedPeriodStart != null && !loading && !isPredicted) {
                Text(
                    text = stringResource(
                        R.string.cal_expected_period,
                        predictedPeriodStart.format(monthDayWeekday)
                    ),
                    style = AppType.supporting(),
                    color = supporting
                )
            }

            if (!loading) {
                day.record?.let { record ->
                    DayRecordChips(
                        record = record,
                        modifier = Modifier.padding(
                            top = if (predictedPeriodStart != null && !isPredicted) 8.dp else 0.dp
                        )
                    )
                }
            }

            if (loading) {
                // 顶部状态行已经提示“正在读取”，这里保持安静
            } else if (actions.isEmpty()) {
                Text(
                    text = stringResource(R.string.cal_future_date),
                    style = AppType.supporting(),
                    color = supporting,
                    modifier = Modifier.padding(top = 12.dp)
                )
            } else {
                DayActionButtons(
                    actions = actions,
                    day = day.date,
                    onRecord = onRecord,
                    onEdit = onEdit,
                    onNewCycle = onNewCycle,
                    onBackfill = onBackfill,
                    onEndCycle = onEndCycle,
                    modifier = Modifier.padding(top = if (compactHeight) 10.dp else 14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayRecordChips(
    record: DailyRecord,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (record.isPeriod) {
                record.flowLevel?.let { flow ->
                    HistoryPill(
                        text = stringResource(flow.historyDisplayNameRes()),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            record.symptoms.take(3).forEach { symptom ->
                HistoryPill(
                    text = stringResource(symptom.displayNameRes()),
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = MaterialTheme.colorScheme.onSurface
                )
            }
            if (record.symptoms.size > 3) {
                HistoryPill(
                    text = stringResource(R.string.record_symptom_more, record.symptoms.size - 3),
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = MaterialTheme.colorScheme.onSurface
                )
            }
            record.mood?.let { mood ->
                HistoryPill(
                    text = mood.emoji() + " " + stringResource(mood.displayNameRes()),
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = MaterialTheme.colorScheme.onSurface
                )
            }
            if (!record.note.isNullOrBlank()) {
                HistoryPill(
                    text = stringResource(R.string.record_note_label),
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (!record.note.isNullOrBlank()) {
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Notes,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(14.dp)
                        .padding(top = 2.dp)
                )
                Text(
                    text = record.note!!,
                    style = AppType.supporting(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayActionButtons(
    actions: Set<CalendarTopAction>,
    day: LocalDate,
    onRecord: (LocalDate) -> Unit,
    onEdit: (LocalDate) -> Unit,
    onNewCycle: (LocalDate) -> Unit,
    onBackfill: (LocalDate) -> Unit,
    onEndCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasStop = CalendarTopAction.STOP in actions
    val primaryLabel: String
    val primaryIcon: ImageVector
    val primaryClick: () -> Unit
    when {
        CalendarTopAction.NEW_CYCLE in actions -> {
            primaryLabel = stringResource(R.string.cal_start_cycle)
            primaryIcon = Icons.Rounded.PlayArrow
            primaryClick = { onNewCycle(day) }
        }
        CalendarTopAction.BACKFILL in actions -> {
            primaryLabel = stringResource(R.string.cal_backfill_period)
            primaryIcon = Icons.Rounded.History
            primaryClick = { onBackfill(day) }
        }
        CalendarTopAction.EDIT in actions -> {
            primaryLabel = stringResource(R.string.cal_edit_record)
            primaryIcon = Icons.Rounded.Edit
            primaryClick = { onEdit(day) }
        }
        else -> {
            primaryLabel = stringResource(R.string.cal_record_selected_day)
            primaryIcon = Icons.Rounded.Add
            primaryClick = { onRecord(day) }
        }
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (hasStop) {
            OutlinedButton(
                onClick = onEndCycle,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(text = stringResource(R.string.cal_end_cycle), maxLines = 1)
            }
        }
        Button(
            onClick = primaryClick,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Icon(
                imageVector = primaryIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(text = primaryLabel, maxLines = 1)
        }
    }
}
