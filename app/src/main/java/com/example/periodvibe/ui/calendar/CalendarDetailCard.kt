package com.example.periodvibe.ui.calendar

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.CardContentInset
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.primaryInk
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.example.periodvibe.utils.AppDateFormats
import com.example.periodvibe.ui.components.rememberPressScale

// ============================================================================
// 选中日详情卡（design-preview/calendar-apple-preview.html 的 .detail-card）：
// 22dp 白卡 = 日期大标题 + 相位副标题（彩点），下接分组列表行（记录/编辑、结束周期、
// 开始周期），行样式复用首页 iOS 分组行。未选中时为引导行（.empty-detail）。
// 无数据（hasData=false）时为 hero-num 头 + 「选择下方操作开始记录」+ 开始周期行。
// ============================================================================

@Composable
fun CalendarDetailCard(
    day: CalendarDay.Data?,
    activeCycle: Cycle?,
    onRecordClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onNewCycleClick: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasData: Boolean = true,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = metrics.cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        // 动作行的主色文字/图标取 primaryInk：原 primary 当 15sp 标题只有 3.65:1、
        // 当 12% tint 底上的图标只有 2.78:1（点/底块等填充仍用 primary 原色）
        val actionInk = primaryInk()
        if (day == null) {
            // 未选中：引导行（.empty-detail）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = metrics.emptyPadV, horizontal = metrics.emptyPadH),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.cal_empty_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = metrics.emptyTitleFontSize,
                            letterSpacing = (-0.15).sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.cal_empty_hint),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = metrics.emptyHintFontSize,
                            letterSpacing = 0.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            return@Card
        }

        if (!hasData) {
            // 无数据：hero-num 头 + 开始周期行（OUT_CYCLE_NO_RECORD 上下文）
            // 内容层纵向内缩（大圆角卡的光学边，见 CardContentInset）：本卡是三分支结构，
            // 每个分支的内容各自包一层——头部与末行都在这条卡边之内，漏一处就是"角还是挤的"
            Column(modifier = Modifier.padding(vertical = CardContentInset)) {
                NoDataContextHeader(day = day, metrics = metrics)
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline
                )
                DetailActionRow(
                    icon = Icons.Outlined.Add,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.cal_start_cycle),
                    titleColor = actionInk,
                    titleBold = true,
                    onClick = onNewCycleClick,
                    metrics = metrics
                )
            }
            return@Card
        }

        // 有数据：日期头 + 相位副标题 + 操作行（整段内容层纵向内缩，同上）
        Column(modifier = Modifier.padding(vertical = CardContentInset)) {
            DetailHeader(day = day, activeCycle = activeCycle, metrics = metrics)
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outline
            )
            val hasPeriodRecord = day.record?.isPeriod == true
            val hasActiveCycle = activeCycle?.isCurrentCycle == true && day.date >= activeCycle.startDate
            val destructive = destructiveColor()

            if (activeCycle == null && !hasDataBranch(day, activeCycle)) {
                // 周期外且无记录：开始周期
                DetailActionRow(
                    icon = Icons.Outlined.Add,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.cal_start_cycle),
                    titleColor = actionInk,
                    titleBold = true,
                    onClick = onNewCycleClick,
                    metrics = metrics
                )
            } else {
                // 记录 / 编辑行
                DetailActionRow(
                    icon = Icons.Rounded.WaterDrop,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = stringResource(
                        if (hasPeriodRecord) R.string.cal_edit_record else R.string.cal_record_today
                    ),
                    titleColor = MaterialTheme.colorScheme.onSurface,
                    onClick = { if (hasPeriodRecord) onEditClick() else onRecordClick() },
                    metrics = metrics
                )
                // 结束周期行：仅当前处于活动周期内（与原 SmartActionCard 行为一致）
                if (hasActiveCycle) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                    DetailActionRow(
                        icon = Icons.Outlined.Close,
                        iconTint = destructive,
                        title = stringResource(R.string.cal_end_cycle),
                        titleColor = destructive,
                        onClick = onEndCycleClick,
                        metrics = metrics
                    )
                }
            }
        }
    }
}

// 有数据分支判定：选中日在活动周期内，或周期外但已有记录
private fun hasDataBranch(day: CalendarDay.Data, activeCycle: Cycle?): Boolean {
    val isInCycle = activeCycle != null && activeCycle.isCurrentCycle && day.date >= activeCycle.startDate
    val hasRecord = day.record?.flowLevel != null
    return isInCycle || hasRecord
}

