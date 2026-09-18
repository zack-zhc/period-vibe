package com.example.periodvibe.ui.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.PillShape
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

// ==================== 月份头部 ====================

@Composable
fun CalendarMonthHeader(
    yearMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左：上月 tonal 圆钮
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            tonalElevation = 0.dp
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.cal_prev_month),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 中：左对齐 display 月名 + 年份 tonal chip
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = yearMonth.month.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0]),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Surface(
                shape = PillShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                tonalElevation = 0.dp
            ) {
                Text(
                    text = yearMonth.year.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // 右：下月 tonal 圆钮
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            tonalElevation = 0.dp
        ) {
            IconButton(onClick = onNextMonth) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.cal_next_month),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ==================== 日历网格 ====================

// 网格卡形状：36dp 大圆角 + 左下 12dp 切角（与统计卡轮转切角同族）
private val CalendarGridShape = androidx.compose.foundation.shape.RoundedCornerShape(
    topStart = 36.dp,
    topEnd = 36.dp,
    bottomEnd = 36.dp,
    bottomStart = 12.dp
)

@Composable
fun CalendarGrid(
    yearMonth: YearMonth,
    days: List<CalendarDay>,
    selectedDate: java.time.LocalDate?,
    onDateClick: (java.time.LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                shape = CalendarGridShape
            ),
        shape = CalendarGridShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WeekdayHeader()
            CalendarDaysGrid(
                days = days,
                selectedDate = selectedDate,
                onDateClick = onDateClick
            )
        }
    }
}

