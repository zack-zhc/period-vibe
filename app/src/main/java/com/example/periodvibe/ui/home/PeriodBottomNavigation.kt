package com.example.periodvibe.ui.home

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.NavigationItemColors
import androidx.compose.material3.NavigationRailItemColors
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.example.periodvibe.R
import com.example.periodvibe.navigation.Screen

// ============================================================================
// 顶层导航 chrome · Material 3 Expressive
//
// M3 自适应规则（Window Size Class）：宽度 Compact（<600dp）用底部导航栏，
// Medium/Expanded（≥600dp）用左侧导航轨。两种形态共用同一份目的地、图标与颜色，
// 由 PeriodVibeNavHost 按窗口宽度二选一。
//
// 与旧玻璃底栏（haze 玻璃 / 透镜放大 / 投影，已随旧 iOS 页面一起删除）的差异：
// 1. 材质：haze 玻璃 / 透镜放大 / 投影 → M3 的 surfaceContainerLow 实底 + 药丸指示器；
// 2. 交互：拖拽/甩手换 tab → M3 的离散点按（selectableGroup + Tab 语义）；
// 3. 位置：手机底部**通栏**（贴手势条，不再悬浮）；宽屏为左侧**通栏**导航轨。
//
// 颜色覆盖：M3 默认选中态用 secondaryContainer（本主题是系统蓝）与品牌粉冲突，
// 改为 primaryContainer 药丸 + onPrimaryContainer 图标/文字（对比度 ≈12:1）；
// 未选中用 onSurface 72%（≈9:1），12sp 文案达标。
// ============================================================================

/** 顶层目的地：底栏与导航轨共用（图标统一实心，选中态由指示器表达） */
sealed class BottomNavItem(
    val screen: Screen,
    val labelRes: Int,
    val icon: ImageVector
) {
    object Home : BottomNavItem(
        screen = Screen.Home,
        labelRes = R.string.nav_home,
        icon = Icons.Rounded.Home
    )

    object Calendar : BottomNavItem(
        screen = Screen.Calendar,
        labelRes = R.string.nav_calendar,
        icon = Icons.Rounded.CalendarMonth
    )

    object Analysis : BottomNavItem(
        screen = Screen.Statistics,
        labelRes = R.string.nav_analysis,
        icon = Icons.Rounded.BarChart
    )
}

internal val TopLevelNavItems: List<BottomNavItem> = listOf(
    BottomNavItem.Home,
    BottomNavItem.Calendar,
    BottomNavItem.Analysis
)

internal fun List<BottomNavItem>.selectedIndexFor(currentTopLevel: Screen): Int =
    indexOfFirst { it.screen == currentTopLevel }.coerceAtLeast(0)

/** M3 Expressive 的动效方案只在导航 chrome 内生效（页面各自已包 MaterialExpressiveTheme） */
@Composable
internal fun PeriodNavigationTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography,
        content = content
    )
}

/** 底栏条目配色：品牌粉药丸 + 高对比图文 */
@Composable
internal fun navBarItemColors(): NavigationItemColors = ShortNavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedIndicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
)

/** 导航轨条目配色：与底栏同一套语义（仅组件类型不同） */
@Composable
internal fun navRailItemColors(): NavigationRailItemColors = NavigationRailItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
)

/**
 * 底部导航栏（手机 / Compact 宽度）：M3 Expressive ShortNavigationBar。
 *
 * 64dp + 系统手势条 inset（组件自带 windowInsetsPadding，Scaffold 据此占位）；
 * 三项等分，选中项由 56×32 药丸 + 主色图标/文字表达，点按切换（不再支持拖拽换页）。
 */
@Composable
fun PeriodBottomNavigation(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = TopLevelNavItems.map { stringResource(it.labelRes) }
    val selectedIndex = TopLevelNavItems.selectedIndexFor(currentTopLevel)
    val colors = navBarItemColors()
    PeriodNavigationTheme {
        ShortNavigationBar(
            modifier = modifier.fillMaxWidth(),
            // 容器用 M3 导航栏的默认语义面 surfaceContainer（比页面深一档的暖灰带）：
            // 白栏 + 粉药丸是 iOS tab bar 的做法，会让栏底与卡片同色、丢掉一级层级
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            arrangement = ShortNavigationBarArrangement.EqualWeight
        ) {
            // 显式 Row + weight 分栏：本版本 ShortNavigationBar 的 EqualWeight 策略在直接
            // 放多个 item 时实测只按 1 个 measurable 摆放（第 2、3 项被推到栏外），
            // 这里把三项放进一个 Row 自己等分；容器（surface / insets / selectableGroup）
            // 仍由官方组件提供。
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopLevelNavItems.forEachIndexed { index, item ->
                    ShortNavigationBarItem(
                        selected = index == selectedIndex,
                        onClick = { onNavigate(item.screen) },
                        modifier = Modifier.weight(1f),
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(
                                text = labels[index],
                                maxLines = 1
                            )
                        },
                        colors = colors
                    )
                }
            }
        }
    }
}
