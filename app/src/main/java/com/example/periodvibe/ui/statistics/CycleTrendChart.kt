package com.example.periodvibe.ui.statistics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.ui.theme.CalendarLutealDark
import com.example.periodvibe.ui.theme.CalendarLutealLight
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import com.example.periodvibe.ui.theme.PhaseFollicularDark
import com.example.periodvibe.ui.theme.PhaseFollicularLight
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

// 布局尺寸（dp）
private val CHART_HEIGHT = 220.dp
private val MIN_POINT_SPACING = 28.dp
private val LABEL_AREA_TOP = 22.dp
private val LABEL_AREA_BOTTOM = 30.dp

// 绘制参数
private const val LINE_WIDTH = 2.5f
private const val POINT_RADIUS = 5f
private const val POINT_STROKE_WIDTH = 2f
private const val SELECTED_RADIUS = 7f
private const val DASH_INTERVALS = 12f

// Y 轴最小跨度与 X 轴标签上限，避免数据平坦时坐标挤压、点多时标签重叠
private const val MIN_Y_RANGE = 8f
private const val Y_AXIS_LABEL_COUNT = 4
private const val X_LABEL_MAX_COUNT = 6

/**
 * 周期长度趋势折线图（纯 Canvas 手绘，无第三方图表库）。
 *
 * - 折线品牌红，数据点按健康度着色（正常=红 / 偏短<21天=卵泡粉 / 偏长>35天=黄体蓝）
 * - 21-35 正常范围浅色背景带 + 全量均值虚线（不随显示范围变化）
 * - X 轴按周期序号等距；点多时内容加宽并支持横向滚动（外层量视口、内层定内容宽）
 * - 点击数据点选中，入场折线揭示动画
 */
