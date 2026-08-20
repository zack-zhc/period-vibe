package com.example.periodvibe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// Material 3 Expressive 形状 token
// 卡片与主表面统一 large（20dp），CTA 按钮/空状态大卡用 extraLarge（28dp）
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// 全圆角 pill：按钮、chips、胶囊标签（对应 --md-sys-shape-corner-full）
val PillShape: Shape = RoundedCornerShape(50)