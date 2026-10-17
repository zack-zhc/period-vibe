package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.components.appGlassBase
import com.example.periodvibe.ui.components.rememberPressState
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.isDarkTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.hazeGlass
import kotlinx.coroutines.launch

// ============================================================================
// 宿主底栏（手机）= 悬浮液态玻璃胶囊：
// 材质的组装方式照 haze 示例 GlassPlaygroundSampleContent（内建 regular / clear +
// material3() + shape + 交互响应，见 ui/components/FrostedTopBar.kt）；
// 几何、选中层与配色按 Apple 官方 Figma「Tab Bar - iPhone」组件集（iOS & iPadOS 27
// Community 文件，node 507-24689）逐项对齐，数值记在下面各常量上。
//
// - 胶囊悬浮在内容之上（距底一档间隙 BottomCapsuleGap，导航条 inset 归底栏自己消费），内容从玻璃
//   下滚过——采样源是宿主 NavDisplay 整片页面（见 PeriodVibeNavHost 的 hazeSource），
//   静止时源自带不透明底色。
// - 选中项是一枚在玻璃内部滑动的实心透镜胶囊：按 Spring 从当前位置/速度出发，
//   "按下即出发"（不等抬手），飞行途中可被下一次切换重定目标反向；松手前取消
//   （滑出胶囊）落回当前选中项。
// - 标签按下即缩放 0.9（§1）；胶囊以 materialize 入场（缩放 + 不透明度一起到位，§12）。
// - API 31/32 无 AGSL 运行时着色器：玻璃自动降级为着色 + 边缘光（无模糊/折射），
//   与抽屉面板/玻璃圆钮同一降级路径。
//
// 两档形态（同一条底栏、同一套选中语义，只换内部排布；由 MainActivity 按窗形选档）：
// - Portrait 竖屏常规档（现状）：图标在上、文案在下，胶囊**吃满栏宽**（左右各留
//   21dp，另受 [BottomCapsuleMaxWidth] 封顶），三个标签等宽（flex-1）——Figma 组件里
//   胶囊按标签数增长，三个标签时实测 270pt，与本档封顶后的 275dp 同档；
//   标签等宽平分，选中透镜按格宽贴合。
// - Compact 紧凑档（手机横屏 / 矮窗，= WideCompact 档）：照 Apple 横屏紧凑 TabBar
//   效果图——图标与文案横排成行、标签按内容宽度相邻（该档没有 Figma 组件，沿用
//   横屏效果图实测），纵向只占 46dp；选中透镜在滑动的同时随目标项的实测宽张开/收拢
//   （透镜是"跟着项走的形变体"，而不是每项各自的静态底色）。矮窗里纵向预算本来就紧，
//   紧凑档把高度砍掉四分之一。
//
// 胶囊右端此前另起过一枚**记录圆钮**（Figma 组件里"Search"那枚的位置与形制）：记录动作
// 已迁到**首页顶栏**（见 HomeScreen 的顶栏动作组），底栏至此只剩一枚胶囊——圆钮那套几何
// （与胶囊同高、中间一档间隙）随之撤掉。
//
// 底部占位（导航条 inset + 悬浮间隙 + 胶囊实测高度）由宿主 Scaffold 底栏槽量出，
// 经 LocalBottomBarInset 下发给页面（见 ui/components/BottomBarInsets.kt）。
// ============================================================================

/**
 * 标签尺寸与胶囊几何（Apple Figma「Tab Bar - iPhone」node 507-24689 实测）。
 *
 * Figma 的玻璃部件分两层算：内容框（标签格的盒子）+ 玻璃相对内容框
 * **四周各出血 4px**（BG 层 inset -4px）。据此：
 * - 标签格高 54 → 玻璃高 54 + 2×4 = **62**（= 本应用胶囊高度；实机复核实测 ≈63.5pt）；
 * - 标签格内边距：上 6 / 下 7 / 左右 8，图标↔文案 gap 0.5，图标 24（SF Symbol 字号 18
 *   实测绘制盒 24×24）、文案 10pt/行高 12 → 我们保留 10.5sp 中文字号与主题行高，
 *   栅格只取 Figma 的"图标 24 + 视觉间距 ~6 + 文案行"三段；
 * - 玻璃横向边距 **21**（Figma 宿主框左右各 25 - 出血 4）；胶囊 flex-1 吃满，
 *   三个标签等宽平分；
 * - 胶囊↔圆钮玻璃间隙 **8**（Figma 布局间隙 16 - 两侧出血各 4）。
 *
 * （记录动作已迁到首页顶栏，见 HomeScreen 的顶栏动作。）
 */
