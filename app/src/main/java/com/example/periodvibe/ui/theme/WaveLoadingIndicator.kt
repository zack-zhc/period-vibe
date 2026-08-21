package com.example.periodvibe.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * 波纹进度加载指示器。
 *
 * 基于 Material 3 Expressive [LoadingIndicator]，传入在圆形与胶囊形之间
 * 循环变形的 [androidx.graphics.shapes.RoundedPolygon] 列表，使指示器
 * 在加载时呈现"呼吸/波纹"般的伸缩动效，比默认的静态多边形更有进度感。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WaveLoadingIndicator(modifier: Modifier = Modifier) {
    val polygons = remember {
        listOf(
            MaterialShapes.Circle,
            MaterialShapes.Pill,
            MaterialShapes.Oval,
            MaterialShapes.Pill
        )
    }
    LoadingIndicator(
        modifier = modifier,
        polygons = polygons
    )
}
