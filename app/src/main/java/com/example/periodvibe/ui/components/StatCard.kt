package com.example.periodvibe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

// 统计卡统一圆角：与设计稿 rounded-xl（48dp）及历史页卡片一致
private val StatCardShape = RoundedCornerShape(48.dp)

/** 指标统计卡（图标 + 标签 + 数值 + 可选单位），历史页与统计页共用 */
@Composable
fun StatCard(
    icon: ImageVector,
    iconColor: Color,
    label: String,
    value: String,
    valueColor: Color,
    valueStyle: TextStyle,
    unit: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    showBorder: Boolean = true,
    showUnit: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = StatCardShape,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    unitColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = if (showBorder) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(iconSize)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = labelColor
            )
            Row {
                Text(
                    text = value,
                    style = valueStyle,
                    color = valueColor,
                    modifier = Modifier.alignBy(FirstBaseline)
                )
                if (unit != null && showUnit) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodySmall,
                        color = unitColor,
                        modifier = Modifier.alignBy(FirstBaseline)
                    )
                }
            }
        }
    }
}
