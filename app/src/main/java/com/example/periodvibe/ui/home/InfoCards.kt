package com.example.periodvibe.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.glass.rememberPressState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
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
import com.example.periodvibe.ui.theme.CardContentInset
import com.example.periodvibe.ui.theme.ListCardShape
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
// 白卡（圆角见全站卡片 token），行 = 图标瓦片 + 标题 + 值 + 可选披露箭头，行高 ≥54dp，
// 行间发丝分隔线；可点击行按压整行缩放 0.98 + track 底。
// ============================================================================

// 分组列表卡容器：卡面（surfaceContainerLowest）+ 列表卡圆角 token（24，全机位同值，
// 由 metrics.listShape 传入）+ 发丝描边 + 内容层纵向内缩（圆角卡的光学边，见 CardContentInset）
@Composable
fun GroupedListCard(
    modifier: Modifier = Modifier,
    shape: Shape = ListCardShape,
    contentInset: Dp = CardContentInset,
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
        Column(modifier = Modifier.padding(vertical = contentInset)) { content() }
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

// 分组列表行：圆角瓦片图标 + 15sp 标题 + 15sp 二级值（+ 披露箭头 / 点击按压反馈）。
// 横屏矮高度机位可传入压缩度量（行高 44 / 字 14sp / 瓦片 28），默认值即竖屏现状
@Composable
fun GroupedRow(
    icon: ImageVector,
    /** 瓦片的**实底色**（系统相位色 / 主色）；图标一律白色——与设置页 AppleIconTile 同一档 */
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
        // 图标瓦片：**实底系统色 + 白色图标**（iOS 分组列表行的一贯做法，与设置页
        // AppleIconTile 同一档）。此前是"12% tint 底 + 同色图标"——粉底粉图 / 紫底紫图
        // 那种淡色双层，落在浅卡上既没有色块的分量，也读作"模板感"。
        Box(
            modifier = Modifier
                .size(iconTileSize)
                .clip(RoundedCornerShape(9.dp))
                .background(iconTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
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
// 空状态功能预告区：eyebrow 小节标题 + 并列两张功能瓦卡
// （原为分组列表两行：标题 + 15sp 值挤同一行，值被 maxLines=1 截断且读作设置页，
// 这里按"卖点卡"重做——瓦片、标题、描述纵向排，两卡等宽等高、描述换行不截断）
// ============================================================================
@Composable
fun FeaturePreviewCard(
    modifier: Modifier = Modifier,
    metrics: HomeMetrics = HomeMetrics.Default
) {
    // 实底瓦片用**饱和系统色**（不是文字安全变体）：白图标压在色块上，
    // 对比由白字自己保证，不必再压暗一档（那是 12% tint 底时代的要求）
    val primaryIcon = MaterialTheme.colorScheme.primary
    val tipsAccent = phaseData(CyclePhase.OVULATION).accent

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

        Row(
            // 等高两卡：IntrinsicSize.Min 取两卡内容的最小内在高（按各自实际宽换行），
            // 矮卡随高卡撑齐，底边对齐而不是文字错位
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            FeatureTile(
                icon = Icons.Outlined.CalendarMonth,
                iconTint = primaryIcon,
                title = stringResource(R.string.home_feature_prediction),
                description = stringResource(R.string.home_feature_prediction_desc),
                metrics = metrics,
                modifier = Modifier.weight(1f)
            )
            FeatureTile(
                icon = Icons.Outlined.AutoAwesome,
                iconTint = tipsAccent,
                title = stringResource(R.string.home_feature_tips),
                description = stringResource(R.string.home_feature_tips_desc),
                metrics = metrics,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// 功能瓦卡：实底瓦片图标 + 半粗标题 + 可换行描述（Row 外层 IntrinsicSize.Min 等高，
// 矮卡底部自然留白而不是顶部文字错位）
@Composable
private fun FeatureTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    metrics: HomeMetrics,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = ListCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = metrics.featureTilePadH,
                    vertical = metrics.featureTilePadV
                ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs + AppSpacing.xxs)
        ) {
            // 图标瓦片：实底系统色 + 白图标（与 GroupedRow / 设置页 AppleIconTile 同一档）
            Box(
                modifier = Modifier
                    .size(metrics.featureTileIconSize)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(metrics.featureTileIconGlyphSize)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = metrics.featureTileTitleFontSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.15).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = metrics.featureTileDescFontSize,
                    lineHeight = metrics.featureTileDescFontSize * 1.35f,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
