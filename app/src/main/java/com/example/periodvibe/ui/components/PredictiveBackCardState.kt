package com.example.periodvibe.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.navigationevent.NavigationEvent

internal enum class PredictiveBackCardAnchor {
    End,

    Center;

    companion object {
        fun forSwipeEdge(swipeEdge: Int): PredictiveBackCardAnchor =
            if (swipeEdge == NavigationEvent.EDGE_RIGHT) Center else End
    }
}

@Immutable
internal data class PredictiveBackCardState(
    val active: Boolean = false,
    val committed: Boolean = false,
    val swipeEdge: Int = NavigationEvent.EDGE_LEFT,
) {
    val anchor: PredictiveBackCardAnchor
        get() = PredictiveBackCardAnchor.forSwipeEdge(swipeEdge)

    fun isDismissActive(isExitingContent: Boolean): Boolean =
        active && committed && isExitingContent

    fun onGestureStarted(swipeEdge: Int): PredictiveBackCardState =
        copy(active = true, committed = false, swipeEdge = swipeEdge)

    fun onGestureCommitted(): PredictiveBackCardState =
        if (active) copy(committed = true) else this

    fun onRegularBack(): PredictiveBackCardState =
        copy(active = false, committed = false)

    fun onReset(): PredictiveBackCardState = PredictiveBackCardState()
}

internal val LocalPredictiveBackCardState = compositionLocalOf { PredictiveBackCardState() }
