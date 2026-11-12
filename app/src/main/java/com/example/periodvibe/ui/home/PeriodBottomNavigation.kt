package com.example.periodvibe.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.example.periodvibe.R
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.glass.GlassDock
import com.example.periodvibe.ui.glass.GlassDockItem
import dev.chrisbanes.haze.HazeState

/**
 * 首页/日历/分析共用的一条底部玻璃栏（业务壳）。
 *
 * 视觉与交互（玻璃材质、选中透镜、指下光晕、拖拽/点击换页的弹簧位移）全部在
 * `ui/glass/GlassDock.kt` 里；这里只做"导航项 → GlassDockItem"的映射与选中态换算，
 * 于是换导航图、加 tab、改文案都只在这一层动，不碰玻璃代码。
 *
 * 设置页**不在**这里：它已从底栏移除，改由首页/日历顶栏的 3 点菜单进入
 * （`Screen.Settings` 作为子页面压栈，见 PeriodVibeNavHost）。
 */
@Composable
fun PeriodBottomNavigation(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    hazeState: HazeState,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    // 文案在组合期解析（Dock 里不再拿 res id），导航对象 → 纯视觉项
    val items = BottomNavItems.map { item ->
        GlassDockItem(
            icon = item.selectedIcon,
            label = stringResource(item.labelRes),
            contentDescription = stringResource(item.labelRes)
        )
    }
    val selectedIndex = BottomNavItems.indexOfFirst { it.screen == currentTopLevel }
        .coerceAtLeast(0)
    GlassDock(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = { index -> onNavigate(BottomNavItems[index].screen) },
        hazeState = hazeState,
        compact = compact,
        modifier = modifier
    )
}


private val BottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Calendar,
    BottomNavItem.Analysis
)

/**
 * 底栏导航项：`unselectedIcon` 已随"图标一律实心、选中态由透镜+主色给出"的设计
 * 决策移除（见 GlassDock 的 DockItem 注释）；顶栏（PeriodTopTabBar）只取
 * `screen` / `labelRes` 两个纯文案字段。
 */
sealed class BottomNavItem(
    val screen: Screen,
    val labelRes: Int,
    val selectedIcon: ImageVector
) {
    object Home : BottomNavItem(
        screen = Screen.Home,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home
    )
    object Calendar : BottomNavItem(
        screen = Screen.Calendar,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Rounded.CalendarMonth
    )
    object Analysis : BottomNavItem(
        screen = Screen.Statistics,
        labelRes = R.string.nav_analysis,
        selectedIcon = Icons.Rounded.BarChart
    )
}
