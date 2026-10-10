package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.components.navGlassRim
import com.example.periodvibe.ui.components.rememberNavGlassStyle
import com.example.periodvibe.ui.components.rememberPressState
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.theme.isDarkTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.hazeGlass
import kotlinx.coroutines.launch

/**
 * 左侧 NavigationRail 容器宽度（M3 NarrowContainerWidth = 80dp）。
 * 全屏模态（form sheet / 底部抽屉）需要把卡片居中在内容区（Rail 之外）时用作横向补偿。
 */
val PeriodRailWidth = 80.dp

// ============================================================================
// 宿主底栏（手机）= 悬浮液态玻璃胶囊：
// 材质的组装方式照 haze 示例 GlassPlaygroundSampleContent（内建 regular / clear +
// material3() + shape + 交互响应，见 ui/components/FrostedTopBar.kt），
// 几何、颜色与选中层按 iOS 电话 TabBar 的效果图逐档实测对齐（数值记在下面各常量上）。
//
// - 胶囊居中悬浮在内容之上（距底缘一档间隙，导航条 inset 归底栏自己消费），内容从玻璃
//   下滚过——采样源是宿主 NavDisplay 整片页面（见 PeriodVibeNavHost 的 hazeSource），
//   静止时源自带不透明底色。
// - 选中项是一枚在玻璃内部滑动的实心透镜胶囊：按 Spring 从当前位置/速度出发，
//   "按下即出发"（不等抬手），飞行途中可被下一次切换重定目标反向；松手前取消
//   （滑出胶囊）落回当前选中项。
// - 标签按下即缩放 0.9（§1）；胶囊以 materialize 入场（缩放 + 不透明度一起到位，§12）。
// - API 31/32 无 AGSL 运行时着色器：玻璃自动降级为着色 + 边缘光（无模糊/折射），
//   与抽屉面板/玻璃圆钮同一降级路径。
//
// 两档形态（同一枚玻璃胶囊、同一套选中语义，只换内部排布；由 MainActivity 按窗形选档）：
// - Portrait 竖屏常规档（现状）：图标在上、文案在下，等宽 70dp 标签，固定宽透镜滑行。
// - Compact 紧凑档（手机横屏 / 矮窗，= WideCompact 档）：照 Apple 横屏紧凑 TabBar
//   效果图——图标与文案横排成行、标签按内容宽度相邻，纵向只占 46dp；
//   选中透镜在滑动的同时随目标项的实测宽张开/收拢（透镜是"跟着项走的形变体"，
//   而不是每项各自的静态底色）。矮窗里纵向预算本来就紧，紧凑档把高度砍掉四分之一。
//
// 底部占位（导航条 inset + 悬浮间隙 + 胶囊实测高度）由宿主 Scaffold 底栏槽量出，
// 经 LocalBottomBarInset 下发给页面（见 ui/components/BottomBarInsets.kt）。
// ============================================================================

/**
 * 标签尺寸与胶囊几何。
 * 标签宽 70dp：按 iOS 电话 TabBar 效果图实测定——iPhone（屏 401px ≈ 393pt）上
 * 胶囊 341×72pt、每项 **68pt**（宽高比 0.94，窄而高）；此前 98dp 的规格每项宽高比
 * 1.96、比苹果宽约 44%，项距拉开后整条读作"宽"。取 70dp（比苹果的 68 留 2dp
 * 给我们的中文/长标签），胶囊 = 3×70 + 2×6 = 222dp ≈ 屏宽 50%，
 * 与 iOS 26 三项悬浮栏同口径比例（≈55%）一致。
 * 其余（tab 高 50 / 内边距 6 / 距底 30）沿用原规格。
 */
private val BottomTabWidth = 70.dp
private val BottomTabHeight = 50.dp
private val BottomCapsulePadding = 6.dp
private val BottomCapsuleGap = 30.dp

