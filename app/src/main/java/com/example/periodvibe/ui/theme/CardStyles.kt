package com.example.periodvibe.ui.theme

import androidx.compose.ui.graphics.Shape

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
