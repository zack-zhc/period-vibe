package com.example.periodvibe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind

import com.example.periodvibe.ui.theme.isDarkTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassDefaults
import dev.chrisbanes.haze.glass.GlassReducedMotionPolicy
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.material3.material3
import dev.chrisbanes.haze.glass.OpticalSizeValue

// ============================================================================
// iOS 悬浮顶栏（iOS 26 顶栏 / 滚动边缘效果）
//
// 材质自屏幕顶边起（含状态栏区）只有一层，且没有实底色：
//   进度模糊 [rememberTopBarBlurMaterial]（跟手）：自顶边最强、向下渐隐到无，
//   内容从栏下滚过时透出模糊影子，强度按滚动量在 barHeight 内渐显（下拉过滚不计入）。
// 没有实色带、没有底缘分割线——模糊自身的渐隐就是收边。
//
// **也没有"常在的提亮收边"**：页面底色（浅色 (242,241,246) / 深色纯黑）在顶栏区原样平铺，
// 顶栏只在内容滚到它下面时才显形。此前那条常在的 scrim（浅色 +5、深色 +25）会在整片
// 平色背景的顶部压出一条渐隐亮带——背景就不"纯色"了；按参考实机（深色档顶栏区与页面
// 同色）撤掉。
// ============================================================================

/**
 * 顶栏材质（清玻璃条）：haze 进度模糊 + 向页面底色"溶解"的着色，**没有实底色**。
 *
 * 关键：**不写 backgroundColor**。haze 的背景色不参与 progressive 遮罩
 * （先铺满整条带、模糊再叠其上），会读成一条等宽实带、底缘留下一道硬边；
 * iOS 顶栏没有这条带。
 *
 * 着色走 colorEffects（它随 progressive 一起被遮罩）：滚到栏下的内容一边被糊开、
 * 一边向页面底色淡去——iOS 的滚动边缘效果是"溶解进背景"，只模糊不淡出会留下一片
 * 可读的灰影子（对着参考图实测：淡出后残影 ≈ #E4E4E9）。
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun rememberTopBarBlurMaterial(): HazeBlurStyle {
    val page = MaterialTheme.colorScheme.surface
    return remember(page) {
        HazeBlurStyle {
            blurRadius(TopBarBlurRadius)
            colorEffects(
                listOf(HazeColorEffect.tint(page.copy(alpha = TopBarDissolveAlpha)))
            )
            progressive(HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f))
        }
    }
}

/** 顶栏模糊半径：内容滚过时糊开的程度（iOS 顶栏按屏宽比例约 24dp） */
private val TopBarBlurRadius = 24.dp

/** 栏下内容向页面底色溶解的强度（随 progressive 渐隐，栏顶最强） */
private const val TopBarDissolveAlpha = 0.5f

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
 * 材质为清玻璃条两层（见文件头）：常在的淡色收边 + 随滚动渐显的进度模糊，
 * 带高 = 状态栏 + 导航行 + [blurExtension]。无底缘渐隐/分割线。[hazeState] 由页面持有，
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
    // 清玻璃材质（无实底色）；材质外观一次录制，只有逐帧变化的渐显 alpha 走 graphicsLayer
    val blurStyle = rememberTopBarBlurMaterial()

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
        // 横向挖孔/侧边系统栏：**只让内容让开，材质照旧通栏**
        // （模糊带可以铺到挖孔下面，但按钮压进挖孔区就点不到了；
        //  竖屏这一档 inset 为 0，行为不变）
        val cutoutInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
        // 2. 居中小标题（叠在槽位行下层，互不遮挡）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .offset(y = topInset)
                .windowInsetsPadding(cutoutInsets)
                .graphicsLayer { this.alpha = titleAlpha },
            contentAlignment = Alignment.Center
        ) {
            title()
        }
        // 3. 导航槽位行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .offset(y = topInset)
                .windowInsetsPadding(cutoutInsets)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            // 左槽位在起端、右槽位钉在末端（中间一段弹性空白），而不是依赖 SpaceBetween：
            // 只传 trailing、不传 leading 的页面（首页那条"记录/编辑"动作）在 SpaceBetween 下
            // 只有一个子项，会被摆到**起端**（左侧），与"右槽位"的语义不符
            horizontalArrangement = Arrangement.Start
        ) {
            // 槽位里的玻璃件（返回圆钮 / 动作组）统一按本栏的采样源取背后内容——
            // 顶栏是浮在页面之上的独立层，GlassIconButton 这类只读 LocalPageHazeState 的组件
            // 在这里拿不到页面的源，就会退化成实底
            CompositionLocalProvider(LocalPageHazeState provides hazeState) {
                leading()
                Spacer(modifier = Modifier.weight(1f))
                trailing()
            }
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
    rubberBand = rubberBand,
    leading = leading,
    title = title,
    trailing = trailing
)

