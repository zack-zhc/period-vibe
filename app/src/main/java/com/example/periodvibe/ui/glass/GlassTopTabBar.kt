package com.example.periodvibe.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.glass.GlassPaneStyle
import com.example.periodvibe.ui.glass.LiquidGlassRim
import com.example.periodvibe.ui.glass.LocalGlassTier
import com.example.periodvibe.ui.glass.isLiquidGlassShaderSupported
import com.example.periodvibe.ui.glass.liquidGlassPane
import com.example.periodvibe.ui.glass.liquidGlassRim
import com.example.periodvibe.ui.glass.liquidGlassShadow
import com.example.periodvibe.ui.glass.rememberNavGlassStyle
import com.example.periodvibe.ui.glass.rememberNavLensGlassStyle
import com.example.periodvibe.ui.glass.rememberPressState
import com.example.periodvibe.ui.theme.isDarkTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.glass.navGlassRim
import com.example.periodvibe.ui.glass.GlassButton

// ============================================================================
// 大屏顶栏（展开态折叠屏 / 平板 / 桌面）：按 iPad 稿件「Tab Bar - iPad」实现
// （Figma：iOS and iPadOS 27 Community，文件 8bpcOrEv9Q7Tywb4otZQDa 的「Tab Bars」页）。
// 注：这里原先记的 node 507-24689，经渲染核对是同一页里的**手机档**「Tab Bar - iPhone」
// 组件集（见 PeriodBottomNavigation 的头注）；iPad 档的 node 本文件没有记录。
//
// 与手机底栏**同源不同位**：同一条悬浮玻璃胶囊，位置从屏幕底部挪到**顶部**——
// 状态栏之下留一档间隙、左右内缩同一档，页面内容从胶囊下滚过。栏内自左向右：
//   1) 各标签：稿件里是**纯文案**（不带图标），选中格是一枚灰色透镜、文案系统蓝，
//      未选中近满墨；透镜跟着选中项滑动并随项宽张开/收拢（与手机紧凑档同一套弹簧）；
//   2) 记录动作：稿件右端那枚是搜索（纯图标、不带圆底），语义同为"栏内动作"——
//      本应用的栏内动作是记录，于是沿用同一档语言的中性纯图标。
//      （稿件左端那枚是 iPad 的 sidebar toggle，本应用没有侧栏，按需求不设。）
//
// 材质 = 稿件那档**清玻璃**（填充只比底色抬一档 + 一圈发丝描边），不是手机底栏那档
// 奶白玻璃；详见下面各常量上的实测数值。
// ============================================================================

/**
 * 胶囊高度。稿件（Figma「Tab Bar - iPad」）实测比例：栏高 77、文案墨高 20、选中格 63，
 * 即 **文案墨高 ≈ 栏高的 26%**、选中格 ≈ 栏高的 82%。取栏高 48dp + 文案 16sp（墨高 ≈ 25%）、
 * 标签格 36dp（75%）——比手机底栏（62dp）薄一档，比例与稿件对齐。
 */
val TopTabBarHeight = 48.dp

/** 离状态栏一档间隙（顶栏是"悬浮"的，不与状态栏贴边） */
private val TopTabBarTopGap = 8.dp

/** 胶囊内部四周内边距：动作圆钮 / 标签格嵌在里面 */
private val TopTabBarInnerPadding = 6.dp

/**
 * 顶栏是稿件里那档**清玻璃**：填充只比底色抬一档（Figma「Tab Bar - iPad」实测：
 * 画布灰 128 → 栏内 156，抬 22% 余量；选中格 138，比栏体暗 18），边界由玻璃自己的一圈边
 * （[LiquidGlassRim.bar]，FlClash 的 pill rim：贴边暗线 + 上下高光）读出来，
 * 而不是靠更白的填充。
 */
private const val TopBarWhitePointLight = 0.22f
private const val TopBarWhitePointDark = 0.06f

/**
 * AGSL 栏体的材质（与手机底栏同源）：取 FlClash `pill` 档的 tint（58% 的 #F4F4F4），
 * 雾化 / 折射 / 斜面同样取 pill 的值。
 */
private val TopBarGlassTint = Color(0x93F4F4F4)
private val TopBarFrost = 15.6.dp
private val TopBarRefraction = 60.dp
private val TopBarBevel = 20.dp

