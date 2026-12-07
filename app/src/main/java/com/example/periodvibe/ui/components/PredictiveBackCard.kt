package com.example.periodvibe.ui.components

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEvent
import androidx.navigation3.ui.LocalNavAnimatedContentScope

// ============================================================================
// 返回方向的「系统预测性返回卡片」
// ----------------------------------------------------------------------------
// 外观按模拟器里系统设置 App 的预测性返回逐帧测量：手势拖动时当前页缩成一张
// 圆角卡片——左边缘滑动时贴右收拢（右边缘离屏约 8dp），右边缘滑动时在屏幕中央
// 缩放（与系统 cross-activity 默认动画的 "rhs 居中 / lhs 靠右" 一致）；
// 垂直居中，背后上一页压暗约 17%；圆角约 34dp、带投影、页面本身始终不透明；
// 拖动期间卡片不变淡、不变透明，只有松手提交后才快速淡出、背后页面恢复亮度
// （类似系统的 cross-fade）。
//
// 用 Nav3 提供给 NavEntry content 的 AnimatedContentScope 拿转场进度自己驱动：
// 缩放/圆角/投影/遮罩/位移都走 graphicsLayer（draw 阶段），预测性返回手势拖动
// 时由 Nav3 seek 这组动画，卡片跟随手指连续变化。
// ============================================================================

private const val CardDurationMillis = 360
private const val CardDismissDurationMillis = 160
private const val CardScaleDelta = 0.15f
private const val CardScrimAlpha = 0.17f
private const val CardChromeFraction = 0.06f
private const val CardScrimFadeFraction = 0.35f

private val CardEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private val CardCornerRadius = 34.dp
private val CardShadowElevation = 20.dp
private val CardEdgeInset = 8.dp

/**
 * 当前这次页面退出是否是一次「预测性返回手势」。
 *
 * push 与 pop 都会让旧页面进入 [EnterExitState.PostExit]，仅凭该状态无法区分方向，
 * 也无法区分「手势返回」和「返回按钮 / 系统返回键」——因此由导航层在手势开始
 * （NavigationEventDispatcher 进入 InProgress）时置 true，普通返回与前进 / 切 tab /
 * 重置时置 false。非手势返回不绘制卡片外观，走页面原本的返回转场。
 */
internal val LocalCardPopInProgress = compositionLocalOf { false }

/**
 * 当前这次预测性返回手势的起始边缘（[NavigationEvent.EDGE_LEFT] / [NavigationEvent.EDGE_RIGHT]）。
 *
 * 与系统跨 Activity 默认动画（AOSP DefaultCrossActivityBackAnimation）一致：
 * - 左边缘（以及无边缘信息）：卡片居中缩放后贴向右侧收拢；
 * - 右边缘：卡片在屏幕中央缩放，不做水平贴边。
 * 与 [LocalCardPopInProgress] 同一生命周期：手势开始时记录，提交后保持到收合动画走完。
 */
internal val LocalCardSwipeEdge = compositionLocalOf { NavigationEvent.EDGE_LEFT }

/**
 * 当前这次预测性返回手势是否已经「提交」（松手并确认返回）。
 *
 * 卡片只在手势提交后淡出：拖动、悬停期间始终完全不透明（系统行为）。
 * 与 [LocalCardPopInProgress] 同一生命周期：手势开始时置 false，提交时置 true。
 */
internal val LocalCardPopCommitted = compositionLocalOf { false }

/**
 * 把页面内容包成手势返回时的卡片：缩放 + 圆角 + 投影 + 背后压暗，提交时淡出。
 *
 * 只在页面作为「预测性返回手势」的退出方时生效（[EnterExitState.PostExit] 且
 * [LocalCardPopInProgress] 为 true）；普通返回、进入方向、前进 push、切 tab 和
 * 静止状态都不改变外观。
 */
@Composable
fun PredictiveBackCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = LocalNavAnimatedContentScope.current
    val cardPopInProgress = LocalCardPopInProgress.current
    val cardPopCommitted = LocalCardPopCommitted.current
    // 系统跨 Activity 默认动画：左边缘滑动时卡片贴右收拢，右边缘滑动时卡片居中缩放
    val anchoredToEnd = LocalCardSwipeEdge.current != NavigationEvent.EDGE_RIGHT
    // 只有「正在退出的那一页」才淡出：进入方（上一页）不能跟着变淡
    val isExitingContent = scope.transition.targetState == EnterExitState.PostExit

    val cardProgress by scope.transition.animateFloat(
        transitionSpec = { tween(CardDurationMillis, easing = CardEasing) },
        label = "predictiveBackCardProgress"
    ) { state -> if (cardPopInProgress && state == EnterExitState.PostExit) 1f else 0f }

    // 淡出不跟手势进度绑定：拖动/悬停期间保持完全不透明，只有松手提交后才开始淡出
    val cardDismiss = remember { Animatable(0f) }
    val dismissActive = cardPopInProgress && cardPopCommitted && isExitingContent
    LaunchedEffect(dismissActive) {
        if (dismissActive) {
            cardDismiss.animateTo(
                targetValue = 1f,
                animationSpec = tween(CardDismissDurationMillis, easing = CardEasing)
            )
        } else {
            cardDismiss.snapTo(0f)
        }
    }
    val dismiss = cardDismiss.value

    val density = LocalDensity.current
    val cornerRadiusPx = with(density) { CardCornerRadius.toPx() }
    val shadowElevationPx = with(density) { CardShadowElevation.toPx() }
    val edgeInsetPx = with(density) { CardEdgeInset.toPx() }
    val scrimColor = MaterialTheme.colorScheme.scrim

    // 卡片外观（圆角/投影/遮罩/贴边位移）在返回开始时迅速到位，之后只随缩放变化
    val chrome = (cardProgress / CardChromeFraction).coerceIn(0f, 1f)
    // 提交阶段遮罩先快速退去，让背后页面先恢复亮度，形成系统的 cross-fade 观感
    val scrimFade = (dismiss / CardScrimFadeFraction).coerceIn(0f, 1f)

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = CardScrimAlpha * chrome * (1f - scrimFade) }
                .background(scrimColor)
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = 1f - CardScaleDelta * cardProgress
                    scaleX = scale
                    scaleY = scale
                    // 左边缘滑动：以右边缘为缩放支点并整体朝内收一个边距，右边缘固定离屏幕 8dp；
                    // 右边缘滑动：以中心为支点缩放（系统 rhs 走屏幕中央，不贴边）
                    transformOrigin =
                        TransformOrigin(if (anchoredToEnd) 1f else 0.5f, 0.5f)
                    translationX = if (anchoredToEnd) -edgeInsetPx * chrome else 0f
                    shape = RoundedCornerShape(cornerRadiusPx * chrome)
                    clip = chrome > 0.001f
                    shadowElevation = shadowElevationPx * chrome
                    alpha = 1f - dismiss
                }
        ) {
            content()
        }
    }
}
