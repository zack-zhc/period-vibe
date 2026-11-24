package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// ============================================================================
// 宿主悬浮底栏占位（PeriodBottomNavigation）
//
// 底栏从"贴边全宽条"升级为悬浮胶囊后，宿主不再为它裁剪页面视口——内容要从玻璃下
// 滚过（玻璃的采样源就是整片页面），于是把底栏实测占位（导航条 inset + 悬浮间隙 +
// 胶囊本身）经本 CompositionLocal 下发给常驻 chrome 的页面：
//
//   页面 Scaffold 的 contentWindowInsets 并进本占位（bottomBarContentWindowInsets），
//   滚动体 contentPadding、Snackbar 以及页面自带底栏（历史页编辑操作条）随之让位，
//   内容滚到末尾不被永久遮挡（可选的呈现层决策）。
//
// 为什么走 WindowInsets 而不是让各消费点逐个加 Dp：Scaffold 自己按 contentWindowInsets
// 摆放 snackbar、计算 innerPadding，一处并进、全链路生效，且语义正确
// （它确实是"要避开的底部 chrome"）。
//
// 宿主侧**不要** consumeWindowInsets(底栏占位)：Scaffold 会把自己收到的
// contentWindowInsets 再减去祖先已消费的 inset，而消费值恰好等于本并集的底边
// （底栏高 = 导航条 inset + 间隙 + 胶囊），页面会拿到 0——滚到末尾的最后一行
// 永久压在玻璃胶囊下（首页 CTA / 日历末行实测如此）。底栏自身的导航条 inset
// 由 PeriodBottomNavigation 内部的 windowInsetsPadding 消费，页面侧不重复计。
//
// 0.dp = 无底栏：大屏顶栏档，以及加载/引导/初始设置/应用锁等全屏流程页
// （ChromeHiddenScreens），与改造前逐像素一致。
// ============================================================================

/**
 * 宿主悬浮底栏的实测占位高度（导航条 inset + 悬浮间隙 + 胶囊）；
 * 无底栏时 0.dp。由 PeriodVibeNavHost 按 Scaffold 底栏槽实测高度提供。
 */
val LocalBottomBarInset: ProvidableCompositionLocal<Dp> = compositionLocalOf { 0.dp }

/**
 * 大屏导航轨（PeriodNavigationRail）是否可见。
 *
 * 轨占据屏幕 Start 侧（含该侧挖孔/系统 inset），页面内容在轨的右侧（RTL 为左侧）开始，
 * 因此页面的横向挖孔让位要跳过 Start 侧，见 [horizontalCutoutInsets]。
 */
val LocalNavRailVisible: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }

/**
 * 左侧导航轨的**内容宽度**（M3 NavigationRail 规范，与 PeriodNavigationRail 同源）。
 *
 * 所有"内容宽"断点都必须减掉它：页面拿到的可用宽度 = 整窗宽 − 本值（轨道可见时）。
 * 历史页曾用"窗口宽 ≥720 决定顶栏、内容宽 ≥720 决定双栏"两把尺子，窗口 720–799dp
 * 时顶栏把标题留空、内容又不画页内标题，整页没有标题——统一到这里即可避免。
 */
val NavRailWidth: Dp = 80.dp

/**
 * 页面可用内容宽（整窗宽 − 可见导航轨）。
 *
 * 自适应断点请读它，不要各页自己写 `LocalConfiguration.screenWidthDp >= X`：
 * 导航轨在窗口 ≥600dp 就吃掉 80dp，直接拿整窗宽比阈值会**高估**内容宽。
 */
@Composable
fun pageContentWidthDp(): Int {
    val windowWidth = LocalConfiguration.current.screenWidthDp
    return if (LocalNavRailVisible.current) {
        windowWidth - NavRailWidth.value.roundToInt()
    } else {
        windowWidth
    }
}

/**
 * 大屏宿主顶栏占位高度。顶部悬浮胶囊（PeriodTopTabBar）已被左侧导航轨取代，
 * 当前恒为 0；保留这个 Local 作为页面顶栏的统一入口（[settingsTopBarExtraTop] 等
 * 直接读它），将来若恢复顶部 chrome 不必再改各页。
 */
val LocalTopBarInset: ProvidableCompositionLocal<Dp> = compositionLocalOf { 0.dp }

/**
 * 页面 Scaffold 的 contentWindowInsets：系统栏（含宿主已消费后的余量）∪ 悬浮底栏占位
 * ∪ 大屏顶栏占位，各边取较大者；其余三边与 [ScaffoldDefaults.contentWindowInsets] 一致。
 * 两个占位都为 0 时等价于默认值（现状）。
 */
@Composable
fun bottomBarContentWindowInsets(): WindowInsets {
    val bottomBarInset = LocalBottomBarInset.current
    val topBarInset = LocalTopBarInset.current
    var insets = ScaffoldDefaults.contentWindowInsets
    if (bottomBarInset > 0.dp) {
        insets = insets.union(WindowInsets(bottom = bottomBarInset))
    }
    if (topBarInset > 0.dp) {
        insets = insets.union(WindowInsets(top = topBarInset))
    }
    return insets
}
