package com.example.periodvibe.ui.statistics

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.utils.AppDateFormats

// ============================================================================
// 周期长度趋势折线图（Apple 风格擦洗交互，design-preview/statistics-apple-preview.html）
// - 按住横向拖动：指示线 1:1 跟手（§2），越界橡皮筋（§9），纵向意图交还页面滚动（§10）
// - 松手：动量投射（§6，d≈0.998）选落点，弹簧吸附并继承手势速度（§5，damping 0.8）
// - 点按：弹簧定位最近点（damping 1.0）
// ============================================================================

// 画布内边距（预览 padL 14 / padR 34 / padT 26 / padB 30）
private val CHART_HEIGHT = 210.dp
private val PAD_LEFT = 14.dp
private val PAD_RIGHT = 34.dp
private val PAD_TOP = 26.dp
private val PAD_BOTTOM = 30.dp

// 绘制参数（预览：折线 2.5、点 4.5、选中 6.5、光晕 13、指示线 1.5）
private const val LINE_WIDTH = 2.5f
private const val POINT_RADIUS = 4.5f
private const val POINT_STROKE_WIDTH = 2f
private const val SELECTED_RADIUS = 6.5f
private const val HALO_RADIUS = 13f
private const val INDICATOR_WIDTH = 1.5f
private const val DASH_INTERVAL_DP = 5f

// Y 轴最小跨度与 X 轴标签上限，避免数据平坦时坐标挤压、点多时标签重叠
private const val MIN_Y_RANGE = 8f
private const val Y_AXIS_LABEL_COUNT = 4
private const val X_LABEL_MAX_COUNT = 6

// Apple 动量投射衰减率（§6）与擦洗弹簧（吸附 damping 0.8 / response 0.3s，点按 damping 1.0 / response 0.35s）
private const val DECELERATION_RATE = 0.998f
private val ScrubSnapSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 438f)
private val ScrubTapSpring = spring<Float>(dampingRatio = 1f, stiffness = 322f)

// 速度采样窗口：松手前 110ms 内的位移历史（预览同款）
private const val VELOCITY_WINDOW_MS = 110L
private const val VELOCITY_HISTORY_MAX = 6

/** 画布几何：数据点坐标 + 坐标轴换算，绘制与手势共用同一份 */
private class ChartGeometry(
    val width: Float,
    val height: Float,
    val centers: List<Offset>,
    val x0: Float,
    val x1: Float,
    val plotW: Float,
    val yMin: Float,
    val yMax: Float,
    val bandTop: Float,
    val bandBottom: Float,
    val avgY: Float,
    val padTopPx: Float,
    val padBottomPx: Float
)

/** Apple 橡皮筋公式（§9）：越拉越沉 */
private fun rubberband(over: Float, dim: Float, c: Float = 0.55f): Float =
    over * dim * c / (dim + c * abs(over))