@Composable
private fun WeekdayHeader(modifier: Modifier = Modifier) {
    val isChinese = LocalConfiguration.current.locales[0].language == Locale.CHINESE.language
    val weekdays = if (isChinese) {
        stringArrayResource(R.array.cal_weekdays_cn).toList()
    } else {
        stringArrayResource(R.array.cal_weekdays_en).toList()
    }
    // 周日：中文数组首位（日），英文数组末位（S）
    val sundayIndex = if (isChinese) 0 else weekdays.lastIndex
    // 周日：高亮用周日专用色（柔和砖红），其余用 on-surface-variant
    val sundayColor = MaterialThemeCalendarColors.sundayHighlight

    Row(
        modifier = modifier.fillMaxWidth()
    ) {
        weekdays.forEachIndexed { index, weekday ->
            Text(
                text = weekday,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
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
private fun CalendarDaysGrid(
    days: List<CalendarDay>,
    selectedDate: java.time.LocalDate?,
    onDateClick: (java.time.LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val rows by remember(days) {
            androidx.compose.runtime.derivedStateOf { days.chunked(7) }
        }

        rows.forEach { rowDays ->
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                rowDays.forEach { day ->
                    CalendarDayCell(
                        day = day,
                        isSelected = day is CalendarDay.Data && selectedDate == day.date,
                        onClick = { if (day is CalendarDay.Data) onDateClick(day.date) },
                        modifier = Modifier.weight(1f / 7)
                    )
                }
            }
        }
    }
}

// ==================== 日期单元格 ====================

@Composable
private fun CalendarDayCell(
    day: CalendarDay,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (day) {
        is CalendarDay.Empty -> {
            Spacer(modifier = modifier.aspectRatio(1f))
        }
        is CalendarDay.Data -> {
            DayContent(
                day = day,
                isSelected = isSelected,
                onClick = onClick,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun DayContent(
    day: CalendarDay.Data,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cellColors = getCellColors(day, isSelected)
    // 无障碍描述（今天/经期状态），在组合上下文解析资源
    val stateDescriptionText = listOfNotNull(
        if (day.isToday) stringResource(R.string.cal_today) else null,
        if (day.record?.flowLevel != null) stringResource(R.string.cal_period) else null
    ).takeIf { it.isNotEmpty() }?.joinToString("，").orEmpty()
    val isTodaySelected = day.isToday && isSelected
    val scale by animateFloatAsState(
        targetValue = if (isTodaySelected) 1.1f else if (isSelected) 1.05f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cell_scale"
    )
    val backgroundColor by animateColorAsState(
        targetValue = cellColors.container,
        animationSpec = tween(durationMillis = 200),
        label = "bg_color"
    )
    val textColor by animateColorAsState(
        targetValue = cellColors.text,
        animationSpec = tween(durationMillis = 200),
        label = "text_color"
    )
    val borderColor by animateColorAsState(
        targetValue = cellColors.border,
        animationSpec = tween(durationMillis = 200),
        label = "border_color"
    )
    // 今天：主色外发光（弱）
    val todayGlow = if (day.isToday) {
        Modifier.shadow(
            elevation = 12.dp,
            shape = CircleShape,
            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            clip = false
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .scale(scale),
        contentAlignment = Alignment.Center
    ) {
        // 内层圆形：裁剪 + 相位底色 + 选中描边环 + 点击（ripple 限制在圆内）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(todayGlow)
                .clip(CircleShape)
                .background(backgroundColor)
                .then(
                    if (cellColors.borderWidth > 0.dp) {
                        Modifier.border(
                            width = cellColors.borderWidth,
                            color = borderColor,
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
                .semantics {
                    role = Role.Button
                    selected = isSelected
                    stateDescription = stateDescriptionText
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            // 今天/选中态用 emphasized 字体（Expressive 激活态），其他用 titleMedium
            Text(
                text = day.dayOfMonth.toString(),
                style = if (day.isToday || isSelected) {
                    MaterialTheme.typography.titleMediumEmphasized
                } else {
                    MaterialTheme.typography.titleMedium
                },
                color = textColor
            )
        }

        // 已记录徽标：白圆底 + 主色勾（外层不裁剪；内收到圆面内避免浅色背景下出圆部分不可见）
        if (day.record?.flowLevel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.cal_recorded),
                    tint = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(9.dp)
                )
            }
        }
    }
}

private data class CellColors(
    val container: Color,
    val text: Color,
    val border: Color,
    val borderWidth: androidx.compose.ui.unit.Dp,
)

@Composable
private fun getCellColors(
    day: CalendarDay.Data,
    isSelected: Boolean
): CellColors {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val calendarColors = MaterialThemeCalendarColors
    val periodColor = calendarColors.period
    val predictedPeriodColor = calendarColors.predictedPeriod
    val ovulationColor = calendarColors.ovulation
    val fertileColor = calendarColors.fertile
    val lutealColor = calendarColors.luteal

    // 相位面板：整月按相位归属着色，视觉层级 记录经期 > 预测经期 > 排卵/易孕 > 黄体期
    val baseState = when {
        day.dayType == CalendarDayType.PERIOD -> {
            CellColors(
                container = periodColor,
                text = Color.White,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
        day.isPredictedPeriod -> {
            CellColors(
                container = predictedPeriodColor.copy(alpha = if (isDark) 0.75f else 0.50f),
                text = onSurface,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
        day.dayType == CalendarDayType.OVULATION -> {
            CellColors(
                container = ovulationColor.copy(alpha = 0.38f),
                text = onSurface,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
        day.dayType == CalendarDayType.FERTILE -> {
            CellColors(
                container = fertileColor.copy(alpha = 0.38f),
                text = onSurface,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
        day.dayType == CalendarDayType.LUTEAL -> {
            CellColors(
                container = lutealColor.copy(alpha = 0.38f),
                text = onSurface,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
        else -> {
            CellColors(
                container = Color.Transparent,
                text = onSurface,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
    }

    // 叠加今天（实底 + 白点徽标）与选中（2dp 描边环）状态
    return when {
        day.isToday -> {
            CellColors(
                container = primaryContainer,
                text = onPrimary,
                border = if (isSelected) onPrimary else Color.Transparent,
                borderWidth = if (isSelected) 2.dp else 0.dp,
            )
        }
        isSelected -> {
            CellColors(
                container = if (baseState.container == Color.Transparent) {
                    primary.copy(alpha = 0.15f)
                } else {
                    baseState.container
                },
                text = baseState.text,
                border = primaryContainer,
                borderWidth = 2.dp,
            )
        }
        else -> {
            baseState
        }
    }
}

// ==================== 图例 ====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarLegend(
    modifier: Modifier = Modifier
) {
    val calendarColors = MaterialThemeCalendarColors
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val periodColor = calendarColors.period
    val predictedPeriodColor = calendarColors.predictedPeriod
    val ovulationColor = calendarColors.ovulation
    val lutealColor = calendarColors.luteal

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LegendChip(
            color = periodColor,
            label = stringResource(R.string.cal_period),
            container = periodColor.copy(alpha = if (isDark) 0.30f else 0.10f),
            content = if (isDark) MaterialTheme.colorScheme.secondary else periodColor
        )
        LegendChip(
            color = predictedPeriodColor,
            label = stringResource(R.string.cal_predicted_period),
            container = predictedPeriodColor.copy(alpha = if (isDark) 0.75f else 0.50f),
            content = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer
        )
        LegendChip(
            color = ovulationColor,
            label = stringResource(R.string.cal_legend_ovulation_fertile),
            container = ovulationColor.copy(alpha = 0.38f),
            content = if (isDark) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer
        )
        LegendChip(
            color = lutealColor,
            label = stringResource(R.string.cal_luteal_short),
            container = lutealColor.copy(alpha = 0.38f),
            content = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LegendChip(color: Color, label: String, container: Color, content: Color) {
    Surface(
        shape = PillShape,
        color = container,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = content
            )
        }
    }
}

// ==================== 空选择状态卡片 ====================

@Composable
fun EmptySelectionCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppSpacing.lg, horizontal = AppSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.cal_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.cal_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
