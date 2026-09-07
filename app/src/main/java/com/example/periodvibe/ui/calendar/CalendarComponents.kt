package com.example.periodvibe.ui.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.periodvibe.ui.theme.AuraCardShape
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
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左边：左箭头（圆形浅底按钮）
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.cal_prev_month),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 中间：月份标题
        Text(
            text = stringResource(
                R.string.cal_month_title,
                yearMonth.year,
                yearMonth.month.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])
            ),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        // 右边：右箭头（圆形浅底按钮）
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp
        ) {
            IconButton(onClick = onNextMonth) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.cal_next_month),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ==================== 日历网格 ====================

@Composable
fun CalendarGrid(
    yearMonth: YearMonth,
    days: List<CalendarDay>,
    selectedDate: java.time.LocalDate?,
    onDateClick: (java.time.LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val auraColor = MaterialTheme.colorScheme.primary
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = AuraCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // 顶部主色线性渐变 Aura（柔和）
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(auraColor.copy(alpha = 0.12f), auraColor.copy(alpha = 0f)),
                            startY = 0f,
                            endY = 28.dp.toPx()
                        )
                    )
                }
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
    // 周日：高亮用主色（珊瑚），其余用 on-surface-variant
    val sundayColor = MaterialTheme.colorScheme.primary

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
    // 今天+选中：主色外发光（弱）
    val todayGlow = if (isTodaySelected) {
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
            .scale(scale)
            .then(todayGlow)
            // M3 用色调高度而非阴影表达层级；今天+选中态靠 primary 实底 + ring 区分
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
        // 今天+选中：内侧白色半透明 ring
        if (isTodaySelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            )
        }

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

        // 右上角：已记录对勾（白色圆底 + 主色勾）
        if (day.record?.flowLevel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.cal_recorded),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(10.dp)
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
    val tertiary = MaterialTheme.colorScheme.tertiary
    val primaryFixedDim = MaterialTheme.colorScheme.primaryFixedDim

    val calendarColors = MaterialThemeCalendarColors
    val periodColor = calendarColors.period
    val predictedPeriodColor = calendarColors.predictedPeriod
    val ovulationColor = calendarColors.ovulation
    val fertileColor = calendarColors.fertile
    val lutealColor = calendarColors.luteal

    // 先获取基础背景色（非今天、非选中状态）
    // 视觉层级：已记录经期 > 预测经期 > 排卵/易孕 > 黄体期，预测区域用更淡背景 + 虚线框区分
    val baseState = when {
        day.dayType == CalendarDayType.PERIOD -> {
            CellColors(
                container = periodColor.copy(alpha = 0.85f),
                text = onSurface,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
        day.isPredictedPeriod -> {
            CellColors(
                container = predictedPeriodColor.copy(alpha = 0.6f),
                text = onSurface,
                border = primaryFixedDim,
                borderWidth = 1.dp,
            )
        }
        day.dayType == CalendarDayType.OVULATION -> {
            CellColors(
                container = ovulationColor.copy(alpha = 0.5f),
                text = tertiary,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
        day.dayType == CalendarDayType.FERTILE -> {
            CellColors(
                container = fertileColor.copy(alpha = 0.35f),
                text = onSurface,
                border = Color.Transparent,
                borderWidth = 0.dp,
            )
        }
        day.dayType == CalendarDayType.LUTEAL -> {
            CellColors(
                container = lutealColor.copy(alpha = 0.35f),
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

    // 叠加今天和选中状态
    return when {
        day.isToday && isSelected -> {
            // 今天 + 选中：Primary实底 + 白色描边 ring，与未选中的今天区分明显
            CellColors(
                container = primary,
                text = onPrimary,
                border = onPrimary,
                borderWidth = 2.dp,
            )
        }
        day.isToday -> {
            // 今天（未选中）：透明底 + Primary边框（outline 风格），选中时才有实底填充
            CellColors(
                container = Color.Transparent,
                text = primary,
                border = primary,
                borderWidth = 2.dp,
            )
        }
        isSelected -> {
            // 选中（非今天）：普通日叠加 Primary 淡填充，有色底保持原背景 + Primary 边框
            CellColors(
                container = if (baseState.container == Color.Transparent) {
                    primary.copy(alpha = 0.15f)
                } else {
                    baseState.container
                },
                text = baseState.text,
                border = primary,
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
    val periodColor = calendarColors.period
    val predictedPeriodColor = calendarColors.predictedPeriod
    val ovulationColor = calendarColors.ovulation
    val lutealColor = calendarColors.luteal

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LegendItem(color = periodColor, label = stringResource(R.string.cal_period), isPredicted = false)
            LegendItem(color = predictedPeriodColor, label = stringResource(R.string.cal_predicted_period), isPredicted = true)
            LegendItem(color = ovulationColor, label = stringResource(R.string.cal_legend_ovulation_fertile), isPredicted = false)
            LegendItem(color = lutealColor, label = stringResource(R.string.cal_luteal_short), isPredicted = false)
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, isPredicted: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (isPredicted) color.copy(alpha = 0.6f) else color)
                .then(
                    if (isPredicted) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.primaryFixedDim,
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

// ==================== 空选择状态卡片 ====================

@Composable
fun EmptySelectionCard(modifier: Modifier = Modifier) {
    val auraColor = MaterialTheme.colorScheme.primary
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = AuraCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(auraColor.copy(alpha = 0.12f), auraColor.copy(alpha = 0f)),
                            startY = 0f,
                            endY = 28.dp.toPx()
                        )
                    )
                }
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
