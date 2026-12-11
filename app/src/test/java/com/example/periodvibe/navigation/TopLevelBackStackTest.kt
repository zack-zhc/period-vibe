package com.example.periodvibe.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TopLevelBackStackTest {

    private fun createState(
        startKey: Screen = Screen.Home
    ): TopLevelBackStack<Screen> {
        val topLevelKey = mutableStateOf(startKey)
        val backStacks = mapOf(
            Screen.Home to NavBackStack<Screen>(Screen.Loading),
            Screen.Calendar to NavBackStack<Screen>(Screen.Calendar),
            Screen.Statistics to NavBackStack<Screen>(Screen.Statistics),
        )
        return TopLevelBackStack(
            startKey = startKey,
            topLevelKey = topLevelKey,
            backStacks = backStacks
        )
    }

    @Test
    fun `初始为 Loading 占位，替换后进入 Home`() {
        val state = createState()
        assertEquals(listOf(Screen.Loading), state.backStack)
        assertEquals(Screen.Loading, state.currentDestination)

        state.replaceWith(Screen.Home)
        assertEquals(listOf(Screen.Home), state.backStack)
        assertEquals(Screen.Home, state.topLevelKey)
    }

    @Test
    fun `切换 tab 只更新当前栈且保留起始栈`() {
        val state = createState()
        state.replaceWith(Screen.Home)

        state.navigateToTopLevel(Screen.Calendar)
        assertEquals(Screen.Calendar, state.topLevelKey)
        assertEquals(listOf(Screen.Home, Screen.Calendar), state.backStack)

        state.navigateToTopLevel(Screen.Statistics)
        assertEquals(listOf(Screen.Home, Screen.Statistics), state.backStack)

        state.navigateToTopLevel(Screen.Home)
        assertEquals(listOf(Screen.Home), state.backStack)
    }

    @Test
    fun `清空过其他栈后切换 tab 仍能渲染目标页`() {
        val state = createState()
        state.replaceWith(Screen.Home)
        state.navigateToTopLevel(Screen.Calendar)
        assertEquals(listOf(Screen.Home, Screen.Calendar), state.backStack)

        state.replaceWith(Screen.AppLock)
        assertEquals(listOf(Screen.AppLock), state.backStack)

        state.restoreCurrentStack(listOf(Screen.Home))
        state.navigateToTopLevel(Screen.Calendar)
        assertEquals(listOf(Screen.Home, Screen.Calendar), state.backStack)
    }

    @Test
    fun `子页面加入当前栈，返回时先弹子页面`() {
        val state = createState()
        state.replaceWith(Screen.Home)
        state.navigateToTopLevel(Screen.Calendar)

        state.navigateToDetail(Screen.History)
        assertEquals(listOf(Screen.Home, Screen.Calendar, Screen.History), state.backStack)

        state.goBack()
        assertEquals(listOf(Screen.Home, Screen.Calendar), state.backStack)

        state.navigateToTopLevel(Screen.Home)
        state.navigateToDetail(Screen.Settings)
        assertEquals(listOf(Screen.Home, Screen.Settings), state.backStack)
    }

    @Test
    fun `非起始栈根部返回切回起始栈，起始栈根部返回不处理`() {
        val state = createState()
        state.replaceWith(Screen.Home)
        state.navigateToTopLevel(Screen.Calendar)
        state.navigateToDetail(Screen.History)

        state.goBack()
        assertEquals(Screen.Calendar, state.topLevelKey)
        assertEquals(listOf(Screen.Home, Screen.Calendar), state.backStack)

        state.goBack()
        assertEquals(Screen.Home, state.topLevelKey)
        assertEquals(listOf(Screen.Home), state.backStack)

        state.goBack()
        assertEquals(Screen.Home, state.topLevelKey)
        assertEquals(listOf(Screen.Home), state.backStack)
    }

    @Test
    fun `非顶部级路由切 tab 时退化为压栈子页面`() {
        val state = createState()
        state.replaceWith(Screen.Home)

        state.navigateToTopLevel(Screen.Settings)
        assertEquals(Screen.Home, state.topLevelKey)
        assertEquals(listOf(Screen.Home, Screen.Settings), state.backStack)
        assertEquals(Screen.Settings, state.currentDestination)

        state.goBack()
        assertEquals(listOf(Screen.Home), state.backStack)
    }

    @Test
    fun `锁定与解锁恢复：锁定前栈含二级页面，解锁后恢复`() {
        val state = createState()
        state.replaceWith(Screen.Home)
        state.navigateToTopLevel(Screen.Calendar)
        state.navigateToDetail(Screen.Settings)
        state.navigateToDetail(Screen.Privacy)

        val preLockStack = state.getCurrentStack()
        assertEquals(listOf(Screen.Calendar, Screen.Settings, Screen.Privacy), preLockStack)
        state.replaceWith(Screen.AppLock)
        assertEquals(listOf(Screen.AppLock), state.backStack)

        state.restoreCurrentStack(preLockStack)
        assertEquals(Screen.Calendar, state.topLevelKey)
        assertEquals(
            listOf(Screen.Home, Screen.Calendar, Screen.Settings, Screen.Privacy),
            state.backStack
        )
    }

    @Test
    fun `resetTo 清空所有栈只保留目标页`() {
        val state = createState()
        state.replaceWith(Screen.Home)
        state.navigateToTopLevel(Screen.Calendar)
        state.navigateToDetail(Screen.History)

        state.resetTo(Screen.InitialSetup)
        assertEquals(listOf(Screen.InitialSetup), state.backStack)
        assertEquals(Screen.InitialSetup, state.currentDestination)

        state.resetTo(Screen.Home)
        assertEquals(listOf(Screen.Home), state.backStack)
    }

    @Test
    fun `锁定后冷启动：preLock 为 null 时恢复回 Home`() {
        val state = createState()
        state.replaceWith(Screen.AppLock)
        assertEquals(listOf(Screen.AppLock), state.backStack)

        state.restoreCurrentStack(listOf(Screen.Home))
        assertEquals(Screen.Home, state.topLevelKey)
        assertEquals(listOf(Screen.Home), state.backStack)
    }

    @Test
    fun `currentDestination 始终为当前页面`() {
        val state = createState()
        assertNull(state.currentDestination.takeUnless { it == Screen.Loading })

        state.replaceWith(Screen.Home)
        assertEquals(Screen.Home, state.currentDestination)

        state.navigateToTopLevel(Screen.Calendar)
        state.navigateToDetail(Screen.History)
        assertEquals(Screen.History, state.currentDestination)
    }

    @Test
    fun `navigateToTopLevelRoot 回到目标栈根部并保留其它栈`() {
        val state = createState()
        state.replaceWith(Screen.Home)
        state.navigateToDetail(Screen.History)
        state.navigateToDetail(Screen.Settings)
        assertEquals(
            listOf(Screen.Home, Screen.History, Screen.Settings),
            state.backStack
        )
        state.navigateToTopLevel(Screen.Calendar)
        state.navigateToDetail(Screen.History)

        state.navigateToTopLevelRoot(Screen.Home)
        assertEquals(Screen.Home, state.topLevelKey)
        assertEquals(Screen.Home, state.currentDestination)
        assertEquals(listOf(Screen.Home), state.backStack)

        state.navigateToTopLevel(Screen.Calendar)
        assertEquals(
            listOf(Screen.Home, Screen.Calendar, Screen.History),
            state.backStack
        )
    }

    @Test
    fun `navigateToTopLevelRoot 在目标栈被清空过时仍能渲染根部`() {
        val state = createState()
        state.replaceWith(Screen.Home)
        state.navigateToTopLevel(Screen.Calendar)

        state.replaceWith(Screen.AppLock)
        state.restoreCurrentStack(listOf(Screen.Home))

        state.navigateToTopLevelRoot(Screen.Calendar)
        assertEquals(Screen.Calendar, state.topLevelKey)
        assertEquals(Screen.Calendar, state.currentDestination)
        assertEquals(listOf(Screen.Home, Screen.Calendar), state.backStack)
    }
}
