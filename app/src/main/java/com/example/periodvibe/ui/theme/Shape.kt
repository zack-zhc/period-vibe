package com.example.periodvibe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// ============================================================================
// Aura Flow 设计标准形状（DESIGN.md）
// 严格有机、"胶囊形"。无锐角。矩形容器最小 rounded-xl (24dp)，交互元素全胶囊。
// ============================================================================
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),      // rounded-xl：卡片与主容器最小圆角
    extraLarge = RoundedCornerShape(32.dp)  // rounded-lg
)

// 全圆角胶囊（rounded-full）：按钮、chips、标签、输入框。
//
// 底栏**选中透镜**也用它与外圈胶囊同形（内嵌胶囊）：实机那枚选中格量出来就是
// "顶/底边与外圈平行 + 两端半圆（半径 = 半高）"的胶囊 —— 逐列拟合残差 ≤2px。
// 曾经试过椭圆 / 超椭圆（Lamé n=2.5）想让"上下不是平的"，但实机对照下来那样会把
// 端部收细、读成另一枚形体；真正让透镜"显平"的原因是单元格被拉宽（见
// PeriodBottomNavigation 的 BottomCapsuleMaxWidth），不是胶囊形状本身。
val PillShape: RoundedCornerShape = RoundedCornerShape(50)

// 设置模块容器卡片的大圆角（对应 DESIGN.md rounded-xl = 3rem ≈ 48dp）
// 单独定义，不并入 Shapes，以免影响全应用其它使用 extraLarge 的组件
val SettingsCardShape: Shape = RoundedCornerShape(48.dp)