/** 标签格高（栏高 48 − 上下各 6 内边距；稿件里选中格 ≈ 栏高的 82%） */
private val TopTabItemHeight = 36.dp

/** 标签字号：稿件里文案墨高 ≈ 栏高的 26%（16sp 在 48dp 栏里 ≈ 25%） */
private val TopTabLabelFontSize = 16.sp

/** 标签格左右留白（稿件里文案两侧留白 ≈ 一个字号） */
private val TopTabItemHPadding = 16.dp

/** 透镜滑动弹簧：与手机底栏同一档（无过冲、可打断反向） */
private val TopTabLensSpring = spring<Float>(
    dampingRatio = 1f,
    stiffness = Spring.StiffnessMediumLow
)

private val TopTabBarShape = RoundedCornerShape(50)


/**
 * 顶栏占位高度（状态栏 inset + 间隙 + 胶囊）：宿主据此给页面下发顶部 inset，
 * 页面内容从胶囊下沿开始；胶囊本身仍悬浮在页面之上（内容从玻璃下滚过）。
 */
fun GlassTopTabBarInset(statusBarInset: Dp): Dp =
    statusBarInset + TopTabBarTopGap + TopTabBarHeight

@OptIn(ExperimentalHazeApi::class)
@Composable
fun GlassTopTabBar(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val isDark = isDarkTheme()
    val colors = MaterialTheme.colorScheme

    // 材质：清玻璃档（不垫 surface 实底 + 只抬一档的增白），与稿件同一种读法
    val style = rememberNavGlassStyle(
        TopTabBarShape,
        surfaceBacking = false,
        whitePointOverride = if (isDark) TopBarWhitePointDark else TopBarWhitePointLight
    )
    val lensStyle = rememberNavLensGlassStyle(TopTabBarShape)

    // AGSL 液态玻璃（API 33+）：与底栏同一套栏体参数（FlClash `pill` 档），
    // 于是宽屏顶栏与手机底栏是同一种材质，而不是"一边 shader、一边 haze 近似"。
    val tier = LocalGlassTier.current
    val barPaneStyle = remember(isDark, tier, colors.surfaceContainerHighest) {
        GlassPaneStyle(
            tint = if (isDark) {
                colors.surfaceContainerHighest.copy(alpha = 0.48f)
            } else {
                TopBarGlassTint
            },
            frost = TopBarFrost,
            refraction = TopBarRefraction,
            bevel = TopBarBevel,
            saturation = if (isDark) 1.925f else 2.1f,
            sharpShare = if (tier == Settings.GlassEffect.CLEAR) 0.28f else 0f,
            contrast = 0f,
            dispersion = if (tier == Settings.GlassEffect.CLEAR) 2.dp else 0.dp,
            rim = LiquidGlassRim.bar(isDark)
        )
    }

    Row(
        modifier = modifier
            // 状态栏 inset 归顶栏自己消费：胶囊悬在状态栏之下（与底栏消费手势条同款）
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = TopTabBarTopGap)
            // **不铺满栏宽**：胶囊按内容宽包裹（左端开合钮 + 标签组 + 右端记录钮），
            // 居中悬浮在顶部——宽屏上不去拉伸栏体，有多少内容占多少（调用方 align 居中）
            .height(TopTabBarHeight)
            // 投影只落在玻璃**外面**（同 GlassButton / 底栏，见 liquidGlassShadow）。
            // 量值取 FlClash 的 dock 实测（1.3% 黑 / 模糊 3.8dp / 下移 6.5dp），且与底栏同一规则：
            // **只有「通透」档才投**（FlClash `ultra ? dockGlassShadows : const []`）——
            // 标准档的栏是"贴"在页面上的，靠边光收轮廓。
            .liquidGlassShadow(
                elevation = if (tier == Settings.GlassEffect.CLEAR) 16.dp else 0.dp,
                shape = TopTabBarShape,
                color = Color.Black.copy(alpha = if (isDark) 0.026f else 0.013f),
                blur = 3.8.dp,
                offsetY = 6.5.dp
            )
            .then(
                if (isLiquidGlassShaderSupported) {
                    // 栏体 shader：背景折射 / 色散 / 边光在同一个 pass 里（裁剪也在里面做）
                    Modifier.liquidGlassPane(hazeState, barPaneStyle)
                } else {
                    Modifier
                        .hazeGlass(input = HazeInput.Sources(hazeState), style = style)
                        .clip(TopTabBarShape)
                        // 玻璃的边 = FlClash 的 pill rim：贴边暗线（四边等强）+ 上下两条弧的高光。
                        // 原来是"1dp 静描边 + navGlassRim 的竖向渐变亮线"两笔，都是四边等强的
                        // 直线感，压在浅色页面上读不出"玻璃被光扫过"的方向。
                        .liquidGlassRim(
                            LiquidGlassRim.bar(isDark),
                            cornerRadius = TopTabBarHeight / 2
                        )
                }
            )
            .padding(horizontal = TopTabBarInnerPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 标签组：透镜跟着选中项滑动 + 随项宽张开/收拢
        // （记录动作不在这条栏上：它属于首页，见 HomeScreen 顶栏右侧的玻璃图标钮）
        TopTabRow(
            items = items,
            selectedIndex = selectedIndex,
            hazeState = hazeState,
            lensStyle = lensStyle,
            isDark = isDark,
            onSelect = onSelect
        )
    }
}

