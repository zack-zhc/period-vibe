package com.example.periodvibe.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.theme.PillShape

// 统计页卡片统一圆角：与 StatisticsScreen 的 StatCardShape（48dp）一致
private val StatCardShape = RoundedCornerShape(48.dp)

// 情绪专属色（浅色 / 深色两套，风格与周期阶段色一致：浅色粉彩、深色中等饱和）
private val MoodHappyLight = Color(0xFFF6C34C)      // 琥珀
private val MoodHappyDark = Color(0xFFE0A62E)
private val MoodCalmLight = Color(0xFF81C995)       // 绿
private val MoodCalmDark = Color(0xFF5BB974)
private val MoodIrritableLight = Color(0xFFF4A261)  // 橙
private val MoodIrritableDark = Color(0xFFE8871E)
private val MoodAnxiousLight = Color(0xFFB39DDB)    // 紫
private val MoodAnxiousDark = Color(0xFF9575CD)
private val MoodSadLight = Color(0xFF90CAF9)        // 蓝
private val MoodSadDark = Color(0xFF64B5F6)

/** 情绪专属色，统计图与图例共用 */
internal fun Mood.statsColor(isDark: Boolean): Color = when (this) {
    Mood.HAPPY -> if (isDark) MoodHappyDark else MoodHappyLight
    Mood.CALM -> if (isDark) MoodCalmDark else MoodCalmLight
    Mood.IRRITABLE -> if (isDark) MoodIrritableDark else MoodIrritableLight
    Mood.ANXIOUS -> if (isDark) MoodAnxiousDark else MoodAnxiousLight
    Mood.SAD -> if (isDark) MoodSadDark else MoodSadLight
}

/**
 * 症状频率统计卡：每个症状一行（名称 + 次数 + 按最频症状归一的水平比例条）。
 * 区间内无任何症状记录时展示引导文案。
 */
@Composable
internal fun SymptomStatsCard(
    records: List<DailyRecord>,
    modifier: Modifier = Modifier
) {
    val stats = remember(records) { records.toSymptomStats() }
    val daysWithSymptoms = remember(records) { records.count { it.symptoms.isNotEmpty() } }

    Surface(
        shape = StatCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CardHeader(
                titleRes = R.string.stat_symptom_title,
                subtitle = if (records.isEmpty()) {
                    null
                } else {
                    stringResource(R.string.stat_symptom_subtitle, records.size, daysWithSymptoms)
                }
            )

            if (stats.isEmpty()) {
                CardEmptyHint(text = stringResource(R.string.stat_symptom_empty))
            } else {
                val maxCount = stats.first().count
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stats.forEach { stat ->
                        SymptomRow(stat = stat, maxCount = maxCount)
                    }
                }
            }
        }
    }
}

@Composable
private fun SymptomRow(stat: SymptomStat, maxCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(stat.symptom.displayNameRes()),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.stat_occurrences_format, stat.count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val barFraction = if (maxCount > 0) {
            (stat.count.toFloat() / maxCount).coerceIn(0.04f, 1f)
        } else {
            0f
        }
        // 比例条为纯视觉元素：最小宽度 4% 避免 count>0 时不可见，信息由文本行承载
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barFraction)
                    .height(8.dp)
                    .clip(PillShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

/**
 * 情绪分布统计卡：一根多段堆叠水平条 + 图例行（emoji + 名称 + 次数与百分比）。
 * 百分比相对"有情绪记录的天数"，五档合计 100%。
 */
@Composable
internal fun MoodStatsCard(
    records: List<DailyRecord>,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val stats = remember(records) { records.toMoodStats() }
    val daysWithMood = remember(records) { records.count { it.mood != null } }

    Surface(
        shape = StatCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CardHeader(
                titleRes = R.string.stat_mood_title,
                subtitle = if (daysWithMood == 0) {
                    null
                } else {
                    stringResource(R.string.stat_mood_subtitle, daysWithMood)
                }
            )

            if (stats.isEmpty()) {
                CardEmptyHint(text = stringResource(R.string.stat_mood_empty))
            } else {
                MoodStackedBar(stats = stats, isDark = isDark)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    stats.forEach { stat ->
                        MoodLegendRow(stat = stat, isDark = isDark)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodStackedBar(stats: List<MoodStat>, isDark: Boolean) {
    // 堆叠条为纯视觉元素，各段占比由图例文本承载；条本身不参与无障碍朗读
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(PillShape)
    ) {
        stats.forEach { stat ->
            Box(
                modifier = Modifier
                    .weight(stat.ratio.coerceAtLeast(0.01f))
                    .height(12.dp)
                    .background(stat.mood.statsColor(isDark))
            )
        }
    }
}

@Composable
private fun MoodLegendRow(stat: MoodStat, isDark: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stat.mood.emoji(),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = stringResource(stat.mood.displayNameRes()),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(
                R.string.stat_mood_legend_format,
                stat.count,
                (stat.ratio * 100).toInt()
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(stat.mood.statsColor(isDark))
        )
    }
}

@Composable
private fun CardHeader(titleRes: Int, subtitle: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CardEmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp)
    )
}
