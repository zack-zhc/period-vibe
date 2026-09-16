package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block as BlockOutline
import androidx.compose.material.icons.outlined.CalendarToday as CalendarTodayOutline
import androidx.compose.material.icons.outlined.WaterDrop as WaterDropOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.recordDisplayNameRes
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.PillShape
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 记录弹窗内容（设计稿：记录状态与感受）。
 * 结构：固定 Header + 可滚动内容（日期/经期经量/身体症状/今日情绪）+ 固定底部操作栏。
 * 备注输入已按设计稿移除；编辑旧记录时原备注原样透传，避免静默丢数据。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecordBottomSheetContent(
    initialDate: LocalDate = LocalDate.now(),
    initialFlowLevel: FlowLevel? = FlowLevel.LIGHT,
    hasCurrentCycle: Boolean = false,
    existingRecord: com.example.periodvibe.domain.model.DailyRecord? = null,
    onDismiss: () -> Unit,
    onSave: (
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom>,
        mood: Mood?,
        note: String?
    ) -> Unit
) {
    var selectedDate by remember { mutableStateOf(existingRecord?.date ?: initialDate) }
    var flowLevel by remember { mutableStateOf(existingRecord?.flowLevel ?: initialFlowLevel) }
    var symptoms by remember { mutableStateOf(existingRecord?.symptoms ?: emptySet()) }
    var mood by remember { mutableStateOf(existingRecord?.mood) }
    var showDatePicker by remember { mutableStateOf(false) }

    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == java.util.Locale.CHINESE.language
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(
            if (isChinese) "yyyy年MM月dd日" else "MMM d, yyyy",
            locale
        )
    }
    // 记录弹窗统一强调色：配色主题色
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    // 设计稿的 hairline 分隔（border-surface-container/60）
    val hairlineColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(AppSpacing.sm))

        // Header：标题 + 圆形关闭（固定，不随内容滚动）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.xl),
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
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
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

        Spacer(modifier = Modifier.height(AppSpacing.md))
        HorizontalDivider(thickness = 1.dp, color = hairlineColor)

        // 可滚动内容区：日期 / 经期经量 / 身体症状 / 今日情绪
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.xl, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xl)
        ) {
            DateSelector(
                selectedDate = selectedDate,
                dateFormatter = dateFormatter,
                accent = accent,
                onClick = { showDatePicker = true }
            )

            FlowLevelSelector(
                selectedFlowLevel = flowLevel,
                accent = accent,
                onFlowLevelSelected = { flowLevel = it }
            )

            SymptomSelector(
                selectedSymptoms = symptoms,
                accent = accent,
                onSymptomToggled = { symptom ->
                    symptoms = if (symptom in symptoms) symptoms - symptom else symptoms + symptom
                }
            )

            MoodSelector(
                selectedMood = mood,
                accent = accent,
                onMoodSelected = { selected ->
                    // 再点一次取消选择
                    mood = if (mood == selected) null else selected
                }
            )
        }

        HorizontalDivider(thickness = 1.dp, color = hairlineColor)

        // 底部固定操作栏：取消（窄）+ 保存记录（宽，带对勾图标）
        val actionHeight = 48.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = AppSpacing.xl,
                    end = AppSpacing.xl,
                    top = AppSpacing.md,
                    bottom = AppSpacing.xl
                ),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .width(96.dp)
                    .height(actionHeight),
                shape = PillShape,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                contentPadding = ButtonDefaults.contentPaddingFor(actionHeight)
            ) {
                Text(
                    stringResource(R.string.record_cancel),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Button(
                onClick = {
                    // 备注输入已移除：编辑时保留原备注，新记录为 null
                    onSave(selectedDate, flowLevel, symptoms, mood, existingRecord?.note)
                },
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
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(AppSpacing.sm))
                Text(
                    stringResource(R.string.record_save),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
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

/** 日期行：紧凑单行卡片（日历图标 + 日期），点击打开日期选择器 */
@Composable
private fun DateSelector(
    selectedDate: LocalDate,
    dateFormatter: DateTimeFormatter,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarTodayOutline,
                contentDescription = stringResource(R.string.record_date_label),
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = selectedDate.format(dateFormatter),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** 经期经量：4 档（无/轻微/中等/较多），“无”对应 flowLevel = null */
@Composable
private fun FlowLevelSelector(
    selectedFlowLevel: FlowLevel?,
    accent: Color,
    onFlowLevelSelected: (FlowLevel?) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(text = stringResource(R.string.record_flow_label))
        Spacer(modifier = Modifier.height(AppSpacing.sm))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                val options: List<FlowLevel?> = listOf(null) + FlowLevel.entries
                options.forEach { level ->
                    FlowLevelButton(
                        level = level,
                        isSelected = selectedFlowLevel == level,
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
    level: FlowLevel?,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 设计稿：无=block 图标；轻微=1 滴；中等=2 滴；较多=3 滴（多滴时轻微交叠）
    val iconCount = when (level) {
        null -> 1
        FlowLevel.LIGHT -> 1
        FlowLevel.MEDIUM -> 2
        FlowLevel.HEAVY -> 3
    }
    val iconSize = when (level) {
        null -> 18.dp
        FlowLevel.LIGHT -> 18.dp
        FlowLevel.MEDIUM -> 16.dp
        FlowLevel.HEAVY -> 15.dp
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
                    // 选中项：胶囊形 + 微妙主色光晕（设计稿 bg-primary rounded-full shadow-sm）
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = PillShape,
                        ambientColor = accent.copy(alpha = 0.3f),
                        spotColor = accent.copy(alpha = 0.3f),
                        clip = false
                    )
                } else {
                    Modifier
                }
            ),
        shape = if (isSelected) PillShape else MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (iconCount > 1) (-4).dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(iconCount) {
                    // 设计稿：未选中描边款水滴/禁止，选中切换填充款
                    Icon(
                        imageVector = if (level == null) {
                            if (isSelected) Icons.Rounded.Block else Icons.Outlined.BlockOutline
                        } else {
                            if (isSelected) Icons.Rounded.WaterDrop else Icons.Outlined.WaterDropOutline
                        },
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            Text(
                text = stringResource(level.recordDisplayNameRes()),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

/** 分区标题（设计稿：13px semibold on-surface），可带 “（多选）” 之类的弱化提示 */
@Composable
private fun SectionLabel(text: String, hint: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (hint != null) {
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = hint,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

/** 症状多选：固定 3 列网格胶囊，选中态主色填充 + 对勾图标 */
@Composable
private fun SymptomSelector(
    selectedSymptoms: Set<Symptom>,
    accent: Color,
    onSymptomToggled: (Symptom) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(
            text = stringResource(R.string.record_symptoms_label),
            hint = stringResource(R.string.record_symptoms_multi_hint)
        )
        Spacer(modifier = Modifier.height(AppSpacing.sm))

        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            Symptom.entries.chunked(3).forEach { rowSymptoms ->
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    rowSymptoms.forEach { symptom ->
                        SymptomChip(
                            symptom = symptom,
                            isSelected = symptom in selectedSymptoms,
                            accent = accent,
                            onClick = { onSymptomToggled(symptom) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // 不足 3 个时用占位保持列宽一致
                    repeat(3 - rowSymptoms.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SymptomChip(
    symptom: Symptom,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) accent else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "symptomContainer"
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
        label = "symptomContent"
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .semantics {
                selected = isSelected
                role = Role.Checkbox
            },
        shape = PillShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = stringResource(symptom.displayNameRes()),
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** 今日情绪：5 档 emoji 单选；选中态为浅底 + 主色描边 + emoji 微放大，再点一次取消 */
@Composable
private fun MoodSelector(
    selectedMood: Mood?,
    accent: Color,
    onMoodSelected: (Mood) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(text = stringResource(R.string.record_mood_label))
        Spacer(modifier = Modifier.height(AppSpacing.sm))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Mood.entries.forEach { moodEntry ->
                    MoodOption(
                        mood = moodEntry,
                        isSelected = selectedMood == moodEntry,
                        accent = accent,
                        onClick = { onMoodSelected(moodEntry) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodOption(
    mood: Mood,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 设计稿选中态：白底 + 2px 主色描边 + 柔和主色阴影 + 文字主色 + emoji 放大 110%
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            Color.Transparent
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "moodContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) accent else Color.Transparent,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "moodBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            accent
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "moodContent"
    )
    val emojiScale by animateFloatAsState(
        targetValue = if (isSelected) 1.1f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "moodEmojiScale"
    )

    // 设计稿：选中项为撑满槽位的正圆（白底 + 主色描边），圆径随槽宽 1:1 自适应
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics {
                    selected = isSelected
                    role = Role.RadioButton
                }
                .then(
                    if (isSelected) {
                        Modifier.shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = accent.copy(alpha = 0.15f),
                            spotColor = accent.copy(alpha = 0.15f),
                            clip = false
                        )
                    } else {
                        Modifier
                    }
                ),
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            border = BorderStroke(2.dp, borderColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
                Text(
                    text = mood.emoji(),
                    fontSize = 22.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.graphicsLayer {
                        scaleX = emojiScale
                        scaleY = emojiScale
                    }
                )
                Text(
                    text = stringResource(mood.displayNameRes()),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor
                )
            }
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
