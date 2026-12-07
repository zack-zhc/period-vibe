package com.example.periodvibe.ui.components

import androidx.navigationevent.NavigationEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 预测性返回卡片状态机单测。
 *
 * 重点锁两条回归：
 * 1. 拖动 / 悬停期间（未提交）卡片绝不淡出——曾经把淡出绑在手势进度上，拖深了就自己淡掉；
 * 2. 卡片落点按手势起始边缘决定：左边缘贴右收拢、右边缘屏幕居中。
 */
class PredictiveBackCardStateTest {

    @Test
    fun `初始状态是未激活、未提交、左边缘落点`() {
        val state = PredictiveBackCardState()

        assertFalse(state.active)
        assertFalse(state.committed)
        assertEquals(NavigationEvent.EDGE_LEFT, state.swipeEdge)
        assertEquals(PredictiveBackCardAnchor.End, state.anchor)
        assertFalse(state.isDismissActive(isExitingContent = true))
    }

    @Test
    fun `手势开始记录起始边缘并清掉上一次提交标记`() {
        val previous = PredictiveBackCardState(
            active = true,
            committed = true,
            swipeEdge = NavigationEvent.EDGE_LEFT
        )

        val started = previous.onGestureStarted(NavigationEvent.EDGE_RIGHT)

        assertTrue(started.active)
        assertFalse("新手势开始时不能沿用上一次的提交状态", started.committed)
        assertEquals(NavigationEvent.EDGE_RIGHT, started.swipeEdge)
        assertEquals(PredictiveBackCardAnchor.Center, started.anchor)
    }

    @Test
    fun `拖动期间即使内容正在退出也不淡出`() {
        // 拖动阶段没有“进度”输入：只要还没松手提交，退出方就必须保持完全不透明。
        val dragging = PredictiveBackCardState()
            .onGestureStarted(NavigationEvent.EDGE_LEFT)

        assertFalse(dragging.committed)
        assertFalse(dragging.isDismissActive(isExitingContent = true))
        assertFalse(dragging.isDismissActive(isExitingContent = false))
    }

    @Test
    fun `提交后才开始淡出且只对退出方生效`() {
        val committed = PredictiveBackCardState()
            .onGestureStarted(NavigationEvent.EDGE_RIGHT)
            .onGestureCommitted()

        assertTrue(committed.active)
        assertTrue(committed.committed)
        assertTrue(committed.isDismissActive(isExitingContent = true))
        assertFalse("进入方（上一页）不能跟着变淡", committed.isDismissActive(isExitingContent = false))
    }

    @Test
    fun `没有手势时提交不会激活卡片`() {
        val state = PredictiveBackCardState()

        val committed = state.onGestureCommitted()

        assertSame(state, committed)
        assertFalse(committed.committed)
        assertFalse(committed.isDismissActive(isExitingContent = true))
    }

    @Test
    fun `重复提交保持幂等`() {
        val once = PredictiveBackCardState()
            .onGestureStarted(NavigationEvent.EDGE_LEFT)
            .onGestureCommitted()

        assertEquals(once, once.onGestureCommitted())
    }

    @Test
    fun `普通返回复位卡片状态`() {
        val afterGesture = PredictiveBackCardState()
            .onGestureStarted(NavigationEvent.EDGE_LEFT)
            .onGestureCommitted()

        val afterRegularBack = afterGesture.onRegularBack()

        assertFalse(afterRegularBack.active)
        assertFalse(afterRegularBack.committed)
        assertFalse(afterRegularBack.isDismissActive(isExitingContent = true))
    }

    @Test
    fun `重置回到初始状态`() {
        val dirty = PredictiveBackCardState(
            active = true,
            committed = true,
            swipeEdge = NavigationEvent.EDGE_RIGHT
        )

        assertEquals(PredictiveBackCardState(), dirty.onReset())
    }

    @Test
    fun `落点跟随手势起始边缘`() {
        assertEquals(
            PredictiveBackCardAnchor.End,
            PredictiveBackCardState().onGestureStarted(NavigationEvent.EDGE_LEFT).anchor
        )
        assertEquals(
            PredictiveBackCardAnchor.End,
            PredictiveBackCardState().onGestureStarted(NavigationEvent.EDGE_NONE).anchor
        )
        assertEquals(
            PredictiveBackCardAnchor.Center,
            PredictiveBackCardState().onGestureStarted(NavigationEvent.EDGE_RIGHT).anchor
        )
    }

    @Test
    fun `上一次提交状态不会泄漏到下一次手势`() {
        val committedLeft = PredictiveBackCardState()
            .onGestureStarted(NavigationEvent.EDGE_LEFT)
            .onGestureCommitted()
        assertTrue(committedLeft.isDismissActive(isExitingContent = true))

        val nextGesture = committedLeft.onGestureStarted(NavigationEvent.EDGE_RIGHT)

        assertFalse(nextGesture.committed)
        assertFalse(nextGesture.isDismissActive(isExitingContent = true))
        assertEquals(PredictiveBackCardAnchor.Center, nextGesture.anchor)
    }
}
