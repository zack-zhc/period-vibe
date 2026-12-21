package com.example.periodvibe.ui.home

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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

@Composable
internal fun navBarItemColors(): NavigationItemColors = ShortNavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedIndicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
internal fun navRailItemColors(): NavigationRailItemColors = NavigationRailItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
fun PeriodBottomNavigation(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = TopLevelNavItems.map { stringResource(it.labelRes) }
    val selectedIndex = TopLevelNavItems.selectedIndexFor(currentTopLevel)
    val colors = navBarItemColors()
    ShortNavigationBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        arrangement = ShortNavigationBarArrangement.EqualWeight
    ) {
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