private fun nearestIndex(centers: List<Offset>, x: Float): Int {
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

/** 松手速度：取最近 110ms 的位移历史，px/s（预览 releaseVelocity 同款） */
private fun releaseVelocity(history: List<Pair<Long, Float>>): Float {
    val now = SystemClock.uptimeMillis()
    val recent = history.filter { now - it.first < VELOCITY_WINDOW_MS }
    if (recent.size < 2) return 0f
    val first = recent.first()
    val last = recent.last()
    val dtSeconds = (last.first - first.first) / 1000f
    return if (dtSeconds > 0.008f) (last.second - first.second) / dtSeconds else 0f
}

private fun buildGeometry(
    points: List<CycleTrendPoint>,
    averageCycleLength: Float,
    canvasSize: IntSize,
    density: Density,
    padTop: Dp = PAD_TOP,
    padBottom: Dp = PAD_BOTTOM
): ChartGeometry? {
    if (points.isEmpty() || canvasSize.width <= 0 || canvasSize.height <= 0) return null
    with(density) {
        val w = canvasSize.width.toFloat()
        val h = canvasSize.height.toFloat()
        val padL = PAD_LEFT.toPx()
        val padR = PAD_RIGHT.toPx()
        val padT = padTop.toPx()
        val padB = padBottom.toPx()
        val plotW = w - padL - padR
        val plotH = h - padT - padB
        if (plotW <= 0f || plotH <= 0f) return null

        val lengths = points.map { it.cycleLength }
        val dataMin = minOf(lengths.min(), NORMAL_RANGE_START).toFloat()
        val dataMax = maxOf(
            lengths.max(),
            NORMAL_RANGE_END,
            averageCycleLength.roundToInt()
        ).toFloat()
        val span = (dataMax - dataMin).coerceAtLeast(MIN_Y_RANGE)
        val yMin = dataMin - span * 0.1f
        val yMax = dataMin + span * 1.1f

        val n = points.size
        fun xFor(index: Int): Float =
            if (n == 1) padL + plotW / 2f else padL + plotW * index / (n - 1)

        fun yFor(days: Float): Float = padT + plotH * (1f - (days - yMin) / (yMax - yMin))

        val centers = points.mapIndexed { index, point ->
            Offset(xFor(index), yFor(point.cycleLength.toFloat()))
        }
        return ChartGeometry(
            width = w,
            height = h,
            centers = centers,
            x0 = xFor(0),
            x1 = xFor(n - 1),
            plotW = plotW,
            yMin = yMin,
            yMax = yMax,
            bandTop = yFor(NORMAL_RANGE_END.toFloat()),
            bandBottom = yFor(NORMAL_RANGE_START.toFloat()),
            avgY = yFor(averageCycleLength),
            padTopPx = padT,
            padBottomPx = padB
        )
    }
}

/**
 * 周期长度趋势折线图（纯 Canvas 手绘，无第三方图表库）。
 *
 * - 折线主色，数据点按健康度着色（正常=systemPink / 偏短<21天=systemOrange / 偏长>35天=systemIndigo）
 * - 21-35 正常范围浅色背景带 + 全量均值虚线（不随显示范围变化）
 * - X 轴按周期序号等距铺满画布；入场折线揭示动画
 * - 擦洗指示线常驻选中点：按住拖动跟手、松手动量投射吸附、点按弹簧定位
 */
@Composable
fun CycleTrendChart(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    chartContentDescription: String,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    onScrubIndexChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    // 机位度量（StatisticsMetrics）：横屏压到 150 / 平板加高到 240，竖屏 210 现状
    chartHeight: Dp = CHART_HEIGHT,
    chartPadTop: Dp = PAD_TOP,
    chartPadBottom: Dp = PAD_BOTTOM
) {
    if (points.isEmpty()) return

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val textMeasurer = rememberTextMeasurer()
    val isDark = isDarkTheme()
    val normalColor = MaterialTheme.colorScheme.primary
    val shortColor = extendedColors.sysOrange
    val longColor = extendedColors.sysIndigo
    val faintColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val gridColor = MaterialTheme.colorScheme.surfaceVariant.let { it.copy(alpha = it.alpha * 0.75f) }
    val ringColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val axisLabelStyle = TextStyle(fontSize = 10.sp, color = faintColor)

    val density = LocalDensity.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val geometry = remember(points, averageCycleLength, canvasSize, chartPadTop, chartPadBottom) {
        buildGeometry(
            points = points,
            averageCycleLength = averageCycleLength.toFloat(),
            canvasSize = canvasSize,
            density = density,
            padTop = chartPadTop,
            padBottom = chartPadBottom
        )
    }

    // 入场折线揭示动画：数据变化时重新播放
    val revealProgress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(1f, animationSpec = tween(durationMillis = 600))
    }

    // 擦洗指示线位置（px）：几何变化（首帧/切范围/转屏）时吸附到选中点；
    // 手势期间由 snapTo 直接驱动，松手后由弹簧接管——不在 selectedIndex 变化时重吸附，
    // 避免抢在松手弹簧启动前 snap 到终点、丢掉速度接管（§5）
    val scrubX = remember { Animatable(-1f) }
    LaunchedEffect(geometry) {
        val g = geometry ?: return@LaunchedEffect
        scrubX.snapTo(g.centers[selectedIndex.coerceIn(0, g.centers.lastIndex)].x)
    }

    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .onSizeChanged { canvasSize = it }
            .semantics { contentDescription = chartContentDescription }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(geometry) {
                    val g = geometry ?: return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val touchSlop = viewConfiguration.touchSlop
                        // 1:1 直接操控：记住抓取点与指示线的偏移（§2）
                        val grabOffset = down.position.x - scrubX.value
                        var dragging = false
                        val history = mutableListOf(SystemClock.uptimeMillis() to down.position.x)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            when (event.type) {
                                PointerEventType.Move -> {
                                    if (change.isConsumed) {
                                        // 父级滚动接管：清理擦洗态后退出
                                        if (dragging) onScrubIndexChange(null)
                                        break
                                    }
                                    val dx = change.position.x - down.position.x
                                    val dy = change.position.y - down.position.y
                                    if (!dragging) {
                                        when {
                                            // 横向意图胜出：图表接管（并行识别后裁定，§10）
                                            abs(dx) > touchSlop && abs(dx) >= abs(dy) -> {
                                                dragging = true
                                                change.consume()
                                            }
                                            // 纵向意图：图表弃权，页面滚动接管
                                            abs(dy) > touchSlop -> break
                                        }
                                    } else {
                                        change.consume()
                                        val target = change.position.x - grabOffset
                                        val display = when {
                                            target < g.x0 -> g.x0 + rubberband(target - g.x0, g.plotW)
                                            target > g.x1 -> g.x1 + rubberband(target - g.x1, g.plotW)
                                            else -> target
                                        }
                                        // snapTo 是挂起函数，awaitEachGesture 为受限作用域，经外部 scope 执行
                                        scope.launch { scrubX.snapTo(display) }
                                        history.add(SystemClock.uptimeMillis() to change.position.x)
                                        while (history.size > VELOCITY_HISTORY_MAX) history.removeAt(0)
                                        onScrubIndexChange(nearestIndex(g.centers, display))
                                    }
                                }
                                PointerEventType.Release -> {
                                    if (dragging) {
                                        // 速度接管 + 动量投射（§5/§6）：轻扫能"扔"到远处的数据点
                                        val velocity = releaseVelocity(history)
                                        val projected = (scrubX.value +
                                            velocity / 1000f * DECELERATION_RATE / (1f - DECELERATION_RATE))
                                            .coerceIn(g.x0, g.x1)
                                        val index = nearestIndex(g.centers, projected)
                                        onScrubIndexChange(null)
                                        onSelectedIndexChange(index)
                                        scope.launch {
                                            scrubX.animateTo(
                                                targetValue = g.centers[index].x,
                                                animationSpec = ScrubSnapSpring,
                                                initialVelocity = velocity
                                            )
                                        }
                                    } else {
                                        // 点按：弹簧定位最近点（damping 1.0，无过冲）
                                        val index = nearestIndex(g.centers, down.position.x)
                                        onSelectedIndexChange(index)
                                        scope.launch {
                                            scrubX.animateTo(
                                                targetValue = g.centers[index].x,
                                                animationSpec = ScrubTapSpring,
                                                initialVelocity = scrubX.velocity
                                            )
                                        }
                                    }
                                    break
                                }
                                else -> Unit
                            }
                        }
                    }
                }
        ) {
            val g = geometry ?: return@Canvas
            drawTrendChart(
                geometry = g,
                points = points,
                reveal = revealProgress.value,
                scrubPosition = scrubX.value,
                normalColor = normalColor,
                shortColor = shortColor,
                longColor = longColor,
                faintColor = faintColor,
                gridColor = gridColor,
                ringColor = ringColor,
                bandAlpha = if (isDark) 0.12f else 0.08f,
                axisLabelStyle = axisLabelStyle,
                textMeasurer = textMeasurer,
                dateFormatter = dateFormatter
            )
        }
    }
}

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

