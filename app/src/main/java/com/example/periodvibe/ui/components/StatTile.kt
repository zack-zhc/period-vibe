package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// 统计 2×2 指标瓷砖（历史页/统计页共用的 StatTile，此前两份私有实现仅差 metric
// 参数类型）：色点标签（12sp SemiBold 三级色 + 0.04em 正字距）+ 大数值负字距 +
// 可选单位下标；度量经 StatTileMetrics 传入（各页 *Metrics 提供）。
// ============================================================================

/** 瓷砖的机位度量（HistoryMetrics / StatisticsMetrics 中同名值的投影） */
data class StatTileMetrics(
    val shape: androidx.compose.ui.graphics.Shape,
    val hPadding: Dp,
    val topPadding: Dp,
    val bottomPadding: Dp,
    val labelFontSize: TextUnit,
    val unitFontSize: TextUnit,
    val valueTopPadding: Dp,
    val minHeight: Dp = 0.dp
)

@Composable
fun StatTile(
    label: String,
    chipColor: Color,
    value: String,
    metrics: StatTileMetrics,
    modifier: Modifier = Modifier,
    unit: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    valueSize: TextUnit = 27.sp
) {
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    Surface(
        shape = metrics.shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.defaultMinSize(minHeight = metrics.minHeight)
    ) {
        Column(
            modifier = Modifier.padding(
                start = metrics.hPadding,
                end = metrics.hPadding,
                top = metrics.topPadding,
                bottom = metrics.bottomPadding
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(chipColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = metrics.labelFontSize,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = faint
                )
            }
            Row(
                modifier = Modifier.padding(top = metrics.valueTopPadding),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = valueSize,
                        lineHeight = valueSize,
                        letterSpacing = (-0.55).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = metrics.unitFontSize,
                            letterSpacing = 0.sp
                        ),
                        fontWeight = FontWeight.Medium,
                        color = faint,
                        modifier = Modifier.padding(start = 3.dp, bottom = 1.dp)
                    )
                }
            }
        }
    }
}
