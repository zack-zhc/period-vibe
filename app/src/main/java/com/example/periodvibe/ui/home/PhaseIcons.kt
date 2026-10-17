package com.example.periodvibe.ui.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// 简单封装 - 使用Material Icons Rounded版本
object PhaseIcons {
    val Menstruation: ImageVector = Icons.Rounded.Bloodtype
    val Follicular: ImageVector = Icons.Rounded.Eco
    val Ovulation: ImageVector = Icons.Rounded.Favorite
    val Fertile: ImageVector = Icons.Rounded.LocalFlorist
    val Luteal: ImageVector = Icons.Rounded.Nightlight
    val Safe: ImageVector = Icons.Rounded.Shield

    /**
     * "当前阶段"行的图标：**一圈干净的圆环**，与首页顶上的周期圆环同一语汇。
     *
     * 不用 Material 的 `DonutLarge`：那支自带一个缺口（进度甜甜圈的造型），
     * 压到列表瓦片的 17dp 上会读成一个"C"，不像"环"。
     * 这里用内外两个圆（EvenOdd 挖空）自绘，环宽 3.6/24 —— 与周期圆环的粗细比例同档。
     *
     * 此前这一行用各相位自己的字形（经期档是"水滴 + 加号"），与上一行"下次经期"的水滴
     * 挨着看会读成同一个东西；换成环之后，"第几天 / 走到哪了"读得更直接。
     */
    val CurrentPhase: ImageVector = ImageVector.Builder(
        name = "CurrentPhaseRing",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.Black),
            // 外圆 + 内圆落在同一路径里、用奇偶填充挖空 = 环
            pathFillType = PathFillType.EvenOdd
        ) {
            circle(cx = 12f, cy = 12f, r = 9f)
            circle(cx = 12f, cy = 12f, r = 5.4f)
        }
    }.build()
}

/** 用四段三次贝塞尔拼一个正圆（k = 0.5523 是标准近似系数） */
private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    val k = r * 0.5523f
    moveTo(cx, cy - r)
    curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
    curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
    curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
    curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
    close()
}
