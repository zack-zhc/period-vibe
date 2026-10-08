package com.example.periodvibe.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Shape
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.HomeListShape
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.ui.theme.primaryInk

// 获取今日贴士（按阶段从 string-array 中随机取一条，返回资源 ID 数组由组合侧解析）
fun getTodayTipResArray(phase: CyclePhase): Int {
    return when (phase) {
        CyclePhase.MENSTRATION -> R.array.home_tips_menstruation
        CyclePhase.FOLLICULAR -> R.array.home_tips_follicular
        CyclePhase.OVULATION -> R.array.home_tips_ovulation
        CyclePhase.FERTILE -> R.array.home_tips_fertile
        CyclePhase.LUTEAL -> R.array.home_tips_luteal
        CyclePhase.SAFE -> R.array.home_tips_safe
    }
}

// ============================================================================
// iOS 分组列表卡（design-preview/home-apple-preview.html 的 .list-card/.row）：
// 白卡 22dp 圆角，行 = 图标瓦片 + 标题 + 值 + 可选披露箭头，行高 ≥54dp，
// 行间发丝分隔线；可点击行按压整行缩放 0.98 + track 底。
// ============================================================================

// 分组列表卡容器：白底（surfaceContainerLowest）+ HomeListShape 圆角
@Composable
fun GroupedListCard(
    modifier: Modifier = Modifier,
    shape: Shape = HomeListShape,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column { content() }
    }
}

// 行间发丝分隔线（iOS separator 0.5px，与预览一致为整行通宽）
@Composable
fun GroupedRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline
    )
}

// 分组列表行：30dp 圆角瓦片图标 + 15sp 标题 + 15sp 二级值（+ 披露箭头 / 点击按压反馈）。
// 横屏矮高度机位可传入压缩度量（行高 44 / 字 14sp / 瓦片 28），默认值即竖屏现状
@Composable
fun GroupedRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    minHeight: Dp = 54.dp,
    textSize: TextUnit = 15.sp,
    iconTileSize: Dp = 30.dp,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 12.dp,
    contentSpacing: Dp = AppSpacing.md
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val clickable = onClick != null
    val scale by animateFloatAsState(
        targetValue = if (clickable && pressed) 0.98f else 1f,
        animationSpec = tween(100),
        label = "rowScale"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (clickable) {
                    Modifier.background(
                        if (pressed) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (clickable) {
                    Modifier.clickableRow(interaction, onClick!!)
                } else {
                    Modifier
                }
            )
            .heightIn(min = minHeight)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(contentSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 图标瓦片：方块 9dp 圆角，相位色 12% tint 底 + 相位色图标
        Box(
            modifier = Modifier
                .size(iconTileSize)
                .clip(RoundedCornerShape(9.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = textSize,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = textSize,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.widthIn(max = 200.dp)
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// 无涟漪点击（按压反馈由缩放/底色承担，iOS 风格不用 Material ripple）
private fun Modifier.clickableRow(
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit
): Modifier = this.then(
    Modifier.clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
    )
)

// ============================================================================
// 空状态功能预告区：eyebrow 小节标题 + 分组列表卡两行
// ============================================================================
@Composable
fun FeaturePreviewCard(
    modifier: Modifier = Modifier,
    metrics: HomeMetrics = HomeMetrics.Default
) {
    // 图标压在 12% tint 底上：浅色模式用文字安全变体（primary / 阶段色原色当图形只有 2.1–2.8:1）
    val primaryIcon = primaryInk()
    val tipsAccent = phaseData(CyclePhase.OVULATION).accentText

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        // eyebrow：11sp Bold 正字距（iOS feat-eyebrow）
        Text(
            text = stringResource(R.string.home_feature_preview_title),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.3.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.padding(start = 6.dp)
        )

        GroupedListCard(shape = metrics.listShape) {
            GroupedRow(
                icon = Icons.Outlined.CalendarMonth,
                iconTint = primaryIcon,
                title = stringResource(R.string.home_feature_prediction),
                value = stringResource(R.string.home_feature_prediction_desc),
                minHeight = metrics.rowMinHeight,
                textSize = metrics.rowTextSize,
                iconTileSize = metrics.rowIconTileSize,
                horizontalPadding = metrics.rowHPadding,
                verticalPadding = metrics.rowVPadding,
                contentSpacing = metrics.rowSpacing
            )
            GroupedRowDivider()
            GroupedRow(
                icon = Icons.Outlined.AutoAwesome,
                iconTint = tipsAccent,
                title = stringResource(R.string.home_feature_tips),
                value = stringResource(R.string.home_feature_tips_desc),
                minHeight = metrics.rowMinHeight,
                textSize = metrics.rowTextSize,
                iconTileSize = metrics.rowIconTileSize,
                horizontalPadding = metrics.rowHPadding,
                verticalPadding = metrics.rowVPadding,
                contentSpacing = metrics.rowSpacing
            )
        }
    }
}
