@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.example.periodvibe.ui.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.home.PhaseIcons
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.HomeCardShape
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.phaseData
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
    val phaseData = phaseData(day.phase)

    // 相位色容器随相位变化 spring 过渡
    val iconContainerColor by animateColorAsState(
        targetValue = phaseData.container,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "icon_container"
    )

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
        shape = HomeCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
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
                phaseData = phaseData,
                iconContainerColor = iconContainerColor,
                context = context,
                activeCycle = activeCycle
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ActionButtons(
                context = context,
                phaseData = phaseData,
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
    phaseData: com.example.periodvibe.ui.theme.PhaseData,
    iconContainerColor: androidx.compose.ui.graphics.Color,
    context: ActionContext,
    activeCycle: Cycle?
) {
    val locale = LocalLocale.current.platformLocale
    val isChinese = locale.language == Locale.CHINESE.language
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(
            if (isChinese) "M月d日" else "MMM d",
            locale
        )
    }
    val subtitle = rememberSubtitle(day, context, activeCycle)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Leading 阶段图标圆框：相位色容器 = 视觉锚点
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(MaterialTheme.shapes.small)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = phaseData.icon,
                contentDescription = null,
                tint = phaseData.onContainer,
                modifier = Modifier.size(24.dp)
            )
        }

        // 中间：日期 + 副标题
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = day.date.format(dateFormatter),
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Trailing：今天 pill
        if (day.isToday) {
            Surface(
                shape = PillShape,
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 0.dp
            ) {
                Text(
                    text = stringResource(R.string.cal_today),
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
    phaseData: com.example.periodvibe.ui.theme.PhaseData,
    day: CalendarDay.Data,
    onRecordClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onNewCycleClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val hasPeriodRecord = day.record?.isPeriod == true
    val hasActiveCycle = context == ActionContext.IN_CYCLE_WITH_RECORD ||
        context == ActionContext.IN_CYCLE_NO_RECORD
    val buttonHeight = ButtonDefaults.LargeContainerHeight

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
            // 周期内、无记录：记录 + 结束周期
            context == ActionContext.IN_CYCLE_NO_RECORD -> {
                RecordButton(
                    text = stringResource(R.string.cal_record_today),
                    onClick = onRecordClick,
                    phaseData = phaseData,
                    buttonHeight = buttonHeight
                )
                EndCycleButton(onClick = onEndCycleClick, buttonHeight = buttonHeight, modifier = Modifier.fillMaxWidth())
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
                    phaseData = phaseData,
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
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        EditButton(onClick = onEditClick, buttonHeight = buttonHeight, modifier = Modifier.weight(1f))
        EndCycleButton(onClick = onEndCycleClick, buttonHeight = buttonHeight, modifier = Modifier.weight(1f))
    }
}

// 主操作：Filled 相位色按钮（记录今日 / 开始周期），与首页状态按钮同款 sizing/shape
@Composable
private fun RecordButton(
    text: String,
    onClick: () -> Unit,
    phaseData: com.example.periodvibe.ui.theme.PhaseData,
    buttonHeight: androidx.compose.ui.unit.Dp
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(buttonHeight),
        shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
        colors = ButtonDefaults.buttonColors(
            containerColor = phaseData.accent,
            contentColor = phaseData.onAccent
        ),
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
    ) {
        Icon(
            imageVector = Icons.Rounded.WaterDrop,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = ButtonDefaults.textStyleFor(buttonHeight),
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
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
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
    ) {
        Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.cal_edit_record),
            style = ButtonDefaults.textStyleFor(buttonHeight),
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

// 破坏性操作：Filled tonal errorContainer 底色，低于主操作强调但仍可见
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
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
    ) {
        Icon(
            imageVector = Icons.Rounded.Stop,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.cal_end_cycle),
            style = ButtonDefaults.textStyleFor(buttonHeight),
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun NewCycleButton(
    onClick: () -> Unit,
    phaseData: com.example.periodvibe.ui.theme.PhaseData,
    buttonHeight: androidx.compose.ui.unit.Dp
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(buttonHeight),
        shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
        colors = ButtonDefaults.buttonColors(
            containerColor = phaseData.accent,
            contentColor = phaseData.onAccent
        ),
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.cal_start_cycle),
            style = ButtonDefaults.textStyleFor(buttonHeight),
            fontWeight = FontWeight.Bold,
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
