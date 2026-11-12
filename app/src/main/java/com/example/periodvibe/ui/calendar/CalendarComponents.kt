package com.example.periodvibe.ui.calendar

import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.glass.rememberPressState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Today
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.PillShape
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.utils.AppDateFormats
import com.example.periodvibe.ui.glass.rememberPressScale
import com.example.periodvibe.ui.glass.GlassAction
import com.example.periodvibe.ui.glass.GlassActionGroup
import com.example.periodvibe.ui.glass.NavGlassActionGap
import com.example.periodvibe.ui.glass.rememberTopBarBlurMaterial
import com.example.periodvibe.ui.glass.FrostedTopBar

// ============================================================================
// iOS 日历语汇（design-preview/calendar-apple-preview.html）：
// 月历直接铺在分组背景上（无外卡/描边）；星期行小号正字距灰字、周日红；
// 相位用"事件点"隐喻——排卵/易孕/黄体在数字下打彩点，经期实底圆、预测经期半透明圆；
// 今天/选中为间隔环（背景色 gap + 主色环）；已记录日期带白底对勾徽标；按下即缩放反馈。
// ============================================================================

// 日期气泡与标记尺寸已随 CalendarMetrics 三机位度量（预览 .bubble/.dot/.badge）
// 间隔环：背景色 gap 2dp + 主色环（今天 1.5dp / 选中 2dp / 今天且选中 2.5dp）
private val RING_GAP = 2.dp

// 月份头部的**材质带**高度（悬浮层；预览 .cal-header 内容区）：状态栏 inset 之下
// 从屏顶一直到网格上方。行内玻璃件与 3 点浮层钮走标准导航带 AppTopBarHeight（46），
// 本值多出来的部分只是月名下方的留白——网格起点按它算，故不随行高变化
// 与模糊带下探高度（原底缘渐隐带高度，预览 ::after 12px）：渐隐并入进度模糊带
val CALENDAR_HEADER_HEIGHT = 52.dp
val CALENDAR_HEADER_BLUR_EXTENSION = 12.dp

/** 月头部行的水平内边距（头部玻璃件到屏边的留白）：3 点浮层钮的锚点按同一档对齐。
 *  取 12dp = FrostedTopBar 槽位行的内边距（首页/历史/统计等页玻璃钮的同一道留白）
 *  = 日历网格的 gridHPadding，三处同档后各页顶栏右端的圆钮与内容列才在同一条竖线上。 */
val CalendarHeaderHPadding = 12.dp

/** 头部行内相邻件（翻月胶囊 / 月名 / 动作胶囊）的间距：预览 .cal-header 的 4dp。
 *  3 点浮层钮不走本档——它与相邻动作胶囊的距离按全站顶栏档 [NavGlassActionGap] 留，
 *  见 [CalendarMonthHeader] 的槽位宽度。 */
private val CalendarHeaderItemGap = 4.dp

