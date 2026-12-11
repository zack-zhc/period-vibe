package com.example.periodvibe.ui.statistics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.utils.AppDateFormats
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================
// 分析页 · M3 Expressive 趋势折线图（StatisticsExpressiveScreen 专用）
//
// 画法与数据语义（数据来自 TrendData / CycleTrendPoint）：
// - 折线为圆滑曲线 + 主色渐变面积（无第三方图表库，纯 Canvas）；
// - 正常范围带保留（21–35 天），但压成一层很淡的主色底，让曲线成为主体；
// - 分类不再只靠颜色：正常 / 偏短 / 偏长同时用图例文字与点的描边环表达，
//   读屏可通过图表整体描述与上方的读数文字获得同一信息；
// - 交互保留"点按 + 横向拖动擦洗"，但去掉动量投射与橡皮筋——M3 的手势反馈
//   以直接、可预测为先，擦洗指示线跟手即可，不再自建一套物理。
// ============================================================================

// 画布内边距：右侧留给 Y 轴刻度，底部留给日期标签
private val ChartPadLeft = 8.dp
private val ChartPadRight = 46.dp
private val ChartPadTop = 16.dp
private val ChartPadBottom = 24.dp

// Y 轴刻度数（含首尾）与 X 轴日期标签上限（避免窄屏重叠）
private const val Y_TICK_COUNT = 4
private const val X_LABEL_MAX_COUNT = 5

// Y 轴最小跨度（天）：数据极平坦时也保留可读的纵向尺度
private const val MIN_Y_SPAN = 6f

/** 画布几何：数据点坐标 + 坐标轴换算，绘制与手势共用同一份 */
private class TrendChartGeometry(
    val width: Float,
    val height: Float,
    val centers: List<Offset>,
    val yMin: Float,
    val yMax: Float,
    val plotLeft: Float,
    val plotRight: Float,
    val plotTop: Float,
    val plotBottom: Float,
    val normalTop: Float,
    val normalBottom: Float,
    val averageY: Float
) {
    /** 离给定 x 最近的数据点下标（画布坐标，与绘制同源） */
    fun nearestIndex(x: Float): Int {
        var best = 0
        var bestDistance = Float.MAX_VALUE
        centers.forEachIndexed { index, center ->
            val distance = abs(center.x - x)
            if (distance < bestDistance) {
                bestDistance = distance
                best = index
            }
        }
        return best
    }
}

private fun buildGeometry(
    points: List<CycleTrendPoint>,
    averageCycleLength: Float,
    canvasSize: IntSize,
    density: Density
): TrendChartGeometry? {
    if (points.isEmpty() || canvasSize.width <= 0 || canvasSize.height <= 0) return null
    with(density) {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        val padL = ChartPadLeft.toPx()
        val padR = ChartPadRight.toPx()
        val padT = ChartPadTop.toPx()
        val padB = ChartPadBottom.toPx()
        val plotW = w - padL - padR
        val plotH = h - padT - padB
        if (plotW <= 0f || plotH <= 0f) return null

        // 纵轴范围把数据、正常范围与平均值一起包住：正常范围带始终完整可见
        val lengths = points.map { it.cycleLength.toFloat() }
        val rawMin = min(lengths.min(), min(NORMAL_RANGE_START.toFloat(), averageCycleLength))
        val rawMax = max(lengths.max(), max(NORMAL_RANGE_END.toFloat(), averageCycleLength))
        val span = (rawMax - rawMin).coerceAtLeast(MIN_Y_SPAN)
        val breathing = span * 0.16f
        val yMin = rawMin - breathing
        val yMax = rawMax + breathing

        fun yFor(days: Float): Float = padT + plotH * (1f - (days - yMin) / (yMax - yMin))

        // 单点时居中，其余按序号等距铺满绘图区；首尾各留一档内缩，
        // 让边缘数据点的圆环与选中指示线不贴着 Y 轴 / 右边界被切掉
        val n = points.size
        val edgeInset = 10.dp.toPx()
        fun xFor(index: Int): Float = if (n == 1) {
            padL + plotW / 2f
        } else {
            padL + edgeInset + (plotW - edgeInset * 2f) * index / (n - 1)
        }

        val centers = points.mapIndexed { index, point ->
            Offset(xFor(index), yFor(point.cycleLength.toFloat()))
        }

        return TrendChartGeometry(
            width = w,
            height = h,
            centers = centers,
            yMin = yMin,
            yMax = yMax,
            plotLeft = padL,
            plotRight = w - padR,
            plotTop = padT,
            plotBottom = h - padB,
            normalTop = yFor(NORMAL_RANGE_END.toFloat()),
            normalBottom = yFor(NORMAL_RANGE_START.toFloat()),
            averageY = yFor(averageCycleLength)
        )
    }
}

