package com.example.periodvibe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.theme.isDarkTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.glass.GlassDefaults
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.material3.material3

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

// 导航透明圆钮已废弃：导航层按钮一律用玻璃件（NavBarGlassButton / NavBarGlassGroup），
// 原来的透明圆钮（NavBarRoundButton）在 commit 迁移后不再有调用点。

// ----------------------------------------------------------------------------
// 导航玻璃件共用配方（玻璃返回钮 / 玻璃动作组 / 宿主悬浮底栏同源）
//
// 参数照示例代码来。示例里每个玻璃面是这么组起来的：
//
//   selectedStyle.style.material3().then { shape(...); lightPosition(...) }
//       .then(playgroundInteractionStyle())
//
// - `selectedStyle.style` = 内建 GlassStyle.regular / clear（示例 GlassPlaygroundStyle
//   的映射），本组件按「设置 → 外观 · 玻璃效果」在两者间取一
// - `.material3()` = 只写 backgroundColor(colorScheme.surface)（tint 默认 null 不写），
//   材质其余参数一律用内建值——之前为救"浅色平底上的观感"加的白化/增艳/镜面/边缘暗线/
//   尺寸响应式模糊全部撤掉，一切以示例参数为准
// - `.then { shape(shape) }` = 本组件的形状（圆钮取圆、动作组/胶囊取全圆）
// - `.then(playgroundInteractionStyle())` = 示例的交互响应参数（见下）
//
// 本应用浅色平底上两档的已知表现（实测量化）：
//   普通 regular → 玻璃 248 / 底色 242；通透 clear → 255（内建 clear 的 ambient 0.42 +
//   宽镜面 + whitePoint 0.17 在浅底上顶到纯白，选中透镜 255 会被吃掉）。
//   这是示例参数在本应用内容环境下的直接结果，若要压下来得回到手调（见 git 历史）。
// ----------------------------------------------------------------------------

/** 导航玻璃件形状：全圆（圆钮 = 方边取半，动作组/胶囊 = 半高） */
val NavGlassShape: RoundedCornerShape = RoundedCornerShape(50)

/** 动作组内单元的最小边长（组高 = 本值 + 上下 3dp 内边距） */
val NavGlassActionSize = 40.dp

private val NavGlassGroupPadding = 4.dp

/**
 * 交互响应（示例 playgroundInteractionStyle 同款参数）：hover 轻亮、press 全亮 + 折射上浮 +
 * 白点微移 + 0.98 缩放。只有传了 interactionSource 的玻璃件会响应。
 * 示例还套了 animate(toSpec = DefaultGlassHover/Press/ReleaseAnimationSpec)，那三个常量定义在
 * 示例工程内部（未随代码给出），这里用 haze 的默认动画曲线，参数值保持一致。
 */
@OptIn(ExperimentalHazeApi::class)
private val NavGlassInteractionStyle: GlassStyle = GlassStyle {
    hovered {
        lightingIntensity(0.35f)
        refractionMultiplier(1.02f)
        whitePointDelta(0.01f)
    }
    pressed {
        lightingIntensity(1f)
        refractionMultiplier(1.08f)
        whitePointDelta(0.04f)
        scale(0.98f)
    }
}

@OptIn(ExperimentalHazeApi::class)
@Composable
fun rememberNavGlassStyle(
    shape: RoundedCornerShape = NavGlassShape,
    // 额外着色（做"带色的玻璃件"：警示框顶部 ✕ 灰 / ✓ 蓝走这条）。
    // 关键：必须进材质自己的 tint——画在材质**底下**的背景会被采样的背后内容整个盖掉。
    // 深色档与暗玻璃底**合成**（compositeOver）而不是互相覆盖，浅色档直接用原色
    extraTint: Color? = null
): GlassStyle {
    // material3() 是 @Composable，须在 remember 之外取；基材随玻璃效果设置在 regular / clear 间切换
    val themed = appGlassBase().material3()
    val isDark = isDarkTheme()
    return remember(themed, shape, isDark, extraTint) {
        themed
            .then { shape(shape) }
            .then {
                val darkBase = if (isDark) Color(0xFF26262A).copy(alpha = 0.55f) else null
                // 深色档的暗玻璃底 = 参考深色档的 rgba(38,38,42,0.55)（压在纯黑页面上即
                // (21,21,23)）：内建深色档只做"压暗"，纯黑页面上没有可压的像素，
                // 不加这层材质会整个消失、只剩内缘亮线
                val tintColor = when {
                    darkBase != null && extraTint != null -> extraTint.compositeOver(darkBase)
                    darkBase != null -> darkBase
                    else -> extraTint
                }
                if (tintColor != null) tint(tintColor)
            }
            .then(NavGlassInteractionStyle)
    }
}

