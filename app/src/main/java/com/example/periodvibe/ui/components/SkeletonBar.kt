package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ============================================================================
// 内容预览骨架的占位条：历史页 / 设置页 list-detail 详情栏空态共用。
//
// 空态要回答"点选后右侧会长出什么"，所以用真页面的骨架而不是插画；
// 骨架只做视觉预览（调用方整体 clearAndSetSemantics），不承载数据与读屏语义。
// ============================================================================

@Composable
internal fun SkeletonBar(
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    shape: Shape = CircleShape
) {
    Box(
        modifier = modifier
            .height(height)
            .background(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = shape)
    )
}