/**
 * 紧凑档（手机横屏 / 矮窗）几何，按 Apple 横屏紧凑 TabBar 效果图逐档实测
 * （参考帧屏宽 ≈852pt、图内 1px ≈ 0.88dp，下列值 = 图内实测 ÷ 0.88）：
 * 胶囊高 34px ≈ 38dp（容器 39px ≈ 44dp，取 38 + 上下 4 = 46dp 收整）、
 * 图标 15px ≈ 18dp、标签字 11px ≈ 13sp、图标↔文案视觉间距 ≈ 11px ≈ 12dp
 * （Material 图标字形自带 ~1.5dp 内缩，故 18dp 图标只留 9dp 间距）、
 * 项内左右留白 ≈ 9.7px ≈ 11dp、悬浮间隙 15px ≈ 17pt → 取 12dp（Android 手势条
 * inset 已由底栏自己消费，视觉间隙 = inset + 12dp；Apple 横屏不画 Home Indicator，
 * 原图那 17pt 里不含手势区，我们不能照搬）。
 * 相邻标签不留栏距：参考里项距 69px = 项宽 68px，相邻项的留白自己就构成间隔。
 */
private val CompactTabHeight = 38.dp
private val CompactCapsulePadding = 4.dp
private val CompactCapsuleGap = 12.dp
private val CompactTabHPadding = 11.dp
private val CompactIconSize = 18.dp
private val CompactIconLabelGap = 9.dp
private val CompactLabelFontSize = 13.sp

/** 胶囊悬浮投影（主档 0 12px 34px、深色档更重）与透镜投影 */
private val BottomCapsuleElevation = 16.dp
private val BottomLensElevation = 2.dp

/** 胶囊与透镜均为全圆（半径取高度一半；胶囊实测高 62dp → 半径 31dp） */
private val BottomCapsuleShape = RoundedCornerShape(50)

/** 透镜滑动弹簧：Apple「移动/重定位」档，damping 1.0（无过冲）/ stiffness MediumLow */
private val BottomLensSpring = spring<Float>(
    dampingRatio = 1f,
    stiffness = Spring.StiffnessMediumLow
)

/** materialize 入场时长与曲线（550ms cubic-bezier(0.2,0,0,1)） */
private const val BOTTOM_BAR_ENTER_MS = 550
private val BottomBarEnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** 标签文案的系统字号放大上限（胶囊为固定尺寸图形，见 BottomNavigationTab 注释） */
private const val TAB_LABEL_FONT_SCALE_CAP = 1.3f

private val BottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Calendar,
    BottomNavItem.Settings
)

/** 顶部级路由（底栏标签 / Rail 共用同一份列表与顺序） */
private val RailItems = BottomNavItems

