package com.example.periodvibe.ui.statistics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.extendedColors
import kotlinx.coroutines.delay

// ============================================================================
// 症状 / 情绪统计卡（预览 .sym-row/.mood-bar）：白卡 22dp 圆角，
// 数据条宽度由弹簧驱动（damping 1.0 / response ≈0.42s），错峰 45ms 入场，
// 范围切换时从当前宽度出发（可中断，§3）
// ============================================================================

/** 情绪专属色（LocalExtendedColors 注册，浅色/深色由主题提供），统计图与图例共用 */
@Composable
internal fun Mood.statsColor(): Color = when (this) {
    Mood.HAPPY -> extendedColors.moodHappy
    Mood.CALM -> extendedColors.moodCalm
    Mood.IRRITABLE -> extendedColors.moodIrritable
    Mood.ANXIOUS -> extendedColors.moodAnxious
    Mood.SAD -> extendedColors.moodSad
}

// 数据条弹簧：response ≈0.42s → stiffness = (2π/0.42)²；damping 1.0 无过冲
private val BarSpring = spring<Float>(dampingRatio = 1f, stiffness = 224f)
private const val BAR_STAGGER_MS = 45L

/**
 * 症状频率统计卡：每个症状一行（名称 + 次数 + 按最频症状归一的水平比例条）。
 * 区间内无任何症状记录时展示引导文案。
 */
