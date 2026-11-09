package com.example.periodvibe.ui.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.periodvibe.ui.glass.GlassButton
import com.example.periodvibe.ui.glass.GlassTextButton
import com.example.periodvibe.ui.glass.GlassButtonTone
import com.example.periodvibe.ui.glass.GlassButtonVariant
import com.example.periodvibe.ui.glass.LocalGlassButtonContentColor
import com.example.periodvibe.ui.glass.plainGlassWash
import java.time.Period
import java.time.format.DateTimeFormatter
import com.example.periodvibe.utils.AppDateFormats

// ============================================================================
// 选中日详情卡（design-preview/calendar-apple-preview.html 的 .detail-card）：
// 22dp 白卡 = 日期大标题 + 相位副标题（彩点），下接**纵向排列的操作按钮**
// （记录/编辑、开始周期 = Filled 主色大按钮；结束周期 = 弹窗取消钮同款的浅玻璃片——
// 单选项与双选项同一形态）。此前是分组列表行样式，但这些行本质就是按钮，直接按按钮做。
// 未选中时为引导行（.empty-detail）。无数据（hasData=false）时为同一日期头 +
// 「选择下方操作开始记录」副标题 + 开始周期按钮（日期数字只在标题出现一次）。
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
            // 无数据：日期头 + 开始周期按钮（OUT_CYCLE_NO_RECORD 上下文）
            // 内容层纵向内缩（大圆角卡的光学边，见 CardContentInset）：本卡是三分支结构，
            // 每个分支的内容各自包一层——头部与末枚按钮都在这条卡边之内，漏一处就是"角还是挤的"
            Column(modifier = Modifier.padding(vertical = CardContentInset)) {
                NoDataContextHeader(day = day, metrics = metrics)
                DetailActionArea(metrics = metrics) {
                    DetailActionButton(
                        text = stringResource(R.string.cal_start_cycle),
                        icon = Icons.Outlined.Add,
                        onClick = onNewCycleClick,
                        metrics = metrics
                    )
                }
            }
            return@Card
        }

        // 有数据：日期头 + 相位副标题 + 操作按钮（整段内容层纵向内缩，同上）
        Column(modifier = Modifier.padding(vertical = CardContentInset)) {
            DetailHeader(day = day, activeCycle = activeCycle, metrics = metrics)
            val hasPeriodRecord = day.record?.isPeriod == true
            val hasActiveCycle = activeCycle?.isCurrentCycle == true && day.date >= activeCycle.startDate

            // 操作区 = 纵向大按钮（此前是分组列表行 + 分隔线）：单选项与双选项同一形态
            DetailActionArea(metrics = metrics) {
                if (activeCycle == null && !hasDataBranch(day, activeCycle)) {
                    // 周期外且无记录：开始周期
                    DetailActionButton(
                        text = stringResource(R.string.cal_start_cycle),
                        icon = Icons.Outlined.Add,
                        onClick = onNewCycleClick,
                        metrics = metrics
                    )
                } else {
                    // 记录 / 编辑按钮
                    DetailActionButton(
                        text = stringResource(
                            if (hasPeriodRecord) R.string.cal_edit_record else R.string.cal_record_today
                        ),
                        icon = Icons.Rounded.WaterDrop,
                        onClick = { if (hasPeriodRecord) onEditClick() else onRecordClick() },
                        metrics = metrics
                    )
                    // 结束周期按钮：仅当前处于活动周期内（与原 SmartActionCard 行为一致）。
                    // 次级动作 = 弹窗取消按钮同款（浅玻璃片 + 墨字）；图标与首页顶栏的
                    // 结束动作同款（停止方块），破坏性确认交给点击后的警示框
                    if (hasActiveCycle) {
                        DetailTextActionButton(
                            text = stringResource(R.string.cal_end_cycle),
                            icon = Icons.Rounded.Stop,
                            onClick = onEndCycleClick,
                            metrics = metrics
                        )
                    }
                }
            }
        }
    }
}

