package com.example.periodvibe.ui.calendar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.PillShape
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.utils.AppDateFormats
import com.example.periodvibe.ui.components.rememberPressScale

// ============================================================================
// iOS 日历语汇（design-preview/calendar-apple-preview.html）：
// 月历直接铺在分组背景上（无外卡/描边）；星期行小号正字距灰字、周日红；
// 相位用"事件点"隐喻——排卵/易孕/黄体在数字下打彩点，经期实底圆、预测经期半透明圆；
// 今天/选中为间隔环（背景色 gap + 主色环）；已记录日期带白底对勾徽标；按下即缩放反馈。
// ============================================================================

// 日期气泡与标记尺寸已随 CalendarMetrics 三机位度量（预览 .bubble/.dot/.badge）
// 间隔环：背景色 gap 2dp + 主色环（今天 1.5dp / 选中 2dp / 今天且选中 2.5dp）
private val RING_GAP = 2.dp

// 月份头部高度（悬浮材质层；预览 .cal-header 内容区）与底缘渐隐高度（::after 12px）
val CALENDAR_HEADER_HEIGHT = 52.dp
val CALENDAR_HEADER_FADE_HEIGHT = 12.dp

// 头部材质：完全不透明纯色（内容从其下滚过但不可透见；无磨砂模糊）
@Composable
fun calendarHeaderBackground(): Color =
    MaterialTheme.colorScheme.surfaceContainer

// 头部底缘渐隐（与 FrostedTopBar 同源的 7% 雾边，替代分割线；
// 深色曾按预览稿用 45% 白，压在深色内容上亮成一条白带，收敛为全站同值）
@Composable
fun calendarHeaderFadeColor(): Color =
    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)

// ==================== 月份头部 ====================

@Composable
fun CalendarMonthHeader(
    yearMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    // 翻页偏移（-1..1）：月名随偏移交叉淡入 + 平移（预览 §7 空间一致）
    pageOffsetFraction: Float = 0f,
    showTodayButton: Boolean = false,
    onTodayClick: () -> Unit = {},
    // 历史入口：顶栏移除后收纳到月头部右端（透明圆钮，与箭头同款按压反馈）
    onHistoryClick: (() -> Unit)? = null,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HeaderChevron(
            icon = Icons.Rounded.ChevronLeft,
            contentDescription = stringResource(R.string.cal_prev_month),
            onClick = onPreviousMonth
        )

        // 月名 + 年份基线行：24sp Bold 负字距 + 15sp SemiBold 浅色
        val fade = (1f - kotlin.math.abs(pageOffsetFraction) * 1.4f).coerceIn(0f, 1f)
        Row(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    alpha = fade
                    translationX = -pageOffsetFraction * 26f.dp.toPx()
                }
                .padding(start = 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = yearMonth.month.getDisplayName(
                    TextStyle.FULL,
                    LocalConfiguration.current.locales[0]
                ),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = metrics.monthTitleFontSize,
                    lineHeight = 28.sp,
                    letterSpacing = (-0.45).sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = yearMonth.year.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = metrics.monthYearFontSize,
                    letterSpacing = 0.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        HeaderChevron(
            icon = Icons.Rounded.ChevronRight,
            contentDescription = stringResource(R.string.cal_next_month),
            onClick = onNextMonth
        )

        // 今天胶囊：离开当前月时出现；隐藏时保留占位（预览 .today-btn.hidden 仍占布局，箭头位置不跳）
        val pillAlpha by animateFloatAsState(
            targetValue = if (showTodayButton) 1f else 0f,
            animationSpec = tween(180),
            label = "todayPillAlpha"
        )
        val pillScale by animateFloatAsState(
            targetValue = if (showTodayButton) 1f else 0.8f,
            animationSpec = tween(180),
            label = "todayPillScale"
        )
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = pillAlpha
                scaleX = pillScale
                scaleY = pillScale
            }
        ) {
            TodayPill(onClick = onTodayClick, enabled = showTodayButton)
        }

        if (onHistoryClick != null) {
            HeaderChevron(
                icon = Icons.Rounded.History,
                contentDescription = stringResource(R.string.history_title),
                onClick = onHistoryClick,
                iconSize = 24.dp
            )
        }
    }
}

// 透明圆形箭头钮：主色 chevron，按压缩放 0.86 + tint 底（预览 .chev）
@Composable
private fun HeaderChevron(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    iconSize: androidx.compose.ui.unit.Dp = 36.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale = rememberPressScale(interaction, 0.86f, true, tween(100))
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (pressed) {
                    // 导航动作色 = iOS systemBlue（色彩体系中的 secondary）
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.secondary,
            // 预览 chevron 为 11x18 的自绘 path（glyph 撑满 viewBox）；Material chevron 的
            // glyph 仅占 viewport 的 7.4x12（/24），故放大 viewport 到 36dp 使 glyph ≈ 11x18
            modifier = Modifier.size(iconSize)
        )
    }
}