// 头部材质 = FrostedTopBar.rememberTopBarBlurMaterial 的清玻璃条（无实底色），
// 见 CalendarScreen.FloatingMonthHeader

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
    // 历史入口：顶栏移除后收纳到月头部右端（与"下一月/今天"同组，见下）
    onHistoryClick: (() -> Unit)? = null,
    /**
     * 右端预留的浮层槽位宽：3 点钮是**页面浮层**里画的（它展开后就是整张菜单，
     * 不能困在这条 header 行里），这里只撑出位置，保证浮层圆钮与行内动作同一条竖线
     */
    trailingSlotWidth: Dp = 0.dp,
    metrics: CalendarMetrics = CalendarMetrics.Default,
    // 玻璃导航件（翻月钮 / 今天 / 历史）的采样源：页面滚动体。缺省自建——
    // 预览/单测里没有源节点，玻璃退化为纯材质（不着色采样）
    hazeState: HazeState = rememberHazeState()
) {
    // 头部玻璃件（翻月胶囊 / 今天 / 历史圆钮）的采样源 = 页面滚动体，由宿主经
    // LocalPageHazeState 一并下发（见 CalendarScreen.FloatingMonthHeader，手法同 FrostedTopBar）：
    // 单动作档会退化成只读该 CompositionLocal 的 GlassIconButton，没有这层下发它取到的
    // 是 NavHost 兜底源（玻璃件画在该源内部，取不到祖先源）→ 读成一片实色。
    Row(
        modifier = modifier
            .fillMaxWidth()
            // 横屏时挖孔转到侧边、正压在这一行的高度上：翻月钮 / 今天 / 历史 统统内缩让开
            // （竖屏横向 inset 为 0，行为不变）。模糊材质层不在这里，仍然通栏。
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = CalendarHeaderHPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CalendarHeaderItemGap)
    ) {
        // 翻月：上/下月箭头是一对，合并进同一枚玻璃胶囊（GlassActionGroup），留在月名左侧
        GlassActionGroup(
            hazeState = hazeState,
            iconSize = CalendarChevronIconSize,
            actions = listOf(
                GlassAction(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.cal_prev_month),
                    onClick = onPreviousMonth
                ),
                GlassAction(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.cal_next_month),
                    onClick = onNextMonth
                )
            )
        )

        // 月名 + 年份基线行：24sp Bold 负字距 + 15sp SemiBold 浅色。
        // 窄屏（右端多了 3 点钮的槽位）先让年份退场，月份才是主信息；
        // 月份给 weight(fill=false)，真到极限也是自己省略，不会横向压到右端的玻璃钮、
        // 也不会把年份挤成竖排（此前年份没有 maxLines，被压窄后逐字换行）
        val fade = (1f - kotlin.math.abs(pageOffsetFraction) * 1.4f).coerceIn(0f, 1f)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    alpha = fade
                    translationX = -pageOffsetFraction * 26f.dp.toPx()
                }
                .padding(start = 4.dp)
        ) {
            // 完整标题行约 160dp：低于这个宽度年份先隐藏
            val showYear = maxWidth >= 165.dp
            Row(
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showYear) {
                    Text(
                        text = yearMonth.year.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = metrics.monthYearFontSize,
                            letterSpacing = 0.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }

        // 动作组：今天 / 历史 合并进另一枚玻璃胶囊（月名右侧）。
        // 两项都不可用时整组不出现（避免留一枚空玻璃壳）
        if (showTodayButton || onHistoryClick != null) {
            GlassActionGroup(
                hazeState = hazeState,
                actions = listOfNotNull(
                    // 今天：离开当前月时出现。组内不保留占位（预留空槽会在玻璃中央留一个洞），
                    // 由组统一做横向展开/收拢；箭头在另一枚胶囊里，位置完全不受影响
                    GlassAction(
                        icon = Icons.Rounded.Today,
                        contentDescription = stringResource(R.string.cal_today),
                        onClick = onTodayClick,
                        visible = showTodayButton
                    ),
                    onHistoryClick?.let { onClick ->
                        GlassAction(
                            icon = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.history_title),
                            onClick = onClick
                        )
                    }
                )
            )
        }

        // 3 点浮层钮的位置（浮层由页面画，这里只留空）。
        // 槽位比圆钮本身宽出"全站档 − 本行间距"这一条缝：3 点钮按屏边绝对定位
        // （见 CalendarScreen 的 GlassMenu），槽位只是替它占位，与相邻动作胶囊的距离
        // 只能由槽宽补——补足后与首页右端"动作胶囊 + 8dp + 圆钮"逐像素同档
        if (trailingSlotWidth > 0.dp) {
            Spacer(
                modifier = Modifier.width(
                    trailingSlotWidth + (NavGlassActionGap - CalendarHeaderItemGap)
                )
            )
        }
    }
}

// 翻月 chevron 的绘制尺寸：Material chevron 的 glyph 只占 viewport 的 ~1/3，
// 玻璃钮里用 28dp viewport 才得到 iOS 档的箭头大小（原自绘 path 为 11x18）
private val CalendarChevronIconSize = 28.dp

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