@Suppress("LongParameterList")
private fun DrawScope.drawTrendChart(
    geometry: ChartGeometry,
    points: List<CycleTrendPoint>,
    reveal: Float,
    scrubPosition: Float,
    normalColor: Color,
    shortColor: Color,
    longColor: Color,
    faintColor: Color,
    gridColor: Color,
    ringColor: Color,
    bandAlpha: Float,
    axisLabelStyle: TextStyle,
    textMeasurer: TextMeasurer,
    dateFormatter: DateTimeFormatter
) {
    val w = geometry.width
    val h = geometry.height
    val centers = geometry.centers
    val scrubActive = scrubPosition >= 0f
    val focusIndex = if (scrubActive) nearestIndex(centers, scrubPosition) else -1

    // 1. 21-35 天正常范围浅色背景带
    drawRect(
        color = normalColor.copy(alpha = bandAlpha),
        topLeft = Offset(0f, geometry.bandTop),
        size = Size(w, (geometry.bandBottom - geometry.bandTop).coerceAtLeast(0f))
    )

    // 2. Y 轴横向网格线 + 刻度文字（右对齐）
    val yStep = (geometry.yMax - geometry.yMin) / (Y_AXIS_LABEL_COUNT - 1)
    val labelInsetPx = 8.dp.toPx()
    repeat(Y_AXIS_LABEL_COUNT) { i ->
        val value = (geometry.yMin + yStep * i).roundToInt()
        val y = geometry.padTopPx +
            (h - geometry.padTopPx - geometry.padBottomPx) *
            (1f - (value - geometry.yMin) / (geometry.yMax - geometry.yMin))
        drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1f
        )
        val measured = textMeasurer.measure("$value", axisLabelStyle)
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                w - labelInsetPx - measured.size.width,
                y - measured.size.height / 2f
            )
        )
    }

    // 3. 平均值虚线
    val dashPx = DASH_INTERVAL_DP.dp.toPx()
    drawLine(
        color = faintColor.copy(alpha = 0.7f),
        start = Offset(0f, geometry.avgY),
        end = Offset(w, geometry.avgY),
        strokeWidth = 1.4f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, dashPx), 0f)
    )

    // 4. 折线（按揭示动画截断路径）
    val linePath = Path()
    centers.forEachIndexed { index, center ->
        if (index == 0) linePath.moveTo(center.x, center.y) else linePath.lineTo(center.x, center.y)
    }
    val pathMeasure = PathMeasure().apply { setPath(linePath, false) }
    val totalLength = pathMeasure.length.coerceAtLeast(1f)
    val revealedLength = totalLength * reveal.coerceIn(0f, 1f)
    val revealedPath = Path()
    pathMeasure.getSegment(0f, revealedLength, revealedPath, true)
    drawPath(
        path = revealedPath,
        color = normalColor,
        style = Stroke(width = LINE_WIDTH.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 5. 擦洗指示线 + 最近点光晕（预览：指示线 28% 主色，光晕 22% 分类色 r13）
    if (scrubActive && focusIndex >= 0) {
        drawLine(
            color = normalColor.copy(alpha = 0.28f),
            start = Offset(scrubPosition, geometry.padTopPx - 8.dp.toPx()),
            end = Offset(scrubPosition, h - geometry.padBottomPx + 6.dp.toPx()),
            strokeWidth = INDICATOR_WIDTH.dp.toPx()
        )
        val focus = centers[focusIndex]
        drawCircle(
            color = categoryColor(points[focusIndex].category, normalColor, shortColor, longColor)
                .copy(alpha = 0.22f),
            radius = HALO_RADIUS.dp.toPx(),
            center = focus
        )
    }

    // 6. 数据点（按路径进度依次出现；指示线最近点放大 + 卡面色描边环）
    val cumulativeLengths = FloatArray(centers.size)
    for (i in 1 until centers.size) {
        cumulativeLengths[i] = cumulativeLengths[i - 1] + (centers[i] - centers[i - 1]).getDistance()
    }
    val pointStrokePx = POINT_STROKE_WIDTH.dp.toPx()
    points.forEachIndexed { index, point ->
        if (cumulativeLengths[index] <= revealedLength + 1f) {
            val center = centers[index]
            val isFocused = index == focusIndex
            val radius = (if (isFocused) SELECTED_RADIUS else POINT_RADIUS).dp.toPx()
            val color = categoryColor(point.category, normalColor, shortColor, longColor)
            drawCircle(color = color, radius = radius, center = center)
            drawCircle(
                color = ringColor,
                radius = radius,
                center = center,
                style = Stroke(width = pointStrokePx)
            )
        }
    }

    // 7. X 轴日期标签（抽稀至 ≤6 个，首尾必有）
    val labelCount = minOf(X_LABEL_MAX_COUNT, points.size)
    val labelIndexes = (0 until labelCount)
        .map { k ->
            if (labelCount <= 1) 0
            else ((k.toFloat() * (points.size - 1)) / (labelCount - 1)).roundToInt()
        }
        .distinct()
    val edgeInsetPx = 22.dp.toPx()
    labelIndexes.forEach { index ->
        val label = points[index].startDate.format(dateFormatter)
        val measured = textMeasurer.measure(label, axisLabelStyle)
        val centerX = centers[index].x.coerceIn(edgeInsetPx, w - edgeInsetPx)
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                (centerX - measured.size.width / 2f)
                    .coerceIn(0f, (w - measured.size.width).coerceAtLeast(0f)),
                h - measured.size.height - 4f
            )
        )
    }
}