@OptIn(ExperimentalHazeApi::class)
@Composable
fun PeriodBottomNavigation(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    hazeState: HazeState,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isDarkTheme()
    // 透镜色：浅色档 = 实底白（iOS 参考浅色档实测：透镜 253 / 胶囊 249，透镜是更亮的一层）；
    // 深色档 = 半透明白叠在暗玻璃上（同一参考的深色档里选中项比胶囊本体亮一档），
    // 取 9% 白 → 在胶囊 (21,21,23) 上落到 ~#282828，与参考实测的 30~43 同档。
    // 横屏紧凑档同色：两档的透镜都比胶囊本体亮一档，只是横屏参考（Apple 图）里
    // 项宽跟着文案走，透镜还要跟着变宽
    val lensColor = if (isDark) Color.White.copy(alpha = 0.09f) else extendedColors.segPill
    val selectedIndex = BottomNavItems.indexOfFirst { it.screen == currentTopLevel }
        .coerceAtLeast(0)

    // 玻璃材质：与顶栏玻璃件共用一份配方（ui/components/FrostedTopBar.kt 的
    // rememberNavGlassStyle：示例的 material3() + shape + 交互响应，
    // 模糊按尺寸响应，62dp 短边的胶囊 ≈ 28dp ≈ 参考的 blur(28px)；紧凑档短边 46dp，
    // 模糊随之薄一档，读作同一块玻璃的薄规格）
    val style = rememberNavGlassStyle(BottomCapsuleShape)

    // 透镜目标：任一项按下即出发（§1），松手前取消落回当前选中项。
    // 点击紧随 Release 到达并由导航状态接棒，两段目标一致、无跳变
    var pressedIndex by remember { mutableStateOf<Int?>(null) }
    val lensIndex = pressedIndex ?: selectedIndex

    // materialize 入场（§12）：缩放与不透明度一起到位，读作"一块玻璃到场"而非普通淡入
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enterProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(BOTTOM_BAR_ENTER_MS, easing = BottomBarEnterEasing),
        label = "bottomBarEnter"
    )

    val onTabPressChanged: (Int, Boolean) -> Unit = { index, pressed ->
        if (pressed) {
            pressedIndex = index
        } else if (pressedIndex == index) {
            pressedIndex = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            // 手势条 inset 归底栏消费：胶囊悬在其上方（不再有贴边条）
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = if (compact) CompactCapsuleGap else BottomCapsuleGap),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    alpha = enterProgress
                    val scale = 0.86f + 0.14f * enterProgress
                    scaleX = scale
                    scaleY = scale
                }
                // 悬浮投影：与内容分离（而不是靠分割线）。Compose 的 shadow 会把
                // 给定 alpha 摊在一圈很宽的软阴影上，实测 0.16 在浅底上只压暗 2~3 级，
                // 与参考"12px 偏移 34px 模糊 16%"的分离感差一档，故提高 alpha 顶上来
                .shadow(
                    elevation = BottomCapsuleElevation,
                    shape = BottomCapsuleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.40f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.40f)
                )
                // 采样页面内容画玻璃：内容从胶囊下滚过（源 = 宿主 NavDisplay）
                .hazeGlass(input = HazeInput.Sources(hazeState), style = style)
                .clip(BottomCapsuleShape)
                // 内缘亮线（共用件）：顶缘最亮、向下渐隐，底缘一线微光 = 参考
                // 顶缘 1px 高光 + 底缘微光；haze 的镜面高光在这个尺寸读不出"玻璃厚度"，
                // 这圈内缘描边才是液态玻璃的锐利收边
                .navGlassRim()
        ) {
            Box(
                modifier = Modifier
                    .padding(
                        if (compact) CompactCapsulePadding else BottomCapsulePadding
                    )
                    .selectableGroup()
            ) {
                if (compact) {
                    CompactTabRow(
                        selectedIndex = selectedIndex,
                        lensIndex = lensIndex,
                        lensColor = lensColor,
                        isDark = isDark,
                        onNavigate = onNavigate,
                        onPressChanged = onTabPressChanged
                    )
                } else {
                    PortraitTabRow(
                        selectedIndex = selectedIndex,
                        lensIndex = lensIndex,
                        lensColor = lensColor,
                        isDark = isDark,
                        onNavigate = onNavigate,
                        onPressChanged = onTabPressChanged
                    )
                }
            }
        }
    }
}

// 竖屏常规档标签排：等宽 70dp 标签（图标在上、文案在下），
// 选中项由一枚固定宽实心透镜承载，按弹簧滑到目标项。
@Composable
private fun PortraitTabRow(
    selectedIndex: Int,
    lensIndex: Int,
    lensColor: Color,
    isDark: Boolean,
    onNavigate: (Screen) -> Unit,
    onPressChanged: (Int, Boolean) -> Unit
) {
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    LaunchedEffect(lensIndex) {
        lensPosition.animateTo(
            targetValue = lensIndex.toFloat(),
            animationSpec = BottomLensSpring,
            // 继承当前速度 = 可随时打断反向（§4）
            initialVelocity = lensPosition.velocity
        )
    }
    val tabWidthPx = with(LocalDensity.current) { BottomTabWidth.toPx() }

    Box {
        // 选中透镜（叠在标签下层）：实底胶囊在玻璃内部滑动。
        // 浅色档 = 白色实底；深色档 = 半透明白的暗胶囊 + 顶缘内高光
        // （参考的 inset 0 1px 0 rgba(255,255,255,0.22)）——
        // 参考图里选中项那层是靠"比胶囊亮一档 + 上缘一道细高光"读出来的
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = lensPosition.value * tabWidthPx }
                .width(BottomTabWidth)
                .height(BottomTabHeight)
                .shadow(BottomLensElevation, BottomCapsuleShape)
                .clip(BottomCapsuleShape)
                .background(lensColor)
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
        Row {
            BottomNavItems.forEachIndexed { index, item ->
                BottomNavigationTab(
                    item = item,
                    highlighted = index == lensIndex,
                    selected = index == selectedIndex,
                    onClick = { onNavigate(item.screen) },
                    onPressChanged = { pressed -> onPressChanged(index, pressed) },
                    modifier = Modifier
                        .width(BottomTabWidth)
                        .height(BottomTabHeight)
                )
            }
        }
    }
}