@Composable
private fun destructiveColor(): Color = MaterialTheme.colorScheme.error

// 无数据头：圆形大号日期 + 日期副行 + 「选择下方操作开始记录」
@Composable
private fun NoDataContextHeader(
    day: CalendarDay.Data,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { AppDateFormats.monthDayWeekdayFormatter(locale) }
    val track = MaterialTheme.colorScheme.surfaceVariant
    val primary = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(metrics.heroNumSize)
                .clip(CircleShape)
                .background(track),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = metrics.heroNumFontSize,
                    lineHeight = 24.sp,
                    letterSpacing = 0.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = primary
            )
        }
        Column {
            Text(
                text = day.date.format(formatter),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = metrics.detailSubFontSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.cal_cycle_start_hint),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = metrics.emptyTitleFontSize,
                    letterSpacing = (-0.15).sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

// 有数据头：日期大标题 + 相位彩点副标题（周期内附「周期第 N 天」）
@Composable
private fun DetailHeader(
    day: CalendarDay.Data,
    activeCycle: Cycle?,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { AppDateFormats.monthDayWeekdayFormatter(locale) }
    val calendarColors = MaterialThemeCalendarColors
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)

    // 相位隐喻：与网格事件点同源（预览 PHASE_OF）
    val (phaseName, dotColor) = when {
        day.dayType == CalendarDayType.PERIOD ->
            stringResource(R.string.cal_period) to calendarColors.period
        day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD ->
            stringResource(R.string.cal_predicted_period) to calendarColors.period
        day.dayType == CalendarDayType.OVULATION ->
            stringResource(R.string.cal_legend_ovulation) to calendarColors.ovulation
        day.dayType == CalendarDayType.FERTILE ->
            stringResource(R.string.cal_legend_fertile) to calendarColors.ovulation
        day.dayType == CalendarDayType.LUTEAL ->
            stringResource(R.string.cal_legend_luteal) to calendarColors.luteal
        else -> stringResource(day.phase.displayNameRes()) to faint
    }
    // 周期内附「周期第 N 天 · 相位」
    val cycleDay = if (activeCycle != null && activeCycle.isCurrentCycle && day.date >= activeCycle.startDate) {
        Period.between(activeCycle.startDate, day.date).days + 1
    } else {
        null
    }
    val subText = if (cycleDay != null) {
        stringResource(R.string.cal_cycle_day_phase, cycleDay, phaseName)
    } else {
        phaseName
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = metrics.headHPadding,
                end = metrics.headHPadding,
                top = metrics.headTopPadding,
                bottom = metrics.headBottomPadding
            )
    ) {
        Text(
            text = day.date.format(formatter),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = metrics.detailDateFontSize,
                lineHeight = 25.sp,
                letterSpacing = (-0.3).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.padding(top = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = metrics.detailSubFontSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// 分组列表操作行：图标瓦片 + 标题 + 披露箭头，按压整行缩放 0.98
@Composable
private fun DetailActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    titleColor: Color,
    onClick: () -> Unit,
    titleBold: Boolean = false,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    // 行按压缩放（共享 helper；按压底色为组合反馈仍直接用 pressed）
    val scale = rememberPressScale(
        interaction,
        0.98f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        )
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = metrics.rowMinHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(
                if (pressed) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = metrics.rowHPadding, vertical = metrics.rowVPadding),
        horizontalArrangement = Arrangement.spacedBy(metrics.rowSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 图标瓦片：**实底系统色 + 白色图标**（与首页分组行 / 设置页 AppleIconTile 同一档）。
        // 此前是"12% tint 底 + 同色图标"——粉底粉图那层淡色双重叠，落在白卡上既没有色块的
        // 分量，也读作模板感。
        Box(
            modifier = Modifier
                .size(metrics.rowIconTileSize)
                .clip(RoundedCornerShape(9.dp))
                .background(iconTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = metrics.rowTextSize,
                letterSpacing = 0.sp
            ),
            fontWeight = if (titleBold) FontWeight.SemiBold else FontWeight.Medium,
            color = titleColor,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            // 预览披露符为 8x14 自绘 path（glyph 撑满 viewBox）；Material 箭头 glyph 占
            // viewport 的 6.8x12（/24），放大 viewport 到 28dp 使 glyph ≈ 8x14
            modifier = Modifier.size(28.dp)
        )
    }
}

