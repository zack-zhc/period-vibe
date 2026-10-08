package com.example.periodvibe.ui.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

// ============================================================================
// 按压状态观察（全站轻按反馈的唯一入口）
//
// collectIsPressedAsState 在轻按时会丢反馈：按下/抬起两次状态写落在同一合成帧内
// （模拟器鼠标点击尤甚），true→false 不会被任何一帧读到，缩放/高亮动画一帧都跑不到，
// 观感即"轻按无反应、长按才有"。这里直接观察交互流：松手后保持按压态一小段时间
// 再清除，保证反馈至少绘制一帧，再按各自动画正常回落。
// ============================================================================

/** 松手后按压态保持时长：够一帧绘制，又不至于拖慢连点 */
private const val PRESS_HOLD_MS = 120L

@Composable
fun rememberPressState(interactionSource: InteractionSource): Boolean {
    var pressed by remember { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> pressed = true
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    delay(PRESS_HOLD_MS)
                    pressed = false
                }
            }
        }
    }
    return pressed
}

/**
 * 轻按缩放（rememberPressState 的标准消费端）：按下趋向 [pressedScale]、
 * 松手回落 1f。全站 20+ 处 `animateFloatAsState(if (pressed) 0.xx else 1f)`
 * + graphicsLayer 缩放由此统一；与 tint/alpha 联动的复合反馈仍直接组合
 * [rememberPressState]。动画曲线默认 tween(100)（多数站点的现值），
 * 原用弹簧的站点显式传 animationSpec 保持手感。
 */
@Composable
fun rememberPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float,
    enabled: Boolean = true,
    animationSpec: FiniteAnimationSpec<Float> = tween(100)
): Float {
    val pressed = rememberPressState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = animationSpec,
        label = "pressScale"
    )
    return scale
}

/**
 * 关掉 Material 涟漪的子树包装：M3 的 Button / Surface(onClick) 没有 indication 参数，
 * 官方开关是把 [LocalRippleConfiguration] 置 null（涟漪节点不再挂载）。按下反馈交给
 * 缩放/底色，与全站 `indication = null` 的约定一致——两者叠加会同时"缩放 + 涟漪扩散"，
 * 是两套物理语汇。
 */
@Composable
fun IosNoRipple(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalRippleConfiguration provides null, content = content)
}