private val BottomTabHeight = 54.dp
private val BottomCapsulePadding = 4.dp
private val BottomBarSideMargin = 21.dp

/**
 * 主档胶囊的宽度上限（275dp）。参考实机（iOS 26 底栏，390pt 屏）实测：胶囊 273pt 宽 ×
 * 61.7pt 高 → 单元格宽高比 **1.48**、选中透镜 96.7×53.7pt（1.80）；本应用胶囊高 62dp 与实机
 * 同档，故封顶 = 1.48 × 62 × 3 + 2×4（内容内边距）≈ **283dp**，取 275dp 留一点余量
 * （横向再多留白也不会把"端部大圆头"稀释掉）。
 *
 * 不封顶时胶囊吃满栏宽，443dp 的折叠屏外屏上单元格宽高比到 1.78、透镜 1.99，
 * 与实机那枚椭圆就不是一个形体了（宽屏上尤其明显）。
 */
private val BottomCapsuleMaxWidth = 275.dp

/**
 * 胶囊距底的悬浮间隙（两档共用；作用在导航条 inset **之上**，inset 由底栏自己消费）。
 *
 * Figma 宿主框里玻璃下缘离框底 23（框底含 Home Indicator 区）——苹果是"贴着指示条悬浮"的。
 * Android 这边手势条 inset ≈24dp 已由底栏消费，再留一档 12dp：玻璃下缘落在屏幕底之上
 * ≈36dp、手势胶囊之上 ≈16dp，与苹果同一种"贴着指示条"的读法。
 * （此前主档是 30dp，视觉上离底太远、悬空一整条；横屏紧凑档本来就取 12dp——横屏效果图
 * 那 17pt 里不含手势区，不能照搬——两档至此同值。）
 */
private val BottomCapsuleGap = 12.dp

/**
 * 紧凑档（手机横屏 / 矮窗）几何，按 Apple 横屏紧凑 TabBar 效果图逐档实测
 * （参考帧屏宽 ≈852pt、图内 1px ≈ 0.88dp，下列值 = 图内实测 ÷ 0.88）：
 * 胶囊高 34px ≈ 38dp（容器 39px ≈ 44dp，取 38 + 上下 4 = 46dp 收整）、
 * 图标 15px ≈ 18dp、标签字 11px ≈ 13sp、图标↔文案视觉间距 ≈ 11px ≈ 12dp
 * （Material 图标字形自带 ~1.5dp 内缩，故 18dp 图标只留 9dp 间距）、
 * 项内左右留白 ≈ 9.7px ≈ 11dp（悬浮间隙见 BottomCapsuleGap，两档同值）。
 * 相邻标签不留栏距：参考里项距 69px = 项宽 68px，相邻项的留白自己就构成间隔。
 */
private val CompactTabHeight = 38.dp
private val CompactCapsulePadding = 4.dp
private val CompactTabHPadding = 11.dp
private val CompactIconSize = 18.dp
private val CompactIconLabelGap = 9.dp
private val CompactLabelFontSize = 13.sp