// 导航透明圆钮已废弃：导航层按钮一律用玻璃件（GlassButton / GlassIconButton / NavBarGlassGroup），
// 原来的透明圆钮（NavBarRoundButton）在 commit 迁移后不再有调用点。

// ----------------------------------------------------------------------------
// 导航玻璃件共用配方（玻璃返回钮 / 玻璃动作组 / 宿主悬浮底栏同源）
//
// 参数照示例代码来。示例里每个玻璃面是这么组起来的：
//
//   selectedStyle.style.material3().then { shape(...); lightPosition(...) }
//       .then(playgroundInteractionStyle())
//
// - `selectedStyle.style` = 内建 GlassStyle.regular（示例 GlassPlaygroundStyle 的映射）。
//   本应用已取消「设置 → 外观 · 玻璃效果」两档，全站单一基材（见 GlassAppearance.kt）
// - `.material3()` = 只写 backgroundColor(colorScheme.surface)（tint 默认 null 不写），
//   材质其余参数一律用内建值——之前为救"浅色平底上的观感"加的白化/增艳/镜面/边缘暗线/
//   尺寸响应式模糊全部撤掉，一切以示例参数为准
// - `.then { shape(shape) }` = 本组件的形状（圆钮取圆、动作组/胶囊取全圆）
// - `.then(playgroundInteractionStyle())` = 示例的交互响应参数（见下）
//
// **surface 实底是"实心玻璃件"的配方，不是"透明玻璃"的配方**：`backgroundColor` 不透明时，
// 采样层被这层底色填满——玻璃件读到的是 colorScheme.surface 本身，而不是它背后的内容
// （实测量化：同一块玻璃在蓝色底上，不垫实底 = (120,220,249)〔蓝底透上来〕、
// 垫 surface 实底 = (245,245,248)〔只剩 surface 色〕）。圆钮/动作组这类"要能一直看清"
// 的控件靠它保底；**悬浮底栏不能垫**——底栏是"内容从玻璃下滚过"的那块玻璃，垫上实底就
// 等于把底栏刷成一条与页面同色的实心条，玻璃感（模糊 + 提亮 + 折射）全没了
// （见 [rememberNavGlassStyle] 的 surfaceBacking 参数）。
// ----------------------------------------------------------------------------

/** 导航玻璃件形状：全圆（圆钮 = 方边取半，动作组/胶囊 = 半高） */
val NavGlassShape: RoundedCornerShape = RoundedCornerShape(50)

/**
 * 选中透镜的规格（按 iOS 26 参考实机截图逐项实测）：
 *
 * - **更糊**：模糊半径比胶囊（尺寸响应式 20–25dp）厚一档（[LensBlurRadius]）——实机里
 *   选中格背后的内容被糊成一片柔和明暗，未选中的格子还认得出背后的字/图形。
 * - **更实**：透镜靠 tint 压色（不是 backgroundColor——haze 的 backgroundColor 只在
 *   完全不透明时才顶替采样内容，半透明等于画在被采样内容**背后**、根本看不见，
 *   实测垫 40% 灰与不垫逐像素相同）。浅色档 tint 黑 5% → 页面底 (242,241,246) 落到
 *   (230,229,234)，与实机透镜 (230,228,235) 同档。
 * - **少增白**：whitePoint 压到 0——实机蓝卡底上量到胶囊 +31(R)、透镜几乎不动，
 *   透镜的"亮"是靠糊把周围亮内容混进来，不是把整格洗白。
 * - **深色档同一条规则**：实机深色档底栏胶囊 (31,31,31) / 选中格 (10,10,10)，
 *   透镜同样是"比胶囊暗一档"的那一格，故深色档只 tint 白 4%（纯黑页面上抬到 ≈10）。
 */
