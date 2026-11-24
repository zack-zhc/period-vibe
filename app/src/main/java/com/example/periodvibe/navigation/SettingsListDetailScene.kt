package com.example.periodvibe.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.example.periodvibe.ui.components.supportsListDetailPanes

// ============================================================================
// 设置页 list/detail 双栏场景（Navigation 3 SceneStrategy）。
//
// 为什么自实现而不用 Material 的 ListDetailSceneStrategy：
// androidx.compose.material3.adaptive:adaptive-navigation3 只有 1.0.0-alpha03 与
// 1.3.0+ 两条线——1.3.0 的 aar-metadata 要求 compileSdk 37（本项目 36，AGP 9.1.0
// 上限 36），1.0.0-alpha03 与本项目 navigation3-ui 1.1.0 不同代（Scene 成员已变，
// 风险高于收益）。设置页只需要"两栏 + 详情占位"，用 nav3-ui 公共 API 自实现即可：
// 零新依赖、行为与分栏门限完全可控。
//
// 分栏条件（任一不满足即返回 null，落回 Nav3 默认单栏渲染）：
// 1. enabled = 常规大屏（Tablet 档：整窗宽 ≥840dp 且高 ≥600dp，见 supportsListDetailPanes）
//    —— 手机竖/横、折叠展开、桌面矮窗都不分栏
// 2. 栈顶为列表栏（详情占位）或"列表栏 + 紧邻的详情"——中途插入其他页面
//    （如 关于 → 开发者选项）视为离开本组，交回默认单栏整页渲染
// ============================================================================

/** 设置页 pane 角色（挂在 nav 入口 metadata 上，由 [SettingsListDetailSceneStrategy] 读取） */
enum class SettingsPaneRole { List, Detail }

/**
 * pane 角色 metadata key：与 Material 的 ListDetailSceneStrategy 同思路——
 * NavEntry.key 在 navigation3 1.1.0 是私有的，metadata 才是场景策略的公开扩展点。
 */
private const val SettingsPaneRoleKey = "com.example.periodvibe.navigation.SettingsPaneRole"

/** 设置列表栏入口 metadata（设置根页 Screen.Settings） */
fun settingsListPaneMetadata(): Map<String, Any> =
    mapOf(SettingsPaneRoleKey to SettingsPaneRole.List)

/** 设置详情栏入口 metadata（4 个设置子页：周期参数 / 提醒 / 隐私 / 数据管理） */
fun settingsDetailPaneMetadata(): Map<String, Any> =
    mapOf(SettingsPaneRoleKey to SettingsPaneRole.Detail)

private fun NavEntry<*>.settingsPaneRole(): SettingsPaneRole? =
    metadata[SettingsPaneRoleKey] as? SettingsPaneRole

/**
 * 设置页两栏场景：列表栏固定 [listPaneWidth]，详情栏吃剩余宽度；
 * 无详情入口时详情栏显示 [detailPlaceholder]（宽屏空态，设计稿同款）。
 */
class SettingsListDetailSceneStrategy<T : Any>(
    private val enabled: Boolean,
    private val listPaneWidth: Dp = 360.dp,
    private val detailPlaceholder: @Composable () -> Unit = {},
) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!enabled || entries.isEmpty()) return null

        // 场景 key 恒定：在同一组 list/detail 内 push/pop（换详情、返回列表）不触发场景级转场，
        // 只有"进入/离开本组"（如首页 → 设置）才产生场景切换
        val sceneKey = "periodvibe.settings.listDetail"
        val previousEntries = entries.dropLast(1)

        return when (entries.last().settingsPaneRole()) {
            // 栈顶就是列表栏：分栏 + 详情占位（宽屏一进来即为双栏，避免 push 详情时整块重排）
            SettingsPaneRole.List -> SettingsListDetailScene(
                key = sceneKey,
                listEntry = entries.last(),
                detailEntry = null,
                listPaneWidth = listPaneWidth,
                detailPlaceholder = detailPlaceholder,
                previousEntries = previousEntries,
            )

            // 栈顶是详情：自栈顶向下跳过连续详情，落点必须是列表栏，否则不属于本组
            SettingsPaneRole.Detail -> {
                var index = entries.lastIndex
                while (index >= 0 && entries[index].settingsPaneRole() == SettingsPaneRole.Detail) {
                    index--
                }
                val listEntry = entries.getOrNull(index)
                if (listEntry?.settingsPaneRole() != SettingsPaneRole.List) return null
                SettingsListDetailScene(
                    key = sceneKey,
                    listEntry = listEntry,
                    detailEntry = entries.last(),
                    listPaneWidth = listPaneWidth,
                    detailPlaceholder = detailPlaceholder,
                    previousEntries = previousEntries,
                )
            }

            // 非本组页面（历史 / 统计 / 开发者选项 …）：交回默认单栏
            null -> null
        }
    }
}

private class SettingsListDetailScene<T : Any>(
    override val key: Any,
    val listEntry: NavEntry<T>,
    val detailEntry: NavEntry<T>?,
    private val listPaneWidth: Dp,
    private val detailPlaceholder: @Composable () -> Unit,
    override val previousEntries: List<NavEntry<T>>,
) : Scene<T> {

    /** 场景渲染的入口：列表栏 + 当前详情（中间的旧详情由返回栈保留，但不参与渲染） */
    override val entries: List<NavEntry<T>> = listOfNotNull(listEntry, detailEntry)

    override val content: @Composable () -> Unit = {
        // 场景层必须自己画主题 surface：两个 pane 的内容各自有 Scaffold 会画底，
        // 但"详情为空态"的那一栏只有占位组件——不铺底就会露出 windowBackground
        // （浅色 #F2F1F6 / 深色 #000000），与 surface（#F4ECEC / #181212）形成接缝
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier
                    .width(listPaneWidth)
                    .fillMaxHeight()
            ) {
                listEntry.Content()
            }
            // 详情栏：两侧各自 20dp 页边距即栏间留白（无分隔线，与预览稿同一语言）
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val detail = detailEntry
                if (detail != null) detail.Content() else detailPlaceholder()
            }
        }
    }

    // 相等性只比结构性字段：占位 lambda 每次调用都是新实例，参与比较会让场景无谓地"变化"
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false
        other as SettingsListDetailScene<*>
        return key == other.key &&
            listEntry == other.listEntry &&
            detailEntry == other.detailEntry &&
            listPaneWidth == other.listPaneWidth &&
            previousEntries == other.previousEntries
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + listEntry.hashCode()
        result = 31 * result + (detailEntry?.hashCode() ?: 0)
        result = 31 * result + listPaneWidth.hashCode()
        result = 31 * result + previousEntries.hashCode()
        return result
    }
}
