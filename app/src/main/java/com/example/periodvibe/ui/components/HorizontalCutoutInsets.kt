package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 横向挖孔 inset 归属规则：横向 inset 只能由内容/
 * 滚动体消费，装顶栏材质层的容器不能消费，否则顶栏被挖孔推内缩、与屏边露出灰缝。
 *
 * 宽屏左侧有常驻导航轨时，Start 侧（挖孔 / 侧边系统栏）已经被轨道让开：页面内容从轨
 * 右侧开始，再让一次会与轨道重复内缩。此时只消费 End 侧，避免内容被推成窄条。
 * 手机档（无轨）双侧照旧。
 */
@Composable
fun Modifier.horizontalCutoutInsets(): Modifier {
    val sides = if (LocalNavRailVisible.current) {
        WindowInsetsSides.End
    } else {
        WindowInsetsSides.Horizontal
    }
    return windowInsetsPadding(WindowInsets.safeDrawing.only(sides))
}