private val LensBlurRadius = 40.dp
private const val LensTintAlphaLight = 0.05f
private const val LensTintAlphaDark = 0.04f
private const val LensWhitePointLight = 0f
private const val LensWhitePointDark = 0.04f

/**
 * 深色档的暗玻璃底（压在纯黑页面上即该色的 alpha 倍）：参考实机深色档底栏胶囊实测
 * (31,31,31)，即 rgba(56,56,56,0.55) —— 早先取的 rgba(38,38,42,0.55) 落到 (21,21,23)，
 * 比实机暗一档（且偏蓝 3 级）。
 */
private val NavGlassDarkBase = Color(0xFF383838)

/**
 * 工具栏圆形按钮直径 = **44dp**。
 *
 * 稿「Toolbar - Top - iPhone」（Figma iOS and iPadOS 27 Community，node 507-25993）
 * 实测：圆钮 72px、分组胶囊高 72px、图标占位框 33px；该帧宽 721px = 440pt
 * （iPhone 16 Pro Max 档，1.639 px/pt），折算 圆钮 **44pt** / 图标 **20pt**，
 * 且同帧的居中标题墨高 13.4pt（≈17pt 字号）、大标题墨高 25.0pt（≈34pt 字号）——
 * 三个值同时落在 iOS 标准文本样式上，可确认这个比例尺。
 * 44pt 也正是 HIG 的最小可点尺寸。
 */
val NavGlassActionSize = 44.dp

/**
 * 工具栏图标盒 = **28dp**（稿里图标 20pt）。
 *
 * Material 图标的字形画幅明显小于自己的盒（实测：`Add` 在 20dp 盒里只画 11.9dp、
 * `Close` 在 18dp 盒里只画 ≈10dp，即 0.55–0.72），而 SF Symbol 的 20pt 图标实画
 * ≈18–20pt。取 28dp 盒 → 实画 ≈17–20dp，与稿的图标视觉重量对齐
 * （与底栏标签图标 28dp 同一档，见 PeriodBottomNavigation 的 BottomTabIconSize）。
 */
val NavGlassActionIconSize = 28.dp

/** 按住时图标压到多浅（配合高光读出"按的是这一格"） */
private const val PressedIconAlpha = 0.55f

/** 动作组按下放大：整枚胶囊轻微胀一下（组比圆钮大，比例取得更小） */
private const val GroupPressScale = 1.05f

/**
 * 分组胶囊的端部内边距 / 槽位间隙。
 *
 * 稿「Toolbar - Top - iPhone」实测（1.639 px/pt）：胶囊 262px = 160pt、节距 91.5px = 56pt、
 * 端部到首个**图标框** 23px = 14pt、图标框 33px = 20pt。反解胶囊组成（槽 = 圆钮 44pt）：
 * 3×44 + 2×间隙 + 2×端部 = 160 → 端部 2pt、间隙 12pt；那 14pt 是"端部 + 图标在槽内
 * 居中的偏移"（2 + (44−20)/2 = 14 ✓），不是端部内边距。
 *
 * **实际取值比稿更紧（两次实机试版后的定档）**：稿的组很"透风"（图标框之间 35.7pt），
 * 端部 12 太宽（2 槽 124dp）、端部 0 + 间隙 0 又太裹（88dp），取**端部 2 + 间隙 6**——
 * 2 槽组 **98dp**（组总宽 = 端部×2 + 槽×n + 间隙×(n−1)）。
 * 下限是 88dp：两个槽 44dp 是 HIG 最小可点尺寸，再窄就只能缩触摸目标了。
 */