@Composable
internal fun SymptomStatsCard(
    records: List<DailyRecord>,
    modifier: Modifier = Modifier,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    val stats = remember(records) { records.toSymptomStats() }
    val daysWithSymptoms = remember(records) { records.count { it.symptoms.isNotEmpty() } }

    Surface(
        shape = metrics.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                start = metrics.cardHPadding,
                end = metrics.cardHPadding,
                top = metrics.cardTopPadding,
                bottom = metrics.cardBottomPadding
            )
        ) {
            StatCardLabel(text = stringResource(R.string.stat_symptom_title))
            if (records.isNotEmpty()) {
                Text(
                    text = buildString {
                        append(
                            pluralStringResource(
                                R.plurals.stat_days_logged,
                                records.size,
                                records.size
                            )
                        )
                        append(" · ")
                        append(
                            pluralStringResource(
                                R.plurals.stat_symptom_days,
                                daysWithSymptoms,
                                daysWithSymptoms
                            )
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = metrics.cardSubFontSize,
                        letterSpacing = (-0.14).sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }

            if (stats.isEmpty()) {
                CardEmptyHint(
                    text = stringResource(R.string.stat_symptom_empty),
                    fontSize = metrics.emptyHintFontSize
                )
            } else {
                val maxCount = stats.first().count
                Column(modifier = Modifier.padding(top = metrics.symRowTopPadding)) {
                    stats.forEachIndexed { index, stat ->
                        SymptomRow(
                            stat = stat,
                            maxCount = maxCount,
                            index = index,
                            metrics = metrics
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SymptomRow(
    stat: SymptomStat,
    maxCount: Int,
    index: Int,
    metrics: StatisticsMetrics
) {
    val targetFraction = if (maxCount > 0) {
        (stat.count.toFloat() / maxCount).coerceIn(0.04f, 1f)
    } else {
        0f
    }
    // 弹簧数据条：从当前宽度出发（范围切换可中断），错峰入场
    val fraction = remember { Animatable(0f) }
    LaunchedEffect(targetFraction, stat.symptom) {
        delay(index * BAR_STAGGER_MS)
        fraction.animateTo(targetValue = targetFraction, animationSpec = BarSpring)
    }

    Column(
        modifier = Modifier.padding(top = if (index == 0) 0.dp else metrics.symRowTopPadding),
        verticalArrangement = Arrangement.spacedBy(metrics.symBarTopPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = stringResource(stat.symptom.displayNameRes()),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = metrics.symLineFontSize,
                    letterSpacing = (-0.14).sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = pluralStringResource(R.plurals.stat_occurrences_format, stat.count, stat.count),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.5.sp,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // 比例条为纯视觉元素：最小宽度 4% 避免 count>0 时不可见，信息由文本行承载
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(metrics.symBarHeight)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.value)
                    .height(metrics.symBarHeight)
                    .clip(PillShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

/**
 * 情绪分布统计卡：一根多段堆叠水平条 + 图例行（emoji + 名称 + 次数与百分比 + 色点）。
 * 百分比相对"有情绪记录的天数"，五档合计 100%。
 */
@Composable
internal fun MoodStatsCard(
    records: List<DailyRecord>,
    modifier: Modifier = Modifier,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    val stats = remember(records) { records.toMoodStats() }
    val daysWithMood = remember(records) { records.count { it.mood != null } }

    Surface(
        shape = metrics.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                start = metrics.cardHPadding,
                end = metrics.cardHPadding,
                top = metrics.cardTopPadding,
                bottom = metrics.cardBottomPadding
            )
        ) {
            StatCardLabel(text = stringResource(R.string.stat_mood_title))
            if (daysWithMood > 0) {
                Text(
                    text = pluralStringResource(R.plurals.stat_mood_subtitle, daysWithMood, daysWithMood),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = metrics.cardSubFontSize,
                        letterSpacing = (-0.14).sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }

            if (stats.isEmpty()) {
                CardEmptyHint(
                    text = stringResource(R.string.stat_mood_empty),
                    fontSize = metrics.emptyHintFontSize
                )
            } else {
                MoodStackedBar(stats = stats, barHeight = metrics.moodBarHeight)
                Column(
                    modifier = Modifier.padding(top = metrics.moodRowTopPadding),
                    verticalArrangement = Arrangement.spacedBy(metrics.moodRowGap)
                ) {
                    stats.forEach { stat ->
                        MoodLegendRow(stat = stat, metrics = metrics)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodStackedBar(stats: List<MoodStat>, barHeight: Dp) {
    // 堆叠条为纯视觉元素，各段占比由图例文本承载；条本身不参与无障碍朗读。
    // 每段宽度（占总宽的百分比）由弹簧驱动（错峰入场），范围切换时从当前宽度出发；
    // 动画途中各段之和 <100%，右侧露出 track 底色（与预览 .mood-seg width% 一致）。
    // 段宽按总宽绝对定位：Row 的剩余宽约束会让 fillMaxWidth 分数逐段缩水
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(PillShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        val totalWidth = maxWidth
        var acc = 0f
        stats.forEachIndexed { index, stat ->
            val targetFraction = stat.ratio.coerceAtLeast(0.01f)
            val fraction = remember { Animatable(0f) }
            LaunchedEffect(targetFraction, stat.mood) {
                delay(index * BAR_STAGGER_MS)
                fraction.animateTo(targetValue = targetFraction, animationSpec = BarSpring)
            }
            Box(
                modifier = Modifier
                    .offset(x = totalWidth * acc)
                    .width(totalWidth * fraction.value)
                    .height(barHeight)
                    .background(stat.mood.statsColor())
            )
            acc += fraction.value
        }
    }
}

@Composable
private fun MoodLegendRow(stat: MoodStat, metrics: StatisticsMetrics) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(metrics.moodRowGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stat.mood.emoji(),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = metrics.moodEmojiFontSize)
        )
        Text(
            text = stringResource(stat.mood.displayNameRes()),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = metrics.moodRowFontSize,
                letterSpacing = (-0.14).sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = pluralStringResource(
                R.plurals.stat_mood_legend_format,
                stat.count,
                stat.count,
                (stat.ratio * 100).toInt()
            ),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.5.sp,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(stat.mood.statsColor())
        )
    }
}

@Composable
private fun CardEmptyHint(text: String, fontSize: androidx.compose.ui.unit.TextUnit = 13.5.sp) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = fontSize,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 14.dp)
    )
}

// 卡片小标签：12sp SemiBold 三级色 + 0.04em 正字距
@Composable
internal fun StatCardLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}