/**
 * 内缘亮线：沿玻璃件描一圈白线，顶缘最亮、向下渐隐，底缘一线微光。
 * haze 的镜面高光按形状法线算，48dp 圆钮 / 62dp 胶囊这类尺寸下读不出"玻璃厚度"，
 * 这圈内缘描边才是有厚度的锐利收边（参考：顶缘一寸高光 + 底缘一线微光）。
 *
 * @param cornerRadius 件的圆角：不传 = 药丸件（半径取高度一半，圆钮/胶囊/底栏）；
 *   圆角卡（警示框 28dp）传自己的圆角——半径写死在高度上会让卡片的收边变成胶囊形。
 */
@Composable
fun Modifier.glassRim(cornerRadius: Dp = Dp.Unspecified): Modifier {
    val isDark = isDarkTheme()
    val topAlpha = if (isDark) 0.22f else 0.65f
    val bottomAlpha = if (isDark) 0.08f else 0.30f
    val radiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    val hasRadius = cornerRadius != Dp.Unspecified
    return drawWithContent {
        drawContent()
        val strokeWidth = 1.dp.toPx()
        val inset = strokeWidth / 2f
        drawRoundRect(
            brush = Brush.verticalGradient(
                0.00f to Color.White.copy(alpha = topAlpha),
                0.25f to Color.Transparent,
                0.82f to Color.Transparent,
                1.00f to Color.White.copy(alpha = bottomAlpha)
            ),
            topLeft = Offset(inset, inset),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(
                if (hasRadius) {
                    (radiusPx - inset).coerceAtLeast(0f)
                } else {
                    (size.height - strokeWidth) / 2f
                }
            ),
            style = Stroke(width = strokeWidth)
        )
    }
}

/** 药丸件（圆钮 / 胶囊 / 悬浮底栏）的内缘亮线 = [glassRim] 的默认档 */
@Composable
fun Modifier.navGlassRim(): Modifier = glassRim()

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
    iconSize: Dp = 24.dp,
    size: Dp = 48.dp,
    // 玻璃底下的着色（做"带色的玻璃圆钮"：警告框顶部的 ✕ 灰 / ✓ 蓝走这条）；
    // 画在材质**之下**，所以玻璃的模糊/光学响应照旧，只是底子带了色
    wash: Color? = null,
    iconTint: Color? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    // 外观一次性录制（haze 的 Style 为不可变录制序列，值变化需重建）；
    // wash 同时进材质 tint（主）与底层背景（无 AGSL 的降级路径下仍可见）
    val style = rememberNavGlassStyle(extraTint = wash)
    Box(
        modifier = modifier
            .size(size)
            .then(if (wash != null) Modifier.background(wash, NavGlassShape) else Modifier)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = style,
                interactionSource = interaction,
                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                interactionReducedMotionPolicy = GlassReducedMotionPolicy.System
            )
            .clip(NavGlassShape)
            .navGlassRim()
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
            tint = iconTint ?: colors.onSurface,
            modifier = Modifier.size(iconSize)
        )
    }
}

// ----------------------------------------------------------------------------
// 导航玻璃动作组（示例 GlassPlaygroundSampleContent 的分组容器同款）：
// 相邻的多个导航动作合并进同一枚玻璃胶囊，而不是每个动作各画一圈玻璃——
// 材质上它们是"一块玻璃"，读起来是一个物件（与底栏悬浮胶囊同构）。
// 组内单元自带按压缩放 + 10% 主色底（玻璃上叠一层，与示例选中项的白色胶囊同构）。
// ----------------------------------------------------------------------------
@OptIn(ExperimentalHazeApi::class)
@Composable
fun NavBarGlassGroup(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val style = rememberNavGlassStyle()
    Row(
        modifier = modifier
            .hazeGlass(input = HazeInput.Sources(hazeState), style = style)
            .clip(NavGlassShape)
            .navGlassRim()
            .padding(horizontal = NavGlassGroupPadding, vertical = NavGlassGroupPadding),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** 组内图标动作：主色（导航动作色 = secondary）图标，按压 0.9 缩放 + 10% 主色圆底 */
@Composable
fun NavGlassIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    minSize: Dp = NavGlassActionSize
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale = rememberPressScale(interaction, 0.9f, true, tween(100))
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .clip(NavGlassShape)
            .background(
                if (pressed) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f)
                } else {
                    Color.Transparent
                }
            )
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
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(iconSize)
        )
    }
}
