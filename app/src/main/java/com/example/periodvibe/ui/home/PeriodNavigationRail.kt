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
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.components.NavRailWidth

private val NavigationRailWidth = NavRailWidth

@Composable
fun PeriodNavigationRail(
    currentTopLevel: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = TopLevelNavItems.map { stringResource(it.labelRes) }
    val selectedIndex = TopLevelNavItems.selectedIndexFor(currentTopLevel)
    val colors = navRailItemColors()
    val railColor = MaterialTheme.colorScheme.surfaceContainer
    val startInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Start)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(railColor)
    ) {
        NavigationRail(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(startInset)
                .width(NavigationRailWidth),
            containerColor = railColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Vertical)
        ) {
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