/**
 * 次级操作按钮（结束周期）：**弹窗取消按钮同款**——Plain 浅玻璃片 + 主题墨字
 * （`plainGlassWash()`），按压只把底色换成 12% 灰（与设置行按压底色同一支），
 * 不缩放、玻璃不亮（`elastic = false` + `pressScale = 1f` + `pressResponse = false`，
 * 见 IosAlertActionButton 的说明）。主操作由 Filled 大按钮承担，次级动作这档最轻。
 */
@Composable
private fun DetailTextActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // 取消片按压配方（IosAlert.PressedCancelWashAlpha）：未按下 = 浅玻璃片，按下 = 12% 墨色
    val wash by animateColorAsState(
        targetValue = if (pressed) {
            colors.onSurface.copy(alpha = 0.12f)
        } else {
            plainGlassWash()
        },
        animationSpec = tween(120),
        label = "detailActionWash"
    )
    GlassButton(
        onClick = onClick,
        variant = GlassButtonVariant.Plain,
        tone = GlassButtonTone.Neutral,
        modifier = Modifier.fillMaxWidth(),
        height = metrics.rowMinHeight,
        wash = wash,
        elastic = false,
        pressScale = 1f,
        pressResponse = false,
        interactionSource = source,
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LocalGlassButtonContentColor.current,
            modifier = Modifier.size(metrics.rowIconTileSize)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = metrics.rowTextSize,
                letterSpacing = 0.sp
            ),
            fontWeight = FontWeight.Medium,
            color = LocalGlassButtonContentColor.current,
            maxLines = 1
        )
    }
}

// 有数据分支判定：选中日在活动周期内，或周期外但已有记录
private fun hasDataBranch(day: CalendarDay.Data, activeCycle: Cycle?): Boolean {
    val isInCycle = activeCycle != null && activeCycle.isCurrentCycle && day.date >= activeCycle.startDate
    val hasRecord = day.record?.flowLevel != null
    return isInCycle || hasRecord
}

// 无数据头：日期大标题 + 「选择下方操作开始记录」副标题（与有数据头同一版式，
// 日期数字只在标题出现一次——左侧大圆数字与标题日期重复，已删）
@Composable
private fun NoDataContextHeader(
    day: CalendarDay.Data,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { AppDateFormats.monthDayWeekdayFormatter(locale) }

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
        Text(
            text = stringResource(R.string.cal_cycle_start_hint),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = metrics.detailSubFontSize,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 3.dp)
        )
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

// 操作区：按钮间的纵向间距——整卡宽大按钮自己的呼吸（无分隔线）
private val ActionButtonGap = 10.dp

/**
 * 操作按钮区：把调用处给出的若干 [DetailActionButton] 纵向排开（单/双选项同一形态）。
 * 按钮整卡宽（fillMaxWidth），间距 [ActionButtonGap]——不用分隔线，按钮自己读得出边界。
 */
@Composable
private fun DetailActionArea(
    metrics: CalendarMetrics,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = metrics.actionAreaHPadding,
                end = metrics.actionAreaHPadding,
                top = metrics.actionAreaTopPadding,
                bottom = metrics.actionAreaBottomPadding
            ),
        verticalArrangement = Arrangement.spacedBy(ActionButtonGap)
    ) {
        content()
    }
}

/**
 * 操作大按钮：整卡宽的 [GlassTextButton]，Filled 主色实底 + 白字（前置图标同色）。
 * 高度/字号/图标档沿用原操作行的度量（rowMinHeight / rowTextSize / rowIconTileSize），
 * 视觉份量与原行同档，只是从"列表行"换成了"按钮"。
 */
@Composable
private fun DetailActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    metrics: CalendarMetrics = CalendarMetrics.Default
) {
    GlassTextButton(
        text = text,
        onClick = onClick,
        variant = GlassButtonVariant.Filled,
        tone = GlassButtonTone.Accent,
        modifier = Modifier.fillMaxWidth(),
        height = metrics.rowMinHeight,
        fontSize = metrics.rowTextSize,
        iconSize = metrics.rowIconTileSize,
        leadingIcon = icon
    )
}

