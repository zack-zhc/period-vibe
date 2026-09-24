package com.example.periodvibe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

// ============================================================================
// iOS 悬浮磨砂顶栏（design-preview 各页预览稿 .nav / .nav-material 的通用实现）
//
// 三件套：
//  1. [rememberFrostedBackdrop]      创建录制层；
//  2. [frostedBackdropSource]        加在任意滚动体（Column/LazyColumn…）上，
//     把其屏幕空间画面录制进录制层；
//  3. [FrostedTopBar]                悬浮顶栏：重绘录制层 + 高斯模糊（Android 无
//     backdrop-filter 的等价实现）+ 半透明材质 + 底缘渐隐 + 导航槽位。
//
// 材质自屏幕顶边起（含状态栏区），与模糊带同界；透明度由滚动量驱动
// （barHeight 内渐显），静止在顶部时整条全透明。
// ============================================================================

/** 创建磨砂顶栏的 backdrop 录制层 */
@Composable
fun rememberFrostedBackdrop(): GraphicsLayer = rememberGraphicsLayer()

/**
 * 滚动体录制修饰符：正常绘制的同时把画面录进 [layer]，供 [FrostedTopBar] 重绘模糊。
 * 需置于滚动修饰符之外（链上更靠前），录制的才是滚动后的屏幕空间画面。
 */
fun Modifier.frostedBackdropSource(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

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
 * 悬浮磨砂顶栏。[backdrop] 为滚动体经 [frostedBackdropSource] 录制的层；
 * [topInset] 为状态栏 inset（材质与模糊自屏幕顶边起）；
 * [leading]/[title]/[trailing] 为导航槽位，title 居中并随滚动淡入。
 */
@Composable
fun FrostedTopBar(
    backdrop: GraphicsLayer,
    scrollPx: () -> Float,
    topInset: Dp,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    blurRadius: Dp = 24.dp,
    fadeHeight: Dp = 14.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    fadeColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
    rubberBand: IosRubberBandState? = null,
    leading: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) {
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }
    val barHeightPx = with(density) { barHeight.toPx() }
    // 材质渐显由真实滚动量 + 底部过滚量驱动：内容被拉离顶边时顶栏跟手渐显；
    // 顶部下拉过滚不计入，顶栏保持隐藏（iOS 行为）
    val y = scrollPx() + (rubberBand?.bottomOverPx ?: 0f)
    val alpha = materialAlpha(y, barHeightPx)
    val titleAlpha = barTitleAlpha(y, density)

    Box(modifier = modifier.fillMaxWidth()) {
        // 1. 模糊带：重绘录制层 + 高斯模糊，裁剪在带内（不越界到下方内容）
        FrostedBackdropBand(
            backdrop = backdrop,
            height = topInset + barHeight,
            blurRadius = blurRadius
        )
        // 1b. 静止时用页面背景色盖住模糊带（代替层 alpha 渐隐，保护 RenderEffect）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset + barHeight)
                .graphicsLayer { this.alpha = 1f - alpha }
                .background(MaterialTheme.colorScheme.surface)
        )
        // 2. 半透明材质底（与模糊带同界，屏幕顶部与导航行同一条材质）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset + barHeight)
                .graphicsLayer { this.alpha = alpha }
                .background(materialColor.copy(alpha = 0.80f))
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
    backdrop: GraphicsLayer,
    scrollState: ScrollState,
    topInset: Dp,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    blurRadius: Dp = 24.dp,
    fadeHeight: Dp = 14.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    fadeColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
    rubberBand: IosRubberBandState? = null,
    leading: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) = FrostedTopBar(
    backdrop = backdrop,
    scrollPx = { scrollState.value.toFloat() },
    topInset = topInset,
    modifier = modifier,
    barHeight = barHeight,
    blurRadius = blurRadius,
    fadeHeight = fadeHeight,
    materialColor = materialColor,
    fadeColor = fadeColor,
    rubberBand = rubberBand,
    leading = leading,
    title = title,
    trailing = trailing
)

/** [FrostedTopBar] 便捷重载：直接吃 [LazyListState]（首项偏移 + 已滚动量） */
@Composable
fun FrostedTopBar(
    backdrop: GraphicsLayer,
    scrollState: LazyListState,
    topInset: Dp,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    blurRadius: Dp = 24.dp,
    fadeHeight: Dp = 14.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    fadeColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
    rubberBand: IosRubberBandState? = null,
    leading: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) = FrostedTopBar(
    backdrop = backdrop,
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
    blurRadius = blurRadius,
    fadeHeight = fadeHeight,
    materialColor = materialColor,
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
    val pressed by interaction.collectIsPressedAsState()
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

/**
 * 磨砂模糊带（共享实现）：重绘 [backdrop] 录制层并施加高斯模糊，裁剪在带内。
 * FrostedTopBar 与日历悬浮头部等常驻材质共用，保证全站模糊观感一致。
 */
@Composable
fun FrostedBackdropBand(
    backdrop: GraphicsLayer,
    height: Dp,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 24.dp
) {
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }
    // 双程嵌套 24dp（LAB 验证：单程上限 24dp，嵌套不触发上限；等效 ≈95px 高斯，
    // 足以把 80px 级色块熔成均匀雾面）；内容原位重绘、不做预拉伸，
    // 保证整条带是均匀磨砂且栏上文本压在平滑雾面上可读。
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                clip = true
                shape = RectangleShape
                renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
            }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    clip = true
                    shape = RectangleShape
                    renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
                }
                .drawWithContent {
                    drawLayer(backdrop)
                }
        )
    }
}
