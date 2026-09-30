package com.example.periodvibe.ui.history.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.history.HistoryMetrics
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.components.rememberPressScale

// 悬浮批量操作条（预览 .bottombar）：60dp 高 30dp 全圆角胶囊，
// 半透明材质底 + 阴影；左计数 15sp SemiBold，右 destructive 删除胶囊（禁用 = track 底浅字）
private val FloatingBarShape = RoundedCornerShape(30.dp)

private val barSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

private val barSlideSpring = spring<IntOffset>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

@Composable
fun EditModeBottomBar(
    visible: Boolean,
    selectedCount: Int,
    onDeleteClick: () -> Unit,
    metrics: HistoryMetrics = HistoryMetrics.Default,
    modifier: Modifier = Modifier
) {
    val isDark = isDarkTheme()
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(animationSpec = barSlideSpring, initialOffsetY = { it }) +
                fadeIn(animationSpec = barSpring),
            exit = slideOutVertically(animationSpec = barSlideSpring, targetOffsetY = { it }) +
                fadeOut(animationSpec = barSpring)
        ) {
            Row(
                modifier = Modifier
                    // 宽屏限宽 560 居中在内容区（预览横屏 .bottombar）；竖屏通栏
                    .widthIn(max = metrics.barMaxWidth)
                    .fillMaxWidth()
                    // 只消费底部 inset：横屏挖孔在侧边垂直居中，限宽居中的操作条碰不到它；
                    // 横向 inset 在此消费会让条身不对称内缩（挖孔仅单侧）
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Bottom
                        )
                    )
                    .padding(horizontal = 16.dp)
                    .padding(bottom = metrics.barBottomMargin)
                    .shadow(
                        elevation = 8.dp,
                        shape = FloatingBarShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.5f else 0.16f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.5f else 0.16f),
                        clip = false
                    )
                    // 半透明材质底（预览 --bar-bg 86%）
                    .background(
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f),
                        FloatingBarShape
                    )
                    .height(metrics.barHeight)
                    .padding(start = 22.dp, end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_selected_count, selectedCount),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        letterSpacing = (-0.15).sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                DeletePill(
                    enabled = selectedCount > 0,
                    onClick = onDeleteClick
                )
            }
        }
    }
}

// 删除胶囊（预览 .bb-del）：destructive 实底白字；禁用 = track 底 + 浅字；按压缩放 0.94
@Composable
private fun DeletePill(enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale = rememberPressScale(interaction, 0.94f, enabled, androidx.compose.animation.core.tween(100))
    val track = MaterialTheme.colorScheme.surfaceVariant
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(PillShape)
            .background(if (enabled) MaterialTheme.colorScheme.error else track)
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = null,
            tint = if (enabled) Color.White else faint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = stringResource(R.string.history_delete),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.5.sp,
                letterSpacing = (-0.14).sp
            ),
            fontWeight = FontWeight.Bold,
            color = if (enabled) Color.White else faint
        )
    }
}
