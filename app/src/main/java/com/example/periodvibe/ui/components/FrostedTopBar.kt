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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.hazeGlass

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
 * 材质为 haze 进度模糊（progressive blur）：模糊自顶边最强、向下渐隐到无，
 * 带高 = 状态栏 + 导航行 + [blurExtension]；强度随滚动渐显（静止在顶部时整条全透明）。
 * 无底缘渐隐/分割线（模糊自身的渐隐就是收边）。[hazeState] 由页面持有，
 * 其滚动体需挂 `Modifier.hazeSource(hazeState)` 供本栏采样。
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun FrostedTopBar(
    scrollPx: () -> Float,
    topInset: Dp,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    // 模糊带下探高度：模糊区 = 状态栏 + 导航行 + 本值（渐进模糊有足够的过渡高度，
    // 不再贴着导航行下沿急收）；只影响材质带、不参与任何页面布局留白
    blurExtension: Dp = 28.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    materialOpacity: Float = 1f,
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
    // 进度模糊材质（示例 ScaffoldSample Progressive 档）：材质外观一次录制，
    // 只有逐帧变化的渐显 alpha 走 graphicsLayer，不重建 Style。
    // HazeMaterials.regular 为 @Composable（读主题），不能在 remember 块内调用
    val blurMaterial = HazeMaterials.regular(materialColor)
    val blurStyle = remember(blurMaterial, materialOpacity) {
        blurMaterial.then {
            alpha(materialOpacity)
            progressive(HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f))
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // 1. 进度模糊材质底（屏幕顶部与导航行同一条材质，向下多探 blurExtension）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset + barHeight + blurExtension)
                .graphicsLayer { this.alpha = alpha }
                .hazeBlur(
                    input = HazeInput.Sources(hazeState),
                    style = blurStyle
                )
        )
        // 3. 居中小标题（叠在槽位行下层，互不遮挡）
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
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    blurExtension: Dp = 28.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    materialOpacity: Float = 1f,
    rubberBand: IosRubberBandState? = null,
    leading: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {}
) = FrostedTopBar(
    scrollPx = { scrollState.value.toFloat() },
    topInset = topInset,
    hazeState = hazeState,
    modifier = modifier,
    barHeight = barHeight,
    blurExtension = blurExtension,
    materialColor = materialColor,
    materialOpacity = materialOpacity,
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
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    barHeight: Dp = 46.dp,
    blurExtension: Dp = 28.dp,
    materialColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    materialOpacity: Float = 1f,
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
    hazeState = hazeState,
    modifier = modifier,
    barHeight = barHeight,
    blurExtension = blurExtension,
    materialColor = materialColor,
    materialOpacity = materialOpacity,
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
    val scale = rememberPressScale(interaction, 0.88f, true, tween(100))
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

// ----------------------------------------------------------------------------
// 导航玻璃圆钮（haze glass，示例 sample/components/GlassButton.kt 同款）：
// 圆形液态玻璃 + 内联图标（56dp 圈 ← 示例 scaffold 顶栏的 56dp 玻璃返回钮）。
//
// 采样同窗口内更早绘制的 hazeSource 节点——调用方 rememberHazeState() 并把
// Modifier.hazeSource(state) 挂到页面滚动体上（确保被采样层不透明：源节点自带底色）。
// 按压光效/折射/缩放由玻璃材质自身的交互响应播放（interactionSource 传入）。
// Android 12（API 31/32）无 AGSL 运行时着色器，自动降级为着色 + 边缘光（无模糊/折射）。
// ----------------------------------------------------------------------------
@OptIn(ExperimentalHazeApi::class)
@Composable
fun NavBarGlassButton(
    icon: ImageVector,
    contentDescription: String,
    hazeState: HazeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp
) {
    val interaction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    // 外观一次性录制（haze 的 Style 为不可变录制序列，值变化需重建）；
    // 着色取 App 主题面而非 haze 内建外观响应——App 内强制深浅色与系统外观不一致时后者会跑偏
    val style = remember(colors) {
        GlassStyle.regular then GlassStyle {
            shape(CircleShape)
            backgroundColor(colors.surface)
            tint(colors.surface.copy(alpha = 0.16f))
            pressed {
                lightingIntensity(1f)
                refractionMultiplier(1.08f)
                scale(0.98f)
            }
        }
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = style,
                interactionSource = interaction,
                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                interactionReducedMotionPolicy = GlassReducedMotionPolicy.System
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.onSurface,
            modifier = Modifier.size(iconSize)
        )
    }
}
