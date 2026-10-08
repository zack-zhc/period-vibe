package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import java.time.format.DateTimeFormatter
import com.example.periodvibe.utils.AppDateFormats
import com.example.periodvibe.ui.components.rememberPressScale

// 经量选项：无(null) + 全档位，顶层常量避免组合期重建列表
private val FlowLevelOptions: List<FlowLevel?> = listOf(null) + FlowLevel.entries

/**
 * 记录弹窗内容（Apple 预览 recordSheetHTML/startSheetHTML 同款扁平结构）：
 * 居中标题 + 只读日期副标题 + 眉题小节 + track 底芯片（选中主色底白字）+ 全宽保存胶囊。
 * 日期不提供选择入口（与预览一致）：记录/新记录为今天、编辑为原记录日期。
 * 备注输入已按设计稿移除；编辑旧记录时原备注原样透传，避免静默丢数据。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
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
    val selectedDate = existingRecord?.date ?: initialDate
    var flowLevel by remember { mutableStateOf(existingRecord?.flowLevel ?: initialFlowLevel) }
    var symptoms by remember { mutableStateOf(existingRecord?.symptoms ?: emptySet()) }
    var mood by remember { mutableStateOf(existingRecord?.mood) }

    val locale = LocalConfiguration.current.locales[0]
    // 副标题日期：预览 sheet-sub 同款「9月22日 · 星期二」
    val subtitleFormatter = remember(locale) { AppDateFormats.monthDayWeekdayFormatter(locale) }
    // 记录弹窗统一强调色：主题主色（选中芯片/保存按钮）
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.lg + AppSpacing.sm - 2.dp) // 22dp，对齐 .sheet 水平内边距
    ) {
        Spacer(modifier = Modifier.height(AppSpacing.sm))

        // 标题：20sp Bold 居中（.sheet-title，负字距）
        Text(
            text = when {
                existingRecord != null -> stringResource(R.string.record_edit_title)
                !hasCurrentCycle -> stringResource(R.string.record_new_cycle_title)
                else -> stringResource(R.string.record_today_title)
            },
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                lineHeight = 26.sp,
                letterSpacing = (-0.3).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        // 日期副标题：13sp 二级文字居中、只读（.sheet-sub）；
        // 记录/编辑显示预览同款「9月22日 · 星期二」，开始新周期为固定说明文案
        Text(
            text = if (existingRecord == null && !hasCurrentCycle) {
                stringResource(R.string.record_new_cycle_sub)
            } else {
                selectedDate.format(subtitleFormatter)
            },
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )

        // 经期经量：无/轻微/中等/较多 文本芯片（.chips/.chip）
        SheetSection(text = stringResource(R.string.record_flow_label))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            val options: List<FlowLevel?> = FlowLevelOptions
            options.forEach { level ->
                RecordChip(
                    text = stringResource(level.recordDisplayNameRes()),
                    isSelected = flowLevel == level,
                    accent = accent,
                    onAccent = onAccent,
                    role = Role.RadioButton,
                    onClick = { flowLevel = level }
                )
            }
        }

        // 身体症状：多选文本芯片
        SheetSection(text = stringResource(R.string.record_symptoms_label), hint = stringResource(R.string.record_symptoms_multi_hint))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Symptom.entries.forEach { symptom ->
                RecordChip(
                    text = stringResource(symptom.displayNameRes()),
                    isSelected = symptom in symptoms,
                    accent = accent,
                    onAccent = onAccent,
                    role = Role.Checkbox,
                    onClick = {
                        symptoms = if (symptom in symptoms) symptoms - symptom else symptoms + symptom
                    }
                )
            }
        }

        // 今日情绪：emoji 芯片（.chip.emoji，18sp），再点一次取消
        SheetSection(text = stringResource(R.string.record_mood_label))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Mood.entries.forEach { moodEntry ->
                RecordChip(
                    text = moodEntry.emoji(),
                    emoji = true,
                    contentDescription = stringResource(moodEntry.displayNameRes()),
                    isSelected = mood == moodEntry,
                    accent = accent,
                    onAccent = onAccent,
                    role = Role.RadioButton,
                    onClick = { mood = if (mood == moodEntry) null else moodEntry }
                )
            }
        }

        // 保存：全宽主色胶囊（.sheet-btn，50dp、按压缩放 0.97）
        val saveHeight = 50.dp
        val saveInteraction = remember { MutableInteractionSource() }
        val savePressed = rememberPressState(saveInteraction)
        val saveScale = rememberPressScale(saveInteraction, 0.97f, true, tween(100))
        Button(
            onClick = {
                // 备注输入已移除：编辑时保留原备注，新记录为 null
                onSave(selectedDate, flowLevel, symptoms, mood, existingRecord?.note)
            },
            interactionSource = saveInteraction,
            shapes = ButtonDefaults.shapes(shape = PillShape, pressedShape = PillShape),
            modifier = Modifier
                .graphicsLayer {
                    scaleX = saveScale
                    scaleY = saveScale
                }
                .padding(top = 22.dp)
                .fillMaxWidth()
                .height(saveHeight),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = onAccent
            ),
            contentPadding = ButtonDefaults.contentPaddingFor(saveHeight)
        ) {
            Text(
                text = stringResource(R.string.record_save),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.xxl))
    }
}

// 眉题小节（.sheet-sec：12sp SemiBold 正字距浅色、左对齐，上距 18dp）
@Composable
private fun SheetSection(text: String, hint: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
        )
        if (hint != null) {
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = hint,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }
}

// iOS 芯片（.chip）：track 底胶囊，选中主色底白字；按压缩放 0.92；emoji 变体 18sp
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordChip(
    text: String,
    isSelected: Boolean,
    accent: Color,
    onAccent: Color,
    role: Role,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emoji: Boolean = false,
    contentDescription: String? = null
) {
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) accent else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chipContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) onAccent else MaterialTheme.colorScheme.onSurface,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chipContent"
    )
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.92f, true, tween(100))
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                selected = isSelected
                this.role = role
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            },
        shape = PillShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (emoji) 18.sp else 14.sp
            ),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(
                horizontal = if (emoji) 13.dp else 16.dp,
                vertical = if (emoji) 8.dp else 9.dp
            )
        )
    }
}
