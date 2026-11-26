package com.example.periodvibe.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.phaseWindowForDay
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// ============================================================================
// 首页「接下来」的 28 天时间线
// ----------------------------------------------------------------------------
// 它承担两件事：
//   1. 取代原来两枚统计瓦片：把"下次经期 / 预计排卵"放进一条从今天出发的时间轴；
//   2. 充当相位色的图例：四个阶段怎么分布，一眼看到，不再需要环上画四段弧。
//
// 口径与首页环、日历一致：相位来源是 domain 的 phaseWindowForDay（黄体期来自设置）。
// ============================================================================

/** 从今天起 [days] 天，逐日所属阶段（与环/日历同一套分段函数） */
fun forecastPhases(
    cycleDay: Int,
    cycleLength: Int,
    periodLength: Int,
    lutealPhase: Int,
    days: Int = 28
): List<CyclePhase> = List(days) { offset ->
    val day = ((cycleDay - 1 + offset) % cycleLength) + 1
    phaseWindowForDay(day, cycleLength, periodLength, lutealPhase)?.phase ?: CyclePhase.LUTEAL
}

@Composable
fun ForecastTimelineCard(
    cycleDay: Int,
    cycleLength: Int,
    periodLength: Int,
    lutealPhase: Int,
    today: LocalDate,
    ovulationDate: LocalDate?,
    overdueDays: Int?,
    hasCurrentCycle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val cells = remember(cycleDay, cycleLength, periodLength, lutealPhase) {
        forecastPhases(cycleDay, cycleLength, periodLength, lutealPhase)
    }
    val todayPhase = cells.first()
    val nextPeriodIndex = cells.indexOfFirst { it == CyclePhase.MENSTRATION }
    val ovulationIndex = ovulationDate
        ?.let { ChronoUnit.DAYS.between(today, it).toInt() }
        ?.takeIf { it in 0 until cells.size }
        ?: cells.indexOfFirst { it == CyclePhase.OVULATION }
        .takeIf { it >= 0 }

    val menstrualAccent = phaseData(CyclePhase.MENSTRATION).accent
    val ovulationAccent = phaseData(CyclePhase.OVULATION).accent

    fun dateAt(index: Int): String = today.plusDays(index.toLong()).format(dateFormatter)

    val (firstLabel, firstValue, firstIsError) = when {
        overdueDays != null && overdueDays > 0 -> Triple(
            stringResource(R.string.home_next_period),
            pluralStringResource(
                R.plurals.home_late_with_date,
                overdueDays,
                today.minusDays(overdueDays.toLong()).format(dateFormatter),
                overdueDays
            ),
            true
        )

        hasCurrentCycle && todayPhase == CyclePhase.MENSTRATION -> Triple(
            stringResource(R.string.home_timeline_this_period),
            stringResource(R.string.home_ring_day_unit, cycleDay, periodLength),
            false
        )

        nextPeriodIndex > 0 -> Triple(
            stringResource(R.string.home_next_period),
            pluralStringResource(R.plurals.home_next_period_value, nextPeriodIndex, dateAt(nextPeriodIndex), nextPeriodIndex),
            false
        )

        // 今天正好落在预测经期窗口内：环上已经给出「预计今天」，这里不能再退回「暂未估算」
        nextPeriodIndex == 0 -> Triple(
            stringResource(R.string.home_next_period),
            stringResource(R.string.home_next_period_today),
            false
        )

        else -> Triple(
            stringResource(R.string.home_next_period),
            stringResource(R.string.home_expressive_not_yet),
            false
        )
    }
    val secondLabel = stringResource(R.string.home_expressive_ovulation)
    val secondValue = when {
        ovulationIndex == null -> stringResource(R.string.home_expressive_not_yet)
        ovulationIndex == 0 -> stringResource(R.string.home_timeline_today)
        else -> "${dateAt(ovulationIndex)} · ${
            pluralStringResource(R.plurals.home_days_later, ovulationIndex, ovulationIndex)
        }"
    }

    Surface(
        onClick = onClick,
        shape = ListCardShape,
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            ForecastStrip(
                cells = cells,
                ovulationIndex = ovulationIndex,
                todayColor = cs.onSurface
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                ForecastCaption(
                    dot = if (firstIsError) cs.error else menstrualAccent,
                    label = firstLabel,
                    value = firstValue,
                    valueColor = if (firstIsError) cs.error else cs.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                ForecastCaption(
                    dot = ovulationAccent,
                    label = secondLabel,
                    value = secondValue,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ForecastStrip(
    cells: List<CyclePhase>,
    ovulationIndex: Int?,
    todayColor: androidx.compose.ui.graphics.Color
) {
    val menstrualAccent = phaseData(CyclePhase.MENSTRATION).accent
    val ovulationAccent = phaseData(CyclePhase.OVULATION).accent
    val bandColors = cells.map { phase ->
        when (phase) {
            CyclePhase.MENSTRATION -> menstrualAccent
            CyclePhase.OVULATION -> ovulationAccent.copy(alpha = 0.85f)
            CyclePhase.FOLLICULAR -> phaseData(phase).accent.copy(alpha = 0.55f)
            else -> phaseData(phase).accent.copy(alpha = 0.40f)
        }
    }

    Column(Modifier.fillMaxWidth()) {
        // 标记行：今天（实心点）/ 预计排卵（空心圈）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            cells.forEachIndexed { index, _ ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        index == 0 -> Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(todayColor)
                        )

                        index == ovulationIndex -> Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, ovulationAccent, CircleShape)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        // 相位色带：经期段略高，读起来像"一条带上的隆起"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            cells.forEachIndexed { index, phase ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (phase == CyclePhase.MENSTRATION) 12.dp else 8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(bandColors[index])
                )
            }
        }
    }
}

@Composable
private fun ForecastCaption(
    dot: androidx.compose.ui.graphics.Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = modifier, verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Spacer(Modifier.width(6.dp))
        Column {
            Text(
                text = label,
                style = AppType.timelineLabel(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = value,
                style = AppType.timelineValue(),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
