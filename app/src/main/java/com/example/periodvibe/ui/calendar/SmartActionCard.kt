@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.example.periodvibe.ui.calendar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CalendarDayType
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.ui.theme.PillShape
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SmartActionCard(
    day: CalendarDay.Data,
    activeCycle: Cycle?,
    onRecordClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onNewCycleClick: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = determineActionContext(day, activeCycle)

    // 选中日期变化时，卡片内容 spring 缩放入场
    val contentScale = remember { Animatable(0.96f) }
    LaunchedEffect(day.date) {
        contentScale.snapTo(0.96f)
        contentScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = contentScale.value
                    scaleY = contentScale.value
                }
                .padding(
                    vertical = AppSpacing.lg,
                    horizontal = AppSpacing.md
                ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            DateHeader(
                day = day,
                context = context,
                activeCycle = activeCycle
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ActionButtons(
                context = context,
                day = day,
                onRecordClick = onRecordClick,
                onEndCycleClick = onEndCycleClick,
                onNewCycleClick = onNewCycleClick,
                onEditClick = onEditClick
            )
        }
    }
}

@Composable
private fun DateHeader(
    day: CalendarDay.Data,
    context: ActionContext,
    activeCycle: Cycle?
) {
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == Locale.CHINESE.language
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(
            if (isChinese) "M月d日" else "MMM d",
            locale
        )
    }
    val subtitle = rememberSubtitle(day, context, activeCycle)
    val calendarColors = MaterialThemeCalendarColors
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // 相色圆日期 hero：记录经期/预测经期/排卵易孕/黄体 各取相色，无相位则中性底
    val (heroContainer, heroContent) = when {
        day.dayType == CalendarDayType.PERIOD ->
            calendarColors.period to Color.White
        day.isPredictedPeriod ->
            calendarColors.predictedPeriod.copy(alpha = if (isDark) 0.75f else 0.50f) to
                if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer
        day.dayType == CalendarDayType.OVULATION || day.dayType == CalendarDayType.FERTILE ->
            calendarColors.ovulation.copy(alpha = 0.38f) to
                if (isDark) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer
        day.dayType == CalendarDayType.LUTEAL ->
            calendarColors.luteal.copy(alpha = 0.38f) to MaterialTheme.colorScheme.onSurface
        else ->
            MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.lg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Leading：52dp 相色圆，日期数字即 hero
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(heroContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                color = heroContent
            )
        }

        // 中间：日期（小字，次级）+ 副标题（大字，主文字）
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = day.date.format(dateFormatter),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Trailing：今天 pill / 预测 pill（相色 tonal）
        if (day.isToday) {
            Surface(
                shape = PillShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.30f else 0.10f),
                tonalElevation = 0.dp
            ) {
                Text(
                    text = stringResource(R.string.cal_today),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else if (day.isPredictedPeriod || day.isPredictedOvulation || day.isPredictedFertile) {
            Surface(
                shape = PillShape,
                color = calendarColors.ovulation.copy(alpha = 0.38f),
                tonalElevation = 0.dp
            ) {
                Text(
                    text = stringResource(R.string.cal_predicted_short),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun rememberSubtitle(
    day: CalendarDay.Data,
    context: ActionContext,
    activeCycle: Cycle?
): String {
    val phaseName = stringResource(day.phase.displayNameRes())
    return when (context) {
        ActionContext.IN_CYCLE_WITH_RECORD,
        ActionContext.IN_CYCLE_NO_RECORD -> {
            val cycleDay = if (activeCycle != null && day.date >= activeCycle.startDate) {
                Period.between(activeCycle.startDate, day.date).days + 1
            } else {
                null
            }
            if (cycleDay != null) {
                "${stringResource(R.string.cal_cycle_day, cycleDay)} · ${stringResource(R.string.cal_current_phase, phaseName)}"
            } else {
                phaseName
            }
        }
        ActionContext.OUT_CYCLE_WITH_RECORD -> {
            day.record?.flowLevel?.let { flowLevel ->
                stringResource(R.string.cal_recorded_flow, stringResource(flowLevel.displayNameRes()))
            } ?: stringResource(R.string.cal_recorded)
        }
        ActionContext.OUT_CYCLE_NO_RECORD -> {
            stringResource(R.string.cal_cycle_start_hint)
        }
    }
}

@Composable
private fun ActionButtons(
    context: ActionContext,
    day: CalendarDay.Data,
    onRecordClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onNewCycleClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val hasPeriodRecord = day.record?.isPeriod == true
    val hasActiveCycle = context == ActionContext.IN_CYCLE_WITH_RECORD ||
        context == ActionContext.IN_CYCLE_NO_RECORD
    val buttonHeight = 48.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        when {
            // 有经期记录：编辑 + 结束周期并排（周期内才显示结束周期）
            hasPeriodRecord -> {
                if (hasActiveCycle) {
                    SecondaryActionsRow(
                        buttonHeight = buttonHeight,
                        onEditClick = onEditClick,
                        onEndCycleClick = onEndCycleClick
                    )
                } else {
                    EditButton(onClick = onEditClick, buttonHeight = buttonHeight, modifier = Modifier.fillMaxWidth())
                }
            }
            // 周期内、无记录：记录今日（次）+ 结束周期（主）同排
            context == ActionContext.IN_CYCLE_NO_RECORD -> {
                RecordEndCycleRow(
                    buttonHeight = buttonHeight,
                    onRecordClick = onRecordClick,
                    onEndCycleClick = onEndCycleClick
                )
            }
            // 周期内、有非经期记录：编辑 + 结束周期并排
            context == ActionContext.IN_CYCLE_WITH_RECORD -> {
                SecondaryActionsRow(
                    buttonHeight = buttonHeight,
                    onEditClick = onEditClick,
                    onEndCycleClick = onEndCycleClick
                )
            }
            // 周期外、无记录：开始周期
            context == ActionContext.OUT_CYCLE_NO_RECORD -> {
                NewCycleButton(
                    onClick = onNewCycleClick,
                    buttonHeight = buttonHeight
                )
            }
        }
    }
}

@Composable
private fun SecondaryActionsRow(
    buttonHeight: androidx.compose.ui.unit.Dp,
    onEditClick: () -> Unit,
    onEndCycleClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        EditButton(onClick = onEditClick, buttonHeight = buttonHeight, modifier = Modifier.weight(1f))
        EndCycleButton(onClick = onEndCycleClick, buttonHeight = buttonHeight, modifier = Modifier.weight(1f))
    }
}

// 记录今日（次操作，主色描边）+ 结束周期（主操作，主色填充）同排
@Composable
private fun RecordEndCycleRow(
    buttonHeight: androidx.compose.ui.unit.Dp,
    onRecordClick: () -> Unit,
    onEndCycleClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        RecordButton(
            text = stringResource(R.string.cal_record_today),
            onClick = onRecordClick,
            buttonHeight = buttonHeight,
            secondary = true,
            modifier = Modifier.weight(1f)
        )
        EndCycleButton(onClick = onEndCycleClick, buttonHeight = buttonHeight, modifier = Modifier.weight(1f))
    }
}

// 主操作：Filled 主色按钮（记录今日 / 开始周期）；secondary=true 时用主色描边（次操作）
@Composable
private fun RecordButton(
    text: String,
    onClick: () -> Unit,
    buttonHeight: androidx.compose.ui.unit.Dp,
    secondary: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (secondary) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(buttonHeight),
            shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    } else {
        Button(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .height(buttonHeight),
            shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

// 中强调：Outlined 编辑记录
@Composable
private fun EditButton(
    onClick: () -> Unit,
    buttonHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(buttonHeight),
        shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
    ) {
        Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.cal_edit_record),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

// 中强调：Filled 主色胶囊（结束周期），与设计稿一致
@Composable
private fun EndCycleButton(
    onClick: () -> Unit,
    buttonHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(buttonHeight),
        shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.cal_end_cycle),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun NewCycleButton(
    onClick: () -> Unit,
    buttonHeight: androidx.compose.ui.unit.Dp
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(buttonHeight),
        shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.cal_start_cycle),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun EndCycleConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.cal_end_cycle),
                style = MaterialTheme.typography.headlineSmallEmphasized
            )
        },
        text = {
            Text(
                text = stringResource(R.string.cal_end_cycle_message),
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = PillShape
            ) {
                Text(stringResource(R.string.cal_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cal_cancel))
            }
        }
    )
}

private enum class ActionContext {
    IN_CYCLE_WITH_RECORD,
    IN_CYCLE_NO_RECORD,
    OUT_CYCLE_WITH_RECORD,
    OUT_CYCLE_NO_RECORD
}

private fun determineActionContext(
    day: CalendarDay.Data,
    activeCycle: Cycle?
): ActionContext {
    val cycle = activeCycle
    val isInCycle = cycle != null && cycle.isCurrentCycle && day.date >= cycle.startDate
    val hasRecord = day.record?.flowLevel != null

    return when {
        isInCycle && hasRecord -> ActionContext.IN_CYCLE_WITH_RECORD
        isInCycle && !hasRecord -> ActionContext.IN_CYCLE_NO_RECORD
        !isInCycle && hasRecord -> ActionContext.OUT_CYCLE_WITH_RECORD
        else -> ActionContext.OUT_CYCLE_NO_RECORD
    }
}
