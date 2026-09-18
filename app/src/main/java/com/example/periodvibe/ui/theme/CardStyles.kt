package com.example.periodvibe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * 全站卡片样式 token：
 * Hero 卡片（主状态卡/空态卡）与次要卡片（信息卡/预告卡）统一圆角，
 * 避免各页面自行定义导致视觉分叉。圆角与主题 large 形状 token 对齐。
 */
val HomeCardShape: Shape = Shapes.large

/**
 * Aura 卡片（Aura Flow 设计标准的签名容器）：更大的圆角（rounded-lg 级别），
 * 用于无数据态欢迎卡与功能预告卡，配合顶部线性渐变光晕与柔和阴影。
 */
val AuraCardShape: Shape = Shapes.extraLarge

/**
 * 首页 Hero 卡非对称大圆角（Material 3 Expressive 形状语言）：
 * 顶 44dp / 底 28dp，仅首页主状态卡使用，不影响其它 Aura 容器。
 */
val HomeHeroShape: Shape = RoundedCornerShape(
    topStart = 44.dp,
    topEnd = 44.dp,
    bottomStart = 28.dp,
    bottomEnd = 28.dp
)

/**
 * 空状态功能预告卡圆角（28dp）：小于 Hero 卡、大于列表项，形成卡片层级。
 */
val FeatureCardShape: Shape = RoundedCornerShape(28.dp)