/**
 * 图表文字的排版结果。揭示动画每帧只重画、不重新排版：
 * 实测一次 Y 轴刻度与 X 轴日期标签（含抽稀结果），画布按缓存取用。
 */
private class TrendChartTextLayout(
    val yTicks: List<TextLayoutResult>,
    val xLabels: List<Pair<Int, TextLayoutResult>>
)

private fun buildTextLayout(
    geometry: TrendChartGeometry,
    points: List<CycleTrendPoint>,
    axisLabelStyle: TextStyle,
    textMeasurer: TextMeasurer,
    dateFormatter: DateTimeFormatter,
    density: Density
): TrendChartTextLayout {
    val yTicks = (0 until Y_TICK_COUNT).map { index ->
        val value = geometry.yMin + (geometry.yMax - geometry.yMin) * index / (Y_TICK_COUNT - 1)
        textMeasurer.measure(value.roundToInt().toString(), axisLabelStyle)
    }

    // X 轴日期标签：按实测文本宽度抽稀，首尾尽量保留。
    // 字体放大到 1.5× 时 5 个标签会互相压住，所以这里不是固定取 5 个，
    // 而是从 5 个往下试，直到相邻标签的间距 ≥ 文本宽度 + 一档呼吸
    val measuredLabels = points.map { point ->
        textMeasurer.measure(point.startDate.format(dateFormatter), axisLabelStyle)
    }
    val widestLabel = measuredLabels.maxOf { it.size.width }
    val minGap = widestLabel + with(density) { 16.dp.toPx() }
    val labelIndexes = if (points.size <= 1) {
        listOf(0)
    } else {
        var chosen: List<Int>? = null
        for (count in minOf(X_LABEL_MAX_COUNT, points.size) downTo 2) {
            val candidate = (0 until count)
                .map { k -> ((k.toFloat() * (points.size - 1)) / (count - 1)).roundToInt() }
                .distinct()
            val fits = candidate.size >= 2 && candidate.zipWithNext().all { (a, b) ->
                geometry.centers[b].x - geometry.centers[a].x >= minGap
            }
            if (fits) {
                chosen = candidate
                break
            }
        }
        chosen ?: listOf(0, points.lastIndex)
    }
    return TrendChartTextLayout(
        yTicks = yTicks,
        xLabels = labelIndexes.map { index -> index to measuredLabels[index] }
    )
}

/**
 * 周期长度趋势图（M3 Expressive 版）。
 *
 * @param points 升序趋势点（≥1 个；调用方保证非空）
 * @param averageCycleLength 全量平均周期长度（平均虚线，不随显示范围变化）
 * @param selectedIndex 当前选中的周期下标
 * @param onSelectedIndexChange 点按 / 擦洗选中回调
 * @param chartContentDescription 图表整体无障碍描述
 */
