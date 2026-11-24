package com.example.periodvibe.ui.components

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect

// ============================================================================
// 系统「减弱动效」偏好
//
// 首页与相位环里有常驻的脉冲光晕（当日标记、空态光环）。这类无限循环动效必须能被
// 无障碍偏好关掉：前庭功能障碍、偏头痛、注意力障碍用户会明确受其影响，Android 上
// 对应的开关是「移除动画」（设置 → 无障碍）与开发者选项里的动画时长缩放。
//
// 判定来源（任一满足即视为需要减弱）：
// 1. `ValueAnimator.areAnimatorsEnabled()`（API 26+，系统已经结算了"移除动画"与缩放）；
// 2. `Settings.Global.ANIMATOR_DURATION_SCALE == 0`（API 24–25 的兜底，读取失败按不减弱处理）。
//
// 在组合期读一次，并在每次回到前台时重新读取：用户可能中途改了系统设置。
// 返回 true 时，调用方应改为**静态呈现**（光晕不脉冲），而不是把动画时长调快。
// ============================================================================

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    var reduced by remember(context) { mutableStateOf(context.readReducedMotion()) }
    // 每次回到前台重读：设置页改完「移除动画」返回时立即生效
    LifecycleStartEffect(context) {
        reduced = context.readReducedMotion()
        onStopOrDispose { }
    }
    return reduced
}

private fun Context.readReducedMotion(): Boolean {
    val animatorsEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ValueAnimator.areAnimatorsEnabled()
    } else {
        true
    }
    if (!animatorsEnabled) return true
    val scale = runCatching {
        Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)
    return scale == 0f
}
