package com.example.periodvibe.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// 导航路由定义 - 使用 @Serializable 和 NavKey
@Serializable
sealed interface Screen : NavKey, java.io.Serializable {
    // 初始/引导页面
    @Serializable
    data object Loading : Screen

    @Serializable
    data object AppLock : Screen

    @Serializable
    data object Onboarding : Screen

    @Serializable
    data object InitialSetup : Screen

    // 顶部级路由（底部导航栏 / 大屏顶部胶囊）
    @Serializable
    data object Home : Screen

    @Serializable
    data object Calendar : Screen

    // 分析页：自成一个顶部级栈（与首页/日历并列的 tab）
    @Serializable
    data object Statistics : Screen

    // 子页面（从顶部级路由导航到的页面）
    @Serializable
    data object History : Screen

    /**
     * 单次经期详情：历史列表点行进入。
     *
     * 只带 [cycleId] 而不是整个对象：数据由详情页按 id 从数据流重新取，
     * 进程恢复 / 外部导入后仍能自洽刷新；宽屏 list/detail 直接把它当详情栏内容。
     */
    @Serializable
    data class HistoryDetail(val cycleId: Long) : Screen

    // 设置页不再是 tab：改为从首页/日历的 3 点菜单进入的子页面，
    // 压在当前顶部级栈上（返回即回到来源页）
    @Serializable
    data object Settings : Screen

    @Serializable
    data object DeveloperOptions : Screen

    // 设置子页面（"关于"已撤：内容并进设置根页末尾的「关于」分组）
    @Serializable
    data object CycleParameters : Screen

    @Serializable
    data object Reminders : Screen

    @Serializable
    data object Privacy : Screen

    @Serializable
    data object DataManagement : Screen
}

/**
 * 所有顶部级路由的列表（底部导航栏 / 大屏顶部胶囊的项目）
 *
 * 顺序即导航项的排列顺序；**只有**这里的页面才会被分配独立返回栈
 * （见 [TopLevelBackStack]），因此任何想出现在导航栏里的页面必须在此登记，
 * 而不在表内的页面（如 [Screen.Settings]）只能 [TopLevelBackStack.navigateToDetail] 压栈。
 */
val TopLevelScreens = listOf(
    Screen.Home,
    Screen.Calendar,
    Screen.Statistics
)

/**
 * 导航栏（手机底栏 / 大屏顶部胶囊）常驻显示，仅在这些全屏流程页隐藏：
 * 加载占位、引导、初始设置、应用锁。应用锁虽然本身是模态抽屉，但锁定期间
 * 底栏仍可点击（导航到其他页再被导航逻辑拉回锁屏会来回闪烁），故一并隐藏，
 * 解锁恢复原位后导航栏随内容一起回到画面。
 */
val ChromeHiddenScreens = setOf(
    Screen.Loading,
    Screen.Onboarding,
    Screen.InitialSetup,
    Screen.AppLock
)

/**
 * 这些页面收起**导航 chrome**（手机底栏 / 宽屏左侧导航轨）。
 *
 * 设置流程：设置页已从底栏移出、改作子页面压栈（见 [Screen.Settings]），它自带返回钮，
 * 导航 chrome 在这里既与返回语义重复，又点亮不了任何 tab（设置不是任何一个 tab 栈的根）。
 * 4 个设置子页与开发者选项一并收起——否则从设置进二级页时导航栏会闪回来。
 */
val BottomBarHiddenScreens = setOf(
    Screen.Settings,
    Screen.CycleParameters,
    Screen.Reminders,
    Screen.Privacy,
    Screen.DataManagement,
    Screen.DeveloperOptions
)