/**
 * 标签图标尺寸（主档 28dp；紧凑档 18dp，见 CompactIconSize）。
 *
 * 为什么不是 24dp：Figma 里图标是 SF Symbol 字号 18，**绘制盒实测 24–26**（Tab 2 的实心圆
 * 24×24、Tab 1 的选中菱 26×26）——SF Symbol 的字形几乎填满自己的盒（真实图标如 house.fill
 * ≈ 1.15× 字号，示例里的圆/菱/三角更是 1.33×）。Material 图标在 24dp 盒里只画 ~18×17dp
 * （设备实测 home 18.5×17.2），规格同为"导航图标"但绘制盒小一档。取 28dp 后绘制盒
 * ≈ 21.6×20.1dp ≈ SF Symbol 18pt 的真实图标（house.fill ≈ 20.7）——与设计稿视觉重量对齐；
 * 再大（30dp+）会挤掉文案行。24dp 时对着设计稿实测图标明显"发小"。
 */
private val BottomTabIconSize = 28.dp

/** 标签图标↔文案的间距：Figma 的 gap 是 0.5，视觉间距 ≈ 6（图标盒底 → 文案字冠顶） */
private val BottomTabIconLabelGap = 0.dp

/**
 * 选中透镜相对标签格的"外扩"：Figma 里 Selection 层是 `inset 0 -2px` —— 透镜
 * **比标签格左右各宽 2px**，高度则等于标签格（54），即四周让开玻璃 4dp 出血。
 * 相邻标签因此被透镜轻轻咬掉 2dp，这正是参考里"选中项比格子大一圈"的读法。
 */
private val BottomLensOverhang = 2.dp

/** 胶囊悬浮投影的**扩散半径**（16dp）；透明度由调用点给（浅 8% / 深 12%）——
 *  参考截图里栏下的暗影几乎为零（栏下 (242,242,244) vs 页面 (242,241,246)），
 *  这层只留一档"离开页面"的暗示，不再承担"把栏与内容分开"的职责（那由收边亮线 +
 *  选中格的暗差承担）。透镜不投影：Figma 的 Selection 层是一层平铺填充，
 *  给它投影会读成"又一颗胶囊压在玻璃上" */
private val BottomCapsuleElevation = 16.dp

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