/**
 * 标签组（稿件里是纯文案）：透镜 + 各标签格。
 *
 * 透镜要跟着项宽变形，所以几何取自各标签的**实测宽**（宽度随语言/系统字号变，
 * 编译期算不出来）：三项把自身宽回报进 [cellWidths]，透镜位移 = 目标项之前的宽度之和。
 * 首帧宽度未知 → 等实测到位后 snapTo 就位（不播动画），此后换项才走弹簧；
 * 位移与宽度各跑一条同参数弹簧、并行推进，都继承当前速度（滑动途中换项可就地反向）。
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
private fun TopTabRow(
    items: List<String>,
    selectedIndex: Int,
    hazeState: HazeState,
    lensStyle: GlassStyle,
    isDark: Boolean,
    onSelect: (Int) -> Unit
) {
    val density = LocalDensity.current
    val cellWidths = remember { mutableStateMapOf<Int, Float>() }
    val widths = items.indices.map { cellWidths[it] ?: 0f }

    val lensX = remember { Animatable(0f) }
    val lensWidth = remember { Animatable(0f) }
    var lensReady by remember { mutableStateOf(false) }
    LaunchedEffect(selectedIndex, widths) {
        val targetWidth = widths.getOrElse(selectedIndex) { 0f }
        if (targetWidth <= 0f) return@LaunchedEffect
        val targetX = widths.take(selectedIndex).sum()
        if (!lensReady) {
            lensX.snapTo(targetX)
            lensWidth.snapTo(targetWidth)
            lensReady = true
            return@LaunchedEffect
        }
        launch {
            lensWidth.animateTo(
                targetValue = targetWidth,
                animationSpec = TopTabLensSpring,
                initialVelocity = lensWidth.velocity
            )
        }
        lensX.animateTo(
            targetValue = targetX,
            animationSpec = TopTabLensSpring,
            initialVelocity = lensX.velocity
        )
    }

    Box {
        // 选中透镜：与手机底栏同一块"厚规格玻璃"（更糊 + 比胶囊暗一档），形状与胶囊同形
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = lensX.value
                    alpha = if (lensReady) 1f else 0f
                }
                .width(with(density) { lensWidth.value.toDp() })
                .height(TopTabItemHeight)
                .clip(TopTabBarShape)
                .hazeGlass(input = HazeInput.Sources(hazeState), style = lensStyle)
                .drawWithContent {
                    drawContent()
                    if (isDark) {
                        val lineHeight = 1.5.dp.toPx()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.22f),
                                1f to Color.Transparent,
                                startY = 0f,
                                endY = lineHeight
                            ),
                            size = Size(size.width, lineHeight)
                        )
                    }
                }
        )
        Row(
            modifier = Modifier.selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, label ->
                TopTabItem(
                    label = label,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    onWidthChanged = { width ->
                        if (cellWidths[index] != width) cellWidths[index] = width
                    }
                )
            }
        }
    }
}

/** 单个标签格（纯文案，稿件里不带图标）：按下整格轻微缩到 0.94 */
@Composable
private fun TopTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onWidthChanged: (Float) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(100),
        label = "topTabPress"
    )
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .height(TopTabItemHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // 实测宽取自 padding 之外（外层修饰符看到的是包裹后的尺寸）
            .onSizeChanged { onWidthChanged(it.width.toFloat()) }
            .clip(TopTabBarShape)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = TopTabItemHPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = TopTabLabelFontSize,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}