/**
 * 紧凑档标签排（手机横屏 / 矮窗）：图标与文案横排成行、按内容宽度相邻。
 *
 * 透镜要跟着项宽变形，所以目标几何取自各标签的**实测宽**（标签宽度随语言/系统字号变，
 * 编译期算不出来）：三项都在组合期把自身宽回报进 [cellWidths]，透镜的位移 = 目标项
 * 之前的宽度之和（相邻项不留栏距，前缀和即位置）。
 *
 * 首帧宽度未知：等实测到位后 snapTo 就位（不播动画），此后换项才走弹簧——
 * 否则入场会读作"透镜从左侧长出来"。位移与宽度各跑一条同参数弹簧、并行推进，
 * 都继承当前速度，所以滑动途中再换项能就地反向（§4）。
 */
@Composable
private fun CompactTabRow(
    selectedIndex: Int,
    lensIndex: Int,
    lensColor: Color,
    isDark: Boolean,
    onNavigate: (Screen) -> Unit,
    onPressChanged: (Int, Boolean) -> Unit
) {
    val density = LocalDensity.current
    // 各标签实测宽（px）。回报前不读、换档重进组合即重测：
    // 值相等时不写回，避免 layout → state → 重组 的自激环
    val cellWidths = remember { mutableStateMapOf<Int, Float>() }
    val widths = BottomNavItems.indices.map { cellWidths[it] ?: 0f }

    val lensX = remember { Animatable(0f) }
    val lensWidth = remember { Animatable(0f) }
    var lensReady by remember { mutableStateOf(false) }
    LaunchedEffect(lensIndex, widths) {
        val targetWidth = widths.getOrElse(lensIndex) { 0f }
        if (targetWidth <= 0f) return@LaunchedEffect
        val targetX = widths.take(lensIndex).sum()
        if (!lensReady) {
            lensX.snapTo(targetX)
            lensWidth.snapTo(targetWidth)
            lensReady = true
            return@LaunchedEffect
        }
        launch {
            lensWidth.animateTo(
                targetValue = targetWidth,
                animationSpec = BottomLensSpring,
                initialVelocity = lensWidth.velocity
            )
        }
        lensX.animateTo(
            targetValue = targetX,
            animationSpec = BottomLensSpring,
            initialVelocity = lensX.velocity
        )
    }

    Box {
        // 选中透镜：与竖屏档同一层语义（比胶囊亮一档 + 深色档顶缘内高光），
        // 但宽高都跟着目标项走——换项 = 滑过去的同时张开/收拢
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = lensX.value
                    alpha = if (lensReady) 1f else 0f
                }
                .width(with(density) { lensWidth.value.toDp() })
                .height(CompactTabHeight)
                .shadow(BottomLensElevation, BottomCapsuleShape)
                .clip(BottomCapsuleShape)
                .background(lensColor)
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            BottomNavItems.forEachIndexed { index, item ->
                CompactNavigationTab(
                    item = item,
                    highlighted = index == lensIndex,
                    selected = index == selectedIndex,
                    onClick = { onNavigate(item.screen) },
                    onPressChanged = { pressed -> onPressChanged(index, pressed) },
                    onWidthChanged = { width ->
                        if (cellWidths[index] != width) cellWidths[index] = width
                    },
                    modifier = Modifier.height(CompactTabHeight)
                )
            }
        }
    }
}

// 单个标签（竖屏常规档）：图标 + 文字（竖排、10.5sp SemiBold），
// 高亮 = 透镜到位（按下即高亮，非选中项到达时才变）；按下缩放 0.9。
@Composable
private fun BottomNavigationTab(
    item: BottomNavItem,
    highlighted: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    // rememberPressState：松手后保持按压态 120ms，正好覆盖 Release → onClick 的间隙，
    // 透镜与导航状态交接时不会闪回旧项
    val pressed = rememberPressState(interaction)
    LaunchedEffect(pressed) { onPressChanged(pressed) }
    val pressScale = tabPressScale(pressed)
    val contentColor = navTabContentColor(highlighted)
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(BottomCapsuleShape)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            // Material 规范：未选中空心（outline）、选中实心（filled/rounded）
            imageVector = if (highlighted) item.selectedIcon else item.unselectedIcon,
            // 标签文案由下方 Text 承载（selectable 节点语义合并），图标不再重复播报
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        TabLabelText(
            textRes = item.labelRes,
            base = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = contentColor
        )
    }
}