@Composable
internal fun ExpressiveCycleTrendChart(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    chartContentDescription: String,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 210.dp
) {
    if (points.isEmpty()) return

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val textMeasurer = rememberTextMeasurer()
    val isDark = isDarkTheme()
    val density = LocalDensity.current

    // 语义色全部取自主题角色：主色 = 折线/面积/正常点，secondary = 偏短，tertiary = 偏长
    val lineColor = MaterialTheme.colorScheme.primary
    val fillTopColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.26f else 0.16f)
    // 正常范围带用中性容器角色：粉色的含义留给"数据"本身，背景参照保持中性
    val bandColor = MaterialTheme.colorScheme.surfaceContainerHighest
    // 网格线用装饰级描边角色（tone 80），不再靠"给自己叠透明度"凑淡
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val averageColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
    // 坐标刻度用 onSurfaceVariant：tone 30 不透明，压在卡面上 9:1，11sp 小字达标
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    val shortColor = MaterialTheme.colorScheme.secondary
    val longColor = MaterialTheme.colorScheme.tertiary
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = labelColor
    )

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val geometry = remember(points, averageCycleLength, canvasSize) {
        buildGeometry(
            points = points,
            averageCycleLength = averageCycleLength.toFloat(),
            canvasSize = canvasSize,
            density = density
        )
    }
    val textLayout = remember(geometry, points, axisLabelStyle, dateFormatter, density) {
        geometry?.let {
            buildTextLayout(
                geometry = it,
                points = points,
                axisLabelStyle = axisLabelStyle,
                textMeasurer = textMeasurer,
                dateFormatter = dateFormatter,
                density = density
            )
        }
    }

    // 数据变化时的折线揭示动画（入场只播一次；切换范围会重播）
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(points) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing))
    }

    val safeSelectedIndex = selectedIndex.coerceIn(0, points.lastIndex)
    // 无障碍：图表本身不可点，但读屏用户要能逐点查看——用两个自定义动作代替擦洗
    val previousActionLabel = stringResource(R.string.stat_chart_previous)
    val nextActionLabel = stringResource(R.string.stat_chart_next)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .onSizeChanged { canvasSize = it }
            .semantics {
                contentDescription = chartContentDescription
                customActions = listOf(
                    CustomAccessibilityAction(previousActionLabel) {
                        val target = (safeSelectedIndex - 1).coerceAtLeast(0)
                        if (target != safeSelectedIndex) onSelectedIndexChange(target)
                        true
                    },
                    CustomAccessibilityAction(nextActionLabel) {
                        val target = (safeSelectedIndex + 1).coerceAtMost(points.lastIndex)
                        if (target != safeSelectedIndex) onSelectedIndexChange(target)
                        true
                    }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                .pointerInput(points.size, geometry) {
                    val g = geometry ?: return@pointerInput
                    detectTapGestures { offset ->
                        onSelectedIndexChange(g.nearestIndex(offset.x))
                    }
                }
                .pointerInput(points.size, geometry) {
                    val g = geometry ?: return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            onSelectedIndexChange(g.nearestIndex(offset.x))
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            onSelectedIndexChange(g.nearestIndex(change.position.x))
                        }
                    )
                }
        ) {
            val g = geometry ?: return@Canvas
            val texts = textLayout ?: return@Canvas
            drawTrendChart(
                geometry = g,
                points = points,
                selectedIndex = safeSelectedIndex,
                reveal = reveal.value,
                lineColor = lineColor,
                fillTopColor = fillTopColor,
                bandColor = bandColor,
                gridColor = gridColor,
                averageColor = averageColor,
                labelColor = labelColor,
                containerColor = containerColor,
                shortColor = shortColor,
                longColor = longColor,
                textLayout = texts
            )
        }
    }
}

/** 分类点的颜色：正常 = 主色，偏短 = secondary，偏长 = tertiary */
private fun categoryColor(
    category: CycleLengthCategory,
    normalColor: Color,
    shortColor: Color,
    longColor: Color
): Color = when (category) {
    CycleLengthCategory.NORMAL -> normalColor
    CycleLengthCategory.SHORT -> shortColor
    CycleLengthCategory.LONG -> longColor
}

/**
 * Catmull-Rom → 三次贝塞尔：曲线经过每个数据点、且控制点纵向夹在该段两端之间，
 * 因此不会出现"曲线跑到数据范围之外"的过冲（趋势图里那会被读成不存在的数据）。
 */
private fun buildSmoothPath(centers: List<Offset>): Path {
    val path = Path()
    if (centers.isEmpty()) return path
    path.moveTo(centers[0].x, centers[0].y)
    if (centers.size == 1) return path
    for (i in 0 until centers.size - 1) {
        val p0 = centers[(i - 1).coerceAtLeast(0)]
        val p1 = centers[i]
        val p2 = centers[i + 1]
        val p3 = centers[(i + 2).coerceAtMost(centers.lastIndex)]
        val low = min(p1.y, p2.y)
        val high = max(p1.y, p2.y)
        val c1x = p1.x + (p2.x - p0.x) / 6f
        val c1y = (p1.y + (p2.y - p0.y) / 6f).coerceIn(low, high)
        val c2x = p2.x - (p3.x - p1.x) / 6f
        val c2y = (p2.y - (p3.y - p1.y) / 6f).coerceIn(low, high)
        path.cubicTo(c1x, c1y, c2x, c2y, p2.x, p2.y)
    }
    return path
}

