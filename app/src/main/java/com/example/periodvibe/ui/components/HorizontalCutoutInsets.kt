package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 横向挖孔 inset 归属规则（见 FrostedScrollScaffold 文件头）：横向 inset 只能由内容/
 * 滚动体消费，装顶栏材质层的容器不能消费，否则顶栏被挖孔推内缩、与屏边露出灰缝。
 *
 * 双侧消费（挖孔为永久遮挡）：大屏的导航 chrome 已从左侧 Rail 换成**顶部悬浮胶囊**
 * （PeriodTopTabBar），屏幕横向再没有覆盖挖孔区的常驻栏，所以 Start 侧不再需要
 * "只让开深于 Rail 的部分" 那套补偿。
 * 顶栏行位于屏顶，与垂直居中的挖孔不相交，通栏安全。
 */
@Composable
fun Modifier.horizontalCutoutInsets(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
