package com.example.periodvibe.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// ============================================================================
// iOS 大标题滚动收缩（首页/历史/统计/设置/设置子页/开发者选项同源公式，§1/§7）：
// 随滚动视差上移（y×0.35 减去收尾 0.55）+ 等比缩小（64px 行程收 22%）+
// 淡出（20px 起步、52px 行程）收进磨砂顶栏；左锚定缩放（transformOrigin 0,0.5）。
// 此前 6 个页面各持一份雷同 graphicsLayer 公式，收敛到本修饰符。
// 底部过滚时页题需跟手上移：叠加 rubberBand.bottomOverPx 得等效滚动量
// （见 ApplePageBody 的用法）。
// ============================================================================

/**
 * 大标题收缩视差修饰符。
 *
 * @param scrollState 驱动收缩的滚动体；null = 宽屏左列静态常驻（不做视差，
 *   与 History/Statistics 宽屏分支的拆分约定一致）
 * @param rubberBand 同一滚动体的 iOS 橡皮筋：底部过滚量并入等效滚动量让页题
 *   跟手；无橡皮筋的页面可空
 */
fun Modifier.iosLargeTitleCollapse(
    scrollState: ScrollState?,
    rubberBand: IosRubberBandState? = null
): Modifier = this.graphicsLayer {
    if (scrollState == null) return@graphicsLayer
    applyLargeTitleCollapse(scrollState.value.toFloat() + (rubberBand?.bottomOverPx ?: 0f))
}

/**
 * 大标题收缩视差（滚动量直接提供）：LazyColumn 场景没有 ScrollState，滚动量经
 * onGloballyPositioned 反推（如历史页）；[verticalScrollPx] 应随重组刷新。
 */
fun Modifier.iosLargeTitleCollapse(
    verticalScrollPx: () -> Float
): Modifier = this.graphicsLayer {
    applyLargeTitleCollapse(verticalScrollPx())
}

// 收缩公式本体（两入口共用）
private fun androidx.compose.ui.graphics.GraphicsLayerScope.applyLargeTitleCollapse(y: Float) {
    val px64 = 64.dp.toPx()
    val px20 = 20.dp.toPx()
    val px52 = 52.dp.toPx()
    val t = (y / px64).coerceIn(0f, 1f)
    translationY = y * 0.35f - y * t * 0.55f
    scaleX = 1f - t * 0.22f
    scaleY = 1f - t * 0.22f
    alpha = 1f - ((y - px20) / px52).coerceIn(0f, 1f)
    transformOrigin = TransformOrigin(0f, 0.5f)
}