// 今天胶囊按钮：tint-soft 底 + 主色文字（预览 .today-btn）
@Composable
private fun TodayPill(onClick: () -> Unit, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.9f, enabled, tween(100))
    val isDark = isDarkTheme()
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = PillShape,
        // 导航动作色 = iOS systemBlue（色彩体系中的 secondary）
        color = MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.16f else 0.10f),
        contentColor = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Text(
            text = stringResource(R.string.cal_today),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 14.sp,
                letterSpacing = 0.sp
            ),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp)
        )
    }
}

// ==================== 日历网格 ====================

@Composable
fun CalendarGrid(
    yearMonth: YearMonth,
    days: List<CalendarDay>,
    selectedDate: java.time.LocalDate?,
    onDateClick: (java.time.LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    // 无外卡：月历直接铺在分组背景上（预览 .month-grid）
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.gridHPadding)
    ) {
        WeekdayHeader(metrics = metrics)
        CalendarDaysGrid(
            days = days,
            selectedDate = selectedDate,
            onDateClick = onDateClick,
            metrics = metrics
        )
    }
}

@Composable
private fun WeekdayHeader(
    modifier: Modifier = Modifier,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    // 星期文案数组分语言资源（AppDateFormats 管格式化 pattern，数组资源在此）
    val isChinese = LocalConfiguration.current.locales[0].language == Locale.CHINESE.language
    val weekdays = if (isChinese) {
        stringArrayResource(R.array.cal_weekdays_cn).toList()
    } else {
        stringArrayResource(R.array.cal_weekdays_en).toList()
    }
    // 周日：中文数组首位（日），英文数组末位（S）
    val sundayIndex = if (isChinese) 0 else weekdays.lastIndex
    // iOS 星期行：小号 Bold 正字距灰字，周日红
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f)
    // 文字取 sundayInk：原 #FF3B30 当 11sp 文字压在卡面上只有 3.55:1（点/徽标等填充仍用原色）
    val sundayColor = MaterialThemeCalendarColors.sundayInk

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        weekdays.forEachIndexed { index, weekday ->
            Text(
                text = weekday,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = metrics.weekdayFontSize,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                ),
                color = if (index == sundayIndex) sundayColor else faint,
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
    modifier: Modifier = Modifier,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    Column(modifier = modifier.fillMaxWidth()) {
        val rows = remember(days) { days.chunked(7) }

        rows.forEach { rowDays ->
            Row(modifier = Modifier.fillMaxWidth()) {
                rowDays.forEach { day ->
                    CalendarDayCell(
                        day = day,
                        isSelected = day is CalendarDay.Data && selectedDate == day.date,
                        onClick = { if (day is CalendarDay.Data) onDateClick(day.date) },
                        modifier = Modifier.weight(1f / 7),
                        metrics = metrics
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
    modifier: Modifier = Modifier,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    when (day) {
        is CalendarDay.Empty -> {
            Spacer(modifier = modifier.then(cellSizing(metrics)))
        }
        is CalendarDay.Data -> {
            DayContent(
                day = day,
                isSelected = isSelected,
                onClick = onClick,
                modifier = modifier,
                metrics = metrics
            )
        }
    }
}

// 格子纵向尺寸：横屏固定行高（放弃 1:1，6 行月份一屏放尽）；其余维持正方形
private fun cellSizing(metrics: CalendarMetrics): Modifier =
    metrics.cellHeight?.let { Modifier.height(it) } ?: Modifier.aspectRatio(1f)

@Composable
private fun DayContent(
    day: CalendarDay.Data,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    val isDark = isDarkTheme()
    val calendarColors = MaterialThemeCalendarColors
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    // 相位事件点：排卵/易孕紫点、黄体蓝点（预览 .dot）
    val dotColor: Color? = when (day.dayType) {
        CalendarDayType.OVULATION, CalendarDayType.FERTILE -> calendarColors.ovulation
        CalendarDayType.LUTEAL -> calendarColors.luteal
        else -> null
    }

    // 气泡底色：经期实底 / 预测经期半透明 / 其余透明（选中且无底色时补 sel-tint）
    val baseBg: Color = when {
        day.dayType == CalendarDayType.PERIOD -> calendarColors.period
        day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD ->
            primary.copy(alpha = if (isDark) 0.30f else 0.32f)
        else -> Color.Transparent
    }
    val selTint = primary.copy(alpha = if (isDark) 0.18f else 0.12f)
    // 今天恒为实底主色（预览 .cell.today 覆盖相位底色）；其余按相位/选中态
    val bubbleBg = when {
        day.isToday -> primary
        baseBg != Color.Transparent -> baseBg
        isSelected -> selTint
        else -> Color.Transparent
    }

    // 数字色：经期/今天白字；周日（无相位底色）红字；其余正文色。
    // 周日是文字不是色块，取 sundayInk（原色当 15sp 数字只有 3.55:1）
    val isSunday = day.date.dayOfWeek == DayOfWeek.SUNDAY
    val textColor: Color = when {
        day.dayType == CalendarDayType.PERIOD || day.isToday -> Color.White
        baseBg != Color.Transparent -> onSurface
        isSunday -> calendarColors.sundayInk
        else -> onSurface
    }

    // 间隔环宽度：今天 1.5dp / 选中 2dp / 今天且选中 2.5dp
    val ringWidth = when {
        day.isToday && isSelected -> 2.5.dp
        isSelected -> 2.dp
        day.isToday -> 1.5.dp
        else -> 0.dp
    }

    // 按下即反馈（§1）：气泡 pointerdown 瞬间缩放 0.86
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val bubbleScale = rememberPressScale(interaction, 0.86f, true, tween(90))

    // 无障碍描述（今天/经期状态）
    val stateDescriptionText = listOfNotNull(
        if (day.isToday) stringResource(R.string.cal_today) else null,
        if (day.record?.flowLevel != null) stringResource(R.string.cal_period) else null
    ).takeIf { it.isNotEmpty() }?.joinToString("，").orEmpty()

    Box(
        modifier = modifier
            .then(cellSizing(metrics))
            .semantics {
                role = Role.Button
                selected = isSelected
                stateDescription = stateDescriptionText
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // 间隔环：显式尺寸容器 + 气泡居中其内，环与气泡同心；相位点作为列的下一项排在环外下方。
            // 环独立成先绘制的子节点：Modifier.border 画在内容之上，挂在容器上会压住后画的已记录徽标
            val bubbleSize = metrics.bubbleSize
            val ringOuter = bubbleSize + (RING_GAP + ringWidth) * 2
            Box(
                modifier = Modifier
                    .size(if (ringWidth > 0.dp) ringOuter else bubbleSize),
                contentAlignment = Alignment.Center
            ) {
                if (ringWidth > 0.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = ringWidth,
                                color = primary,
                                shape = CircleShape
                            )
                    )
                }
                // 锚定层 = 气泡尺寸：徽标自该层右上角溢出，不影响环/气泡同心
                Box(modifier = Modifier.size(bubbleSize)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = bubbleScale
                                scaleY = bubbleScale
                            }
                            .clip(CircleShape)
                            .background(bubbleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day.dayOfMonth.toString(),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = metrics.bubbleFontSize,
                                lineHeight = 18.sp,
                                letterSpacing = 0.sp
                            ),
                            fontWeight = when {
                                day.isToday -> FontWeight.Bold
                                day.dayType == CalendarDayType.PERIOD -> FontWeight.SemiBold
                                else -> FontWeight.Medium
                            },
                            color = textColor
                        )
                    }
                    // 已记录徽标：白圆底 + 经期色对勾，骑跨气泡右上角（预览 .badge）
                    if (day.record != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 2.5.dp, y = (-3).dp)
                                .size(metrics.badgeSize)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.cal_recorded),
                                // 小图形压在白色徽标底上：原经期色只有 3.65:1，取文字安全变体
                                tint = calendarColors.periodInk,
                                modifier = Modifier.size(metrics.badgeIconSize)
                            )
                        }
                    }
                }
            }
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(metrics.dotSize)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

// ==================== 图例 ====================

// 图例行：圆点 + 二级文字（预览 .legend）
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarLegend(
    modifier: Modifier = Modifier,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    val calendarColors = MaterialThemeCalendarColors
    val isDark = isDarkTheme()
    val primary = MaterialTheme.colorScheme.primary

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LegendDot(
            color = calendarColors.period,
            label = stringResource(R.string.cal_period),
            metrics = metrics
        )
        LegendDot(
            color = primary.copy(alpha = if (isDark) 0.30f else 0.32f),
            label = stringResource(R.string.cal_predicted_period),
            metrics = metrics
        )
        LegendDot(
            color = calendarColors.ovulation,
            label = stringResource(R.string.cal_legend_ovulation_fertile),
            metrics = metrics
        )
        LegendDot(
            color = calendarColors.luteal,
            label = stringResource(R.string.cal_legend_luteal),
            metrics = metrics
        )
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(metrics.legendDotSize)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = metrics.legendFontSize,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