@OptIn(ExperimentalHazeApi::class)
@Composable
fun PeriodBottomNavigation(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    hazeState: HazeState,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = isDarkTheme()
    val selectedIndex = BottomNavItems.indexOfFirst { it.screen == currentTopLevel }
        .coerceAtLeast(0)

    // 玻璃材质：**照 haze 官方 sample（ScaffoldSample 的 GlassScaffoldSurface）的配方**——
    // 一个 GlassStyle 里只写四件事：backgroundColor（垫在采样内容之后）+ tint（加在折射内容上）
    // + shape + optics；折射 / 镜面 / 边影 / 明暗全部由材质自己算，外面**不再叠**手绘填充层、
    // 竖向渐变或自绘收边（前几轮那些层叠上去之后，栏体被压成一片平的淡色）。
    //
    // sample 里写的是 `GlassOptics.regular`；本工程用的 haze 2.0.1 没有这个符号，
    // 等价物是 GlassDefaults.optics（也正是 GlassStyle.regular 自带的那一套），故直接用 regular。
    //
    // backgroundColor 取 colorScheme.surface、tint 取 surface@16%（与 sample 同值）。
    //
    // **深色档两条都要改**（sample 是叠在照片网格上，底下的内容替它提供了亮度；本应用页面底
    // 是纯黑，照抄会让整条栏消失——实测栏体 (0,0,0)）：
    // 1) backgroundColor 半透明时**画在被采样内容背后、根本看不见**（只在不透明时才顶替内容），
    //    压在纯黑页面上等于没有底，故保持 surface 即可；
    // 2) 真正能把黑页抬起来的是 **tint**（加在折射内容上）：白色 12% 压在纯黑上 ≈ (31,31,31)，
    //    正是参考截图深色档底栏的读数；(surface@16% 在深色档是"黑上加黑"，反而更沉)。
    val surface = MaterialTheme.colorScheme.surface
    val base = appGlassBase()

    val glassStyle = remember(base, surface, isDark) {
        base.then {
            shape(BottomCapsuleShape)
            backgroundColor(surface)
            tint(
                if (isDark) Color.White.copy(alpha = 0.12f) else surface.copy(alpha = 0.16f)
            )
        }
    }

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

    // 玻璃横向边距（Figma 21）：主档胶囊吃满"栏宽 - 边距"，紧凑档保持内容宽居中
    // （那一档没有 Figma 组件，沿用横屏效果图实测）
    val sideMargin = if (compact) 0.dp else BottomBarSideMargin

    Row(
        modifier = modifier
            .fillMaxWidth()
            // 手势条 inset 归底栏消费：胶囊悬在其上方（不再有贴边条）
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = BottomCapsuleGap)
            .padding(horizontal = sideMargin)
            // materialize 入场（§12）：缩放与不透明度一起到位，读作"一条玻璃到场"而非普通淡入
            .graphicsLayer {
                alpha = enterProgress
                val scale = 0.86f + 0.14f * enterProgress
                scaleX = scale
                scaleY = scale
            },
        // 紧凑档与主档都只有一枚胶囊（记录动作已迁到首页顶栏，见 HomeScreen）：
        // 整组在屏宽内居中，主档另受 [BottomCapsuleMaxWidth] 封顶
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                // 主档：胶囊 flex-1（Figma 里 Tab Bar Buttons 就是 flex-[1_0_0]），
                // 三个标签再在胶囊内等宽平分；紧凑档：胶囊按内容宽包裹、整组居中。
                //
                // **主档封顶 [BottomCapsuleMaxWidth]**：不封顶时胶囊会随屏宽无限拉长，
                // 单元格宽高比从实机的 1.48 涨到 2.1+（实测 443dp 的折叠屏外屏上是 1.78），
                // 同一套材质在同一高度下就"越宽越平"——选中透镜会读成一条长胶囊而不是
                // 实机那枚椭圆（端部两个大圆头被稀释掉了）
                .then(
                    if (compact) {
                        Modifier
                    } else {
                        Modifier.widthIn(max = BottomCapsuleMaxWidth).fillMaxWidth()
                    }
                )
                // 悬浮投影：**只剩一档极淡的**（见 BottomCapsuleElevation 的说明）。
                // 栏体与页面只差 3~7 级，投影一重就会读成"一条压在页面上的白条"；
                // 参考截图里栏下的暗影几乎为零（栏下 (242,242,244) vs 页面 (242,241,246)）
                .shadow(
                    elevation = BottomCapsuleElevation,
                    shape = BottomCapsuleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.12f else 0.08f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.12f else 0.08f)
                )
                // 采样页面内容画玻璃——**sample 同款调用**：材质自带 shape，所以 clip 放在它
                // 之后（裁的是内容，不是材质；sample 也是这个顺序）。
                // 按压变换同时作用在材质与内容上、以指针为轴心（sample 的
                // interactionTransformTarget / Pivot 同值）
                .hazeGlass(
                    input = HazeInput.Sources(hazeState),
                    style = glassStyle,
                    interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                    interactionTransformPivot = GlassTransformPivot.Pointer
                )
                .clip(BottomCapsuleShape)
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
                        isDark = isDark,
                        onNavigate = onNavigate,
                        onPressChanged = onTabPressChanged
                    )
                } else {
                    PortraitTabRow(
                        selectedIndex = selectedIndex,
                        lensIndex = lensIndex,
                        isDark = isDark,
                        onNavigate = onNavigate,
                        onPressChanged = onTabPressChanged
                    )
                }
            }
        }
    }
}

