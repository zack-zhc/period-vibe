package com.example.periodvibe.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.navigationevent.NavigationEvent

/**
 * 预测性返回卡片在屏幕上的横向落点。
 *
 * 与系统跨 Activity 默认动画（AOSP DefaultCrossActivityBackAnimation）一致：
 * 左边缘滑动贴右收拢，右边缘滑动在屏幕中央缩放。
 */
internal enum class PredictiveBackCardAnchor {
    /** 贴向屏幕右侧收拢（左边缘滑动、无边缘信息）。 */
    End,

    /** 在屏幕正中缩放（右边缘滑动）。 */
    Center;

    companion object {
        fun forSwipeEdge(swipeEdge: Int): PredictiveBackCardAnchor =
            if (swipeEdge == NavigationEvent.EDGE_RIGHT) Center else End
    }
}

/**
 * 预测性返回卡片的手势生命周期状态。
 *
 * 纯状态：只有「手势已提交」（[onGestureCommitted]）之后 [committed] 才为 true，
 * 卡片因此不会在拖动 / 悬停过程中淡出；[isDismissActive] 还要求当前内容是
 * 正在退出的那一页，避免进入方的卡片跟着变淡。
 */
@Immutable
internal data class PredictiveBackCardState(
    /** 是否处于预测性返回手势中（手势开始置 true，普通返回 / 前进 / 切 tab 置 false）。 */
    val active: Boolean = false,
    /** 手势是否已松手提交：卡片只从这一刻开始淡出。 */
    val committed: Boolean = false,
    /** 本次手势的起始边缘，决定卡片收拢落点。 */
    val swipeEdge: Int = NavigationEvent.EDGE_LEFT,
) {
    val anchor: PredictiveBackCardAnchor
        get() = PredictiveBackCardAnchor.forSwipeEdge(swipeEdge)

    /**
     * 卡片是否应该开始淡出：手势已提交、且当前内容是正在退出的那一页。
     * 拖动过程中 [committed] 恒为 false，因此无论拖到多深都不会淡出。
     */
    fun isDismissActive(isExitingContent: Boolean): Boolean =
        active && committed && isExitingContent

    /** 预测性返回手势开始：记录起始边缘，并清掉上一次提交留下的标记。 */
    fun onGestureStarted(swipeEdge: Int): PredictiveBackCardState =
        copy(active = true, committed = false, swipeEdge = swipeEdge)

    /** 手势提交（松手确认返回）。非手势状态下调用无效果，避免误触。 */
    fun onGestureCommitted(): PredictiveBackCardState =
        if (active) copy(committed = true) else this

    /** 普通返回（页面返回按钮 / 系统返回键）：不是预测性手势，不画卡片。 */
    fun onRegularBack(): PredictiveBackCardState =
        copy(active = false, committed = false)

    /** 前进、切 tab、重置、锁定 / 解锁恢复等整页替换动作：彻底复位。 */
    fun onReset(): PredictiveBackCardState = PredictiveBackCardState()
}

internal val LocalPredictiveBackCardState = compositionLocalOf { PredictiveBackCardState() }