private val NavGlassGroupPadding = 2.dp
private val NavGlassGroupGap = 6.dp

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
    extraTint: Color? = null,
    /**
     * 是否给玻璃垫一层 colorScheme.surface 实底（`.material3()`）。
     *
     * 垫了 = "实心玻璃件"：采样层被 surface 填满，玻璃读到的是 surface 本身而不是背后的
     * 内容——圆钮 / 动作组这类"永远要看得清"的小控件要这层保底（浅色平底上也读得出边界）。
     * 不垫 = "真玻璃"：材质直接采样并糊化背后内容，**悬浮底栏必须走这档**——
     * 底栏是"内容从玻璃下滚过"的那块玻璃，垫上实底就等于把它刷成一条与页面同色的实心条
     * （实测量化：蓝底上不垫 =(120,220,249)〔蓝透上来〕/ 垫 =(245,245,248)〔只剩 surface〕）。
     */
    surfaceBacking: Boolean = true,
    /**
     * 基材增白覆盖（缺省 = 内建 0.55 那一档）。
     *
     * 大屏顶栏走的是稿件里那种**清玻璃**：填充只比底色抬一档（Figma「Tab Bar - iPad」
     * 实测：画布灰 128 → 栏内 156，即抬 22% 余量），边界靠一圈发丝描边读出来，
     * 而不是靠"更白的填充"。底栏那档（0.55）在浅底上等于把栏刷成近白实心条，
     * 放到顶栏就跟稿件差得很明显，故这里单独给一档。
     */
    whitePointOverride: Float? = null
): GlassStyle {
    // material3() 是 @Composable，须在 remember 之外取；基材 = 全站单一玻璃基材
    val base = appGlassBase()
    val themed = if (surfaceBacking) base.material3() else base
    val isDark = isDarkTheme()
    return remember(themed, shape, isDark, extraTint, whitePointOverride) {
        themed
            .then { shape(shape) }
            .then {
                if (whitePointOverride != null) whitePoint(whitePointOverride)
                val darkBase = if (isDark) NavGlassDarkBase.copy(alpha = 0.55f) else null
                // 深色档的暗玻璃底 = 参考深色档的 rgba(56,56,62,0.55)（压在纯黑页面上即
                // (31,31,31)，与实机深色档底栏胶囊同档）：内建深色档只做"压暗"，纯黑页面上
                // 没有可压的像素，不加这层材质会整个消失、只剩内缘亮线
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
 * 选中透镜的玻璃：与胶囊**同源、不同规格**——真实设备上选中格不是一块纯色实底，
 * 而是"更不透明 + 更糊"的一格玻璃（iOS 健康底栏实机截图逐档核对）：
 *
 * - **更糊**：模糊半径比胶囊厚一档（[LensBlurRadius]）。实机里选中格背后的内容被糊成
 *   一片柔和的明暗过渡，而未选中的两格还认得出背后的字/图形——差别主要就在这一档糊。
 * - **更实**：透镜靠 tint 压色（不是 backgroundColor——haze 的 backgroundColor 只在
 *   完全不透明时才顶替采样内容，半透明等于画在被采样内容**背后**、根本看不见，
 *   实测垫 40% 灰与不垫逐像素相同）。浅色档 tint 黑 5% → 页面底 (242,241,246) 落到
 *   (230,229,234)，与参考实机透镜 (230,228,235) 同档。
 * - **少增白**：whitePoint 压到 0——实机蓝卡底上量到胶囊 +31(R)、透镜几乎不动，
 *   透镜的"亮"是靠糊把周围亮内容混进来，不是把整格洗白。
 * - **深色档同一条规则**：实机深色档底栏胶囊 (31,31,31) / 选中格 (10,10,10)，
 *   透镜同样是"比胶囊暗一档"的那一格，故深色档只 tint 白 4%（纯黑页面上抬到 ≈10）。
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun rememberNavLensGlassStyle(
    shape: RoundedCornerShape = NavGlassShape,
    blurRadius: Dp = LensBlurRadius
): GlassStyle {
    val base = appGlassBase()
    val isDark = isDarkTheme()
    // 压色统一走 tint（见上方说明）：浅色档 tint 黑 → 比页面底暗一档；
    // 深色档 tint 白 4% → 比叠了暗玻璃底的胶囊暗一档（深色档胶囊 ≈ (31,31,31)）
    val pressTint = if (isDark) {
        Color.White.copy(alpha = LensTintAlphaDark)
    } else {
        Color.Black.copy(alpha = LensTintAlphaLight)
    }
    return remember(base, shape, isDark, pressTint, blurRadius) {
        base.then {
            shape(shape)
            optics(
                GlassDefaults.optics.copy(
                    blurRadius = OpticalSizeValue.Fixed(blurRadius)
                )
            )
            whitePoint(if (isDark) LensWhitePointDark else LensWhitePointLight)
            tint(pressTint)
        }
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
// 玻璃按钮面（haze）：把**按钮自己的容器**变成一块液态玻璃——全站按钮的玻璃效果走这里。
//
// 材质 = **haze 官方 sample（ScaffoldSample 的 GlassScaffoldSurface，也就是那枚返回圆钮）
// 的配方**：一个 GlassStyle 里只写 backgroundColor / tint / shape，折射、镜面、边影全部由
// 基材自己算（appGlassBase()，随设置的普通/通透档）——**外面不再叠内缘亮线、也不再垫 wash 实底**
// （这两层此前会把按钮的色和边缘都盖成一片平的浅色）。
//
// 按钮自己的 wash 仍走 **tint**（加在折射内容上）：按钮的色调（主色 / 中性 / 破坏性、
// 实底 / 浅片）就是它的身份，不能交给材质默认值；backgroundColor 给 surface，
// 与底栏、抽屉、动作组同一套。
// ----------------------------------------------------------------------------
/**
 * 实底 / 着色类玻璃按钮的 wash 透光度：留一成多让背后内容透上来——
 * 纯不透明会读成实心按钮（玻璃的光学全靠这一点点透光）。
 */
const val FilledGlassWashAlpha = 0.85f

@OptIn(ExperimentalHazeApi::class)
@Composable
fun Modifier.hazeGlassButton(
    shape: RoundedCornerShape,
    wash: Color,
    interactionSource: MutableInteractionSource,
    /**
     * 浅色玻璃片的**浅灰环**（设计稿「Buttons」里的那道细边）。
     *
     * 严格照 sample 时按钮上是没有任何描边的——sample 的返回钮压在照片上，边界天然可见；
     * 本应用的按钮多数落在**近白卡面 / 玻璃面板**上（实测面板 249、按钮 240），
     * 去掉环之后整枚片只剩一个图标，读不出"这里有个按钮"。故按设计稿把这一道保留，
     * 它属于设计层，不是材质层。
     */
    ring: Color? = null,
    /**
     * 材质要不要响应按压（亮起 / 折射 / 轻微缩放）。
     *
     * false = 材质完全不动，按压反馈只剩调用方自己算的 wash 变色——警示框动作按钮走这条
     * （按下只变底色，不缩放、玻璃也不亮）。
     */
    pressResponse: Boolean = true
): Modifier {
    val hazeState = LocalPageHazeState.current
    val surface = MaterialTheme.colorScheme.surface
    val base = appGlassBase()

    val style = remember(base, shape, wash, surface) {
        base.then {
            shape(shape)
            backgroundColor(surface)
            tint(wash)
        }
    }
    if (hazeState == null) {
        // 拿不到采样源（应用锁这类整屏流程）：落回 wash 实底，几何与内容不变
        return this
            .clip(shape)
            .background(wash)
            .then(if (ring != null) Modifier.border(1.dp, ring, shape) else Modifier)
    }
    return this
        // wash 实底垫在材质**之下**：玻璃片自身的色（浅白片 / 实底主色）由它给——
        // 只靠 tint 时，近白面板上的浅片会被材质的增白点洗成一圈淡灰，
        // 圆键（PIN 键盘那种 3×4 大圆）几乎读不出边界。
        // 降级路径（API 31/32 无 AGSL）也靠这一层。
        .background(wash, shape)
        .hazeGlass(
            input = HazeInput.Sources(hazeState),
            style = style,
            // null 源 = 材质不参与交互响应（haze 会把整个 interactionSource 换掉）
            interactionSource = if (pressResponse) interactionSource else null,
            interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
            interactionTransformPivot = GlassTransformPivot.Pointer,
            interactionReducedMotionPolicy = GlassReducedMotionPolicy.System
        )
        .clip(shape)
        .then(if (ring != null) Modifier.border(1.dp, ring, shape) else Modifier)
}

// ----------------------------------------------------------------------------
// 工具栏动作组（Figma「Toolbar - Top - iPhone」）：导航层"相邻动作 = 一个物件"的统一入口。
// 设计稿里**单个动作是一枚浅色圆钮、相邻多个动作合并成一枚玻璃胶囊**——两种形态都由本件收口，
// 页面只声明动作列表，不必各页手抄"玻璃容器 + 按压单元 + 进出场动画"。
//
// - 单个动作 → **圆形玻璃钮**（[GlassIconButton] 的 Plain 中性档：浅玻璃片 + 浅灰环 + 柔影，
//   按压放大 1.2×），与返回钮是同一种物件；
// - 两个及以上 → **一枚玻璃胶囊**，槽位是圆形按压单元（同一个胶囊里叠 10% 同色底），
//   不再每颗动作各画一圈玻璃（那会读成一排按钮，而不是一条工具栏）。
// - 动作进出场（如"今天"随离开当前月出现）由本件统一做横向展开 / 收拢。
// ----------------------------------------------------------------------------

/** 工具栏动作项；进出场由 [GlassActionGroup] 统一做 */
data class GlassAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    /** 是否在场；隐藏时组内做横向收拢（不是直接消失） */
    val visible: Boolean = true,
    /** 图标色 / 按压底色；默认墨色（设计稿工具栏是中性墨色，主色只留给"显眼动作"） */
    val tint: Color? = null,
    /**
     * 本动作自己的图标盒（缺省 = 组档 [NavGlassActionIconSize]）。
     *
     * 给字形画幅小的动作做单枚光学补偿：Material 各图标的留白比例差得很大
     * （实测同一 28dp 盒里 Edit 画 20.5dp、Stop 只画 13.9dp），组里并排时
     * 小画幅的那枚会明显显小——传大一号的盒让两枚字形等重。
     */
    val iconSize: Dp? = null
)

@OptIn(ExperimentalHazeApi::class)
@Composable
fun GlassActionGroup(
    actions: List<GlassAction>,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = LocalPageHazeState.current,
    iconSize: Dp = NavGlassActionIconSize,
    actionSize: Dp = NavGlassActionSize
) {
    val visible = actions.filter { it.visible }
    if (visible.isEmpty()) return
    val ink = MaterialTheme.colorScheme.onSurface

    // 只有一个动作在场 = 一枚圆形玻璃钮（与返回钮同一物件，含 1.2× 按压放大）——
    // 判定看**在场**动作数而不是声明数：把"今天/历史"这种组在只剩一个动作时也读作圆钮，
    // 否则它按压缩小、返回钮按压放大，同一条工具栏上手感对不上
    if (visible.size == 1) {
        val action = visible.first()
        GlassIconButton(
            icon = action.icon,
            contentDescription = action.contentDescription,
            onClick = action.onClick,
            variant = GlassButtonVariant.Plain,
            tone = GlassButtonTone.Neutral,
            modifier = modifier,
            diameter = actionSize,
            iconSize = action.iconSize ?: iconSize,
            contentColor = action.tint ?: ink
        )
        return
    }

    // 相邻多个 = 一枚玻璃胶囊（设计稿的合并容器）。
    // 按压反馈 = **整组**轻微放大：组内不叠灰底（会读成"某个槽位被选中"），
    // 也不各自缩放——按在胶囊任意处，整枚玻璃片一起胀一下再回弹。
    //
    // 材质 = **haze 官方 sample 的配方**：appGlassBase() { backgroundColor + tint + shape }，
    // 折射 / 镜面 / 边影全部由材质自己算，外面**不再叠内缘亮线**。
    // （sample 里用 HazeInput.Backdrop 是因为它画在独立窗口；本组就在页面窗口内，
    // 直接用 Sources 采样页面）
    // 深色档 tint 取白色 12%：sample 的 surface@16% 在深色档是"黑上加黑"，
    // 压在纯黑页面上整枚玻璃会沉没（底栏/抽屉同一个坑，实测过）。
    val surface = MaterialTheme.colorScheme.surface
    val groupIsDark = isDarkTheme()
    val base = appGlassBase()

    val style = remember(base, surface, groupIsDark) {
        base.then {
            backgroundColor(surface)
            tint(
                if (groupIsDark) {
                    Color.White.copy(alpha = 0.12f)
                } else {
                    surface.copy(alpha = 0.16f)
                }
            )
            shape(NavGlassShape)
        }
    }
    var pressed by remember { mutableStateOf(false) }
    val groupScale by animateFloatAsState(
        targetValue = if (pressed) GroupPressScale else 1f,
        animationSpec = CirclePressAnimationSpec,
        label = "glassGroupPressScale"
    )
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = groupScale
                scaleY = groupScale
            }
            .pointerInput(Unit) {
                // Initial pass 只读不消费：槽位自己的 clickable 照常拿到事件
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        pressed = true
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            pressed = event.changes.any { it.pressed }
                        } while (event.changes.any { it.pressed })
                        pressed = false
                    }
                }
            }
            .then(
                if (hazeState != null) {
                    Modifier.hazeGlass(input = HazeInput.Sources(hazeState), style = style)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                }
            )
            .clip(NavGlassShape)
            // 端部 2dp + 槽间 6dp（定档见 NavGlassGroupPadding 说明）：
            // 两组动作 = 2+44+6+44+2 = 98dp
            .padding(horizontal = NavGlassGroupPadding),
        horizontalArrangement = Arrangement.spacedBy(NavGlassGroupGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEach { action ->
            AnimatedVisibility(
                visible = action.visible,
                enter = fadeIn(tween(180)) +
                    expandHorizontally(tween(220), expandFrom = Alignment.Start),
                exit = fadeOut(tween(160)) +
                    shrinkHorizontally(tween(200), shrinkTowards = Alignment.Start)
            ) {
                NavGlassIconAction(
                    icon = action.icon,
                    contentDescription = action.contentDescription,
                    onClick = action.onClick,
                    iconSize = action.iconSize ?: iconSize,
                    minSize = actionSize,
                    tint = action.tint ?: ink
                )
            }
        }
    }
}

