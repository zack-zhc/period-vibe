package com.example.periodvibe.ui.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.historyDisplayNameRes
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import com.example.periodvibe.ui.theme.PhaseFollicularDark
import com.example.periodvibe.ui.theme.PhaseFollicularLight
import com.example.periodvibe.ui.theme.PillShape
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DailyRecordRow(
    record: DailyRecord,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    darkTheme: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == Locale.CHINESE.language
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(
            if (isChinese) "M月d日" else "MMM d",
            locale
        )
    }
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
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record.isPeriod) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(periodColor.copy(alpha = flowDotAlpha(record.flowLevel)))
                    )
                } else {
                    Box(modifier = Modifier.size(8.dp))
                }
                Text(
                    text = record.date.format(formatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.widthIn(min = 48.dp)
                )
                if (record.isPeriod) {
                    record.flowLevel?.let { flowLevel ->
                        FlowPill(level = flowLevel, darkTheme = darkTheme)
                    }
                }
                // 症状标签：窄屏 1 个 / 宽屏 2 个，超出部分 "+N" 收纳
                record.symptoms.take(symptomChipMax).forEach { symptom ->
                    SymptomChip(symptom = symptom)
                }
                if (record.symptoms.size > symptomChipMax) {
                    SymptomOverflowChip(count = record.symptoms.size - symptomChipMax)
                }
                // 情绪以 emoji 展示
                record.mood?.let { mood ->
                    Text(
                        text = mood.emoji(),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                // 有备注时给一个小图标提示（全文在下方二级行）
                if (!record.note.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Rounded.Notes,
                        contentDescription = stringResource(R.string.record_note_label),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // tonal 圆形图标按钮：编辑 = 中性 tonal，删除 = 经期色 tonal（破坏性语义）
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f))
                        .clickable(
                            onClickLabel = stringResource(R.string.history_edit),
                            role = Role.Button,
                            onClick = onEditClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(periodColor.copy(alpha = if (darkTheme) 0.28f else 0.12f))
                        .clickable(
                            onClickLabel = stringResource(R.string.history_delete),
                            role = Role.Button,
                            onClick = onDeleteClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = if (darkTheme) MaterialTheme.colorScheme.secondary else periodColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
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

@Composable
private fun FlowPill(level: FlowLevel, darkTheme: Boolean) {
    // 与周期卡 flow chip 同一相色映射：follicular tonal 底 + 主题对应字色
    val container = (if (darkTheme) PhaseFollicularDark else PhaseFollicularLight)
        .copy(alpha = if (darkTheme) 0.30f else 0.45f)
    val content = if (darkTheme) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        shape = PillShape,
        color = container,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = stringResource(level.historyDisplayNameRes()),
            style = MaterialTheme.typography.labelSmall,
            color = content,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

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
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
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
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}
