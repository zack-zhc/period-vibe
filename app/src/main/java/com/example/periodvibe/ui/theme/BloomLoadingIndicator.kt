package com.example.periodvibe.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 绽放（Bloom）加载指示器。
 *
 * 还原设计师的 SVG 动画：三片半透明花瓣围绕中心旋转/缩放，中心圆点脉动。
 * 花瓣按 3s 周期旋转 0→180° 并缩放 0.8→1.1，各自带相位偏移与不同透明度；
 * 中心核按 1.5s 周期缩放 1→1.2、透明度 0.8→1。
 * 颜色使用品牌主容器色（浅色下为 #AE2F34，与设计稿一致；深色下自动适配）。
 */
@Composable
fun BloomLoadingIndicator(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bloom_loading")
    val petalProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bloom_petal_progress"
    )
    val coreProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bloom_core_progress"
    )

    val color = MaterialTheme.colorScheme.primaryContainer

    // 内部兜底 96dp：调用方传 size 时其链在前的 size 先生效（组件 API 指南：默认值不吞调用方 modifier）
    Canvas(modifier = modifier.size(96.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val unit = size.minDimension
        val petalRadius = unit * 0.15f
        val coreRadius = unit * 0.10f

        // (偏移比例, 透明度, 相位偏移) —— 对应设计稿三片花瓣
        val petals = listOf(
            Triple(Offset(0f, -0.10f), 0.6f, 0f),
            Triple(Offset(0.10f, 0.05f), 0.4f, 0.1667f),
            Triple(Offset(-0.10f, 0.05f), 0.2f, 0.3333f)
        )

        petals.forEach { (offset, alpha, phase) ->
            val u = (petalProgress + phase) % 1f
            val scale = 0.8f + 0.3f * sin(PI * u).toFloat()
            val angleRad = (PI * (1f - cos(2f * PI * u)) / 2f).toFloat()
            val px = offset.x * unit
            val py = offset.y * unit
            val cosA = cos(angleRad)
            val sinA = sin(angleRad)
            val rx = px * cosA - py * sinA
            val ry = px * sinA + py * cosA
            drawCircle(
                color = color,
                radius = petalRadius * scale,
                center = Offset(cx + rx, cy + ry),
                alpha = alpha
            )
        }

        val uc = coreProgress
        val coreScale = 1f + 0.2f * sin(PI * uc).toFloat()
        val coreAlpha = 0.8f + 0.2f * sin(PI * uc).toFloat()
        drawCircle(
            color = color,
            radius = coreRadius * coreScale,
            center = Offset(cx, cy),
            alpha = coreAlpha
        )
    }
}