/**
 * 组内图标动作：**墨色**图标（Figma「Toolbar - Top - iPhone」：工具栏动作是中性墨色，
 * 主色只留给"显眼动作"——那档走 [GlassIconButton] 的 Filled 主色圆钮）。
 *
 * 按压反馈分两层：**整组**轻微放大（见 [GlassActionGroup]，读作"这一块玻璃被按下"）+
 * **本格高光**（这一格的玻璃亮起一片白并微微浮起、图标同时变浅，读作"按住的是这一格"）——
 * 不在组内叠灰底：灰底会读成"某个槽位被选中"，而这里要的是"手指正压在这里"。
 *
 * @param tint 图标色；默认墨色，破坏性这类角色色由调用方传
 */
@Composable
private fun NavGlassIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    minSize: Dp = NavGlassActionSize,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val highlight by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(120),
        label = "glassActionHighlight"
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (pressed) PressedIconAlpha else 1f,
        animationSpec = tween(120),
        label = "glassActionIconAlpha"
    )
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .clip(NavGlassShape)
            // 这一格的高光 = **玻璃面上的反光**（不是一圈白底）：
            // 一条柔边的斜向反光带（光从左上来）+ 顶缘一道镜面亮线 + 整格极淡的提亮，
            // 全部由渐变生成、裁在格子的圆角里；不带投影——反光是光，不是"浮起来"
            .drawBehind {
                if (highlight <= 0f) return@drawBehind
                val radius = CornerRadius(size.height / 2f)
                // 整格极淡提亮：让"被光打到的这一格"整体亮一档
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.14f * highlight),
                    cornerRadius = radius
                )
                // 斜向反光带：白 55% 从左上方渐隐到 85% 高度处消失（柔边，读作反射而不是涂白）
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f * highlight),
                            Color.White.copy(alpha = 0.10f * highlight),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.35f, size.height * 0.9f)
                    ),
                    cornerRadius = radius
                )
                // 顶缘镜面亮线：玻璃受光的那道收边
                val strokeWidth = 1.25.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f * highlight),
                            Color.Transparent
                        ),
                        startY = strokeWidth,
                        endY = size.height * 0.42f
                    ),
                    topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    cornerRadius = CornerRadius((size.height - strokeWidth) / 2f),
                    style = Stroke(width = strokeWidth)
                )
            }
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
            // 按住时图标变浅一档（配合高光一起指出"按的是这一格"）
            tint = tint.copy(alpha = tint.alpha * iconAlpha),
            modifier = Modifier.size(iconSize)
        )
    }
}
