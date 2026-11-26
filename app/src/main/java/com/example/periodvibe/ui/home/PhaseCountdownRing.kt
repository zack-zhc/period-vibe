package com.example.periodvibe.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ============================================================================
// 阶段倒计时环（首页 Hero）
// ----------------------------------------------------------------------------
// 一个环只回答一件事：**当前阶段还剩几天**。
//   · 底轨 = 本阶段总天数（自绘：官方组件的轨道几何与进度弧不完全一致）
//   · 实弧 = 官方 CircularProgressIndicator（读屏自带进度语义、描边/圆头走 M3 规范）
//   · 圆珠 = 今天的位置（自绘：容器色卡口 + 实色珠 + 柔和光晕）
//
// 几何：官方组件的描边**外缘贴着布局框**，所以轨道/圆珠的中心线半径 = d/2 − stroke/2。
// 缺口：M3E 的 determinate 环默认在"当前进度"与"轨道"之间留一道缺口，倒计时环要连续，
// 这里用 gapSize = 0.dp 关掉，改用自己的圆珠做终点。
// 语义：外层 clearAndSetSemantics 合并成一个节点（一句话描述），避免环心文字被重复朗读。
// ============================================================================

private const val DEG_TO_RAD = PI.toFloat() / 180f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PhaseCountdownRing(
    progress: Float,
    accent: Color,
    containerColor: Color,
    diameter: Dp,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val p = progress.coerceIn(0f, 1f)
    val stroke = diameter * 0.058f
    val semanticsModifier = if (contentDescription != null) {
        Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(diameter)
            .then(semanticsModifier),
        contentAlignment = Alignment.Center
    ) {
        // 环内极淡光晕：官方组件不支持渐变，这层垫在它下面
        Canvas(Modifier.fillMaxSize()) {
            val d = size.width
            val s = stroke.toPx()
            val radius = d / 2f - s * 1.6f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(d / 2f, d / 2f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(d / 2f, d / 2f)
            )
        }

        // 底轨：本阶段总长
        Canvas(Modifier.fillMaxSize()) {
            val d = size.width
            val s = stroke.toPx()
            drawCircle(
                color = accent.copy(alpha = 0.16f),
                radius = d / 2f - s * 0.5f,
                center = Offset(d / 2f, d / 2f),
                style = Stroke(width = s)
            )
        }

        // 进度弧：官方组件，单色 + 圆头 + 连续
        CircularProgressIndicator(
            progress = { p },
            modifier = Modifier.fillMaxSize(),
            color = accent,
            strokeWidth = stroke,
            trackColor = Color.Transparent,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp
        )

        // 终点圆珠
        Canvas(Modifier.fillMaxSize()) {
            val d = size.width
            val s = stroke.toPx()
            val radius = d / 2f - s * 0.5f
            val angleRad = (-90f + 360f * p) * DEG_TO_RAD
            val center = Offset(
                d / 2f + radius * cos(angleRad),
                d / 2f + radius * sin(angleRad)
            )
            drawCircle(color = accent.copy(alpha = 0.14f), radius = s * 1.30f, center = center)
            drawCircle(color = containerColor, radius = s * 0.78f, center = center)
            drawCircle(color = accent, radius = s * 0.55f, center = center)
        }
    }
}
