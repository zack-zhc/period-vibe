package com.example.periodvibe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// ============================================================================
// Aura Flow 设计标准形状
// 严格有机、"胶囊形"。无锐角。矩形容器最小 rounded-xl (24dp)，交互元素全胶囊。
// 圆角值以 dp 常量暴露，需要"单边圆角"的容器（底部抽屉只圆上方两角）直接复用，
// 避免在组件里复制一份 32dp 的字面量而与主题脱节。
// ============================================================================
val ExtraLargeShapeRadius = 32.dp

// M3 底部抽屉规制（m3.material.io/components/bottom-sheets/specs）：只圆上方两角，半径 28dp。
// 抽屉始终贴住屏幕下缘，下方两角因此保持 0；与主题 extraLarge（32dp，对话/卡片用）分开取值。
val BottomSheetShapeRadius = 28.dp

val BottomSheetTopShape = RoundedCornerShape(
    topStart = BottomSheetShapeRadius,
    topEnd = BottomSheetShapeRadius
)

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),      // rounded-xl：卡片与主容器最小圆角
    extraLarge = RoundedCornerShape(ExtraLargeShapeRadius)  // rounded-lg
)

// 全圆角胶囊（rounded-full）：按钮、chips、标签、输入框。
//
// 底栏**选中透镜**也用它与外圈胶囊同形（内嵌胶囊）：实机那枚选中格量出来就是
// "顶/底边与外圈平行 + 两端半圆（半径 = 半高）"的胶囊 —— 逐列拟合残差 ≤2px。
// 曾经试过椭圆 / 超椭圆（Lamé n=2.5）想让"上下不是平的"，但实机对照下来那样会把
// 端部收细、读成另一枚形体；真正让透镜"显平"的原因是单元格被拉宽（见
// PeriodBottomNavigation 的 BottomCapsuleMaxWidth），不是胶囊形状本身。
val PillShape: RoundedCornerShape = RoundedCornerShape(50)
