package com.example.periodvibe.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.periodvibe.navigation.Screen

/** 收起态导航轨内容宽度（M3 NavigationRail 规范） */
private val NavigationRailWidth = 80.dp

/**
 * 左侧导航轨（宽 ≥600dp：横屏手机 / 折叠展开 / 平板）：M3 NavigationRail。
 *
 * 宽度 = 80dp 内容 + Start 侧系统 inset（横屏时挖孔/侧边状态栏会落在这一侧）：
 * - inset 由外层 [windowInsetsPadding] 让出、并把这段底色刷成轨道底色，
 *   轨道内容始终有完整的 80dp，不会被 inset 挤掉标签；
 * - [NavigationRail] 自身只负责纵向 inset（状态栏 / 手势条），避免 Start 重复内缩。
 *
 * 取代原来的顶部玻璃胶囊（PeriodTopTabBar）：M3 的大屏一级导航应为左侧轨，
 * 页面内容在 Row 里让出轨道宽度，纵向空间因此完整交还给内容。
 */
@Composable
fun PeriodNavigationRail(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = TopLevelNavItems.map { stringResource(it.labelRes) }
    val selectedIndex = TopLevelNavItems.selectedIndexFor(currentTopLevel)
    val colors = navRailItemColors()
    // 与底栏同角色（surfaceContainer）：同一套一级导航在大屏/小屏切换时应保持同一层级语义
    val railColor = MaterialTheme.colorScheme.surfaceContainer
    // Start 侧用 safeDrawing：横屏时挖孔会转到左侧边缘，轨道内容必须让开它
    val startInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Start)

    PeriodNavigationTheme {
        Box(
            modifier = modifier
                .fillMaxHeight()
                // 轨道底色铺到屏幕边缘（含 Start inset 那一段），挖孔不会露出另一种底色
                .background(railColor)
        ) {
            NavigationRail(
                modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(startInset)
                    .width(NavigationRailWidth),
                containerColor = railColor,
                contentColor = MaterialTheme.colorScheme.onSurface,
                // 纵向 inset 交给组件，横向 Start 已由外层让出
                windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Vertical)
            ) {
                // 上下各一枚 weight 占位把三项夹在垂直中央
                Spacer(modifier = Modifier.weight(1f))
                TopLevelNavItems.forEachIndexed { index, item ->
                    NavigationRailItem(
                        selected = index == selectedIndex,
                        onClick = { onNavigate(item.screen) },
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
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
