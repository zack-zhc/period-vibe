package com.example.periodvibe.ui.setup.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// ============================================================================
// 数值弹跳（design-preview/setup-apple-preview.html popper 同源）：
// 数值变化时以负初速把 scale 踢离 1 再弹簧回落，阻尼比 0.55 带一点过冲，
// 读感是"数字跳了一下"。弹簧从当前值与当前速度出发，连续跳变天然可打断。
// ============================================================================

/** @return scale 当前值 与 pop(力度) 触发函数 */
@Composable
fun rememberPopScale(): Pair<Float, (Float) -> Unit> {
    val scope = rememberCoroutineScope()
    val anim = remember { Animatable(1f) }
    val job = remember { mutableStateOf<Job?>(null) }
    val pop: (Float) -> Unit = { amount ->
        job.value?.cancel()
        job.value = scope.launch {
            anim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                initialVelocity = -amount
            )
        }
    }
    return anim.value to pop
}
