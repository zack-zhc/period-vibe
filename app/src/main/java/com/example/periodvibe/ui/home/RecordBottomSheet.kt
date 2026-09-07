package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.PhaseMenstrualDark
import com.example.periodvibe.ui.theme.PhaseMenstrualLight
import com.example.periodvibe.ui.theme.PillShape
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecordBottomSheetContent(
    initialDate: LocalDate = LocalDate.now(),
    initialFlowLevel: FlowLevel? = FlowLevel.LIGHT,
    hasCurrentCycle: Boolean = false,
    existingRecord: com.example.periodvibe.domain.model.DailyRecord? = null,
    onDismiss: () -> Unit,
    onSave: (date: LocalDate, flowLevel: FlowLevel?) -> Unit
) {
    var selectedDate by remember { mutableStateOf(existingRecord?.date ?: initialDate) }
    var flowLevel by remember { mutableStateOf(existingRecord?.flowLevel ?: initialFlowLevel) }
    var showDatePicker by remember { mutableStateOf(false) }

    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == java.util.Locale.CHINESE.language
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(
            if (isChinese) "yyyy年MM月dd日" else "MMM d, yyyy",
            locale
        )
    }
    // 记录弹窗统一强调色：品牌主色（珊瑚红 #AE2F34），深色下保持一致
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = if (isDark) PhaseMenstrualDark else PhaseMenstrualLight
    val onAccent = Color.White

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(AppSpacing.sm))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.xl)
        ) {
            // Header：标题 + 圆形关闭
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingRecord != null) {
                        stringResource(R.string.record_edit_title)
                    } else if (!hasCurrentCycle) {
                        stringResource(R.string.record_new_cycle_title)
                    } else {
                        stringResource(R.string.record_today_title)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.record_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.xxl))

            DateSelector(
                selectedDate = selectedDate,
                dateFormatter = dateFormatter,
                accent = accent,
                onClick = { showDatePicker = true }
            )

            Spacer(modifier = Modifier.height(AppSpacing.xxl))

            FlowLevelSelector(
                selectedFlowLevel = flowLevel,
                accent = accent,
                onFlowLevelSelected = { flowLevel = it }
            )

            Spacer(modifier = Modifier.height(AppSpacing.xxl))

            // 底部操作按钮：取消（描边）+ 保存（填充）
            val actionHeight = 52.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(actionHeight),
                    shape = PillShape,
                    border = BorderStroke(1.5.dp, accent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                    contentPadding = ButtonDefaults.contentPaddingFor(actionHeight)
                ) {
                    Text(
                        stringResource(R.string.record_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = { onSave(selectedDate, flowLevel) },
                    modifier = Modifier
                        .weight(1f)
                        .height(actionHeight)
                        .shadow(
                            elevation = 10.dp,
                            shape = PillShape,
                            ambientColor = accent.copy(alpha = 0.4f),
                            spotColor = accent.copy(alpha = 0.4f),
                            clip = false
                        ),
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    ),
                    contentPadding = ButtonDefaults.contentPaddingFor(actionHeight)
                ) {
                    Text(
                        stringResource(R.string.record_save),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(AppSpacing.xxl))
    }

    if (showDatePicker) {
        DatePickerDialog(
            selectedDate = selectedDate,
            minSelectableDate = existingRecord?.date?.minusYears(2) ?: LocalDate.now().minusMonths(3),
            onDateSelected = { selectedDate = it },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun DateSelector(
    selectedDate: LocalDate,
    dateFormatter: DateTimeFormatter,
    accent: Color,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.record_date_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = AppSpacing.sm)
        )
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 圆形图标容器：主色淡底 + 主色图标
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Event,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = selectedDate.format(dateFormatter),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun FlowLevelSelector(
    selectedFlowLevel: FlowLevel?,
    accent: Color,
    onFlowLevelSelected: (FlowLevel) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.record_flow_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = AppSpacing.sm)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.xs)
            ) {
                FlowLevel.entries.forEach { level ->
                    val isSelected = selectedFlowLevel == level
                    FlowLevelButton(
                        level = level,
                        isSelected = isSelected,
                        accent = accent,
                        onClick = { onFlowLevelSelected(level) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowLevelButton(
    level: FlowLevel,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconCount = when (level) {
        FlowLevel.LIGHT -> 1
        FlowLevel.MEDIUM -> 2
        FlowLevel.HEAVY -> 3
    }
    val iconSize = when (level) {
        FlowLevel.LIGHT -> 20.dp
        FlowLevel.MEDIUM -> 18.dp
        FlowLevel.HEAVY -> 16.dp
    }

    // 选中态过渡：颜色用临界阻尼（NoBouncy），避免弹性过冲在 alpha 通道上振荡
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) accent else Color.Transparent,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "flowContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "flowContent"
    )

    Surface(
        onClick = onClick,
        modifier = modifier
            .semantics {
                selected = isSelected
                role = Role.RadioButton
            }
            .then(
                if (isSelected) {
                    // 选中项：微妙的主色光晕（设计稿 shadow-[0_4px_12px_rgba(255,107,107,0.3)]）
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = PillShape,
                        ambientColor = accent.copy(alpha = 0.4f),
                        spotColor = accent.copy(alpha = 0.4f),
                        clip = false
                    )
                } else {
                    Modifier
                }
            ),
        shape = PillShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = AppSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (iconCount > 1) 2.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(iconCount) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            Text(
                text = stringResource(level.displayNameRes()),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialog(
    selectedDate: LocalDate,
    minSelectableDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val minMillis = minSelectableDate.atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli(),
        selectableDates = object : androidx.compose.material3.SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis in minMillis..System.currentTimeMillis()
            }
        }
    )

    // 对话框槽位在独立窗口内组合，需提前解析文案，避免读到系统 locale
    val confirmText = stringResource(R.string.record_confirm)
    val cancelText = stringResource(R.string.record_cancel)

    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        onDateSelected(date)
                    }
                    onDismiss()
                }
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText)
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}
