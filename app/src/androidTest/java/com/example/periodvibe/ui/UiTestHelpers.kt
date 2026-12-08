package com.example.periodvibe.ui

import android.app.Activity
import android.util.Log
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.components.supportsListDetailPanes
import com.example.periodvibe.ui.components.windowSizeClassFor

const val UI_TIMEOUT = 20_000L

private val HomeMarkers = listOf("首页", "开始记录", "记录今天", "编辑今日记录", "记录经期开始")

/**
 * 当前机位是否走 list/detail 分栏（与产品同一门限：[supportsListDetailPanes]）。
 *
 * 只适用于单栏的用例（例如"点顶栏返回钮"）在分栏机位会失败：列表栏/详情栏本来就不出
 * 返回钮。这类用例用 `assumeTrue(..., !isListDetailWindow(activity))` 跳过，而不是改断言。
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
fun isListDetailWindow(activity: Activity): Boolean {
    val config = activity.resources.configuration
    return supportsListDetailPanes(
        windowSizeClassFor(DpSize(config.screenWidthDp.dp, config.screenHeightDp.dp))
    )
}

fun ComposeTestRule.existsText(text: String): Boolean =
    onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

fun ComposeTestRule.existsTextContains(part: String): Boolean =
    onAllNodes(hasText(part, substring = true)).fetchSemanticsNodes().isNotEmpty()

fun ComposeTestRule.waitForText(text: String, timeout: Long = UI_TIMEOUT) {
    try {
        waitUntil(timeout) { existsText(text) }
    } catch (error: Throwable) {
        Log.e("UiTest", "等待「$text」超时，当前语义树：\n" + dumpRoots())
        throw error
    }
}

fun ComposeTestRule.clickText(text: String) {
    val clickable = onAllNodes(hasText(text) and hasClickAction())
    if (clickable.fetchSemanticsNodes().isEmpty()) {
        throw AssertionError("没有找到可点击节点：$text")
    }
    clickable.onFirst().performClick()
}

fun ComposeTestRule.existsContentDescription(description: String): Boolean =
    onAllNodes(hasContentDescription(description)).fetchSemanticsNodes().isNotEmpty()

fun ComposeTestRule.waitForContentDescription(description: String, timeout: Long = UI_TIMEOUT) {
    try {
        waitUntil(timeout) { existsContentDescription(description) }
    } catch (error: Throwable) {
        Log.e("UiTest", "等待「$description」超时，当前语义树：\n" + dumpRoots())
        throw error
    }
}

fun ComposeTestRule.clickContentDescription(description: String) {
    val clickable = onAllNodes(hasContentDescription(description) and hasClickAction())
    if (clickable.fetchSemanticsNodes().isEmpty()) {
        throw AssertionError("没有找到可点击节点（contentDescription）：$description")
    }
    clickable.onFirst().performClick()
}

fun ComposeTestRule.waitForAnyText(vararg texts: String, timeout: Long = UI_TIMEOUT) {
    waitUntil(timeout) { texts.any(::existsText) }
}

fun ComposeTestRule.clickTextContains(part: String) {
    val nodes = onAllNodes(hasText(part, substring = true) and hasClickAction())
    if (nodes.fetchSemanticsNodes().isEmpty()) {
        throw AssertionError("没有找到包含「$part」的可点击节点")
    }
    nodes.onFirst().performClick()
}

fun ComposeTestRule.waitForTextContains(part: String, timeout: Long = UI_TIMEOUT) {
    waitUntil(timeout) {
        onAllNodes(hasText(part, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }
}

fun ComposeTestRule.isOnHome(): Boolean = HomeMarkers.any(::existsText)

fun ComposeTestRule.passIntroIfNeeded() {
    waitUntil(UI_TIMEOUT) { existsText("跳过") || existsText("完成") || isOnHome() }
    if (existsText("跳过")) {
        clickText("跳过")
        waitUntil(UI_TIMEOUT) { existsText("完成") || isOnHome() }
    }
    if (existsText("完成")) {
        clickText("完成")
        waitUntil(UI_TIMEOUT) { isOnHome() }
    }
}

private fun ComposeTestRule.dumpRoots(): String = runCatching {
    val roots = onAllNodes(isRoot())
    val count = roots.fetchSemanticsNodes().size
    if (count == 0) {
        "<没有任何 Compose root>"
    } else {
        (0 until count).joinToString("\n") { index ->
            runCatching { "ROOT#$index\n" + roots[index].printToString() }
                .getOrElse { "ROOT#$index 打印失败: ${it.message}" }
        }
    }
}.getOrElse { "打印语义树失败: ${it.message}" }
