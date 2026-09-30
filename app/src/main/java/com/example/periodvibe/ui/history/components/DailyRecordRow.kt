package com.example.periodvibe.ui.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.historyDisplayNameRes
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import com.example.periodvibe.ui.theme.PillShape
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.utils.AppDateFormats
import com.example.periodvibe.ui.components.rememberPressScale

// ============================================================================
// 每日记录行（预览 .rec-row）：8dp 经量点（透明度=经量；非经期为 ghost 占位）+
// 13sp SemiBold 日期 + 经量 tint 芯片 + 症状 track 芯片 + emoji + 备注图标；
// 右侧 32dp 圆形图标钮（track 底 / danger 红底），按压缩放 0.86
// ============================================================================

@Composable
fun DailyRecordRow(
    record: DailyRecord,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    darkTheme: Boolean = isDarkTheme(),
    verticalPadding: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val periodColor = if (darkTheme) CalendarPeriodDark else CalendarPeriodLight
    // 症状 chip 展示数量随窗口宽度自适应：窄屏（compact）1 个，宽屏 2 个，其余折叠为 "+N"，
    // 避免窄屏上 chips 挤占编辑/删除按钮空间
    val symptomChipMax = if (LocalConfiguration.current.screenWidthDp >= WIDE_SCREEN_DP) {
        SYMPTOM_CHIP_MAX_WIDE
    } else {
        SYMPTOM_CHIP_MAX_NARROW
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = verticalPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 经量点：period 按经量透明度；非 period 为 ghost 透明占位
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (record.isPeriod) {
                                periodColor.copy(alpha = flowDotAlpha(record.flowLevel))
                            } else {
                                Color.Transparent
                            }
                        )
                )
                Text(
                    text = record.date.format(formatter),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        letterSpacing = 0.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.widthIn(min = 46.dp)
                )
                if (record.isPeriod) {
                    record.flowLevel?.let { flowLevel ->
                        FlowPill(level = flowLevel)
                    }
                }
                // 症状标签：窄屏 1 个 / 宽屏 2 个，超出部分 "+N" 收纳
                record.symptoms.take(symptomChipMax).forEach { symptom ->
                    SymptomChip(symptom = symptom)
                }
                if (record.symptoms.size > symptomChipMax) {
                    SymptomOverflowChip(count = record.symptoms.size - symptomChipMax)
                }
                // 情绪以 emoji 展示（预览 .rec-mood 14sp）
                record.mood?.let { mood ->
                    Text(
                        text = mood.emoji(),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp)
                    )
                }
                // 有备注时给一个小图标提示（全文在下方二级行）
                if (!record.note.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Rounded.Notes,
                        contentDescription = stringResource(R.string.record_note_label),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 预览 .icon-btn：32dp 圆钮 track 底 + 二级字色；danger = 红 12% 底 + destructive
                RecordIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.history_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    background = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = onEditClick
                )
                RecordIconButton(
                    icon = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.history_delete),
                    tint = MaterialTheme.colorScheme.error,
                    background = MaterialTheme.colorScheme.error.copy(
                        alpha = if (darkTheme) 0.18f else 0.12f
                    ),
                    onClick = onDeleteClick
                )
            }
        }

        // 备注全文：缩进二级行，最多 2 行省略
        if (!record.note.isNullOrBlank()) {
            Text(
                text = record.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(start = 16.dp, bottom = 4.dp)
                    .widthIn(max = 240.dp)
            )
        }
    }
}

// 32dp 圆形图标按钮（预览 .icon-btn）：按压缩放 0.86
@Composable
private fun RecordIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    background: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale = rememberPressScale(interaction, 0.86f, true, androidx.compose.animation.core.tween(100))
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(32.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = contentDescription,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
    }
}

// 症状 chip 展示上限：宽屏（>=600dp，Material compact 分界以上）2 个，窄屏 1 个
private const val SYMPTOM_CHIP_MAX_WIDE = 2
private const val SYMPTOM_CHIP_MAX_NARROW = 1
private const val WIDE_SCREEN_DP = 600

// 经量点透明度：light .40 / medium .70 / heavy 1.0，与周期卡节奏点带同一映射
private fun flowDotAlpha(level: FlowLevel?): Float = when (level) {
    FlowLevel.LIGHT -> 0.40f
    FlowLevel.MEDIUM -> 0.70f
    FlowLevel.HEAVY -> 1f
    null -> 0.40f
}

// 经量芯片（预览 .chip）：tint-soft 底 + 主色文字 11.5sp SemiBold
@Composable
private fun FlowPill(level: FlowLevel) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = stringResource(level.historyDisplayNameRes()),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

// 症状芯片（预览 .rec-sym）：track 底 + 二级文字 11sp SemiBold
@Composable
private fun SymptomChip(symptom: Symptom) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = stringResource(symptom.displayNameRes()),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SymptomOverflowChip(count: Int) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = stringResource(R.string.record_symptom_more, count),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