@Suppress("LongParameterList")
private fun DrawScope.drawTrendChart(
    geometry: TrendChartGeometry,
    points: List<CycleTrendPoint>,
    selectedIndex: Int,
    reveal: Float,
    lineColor: Color,
    fillTopColor: Color,
    bandColor: Color,
    gridColor: Color,
    averageColor: Color,
    labelColor: Color,
    containerColor: Color,
    shortColor: Color,
    longColor: Color,
    textLayout: TrendChartTextLayout
) {
    val g = geometry
    val progress = reveal.coerceIn(0f, 1f)
    val revealX = g.plotLeft + (g.plotRight - g.plotLeft) * progress

    // 1. 正常范围带（21–35 天）：很淡的主色底，作为"健康区间"的背景参照
    drawRect(
        color = bandColor,
        topLeft = Offset(g.plotLeft, g.normalTop),
        size = Size(g.plotRight - g.plotLeft, (g.normalBottom - g.normalTop).coerceAtLeast(0f))
    )

    // 2. Y 轴网格 + 右侧刻度（刻度值是"天"，与纵轴同源）
    repeat(Y_TICK_COUNT) { index ->
        val value = g.yMin + (g.yMax - g.yMin) * index / (Y_TICK_COUNT - 1)
        val y = g.plotBottom -
            (g.plotBottom - g.plotTop) * (value - g.yMin) / (g.yMax - g.yMin)
        drawLine(
            color = gridColor,
            start = Offset(g.plotLeft, y),
            end = Offset(g.plotRight, y),
            strokeWidth = 1f
        )
        val label = textLayout.yTicks[index]
        drawText(
            textLayoutResult = label,
            topLeft = Offset(
                g.width - ChartPadRight.toPx() + 12.dp.toPx(),
                y - label.size.height / 2f
            )
        )
    }

    // 3. 平均虚线（全量平均，不随显示范围变化）
    drawLine(
        color = averageColor,
        start = Offset(g.plotLeft, g.averageY),
        end = Offset(g.plotRight, g.averageY),
        strokeWidth = 1.4.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(
            floatArrayOf(5.dp.toPx(), 5.dp.toPx()),
            0f
        )
    )

    // 4. 面积 + 折线：用横向裁剪做揭示动画（曲线、填充、点共用一条进度）
    val smoothPath = buildSmoothPath(g.centers)
    if (progress > 0.001f) {
        clipRect(
            left = g.plotLeft,
            top = 0f,
            right = revealX,
            bottom = g.height
        ) {
            if (g.centers.size > 1) {
                val areaPath = Path().apply {
                    addPath(smoothPath)
                    lineTo(g.centers.last().x, g.plotBottom)
                    lineTo(g.centers.first().x, g.plotBottom)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(fillTopColor, Color.Transparent),
                        startY = g.plotTop,
                        endY = g.plotBottom
                    )
                )
                drawPath(
                    path = smoothPath,
                    color = lineColor,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }

    // 5. 选中点的竖向指示线：常驻一条很淡的主色线，擦洗时与手指同步
    val selectedCenter = g.centers[selectedIndex]
    drawLine(
        color = lineColor.copy(alpha = 0.24f),
        start = Offset(selectedCenter.x, g.plotTop),
        end = Offset(selectedCenter.x, g.plotBottom),
        strokeWidth = 1.5.dp.toPx()
    )

    // 6. 数据点：曲线揭示到位的点才出现；选中点加一圈卡面色描边环，
    //    让"选中"不只靠颜色/大小，也在深浅背景上始终读得出
    val pointRadius = 5.dp.toPx()
    val selectedRadius = 7.5.dp.toPx()
    val ringWidth = 2.5.dp.toPx()
    points.forEachIndexed { index, point ->
        if (g.centers[index].x > revealX + 1f) return@forEachIndexed
        val center = g.centers[index]
        val color = categoryColor(point.category, lineColor, shortColor, longColor)
        val isSelected = index == selectedIndex
        val radius = if (isSelected) selectedRadius else pointRadius
        drawCircle(
            color = containerColor,
            radius = radius + ringWidth,
            center = center
        )
        drawCircle(color = color, radius = radius, center = center)
    }

    // 7. X 轴日期标签：抽稀与排版结果都在画布外算好，揭示动画每帧只重画
    textLayout.xLabels.forEach { (index, measured) ->
        val halfWidth = measured.size.width / 2f
        // 两端标签各自向内夹住，不越出绘图区；间距在抽稀时已保证不重叠
        val centerX = g.centers[index].x.coerceIn(
            g.plotLeft + halfWidth,
            (g.plotRight - halfWidth).coerceAtLeast(g.plotLeft + halfWidth)
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                centerX - halfWidth,
                g.height - measured.size.height
            )
        )
    }
}
