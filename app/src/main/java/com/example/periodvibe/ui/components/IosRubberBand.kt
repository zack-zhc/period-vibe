package com.example.periodvibe.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

// ============================================================================
// iOS 橡皮筋过滚（design-preview 预览稿 rubberband()，§9 软边界）：
// 纵向滚动到顶/底继续拖拽时内容跟手拉出、渐进阻尼，松手弹簧回弹。
// 与磨砂顶栏正交：可单独用 [iosRubberBandSource]，也可经
// FrostedScrollScaffold 与 FrostedTopBar 组合接入。
// ============================================================================

/** Apple 橡皮筋公式（§9）：越拉越沉 */
private fun rubberband(over: Float, dim: Float, c: Float = 0.55f): Float =
    if (dim <= 0f) 0f else over * dim * c / (dim + c * abs(over))

/**
 * 橡皮筋状态：[over] > 0 顶部拉出、< 0 底部拉出（原始拖拽像素）；
 * [offsetPx] 为经橡皮筋映射后的显示位移，驱动内容 translationY。
 * 可滚动性以 lambda 注入，ScrollState / LazyListState 通用。
 */
class IosRubberBandState internal constructor(
    internal val canScrollBackward: () -> Boolean,
    internal val canScrollForward: () -> Boolean
) {
    internal var over by mutableFloatStateOf(0f)
        private set
    internal var viewportPx by mutableFloatStateOf(0f)

    internal fun addOver(delta: Float) {
        over += delta
    }

    val offsetPx: Float
        get() = rubberband(over, viewportPx)

    /** 底部过滚量（仅 over<0 部分）：内容被拉离顶边时，等效滚动量需计入它，
     *  磨砂材质与大标题收缩才能跟手（顶部过滚不计入，下拉时顶栏保持隐藏） */
    val bottomOverPx: Float
        get() = maxOf(0f, -over)

    /** 松手回弹：从当前过滚量出发，继承释放速度（§5 速度接管） */
    internal suspend fun rebound(releaseVelocityY: Float) {
        if (over == 0f) return
        val anim = Animatable(over)
        anim.animateTo(
            targetValue = 0f,
            animationSpec = spring(dampingRatio = 0.9f, stiffness = 300f),
            initialVelocity = releaseVelocityY
        ) { over = value }
        over = 0f
    }
}

@Composable
fun rememberIosRubberBand(scrollState: ScrollState): IosRubberBandState =
    remember(scrollState) {
        IosRubberBandState(
            canScrollBackward = { scrollState.canScrollBackward },
            canScrollForward = { scrollState.canScrollForward }
        )
    }

@Composable
fun rememberIosRubberBand(scrollState: LazyListState): IosRubberBandState =
    remember(scrollState) {
        IosRubberBandState(
            canScrollBackward = { scrollState.canScrollBackward },
            canScrollForward = { scrollState.canScrollForward }
        )
    }

private class RubberBandConnection(
    private val band: IosRubberBandState
) : NestedScrollConnection {

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.Drag) return Offset.Zero
        val dy = available.y
        return when {
            // 顶边界 + 向下拖：全部吃掉记为过滚
            dy > 0f && !band.canScrollBackward() && band.over >= 0f -> {
                band.addOver(dy)
                available
            }
            // 顶部过滚中向上拖：先收回过滚再交还滚动体
            dy < 0f && band.over > 0f -> {
                val take = maxOf(dy, -band.over)
                band.addOver(take)
                Offset(0f, take)
            }
            // 底边界 + 向上拖
            dy < 0f && !band.canScrollForward() && band.over <= 0f -> {
                band.addOver(dy)
                available
            }
            // 底部过滚中向下拖
            dy > 0f && band.over < 0f -> {
                val take = minOf(dy, -band.over)
                band.addOver(take)
                Offset(0f, take)
            }
            else -> Offset.Zero
        }
    }

    // 拖拽结束必经此处（无论有无轻扫速度）：过滚中则弹簧回弹并吃掉速度
    override suspend fun onPreFling(available: Velocity): Velocity {
        if (band.over != 0f) {
            band.rebound(available.y)
            return available
        }
        return Velocity.Zero
    }
}

/**
 * 橡皮筋过滚修饰符：量视口高、施加显示位移、接管边界拖拽。
 * 需置于滚动修饰符之外（链上更靠前）；与磨砂录制修饰符组合时放在其内侧。
 */
fun Modifier.iosRubberBandSource(band: IosRubberBandState): Modifier = this
    .onSizeChanged { band.viewportPx = it.height.toFloat() }
    .graphicsLayer { translationY = band.offsetPx }
    .nestedScroll(RubberBandConnection(band))