// 竖屏常规档标签排（Figma「Tab Bar - iPhone」）：三个标签**等宽平分**胶囊宽度
// （图里标签就是 flex-1），选中项由一枚透镜承载，按弹簧滑到目标格。
// 格宽由胶囊的实测约束算出（BoxWithConstraints），首帧就能把透镜放到位，
// 不需要像紧凑档那样等标签回报实测宽。
@Composable
private fun PortraitTabRow(
    selectedIndex: Int,
    lensIndex: Int,
    isDark: Boolean,
    onNavigate: (Screen) -> Unit,
    onPressChanged: (Int, Boolean) -> Unit
) {
    BoxWithConstraints {
        val cellWidth = maxWidth / BottomNavItems.size
        val overhang = BottomLensOverhang
        val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
        LaunchedEffect(lensIndex) {
            lensPosition.animateTo(
                targetValue = lensIndex.toFloat(),
                animationSpec = BottomLensSpring,
                // 继承当前速度 = 可随时打断反向（§4）
                initialVelocity = lensPosition.velocity
            )
        }
        val cellWidthPx = with(LocalDensity.current) { cellWidth.toPx() }
        val overhangPx = with(LocalDensity.current) { overhang.toPx() }

        Box {
            // 选中透镜（叠在标签下层）：**一枚纯色内嵌胶囊**在栏内滑动。
            // 与 sample 的 NavigationBarItem indicator 同一个角色（sample 用
            // indicatorColor = surface@50%，这里换成能读出选中态的灰：栏体在浅底上落在
            // ≈245、选中格 229，约暗 7%，与真机截图的关系一致）。
            // 形状 = 与胶囊同形的内嵌胶囊：顶/底边与胶囊平行、两端与胶囊同心的大圆头。
            // 几何照 Figma：高 = 标签格高（54，四周让开玻璃 4dp 出血）、
            // 宽 = 格宽 + 左右各 2dp（Selection 层 inset 0 -2px），
            // 所以位移要把这 2dp 外扩减掉，透镜才是"以格子为中心"的那一圈。
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = lensPosition.value * cellWidthPx - overhangPx }
                    .width(cellWidth + overhang * 2)
                    .height(BottomTabHeight)
                    .background(lensFill(isDark), BottomCapsuleShape)
            )
            Row {
                BottomNavItems.forEachIndexed { index, item ->
                    BottomNavigationTab(
                        item = item,
                        highlighted = index == lensIndex,
                        selected = index == selectedIndex,
                        onClick = { onNavigate(item.screen) },
                        onPressChanged = { pressed -> onPressChanged(index, pressed) },
                        // 等宽平分：weight(1f) 撑满可用宽（Figma 的 flex-1）
                        modifier = Modifier
                            .weight(1f)
                            .height(BottomTabHeight)
                    )
                }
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
    val overhangPx = with(density) { BottomLensOverhang.toPx() }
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
        // 选中透镜：与竖屏档同一枚纯色内嵌胶囊；宽高都跟着目标项走——
        // 换项 = 滑过去的同时张开/收拢。与主档同口径的外扩 2dp（Figma Selection inset 0 -2px）
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = lensX.value - overhangPx
                    alpha = if (lensReady) 1f else 0f
                }
                .width(with(density) { lensWidth.value.toDp() } + BottomLensOverhang * 2)
                .height(CompactTabHeight)
                .background(lensFill(isDark), BottomCapsuleShape)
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
            modifier = Modifier.size(BottomTabIconSize)
        )
        Spacer(modifier = Modifier.height(BottomTabIconLabelGap))
        TabLabelText(
            textRes = item.labelRes,
            base = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                // 行高按 Figma 的比例（文案 10pt / 行高 12）收到 1.24×：默认 labelSmall
                // 是 16sp 行高，字冠之上多出近 4dp 空白，图标↔文案的视觉间距会比设计稿松一半
                lineHeight = 13.sp,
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
            // 透镜口径 = 整格（内容 + 两侧留白），再按 Figma 的 Selection 外扩 2dp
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

/**
 * 选中格的填充色：一枚**比栏体暗一档**的灰。
 *
 * 参考 iPhone 截图（小米互传，iOS 27）实测：选中格 (228,227,232)、同一水平线栏体
 * (245,244,249) → 只暗约 7%；设计稿「Tab Bar - iPhone」同向（136 对 154，约暗 12%）。
 * 栏体（sample 配方：surface + surface@16% tint）在浅底上落在 ≈245，故取 245×0.93 ≈ 228；
 * 深色档栏体 31、选中格 9（实机截图同为 31 / 10）。
 */
private fun lensFill(isDark: Boolean): Color =
    if (isDark) Color(0xFF050505).copy(alpha = 0.85f) else Color(0xFFDFDFDF).copy(alpha = 0.80f)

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

