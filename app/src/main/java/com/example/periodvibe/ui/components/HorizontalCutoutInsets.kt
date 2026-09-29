package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.home.PeriodRailWidth

/**
 * 宽屏左侧 Rail 是否在场（NavHost 按 showRail 且顶级页面提供）。
 * 横向挖孔 inset 的归属依赖它：Rail 在场时挖孔区已被 Rail 覆盖，Start 侧不能整侧消费。
 */
val LocalRailVisible: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * 横向挖孔 inset 归属规则（见 FrostedScrollScaffold 文件头）：横向 inset 只能由内容/
 * 滚动体消费，装顶栏材质层的容器不能消费，否则顶栏被挖孔推内缩、与 Rail/屏边露出灰缝。
 * - 有 Rail（宽屏顶级页）：只消费 End 侧；Start 侧仅在挖孔深于 Rail 时让开多余部分
 *   （物理侧 cutout inset 减 Rail 宽后夹到 0，避免与 Rail 宽度双计）。
 * - 无 Rail（竖屏 / 子页面）：双侧消费，挖孔为永久遮挡。
 * 顶栏行位于屏顶，与垂直居中的挖孔不相交，通栏安全。
 */
@Composable
fun Modifier.horizontalCutoutInsets(railVisible: Boolean = LocalRailVisible.current): Modifier {
    if (!railVisible) {
        return this.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val cutout = WindowInsets.displayCutout
    // 物理侧读取：Start 侧 = LTR 左 / RTL 右
    val cutoutStartPx = if (layoutDirection == LayoutDirection.Ltr) {
        cutout.getLeft(density, layoutDirection)
    } else {
        cutout.getRight(density, layoutDirection)
    }
    val startOverhang = with(density) {
        (cutoutStartPx.toDp() - PeriodRailWidth).coerceAtLeast(0.dp)
    }
    return this
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
        .padding(start = startOverhang)
}