// 单个标签（紧凑档，手机横屏 / 矮窗）：图标 + 文案横排一行、整格包裹内容宽。
// 参考图里两档同为"未选中近满墨、选中 systemBlue"，差别只在排布与透镜形状，
// 所以按压/配色/字号钳制全部与竖屏档共用同一套（见三个共用件）。
@Composable
private fun CompactNavigationTab(
    item: BottomNavItem,
    highlighted: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onPressChanged: (Boolean) -> Unit,
    onWidthChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    LaunchedEffect(pressed) { onPressChanged(pressed) }
    val pressScale = tabPressScale(pressed)
    val contentColor = navTabContentColor(highlighted)
    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            // 实测宽取自 padding 之外（外层修饰符看到的是包裹后的尺寸）：
            // 透镜铺满整格 = 内容 + 两侧留白，正是参考图里选中胶囊与项距等宽的口径
            .onSizeChanged { onWidthChanged(it.width.toFloat()) }
            .clip(BottomCapsuleShape)
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = CompactTabHPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (highlighted) item.selectedIcon else item.unselectedIcon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(CompactIconSize)
        )
        Spacer(modifier = Modifier.width(CompactIconLabelGap))
        TabLabelText(
            textRes = item.labelRes,
            base = MaterialTheme.typography.labelMedium.copy(
                fontSize = CompactLabelFontSize,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = contentColor
        )
    }
}

/** 标签按压反馈：按下即缩到 0.9（§1），两档共用 */
@Composable
private fun tabPressScale(pressed: Boolean): Float = animateFloatAsState(
    targetValue = if (pressed) 0.9f else 1f,
    animationSpec = tween(100),
    label = "bottomTabPress"
).value

/** 标签前景色（两档共用）：选中 = iOS systemBlue、未选中 = onSurface 90% 墨 */
@Composable
private fun navTabContentColor(highlighted: Boolean): Color = animateColorAsState(
    // 选中 = iOS systemBlue（色彩体系中的 secondary，同 --nav-accent）。
    // 未选中 = onSurface 90% 墨：iOS 电话 TabBar 两档参考实测未选中项都是"接近满墨"——
    // 浅色档图标核心 (0,0,0) 纯黑、深色档文字核心 (223,223,223) 近白；
    // 90% 墨两边都落到位（浅色 ≈ #191919、深色 ≈ #E5E5E5），
    // 比原来的 onSurfaceVariant（60% 墨 ≈ #888）明显更实——玻璃底下随时有内容经过，
    // 未选中项也要压得住
    targetValue = if (highlighted) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
    },
    animationSpec = tween(250),
    label = "bottomTabColor"
).value

/**
 * 标签文案（两档共用，字号由 base 给）：钳制 fontScale（§15 Dynamic Type）——
 * 胶囊是固定尺寸图形（竖屏 50dp 高 / 横屏 38dp 高），文案跟着系统字号无限放大会顶出胶囊；
 * 1.3× 下图标 + 文案两档实测都仍在胶囊内（同环心文案 RING_TEXT_FONT_SCALE_CAP 的处理）。
 */
@Composable
private fun TabLabelText(
    textRes: Int,
    base: TextStyle,
    color: Color
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density,
            fontScale = density.fontScale.coerceAtMost(TAB_LABEL_FONT_SCALE_CAP)
        )
    ) {
        Text(
            text = stringResource(textRes),
            style = base,
            color = color,
            maxLines = 1
        )
    }
}

sealed class BottomNavItem(
    val screen: Screen,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Home : BottomNavItem(
        screen = Screen.Home,
        labelRes = com.example.periodvibe.R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    )
    object Calendar : BottomNavItem(
        screen = Screen.Calendar,
        labelRes = com.example.periodvibe.R.string.nav_calendar,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth
    )
    object Settings : BottomNavItem(
        screen = Screen.Settings,
        labelRes = com.example.periodvibe.R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
}

// Material 3 Expressive 风格侧边导航栏（≥600dp 大屏使用，替代底部导航）
@Composable
fun PeriodNavigationRail(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        RailItems.forEach { item ->
            val selected = currentTopLevel == item.screen
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(item.screen) },
                icon = {
                    Icon(
                        // Material 规范：未选中空心（outline）、选中实心（filled/rounded）
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = stringResource(item.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(item.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected)
                            FontWeight.SemiBold
                        else
                            FontWeight.Normal
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    // 与底部栏同款 iOS 选中色
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
