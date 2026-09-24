package com.example.periodvibe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

// ============================================================================
// iOS 悬浮顶栏（design-preview 各页预览稿 .nav / .nav-material 的通用实现）
//
// 材质自屏幕顶边起（含状态栏区）；透明度由滚动量驱动（barHeight 内渐显），
// 静止在顶部时整条全透明。显示时为完全不透明纯色：无磨砂模糊，
// 滚动内容从栏下经过但不可透见。
// ============================================================================

/** 滚动偏移 → 材质不透明度（barHeight 内 0→1） */
private fun materialAlpha(scrollPx: Float, barHeightPx: Float): Float =
    (scrollPx / barHeightPx).coerceIn(0f, 1f)

/** 滚动偏移 → 居中小标题不透明度（大标题收进导航栏后淡入，§7 空间一致） */
private fun barTitleAlpha(scrollPx: Float, density: androidx.compose.ui.unit.Density): Float {
    val px34 = with(density) { 34.dp.toPx() }
    val px30 = with(density) { 30.dp.toPx() }
    return ((scrollPx - px34) / px30).coerceIn(0f, 1f)
}

/**
 * 悬浮顶栏。[topInset] 为状态栏 inset（材质自屏幕顶边起）；
 * [leading]/[title]/[trailing] 为导航槽位，title 居中并随滚动淡入。
 * 材质为完全不透明纯色（无磨砂模糊）；[materialOpacity] 默认 1.0。
 */
@Composable
fun FrostedTopBar(
    scrollPx: () -> Float,
    topInset: Dp,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    fadeHeight: Dp = 14.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    materialOpacity: Float = 1f,
    fadeColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
    rubberBand: IosRubberBandState? = null,
    leading: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) {
    val density = LocalDensity.current
    val barHeightPx = with(density) { barHeight.toPx() }
    // 材质渐显由真实滚动量 + 底部过滚量驱动：内容被拉离顶边时顶栏跟手渐显；
    // 顶部下拉过滚不计入，顶栏保持隐藏（iOS 行为）
    val y = scrollPx() + (rubberBand?.bottomOverPx ?: 0f)
    val alpha = materialAlpha(y, barHeightPx)
    val titleAlpha = barTitleAlpha(y, density)

    Box(modifier = modifier.fillMaxWidth()) {
        // 1. 不透明材质底（屏幕顶部与导航行同一条材质）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset + barHeight)
                .graphicsLayer { this.alpha = alpha }
                .background(materialColor.copy(alpha = materialOpacity))
        )
        // 3. 底缘渐隐（无 1px 硬分割线）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(fadeHeight)
                .offset(y = topInset + barHeight)
                .graphicsLayer { this.alpha = alpha }
                .background(
                    Brush.verticalGradient(
                        listOf(fadeColor, Color.Transparent)
                    )
                )
        )
        // 4. 居中小标题（叠在槽位行下层，互不遮挡）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .offset(y = topInset)
                .graphicsLayer { this.alpha = titleAlpha },
            contentAlignment = Alignment.Center
        ) {
            title()
        }
        // 5. 导航槽位行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .offset(y = topInset)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            leading()
            trailing()
        }
    }
}

/** [FrostedTopBar] 便捷重载：直接吃 [ScrollState] */
@Composable
fun FrostedTopBar(
    scrollState: ScrollState,
    topInset: Dp,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    fadeHeight: Dp = 14.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    materialOpacity: Float = 1f,
    fadeColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
    rubberBand: IosRubberBandState? = null,
    leading: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) = FrostedTopBar(
    scrollPx = { scrollState.value.toFloat() },
    topInset = topInset,
    modifier = modifier,
    barHeight = barHeight,
    fadeHeight = fadeHeight,
    materialColor = materialColor,
    materialOpacity = materialOpacity,
    fadeColor = fadeColor,
    rubberBand = rubberBand,
    leading = leading,
    title = title,
    trailing = trailing
)

/** [FrostedTopBar] 便捷重载：直接吃 [LazyListState]（首项偏移 + 已滚动量） */
@Composable
fun FrostedTopBar(
    scrollState: LazyListState,
    topInset: Dp,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    fadeHeight: Dp = 14.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    materialOpacity: Float = 1f,
    fadeColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
    rubberBand: IosRubberBandState? = null,
    leading: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) = FrostedTopBar(
    scrollPx = {
        // 首项（大标题）被滚出的像素即滚动量；首项滚出后材质视为全显
        if (scrollState.firstVisibleItemIndex > 0) {
            Float.POSITIVE_INFINITY
        } else {
            scrollState.firstVisibleItemScrollOffset.toFloat()
        }
    },
    topInset = topInset,
    modifier = modifier,
    barHeight = barHeight,
    fadeHeight = fadeHeight,
    materialColor = materialColor,
    materialOpacity = materialOpacity,
    fadeColor = fadeColor,
    rubberBand = rubberBand,
    leading = leading,
    title = title,
    trailing = trailing
)

// 导航透明圆钮：主色图标，按压缩放 0.88 + tint 底（预览 .round-btn）
@Composable
fun NavBarRoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = tween(100),
        label = "navBarRoundBtnScale"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(36.dp)
            .clip(CircleShape)
            .background(
                if (pressed) {
                    // 导航动作色 = iOS systemBlue（色彩体系中的 secondary）
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(iconSize)
        )
    }
}
