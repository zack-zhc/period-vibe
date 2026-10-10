package com.example.periodvibe.ui.components

import android.view.RoundedCorner
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ============================================================================
// 物理屏幕圆角（设备真实数值）
//
// 官方 API 从 API 31 起（本工程 minSdk 31，无需版本判断，也无需反射/私有属性）：
//   WindowInsets.getRoundedCorner(position) → RoundedCorner{ radius(px), center }
// Display.getRoundedCorner() 同样是 31+，但 33 起废弃、官方指向 WindowInsets 这条。
//
// 使用注意：
// - 单位是 **px**，要自己换算；数值由 OEM 上报，丢帧/缺失（return null 或 radius=0）
//   在不少机型上存在 → 调用方必须有兜底，本文件统一返回可空的 Dp。
// - 与 DisplayCutout（挖孔/刘海）无关，它是"物理屏幕的圆角"。
// - rootWindowInsets 在首帧（视图尚未挂载）读不到，故 attach 时补读一次。
// ============================================================================

/**
 * 设备物理屏幕的圆角半径；设备未上报时返回 null。
 * 取左下角（贴底卡片与之同心的是底部两角）。
 */
@Composable
fun rememberDeviceCornerRadius(): Dp? {
    val view = LocalView.current
    val density = LocalDensity.current

    fun read(): Int? =
        view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius

    var radiusPx by remember { mutableStateOf(read()) }
    DisposableEffect(view) {
        radiusPx = read() ?: radiusPx
        val listener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                read()?.let { radiusPx = it }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        }
        view.addOnAttachStateChangeListener(listener)
        onDispose { view.removeOnAttachStateChangeListener(listener) }
    }

    return remember(radiusPx, density) {
        radiusPx?.takeIf { it > 0 }?.let { with(density) { it.toDp() } }
    }
}

/**
 * 贴屏边浮起卡片的圆角（默认取**设备圆角本身**）。
 *
 * 两种口径都有人用，差别很直观：
 * - 同径（本函数默认）：卡片圆角 = 设备圆角，两条弧平行、留出卡片边距——读数上
 *   "和设备的圆角一致"，也是 iOS inset 卡片实际给人的观感；设备未上报时回落到 [fallback]。
 * - 同心（[concentric] = true）：内圆角 = 设备圆角 − 卡片边距，两弧共圆心——几何上最"贴"，
 *   但卡角会比设备圆角**小一档**（差值正好是边距），容易被读成"没对上"。
 *
 * @param inset 卡片到屏幕边缘的间距（同心档用它；同径档不参与）
 * @param fallback 设备未上报圆角时的设计值
 * @param minRadius 同心档的下限
 * @param concentric 是否用同心档（见上）
 */
@Composable
fun floatingCardCornerRadius(
    inset: Dp = 12.dp,
    fallback: Dp = 28.dp,
    minRadius: Dp = 28.dp,
    concentric: Boolean = false
): Dp {
    val device = rememberDeviceCornerRadius()
    return when {
        device == null -> fallback
        concentric -> (device - inset).coerceAtLeast(minRadius)
        else -> device
    }
}
