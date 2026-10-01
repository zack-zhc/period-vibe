package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.home.PeriodRailWidth

/**
 * 宽屏左侧 Rail 是否在场（NavHost 按 showRail 与页面所在 chrome 提供；导航栏常驻后
 * 二级页面也可见）。横向挖孔 inset 的归属依赖它：Rail 在场时挖孔区已被 Rail 覆盖，
 * Start 侧不能整侧消费。
 */
val LocalRailVisible: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * 居中 form sheet（IosFormSheet）的居中区起点内缩：Rail 在场时抽屉卡片居中在
 * 内容区（Rail 之外）而非全窗中心（遮罩仍盖满全窗）。
 */
@Composable
fun railContentStartInset(): Dp = if (LocalRailVisible.current) PeriodRailWidth else 0.dp

/**
 * 限宽居中的底部抽屉（ModalBottomSheet + sheetMaxWidth）在宽屏的居中偏移：
 * 抽屉窗口盖满全窗，向内容区方向偏移 Rail 宽度的一半以居中在内容区。
 * 仅在 Rail 在场时生效；调用处仍需按机位度量（metrics.isWide）决定是否限宽，
 * 全宽抽屉不要套用本偏移。
 */
@Composable
fun Modifier.railSheetCenterOffset(): Modifier {
    if (!LocalRailVisible.current) return this
    val dx = if (LocalLayoutDirection.current == LayoutDirection.Ltr) {
        PeriodRailWidth / 2
    } else {
        -PeriodRailWidth / 2
    }
    return offset(x = dx)
}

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
