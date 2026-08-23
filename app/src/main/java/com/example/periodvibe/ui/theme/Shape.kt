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

// 全圆角胶囊（rounded-full）：按钮、chips、标签、输入框
val PillShape: Shape = RoundedCornerShape(50)

// 设置模块容器卡片的大圆角（对应 DESIGN.md rounded-xl = 3rem ≈ 48dp）
// 单独定义，不并入 Shapes，以免影响全应用其它使用 extraLarge 的组件
val SettingsCardShape: Shape = RoundedCornerShape(48.dp)
