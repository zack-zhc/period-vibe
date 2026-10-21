package com.example.periodvibe.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.glass.GlassTopTabBar
import com.example.periodvibe.ui.glass.GlassTopTabBarInset
import dev.chrisbanes.haze.HazeState

/**
 * 宽屏顶部那条玻璃 tab 栏（业务壳）。
 *
 * 材质、透镜、按压反馈、标签测量与滑动全在 `ui/glass/GlassTopTabBar.kt`；
 * 这里只做"导航项 → 文案 + 选中下标"的映射，换导航图/加 tab 只动这一层。
 */
@Composable
fun PeriodTopTabBar(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val labels = TopTabItems.map { stringResource(it.labelRes) }
    val selectedIndex = TopTabItems.indexOfFirst { it.screen == currentTopLevel }
        .coerceAtLeast(0)
    GlassTopTabBar(
        items = labels,
        selectedIndex = selectedIndex,
        onSelect = { index -> onNavigate(TopTabItems[index].screen) },
        hazeState = hazeState,
        modifier = modifier
    )
}

/** 顶栏占位高度（状态栏 inset + 间距 + 胶囊）：宿主据此给页面发顶部 inset */
fun topTabBarInset(statusBarInset: Dp): Dp = GlassTopTabBarInset(statusBarInset)

private val TopTabItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Calendar,
    BottomNavItem.Settings
)
