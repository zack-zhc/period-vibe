package com.example.periodvibe.ui.components

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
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
