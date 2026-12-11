package com.example.periodvibe.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.runtime.serialization.NavKeySerializer

@Composable
fun rememberPeriodVibeNavState(
    startKey: Screen = Screen.Home
): TopLevelBackStack<Screen> {
    val topLevelKey = rememberSerializable(
        startKey, TopLevelScreens.toSet()
    ) { mutableStateOf(startKey) }

    val backStacks = TopLevelScreens.associateWith { key ->
        if (key == Screen.Home) {
            rememberNavBackStack<Screen>(Screen.Loading)
        } else {
            rememberNavBackStack(key)
        }
    }

    return remember(startKey, TopLevelScreens) {
        TopLevelBackStack(
            startKey = startKey,
            topLevelKey = topLevelKey,
            backStacks = backStacks
        )
    }
}

@Composable
fun <T : NavKey> rememberNavBackStack(vararg elements: T): NavBackStack<T> {
    return rememberSerializable(
        serializer = NavBackStackSerializer(elementSerializer = NavKeySerializer())
    ) { NavBackStack(*elements) }
}

class TopLevelBackStack<T : NavKey>(
    val startKey: T,
    topLevelKey: MutableState<T>,
    val backStacks: Map<T, NavBackStack<T>>
) {
    var topLevelKey: T by topLevelKey

    private val stacksInUse: List<T>
        get() = if (topLevelKey == startKey) listOf(startKey)
                else listOf(startKey, topLevelKey)

    val backStack: List<T>
        get() = stacksInUse.flatMap { stackKey ->
            val stack = backStacks[stackKey] ?: return@flatMap emptyList<T>()
            if (stack.isEmpty() && stackKey == startKey) listOf(startKey) else stack
        }

    val currentDestination: T?
        get() = backStack.lastOrNull()

    fun navigateToTopLevel(key: T) {
        if (key !in backStacks) {
            navigateToDetail(key)
            return
        }
        topLevelKey = key
        backStacks[key]?.takeIf { it.isEmpty() }?.add(key)
    }

    fun navigateToTopLevelRoot(key: T) {
        navigateToTopLevel(key)
        val stack = backStacks[key] ?: return
        while (stack.size > 1) {
            stack.removeLastOrNull()
        }
    }

    fun navigateToDetail(key: T) {
        backStacks[topLevelKey]?.add(key)
    }

    fun goBack() {
        val currentStack = backStacks[topLevelKey] ?: return
        if (currentStack.size > 1) {
            currentStack.removeLastOrNull()
        } else if (topLevelKey != startKey) {
            topLevelKey = startKey
        }
    }

    fun resetTo(key: T) {
        backStacks.values.forEach { it.clear() }
        val stack = backStacks[key] ?: backStacks[startKey]
        topLevelKey = if (key in backStacks) key else startKey
        stack?.add(key)
    }

    fun replaceWith(vararg keys: T) {
        if (keys.isEmpty()) return
        backStacks.values.forEach { it.clear() }
        val first = keys.first()
        val stack = backStacks[first] ?: backStacks[startKey]
        topLevelKey = if (first in backStacks) first else startKey
        stack?.addAll(keys)
    }

    fun getCurrentStack(): List<T> =
        backStacks[topLevelKey]?.toList() ?: emptyList()

    fun restoreCurrentStack(keys: List<T>) {
        if (keys.isEmpty()) return
        backStacks.values.forEach { it.clear() }
        val first = keys.first()
        val stack = backStacks[first] ?: backStacks[startKey]
        topLevelKey = if (first in backStacks) first else startKey
        stack?.addAll(keys)
    }
}