@Composable
fun CycleTrendChart(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    chartContentDescription: String,
    modifier: Modifier = Modifier,
    initialSelectedIndex: Int? = null,
    onPointSelected: (Int) -> Unit = {}
) {
    if (points.isEmpty()) return

    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == Locale.CHINESE.language
    val dateLabelFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(if (isChinese) "M月d日" else "MMM d", locale)
    }
    val textMeasurer = rememberTextMeasurer()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val trackColor = MaterialTheme.colorScheme.surfaceContainer

    val normalColor = if (isDark) CalendarPeriodDark else CalendarPeriodLight
    val shortColor = if (isDark) PhaseFollicularDark else PhaseFollicularLight
    val longColor = if (isDark) CalendarLutealDark else CalendarLutealLight

    fun categoryColor(category: CycleLengthCategory): Color = when (category) {
        CycleLengthCategory.NORMAL -> normalColor
        CycleLengthCategory.SHORT -> shortColor
        CycleLengthCategory.LONG -> longColor
    }

    val axisLabelStyle = TextStyle(fontSize = 10.sp, color = labelColor)

    // 点击选中的数据点索引
    var selectedIndex by remember { mutableStateOf(initialSelectedIndex) }
    // 绘制阶段写入的数据点中心坐标，供点击命中检测复用（同一列表实例）
    val pointCenters = remember { mutableListOf<Offset>() }

    // 入场折线揭示动画：数据变化时重新播放
    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(1f, animationSpec = tween(durationMillis = 600))
    }

    // 外层量视口宽，内层按点数决定内容宽（不足视口则铺满）
    val density = LocalDensity.current
    var viewportWidthPx by remember { mutableStateOf(0) }
    val minSpacingPx = with(density) { MIN_POINT_SPACING.toPx() }
    val neededWidthPx =
        if (points.size <= 1) 0f else (points.size - 1) * minSpacingPx + viewportWidthPx / 2f
    val scrollable = viewportWidthPx > 0 && neededWidthPx > viewportWidthPx
    val contentWidthPx = if (scrollable) neededWidthPx else viewportWidthPx.toFloat()
    val contentWidthDp = with(density) { contentWidthPx.toDp() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { viewportWidthPx = it.width }
    ) {
        Canvas(
            modifier = Modifier
                .then(if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .width(contentWidthDp)
                .height(CHART_HEIGHT)
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        // 命中最近的数据点（半径放宽到点间距，便于点中）
                        var bestIndex = -1
                        var bestDistance = Float.MAX_VALUE
                        pointCenters.forEachIndexed { index, center ->
                            val distance = (tapOffset - center).getDistance()
                            if (distance < bestDistance) {
                                bestDistance = distance
                                bestIndex = index
                            }
                        }
                        if (bestIndex >= 0 && bestDistance <= minSpacingPx) {
                            selectedIndex = bestIndex
                            onPointSelected(bestIndex)
                        }
                    }
                }
                .semantics { contentDescription = chartContentDescription }
        ) {
            val topPad = LABEL_AREA_TOP.toPx()
            val bottomPad = LABEL_AREA_BOTTOM.toPx()
            val plotHeight = size.height - topPad - bottomPad
            if (plotHeight <= 0) return@Canvas

            // Y 轴范围：数据与正常范围带整体外扩 10%，保证背景带完整可见
            val dataMin = minOf(points.minOf { it.cycleLength }, NORMAL_RANGE_START).toFloat()
            val dataMax = maxOf(
                points.maxOf { it.cycleLength },
                NORMAL_RANGE_END,
                averageCycleLength.toInt()
            ).toFloat()
            val yRange = (dataMax - dataMin).coerceAtLeast(MIN_Y_RANGE)
            val yMin = dataMin - yRange * 0.1f
            val yMax = dataMin + yRange * 1.1f

            fun yFor(days: Float): Float =
                topPad + plotHeight * (1f - (days - yMin) / (yMax - yMin))

            fun xFor(index: Int): Float =
                if (points.size == 1) size.width / 2
                else size.width * index / (points.size - 1)

            // 1. 21-35 天正常范围浅色背景带
            val bandTop = yFor(NORMAL_RANGE_END.toFloat())
            val bandBottom = yFor(NORMAL_RANGE_START.toFloat())
            drawRect(
                color = normalColor.copy(alpha = if (isDark) 0.10f else 0.06f),
                topLeft = Offset(0f, bandTop),
                size = Size(size.width, (bandBottom - bandTop).coerceAtLeast(0f))
            )

            // 2. Y 轴横向网格线 + 刻度文字（右对齐，随内容滚动）
            val yStep = (yMax - yMin) / (Y_AXIS_LABEL_COUNT - 1)
            repeat(Y_AXIS_LABEL_COUNT) { i ->
                val value = (yMin + yStep * i).roundToInt()
                val y = yFor(value.toFloat())
                drawLine(
                    color = gridColor.copy(alpha = 0.4f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                val measured = textMeasurer.measure("$value", axisLabelStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        size.width - measured.size.width - 4f,
                        y - measured.size.height / 2f
                    )
                )
            }

            // 3. 平均值虚线
            val avgY = yFor(averageCycleLength.toFloat())
            drawLine(
                color = labelColor.copy(alpha = 0.7f),
                start = Offset(0f, avgY),
                end = Offset(size.width, avgY),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(DASH_INTERVALS, DASH_INTERVALS), 0f
                )
            )

            // 4. 数据点坐标
            pointCenters.clear()
            points.forEachIndexed { index, point ->
                pointCenters.add(Offset(xFor(index), yFor(point.cycleLength.toFloat())))
            }

            // 5. 折线（按揭示动画截断路径）
            val linePath = Path()
            pointCenters.forEachIndexed { index, center ->
                if (index == 0) linePath.moveTo(center.x, center.y) else linePath.lineTo(center.x, center.y)
            }
            val pathMeasure = PathMeasure().apply { setPath(linePath, false) }
            val revealedLength = pathMeasure.length * revealProgress.value
            val revealedPath = Path()
            pathMeasure.getSegment(0f, revealedLength, revealedPath, true)
            drawPath(
                path = revealedPath,
                color = normalColor,
                style = Stroke(width = LINE_WIDTH, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // 6. 数据点（按路径进度依次出现；选中点放大 + 光晕）
            val cumulativeLengths = FloatArray(points.size)
            for (i in 1 until points.size) {
                cumulativeLengths[i] =
                    cumulativeLengths[i - 1] + (pointCenters[i] - pointCenters[i - 1]).getDistance()
            }
            points.forEachIndexed { index, point ->
                if (cumulativeLengths[index] <= revealedLength + 1f) {
                    val center = pointCenters[index]
                    val isSelected = index == selectedIndex
                    val color = categoryColor(point.category)
                    if (isSelected) {
                        drawCircle(
                            color = color.copy(alpha = 0.25f),
                            radius = SELECTED_RADIUS + 6f,
                            center = center
                        )
                    }
                    drawCircle(
                        color = color,
                        radius = if (isSelected) SELECTED_RADIUS else POINT_RADIUS,
                        center = center
                    )
                    // 底色描边增强对比（浅色点在浅背景上尤其需要）
                    drawCircle(
                        color = trackColor,
                        radius = if (isSelected) SELECTED_RADIUS else POINT_RADIUS,
                        center = center,
                        style = Stroke(width = POINT_STROKE_WIDTH)
                    )
                }
            }

            // 7. X 轴日期标签（抽稀至 ≤6 个，首尾必有）
            val labelCount = minOf(X_LABEL_MAX_COUNT, points.size)
            val step = if (labelCount <= 1) points.size else (points.size - 1) / (labelCount - 1)
            var index = 0
            while (true) {
                val label = points[index].startDate.format(dateLabelFormatter)
                val measured = textMeasurer.measure(label, axisLabelStyle)
                // 首尾标签向内容区内收，避免半截
                val x = (pointCenters[index].x - measured.size.width / 2f)
                    .coerceIn(0f, (size.width - measured.size.width).coerceAtLeast(0f))
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(x, size.height - measured.size.height - 2f)
                )
                if (index >= points.size - 1) break
                index = (index + step).coerceAtMost(points.size - 1)
            }
        }
    }
}
