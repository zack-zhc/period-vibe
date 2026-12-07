package com.example.periodvibe.designpreview

import android.content.res.Configuration
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.components.ContentWidthPolicy
import com.example.periodvibe.ui.components.EmptyStateLabel
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.isCompactHeightWindow
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.home.PeriodBottomNavigation
import com.example.periodvibe.ui.home.PeriodNavigationRail
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.theme.isDarkTheme
import kotlin.math.max
import kotlin.math.min

// ============================================================================
// 分析页 · 空状态改版设计稿（三案 + 现状对照）
//
// 只存在于 debug 源集：正式页 StatisticsExpressiveScreen 一行未改。
// 三个候选都在完整页面上下文里渲染（真顶栏 + 真底栏 + 真主题令牌），
// 可直接在 Android Studio @Preview 看，也可用宿主 Activity 跑在机器上截屏。
//
// 现状问题：空态 = 一个 96dp 圆底图标 + 居中三行字 + 按钮。它没有回答分析页
// 真正的问题——"这里以后会长出什么、我还差多少数据"；图形也不承担任何说明。
//
// 三个候选共用同一套改版语法（与历史页空态同一家族）：
//   大字号排版（两行标题，第二行品牌色）+ 有含义的图形 + 层级化容器 + 弹簧入场。
//   A · 生长线：把趋势图画成"将来会长成的样子"，虚线 = 还没发生的点；图形即说明。
//   B · 解锁阶梯：分析有硬门槛（1 个周期出长度、3 个周期出规律性），把门槛画成路径。
//   C · 数据瓦片：三块"待点亮"的指标瓦片，分别预告规律性 / 平均周期 / 症状情绪。
//
// 文案里的周期口径按真实数据模型写：趋势点 = 已完结周期（cycleLengthDays != null），
// 规律性门槛 = 3 个已完结周期，因此不写"记录 3 次经期"（那只有 2 个已完结周期）。
// ============================================================================

private object StatisticsEmptyCopy {
    const val BEFORE_TITLE = "暂无统计数据"
    const val BEFORE_MESSAGE = "记录满两次经期后，这里会展示周期长度趋势"

    const val EYEBROW_A = "还没有周期数据"
    const val TITLE_A = "先记一次，"
    const val ACCENT_A = "让这条线开始生长。"
    const val BODY_A = "分析页把每个周期连成一条线：满一个周期算长度，满三个评规律性。"

    const val EYEBROW_B = "分析需要时间"
    const val TITLE_B = "满三个周期，"
    const val ACCENT_B = "看见你的节律。"
    const val BODY_B = "分析不是记录一次就能生成的。先记下今天，后面的会陆续解锁。"

    const val EYEBROW_C = "分析的三个视角"
    const val TITLE_C = "记录之后，"
    const val ACCENT_C = "数据开始有形状。"

    const val CHART_TITLE = "周期长度趋势"
    const val CHART_HINT = "虚线是它将来长成的样子"
    const val CHART_CHIP = "0 个完整周期"
    const val CHART_NODE_TODAY = "今天"
    const val CHART_NODE_ONE = "满 1 个周期"
    const val CHART_NODE_THREE = "满 3 个周期"
    const val CHART_FOOT = "满 1 个周期：长度与平均 · 满 3 个：规律性"

    const val LADDER_TITLE = "解锁进度"
    const val LADDER_VALUE = "0 / 3"
    const val STEP_ONE_TITLE = "第 1 次经期 · 开始计时"
    const val STEP_ONE_BODY = "记录经期开始，日历与下次经期预测立刻可用。"
    const val STEP_ONE_CHIP = "今天"
    const val STEP_TWO_TITLE = "满 1 个周期 · 周期长度"
    const val STEP_TWO_BODY = "两次经期之间就是一个完整周期：平均天数、最短最长、趋势的第一个点。"
    const val STEP_THREE_TITLE = "满 3 个周期 · 规律性"
    const val STEP_THREE_BODY = "三个完整周期后，开始评估你的节律是否稳定。"

    const val TILE_REGULARITY = "周期规律性"
    const val TILE_REGULARITY_VALUE = "— / 5"
    const val TILE_REGULARITY_BODY = "满 3 个完整周期后评估"
    const val TILE_AVERAGE = "平均周期"
    const val TILE_AVERAGE_BODY = "满 1 个周期后计算"
    const val TILE_SYMPTOM = "症状 · 情绪"
    const val TILE_SYMPTOM_BODY = "记录后生成"
    const val TILE_INSUFFICIENT = "数据不足"
}

private val ScreenPadding: Dp = 24.dp
private val PhoneContentMaxWidth: Dp = 480.dp
private val WideVisualMaxWidth: Dp = 560.dp

// ---------------------------------------------------------------------------
// 入口：variant = before / a / b / c，copy = full / lean / headline
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatisticsEmptyDesignPreview(
    variant: String,
    copyDensity: String = "full",
    modifier: Modifier = Modifier
) {
    val key = variant.lowercase()
    val shown = key == "before" || key == "current"
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val dark = isDarkTheme()
    val washPrimary = MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.15f else 0.10f)
    val washTertiary = MaterialTheme.colorScheme.tertiary.copy(alpha = if (dark) 0.09f else 0.05f)
    val pageColors = if (shown) {
        Modifier.background(MaterialTheme.colorScheme.surface)
    } else {
        Modifier
            .background(MaterialTheme.colorScheme.surface)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washPrimary, Color.Transparent),
                        center = Offset(size.width / 2f, 0f),
                        radius = size.width * 1.05f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(washTertiary, Color.Transparent),
                        center = Offset(size.width * 0.94f, size.height * 0.66f),
                        radius = size.width * 0.72f
                    )
                )
            }
    }

    Box(modifier = modifier.fillMaxSize().then(pageColors)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // 与正式 App 的导航 chrome 同一档：宽 ≥600dp 换左侧导航轨
            val showRail = maxWidth >= 600.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (showRail) {
                    PeriodNavigationRail(
                        currentTopLevel = Screen.Statistics,
                        onNavigate = {},
                        modifier = Modifier.fillMaxHeight()
                    )
                }
                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
                    topBar = { StatisticsPreviewTopBar(scrollBehavior = scrollBehavior, wash = !shown) },
                    bottomBar = {
                        if (!showRail) {
                            PeriodBottomNavigation(
                                currentTopLevel = Screen.Statistics,
                                onNavigate = {}
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (key) {
                            "before", "current" -> CurrentStatisticsEmptyState(Modifier.fillMaxSize())
                            "b", "ladder", "steps" ->
                                UnlockLadderEmptyState(copyDensity, Modifier.fillMaxSize())
                            "c", "tiles" ->
                                DataTilesEmptyState(copyDensity, Modifier.fillMaxSize())
                            else -> GrowthLineEmptyState(copyDensity, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatisticsPreviewTopBar(
    scrollBehavior: TopAppBarScrollBehavior,
    wash: Boolean
) {
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = if (wash) Color.Transparent else MaterialTheme.colorScheme.surface,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
    )
    val title: @Composable () -> Unit = {
        Text(
            text = stringResource(R.string.stat_title),
            maxLines = 1
        )
    }
    val subtitle: @Composable () -> Unit = {
        Text(
            text = stringResource(R.string.stat_large_sub),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
    val actions: @Composable () -> Unit = {
        IconButton(onClick = {}) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.home_more),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (isCompactHeightWindow()) {
        TopAppBar(
            title = { title() },
            actions = { actions() },
            colors = colors,
            scrollBehavior = scrollBehavior
        )
    } else {
        LargeFlexibleTopAppBar(
            title = { title() },
            subtitle = { subtitle() },
            actions = { actions() },
            colors = colors,
            scrollBehavior = scrollBehavior
        )
    }
}

// ---------------------------------------------------------------------------
// 现状对照：与 StatisticsExpressiveEmptyState 同一份结构（只用于 before 截图）
// ---------------------------------------------------------------------------

@Composable
private fun CurrentStatisticsEmptyState(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxSize().horizontalCutoutInsets()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .padding(horizontal = ScreenPadding, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(96.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            Text(
                text = StatisticsEmptyCopy.BEFORE_TITLE,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 24.dp)
            )
            Text(
                text = StatisticsEmptyCopy.BEFORE_MESSAGE,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(top = 8.dp)
            )
            Button(
                onClick = {},
                modifier = Modifier
                    .padding(top = 28.dp)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.home_cta_record))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// A · 生长线
// ---------------------------------------------------------------------------

@Composable
private fun GrowthLineEmptyState(copyDensity: String, modifier: Modifier = Modifier) {
    val entered = rememberEnterProgress()
    EmptyStateLayout(
        copyDensity = copyDensity,
        eyebrow = StatisticsEmptyCopy.EYEBROW_A,
        title = StatisticsEmptyCopy.TITLE_A,
        accent = StatisticsEmptyCopy.ACCENT_A,
        body = StatisticsEmptyCopy.BODY_A,
        modifier = modifier
    ) { compactHeight ->
        GrowthLineCard(
            progress = entered,
            compact = compactHeight,
            copyDensity = copyDensity,
            modifier = Modifier.enterEffect(entered, delay = 0.1f)
        )
    }
}

@Composable
private fun GrowthLineCard(
    progress: Float,
    compact: Boolean,
    copyDensity: String,
    modifier: Modifier = Modifier
) {
    val rich = copyDensity == "full"
    val showChip = copyDensity != "headline"
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = if (compact) 14.dp else 18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = StatisticsEmptyCopy.CHART_TITLE,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (rich) {
                        Text(
                            text = StatisticsEmptyCopy.CHART_HINT,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                if (showChip) {
                    GhostPill(text = StatisticsEmptyCopy.CHART_CHIP)
                }
            }
            Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))
            GrowthChart(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 108.dp else 150.dp)
                    .padding(horizontal = 20.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = StatisticsEmptyCopy.CHART_NODE_TODAY,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = StatisticsEmptyCopy.CHART_NODE_ONE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = StatisticsEmptyCopy.CHART_NODE_THREE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (rich) {
                Text(
                    text = StatisticsEmptyCopy.CHART_FOOT,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun GhostPill(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun GrowthChart(progress: Float, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
    Canvas(modifier = modifier) {
        val edge = 12.dp.toPx()
        val left = edge
        val right = size.width - edge
        // 与正式图表同一种网格语言：水平参考线只负责给折线一个尺度感
        listOf(0.22f, 0.5f, 0.78f).forEach { fraction ->
            drawLine(
                color = gridColor.copy(alpha = 0.55f),
                start = Offset(left, size.height * fraction),
                end = Offset(right, size.height * fraction),
                strokeWidth = 1f
            )
        }

        val nodes = listOf(
            Offset(left, size.height * 0.68f),
            Offset((left + right) / 2f, size.height * 0.52f),
            Offset(right, size.height * 0.36f)
        )
        val linePath = smoothPath(nodes)
        val revealX = left + (right - left) * progress.coerceIn(0f, 1f)

        clipRect(right = revealX) {
            val area = Path().apply {
                addPath(linePath)
                lineTo(nodes.last().x, size.height)
                lineTo(nodes.first().x, size.height)
                close()
            }
            drawPath(
                path = area,
                brush = Brush.verticalGradient(
                    colors = listOf(primary.copy(alpha = 0.15f), Color.Transparent),
                    startY = size.height * 0.3f,
                    endY = size.height
                )
            )
            drawPath(
                path = linePath,
                color = primary.copy(alpha = 0.75f),
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(8.dp.toPx(), 6.dp.toPx())
                    )
                )
            )
        }

        nodes.forEachIndexed { index, node ->
            val appear = ((progress - index * 0.24f) / 0.22f).coerceIn(0f, 1f)
            if (appear <= 0.01f) return@forEachIndexed
            if (index == 0) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = 0.24f), Color.Transparent),
                        center = node,
                        radius = 22.dp.toPx()
                    ),
                    radius = 22.dp.toPx() * appear,
                    center = node
                )
                drawCircle(
                    color = cardColor,
                    radius = 10.dp.toPx() * appear,
                    center = node
                )
                drawCircle(
                    color = primary,
                    radius = 7.dp.toPx() * appear,
                    center = node
                )
            } else {
                drawCircle(
                    color = primary.copy(alpha = 0.5f),
                    radius = 7.dp.toPx() * appear,
                    center = node,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(4.dp.toPx(), 4.dp.toPx())
                        )
                    )
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// B · 解锁阶梯
// ---------------------------------------------------------------------------

@Composable
private fun UnlockLadderEmptyState(copyDensity: String, modifier: Modifier = Modifier) {
    val entered = rememberEnterProgress()
    EmptyStateLayout(
        copyDensity = copyDensity,
        eyebrow = StatisticsEmptyCopy.EYEBROW_B,
        title = StatisticsEmptyCopy.TITLE_B,
        accent = StatisticsEmptyCopy.ACCENT_B,
        body = StatisticsEmptyCopy.BODY_B,
        modifier = modifier
    ) { _ ->
        UnlockLadderCard(
            progress = entered,
            modifier = Modifier.enterEffect(entered, delay = 0.1f)
        )
    }
}

@Composable
private fun UnlockLadderCard(progress: Float, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = StatisticsEmptyCopy.LADDER_TITLE,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = StatisticsEmptyCopy.LADDER_VALUE,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = primary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            GhostSegments(
                count = 3,
                color = primary.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            LadderStep(
                number = 1,
                current = true,
                title = StatisticsEmptyCopy.STEP_ONE_TITLE,
                supporting = StatisticsEmptyCopy.STEP_ONE_BODY,
                chip = StatisticsEmptyCopy.STEP_ONE_CHIP,
                showConnector = true
            )
            LadderStep(
                number = 2,
                current = false,
                title = StatisticsEmptyCopy.STEP_TWO_TITLE,
                supporting = StatisticsEmptyCopy.STEP_TWO_BODY,
                chip = null,
                showConnector = true
            )
            LadderStep(
                number = 3,
                current = false,
                title = StatisticsEmptyCopy.STEP_THREE_TITLE,
                supporting = StatisticsEmptyCopy.STEP_THREE_BODY,
                chip = null,
                showConnector = false
            )
        }
    }
}

@Composable
private fun LadderStep(
    number: Int,
    current: Boolean,
    title: String,
    supporting: String,
    chip: String?,
    showConnector: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                if (current) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.18f), Color.Transparent),
                                center = center,
                                radius = size.minDimension / 2f
                            )
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (current) primary else Color.Transparent,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!current) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = outline,
                                    radius = size.minDimension / 2f - 1.dp.toPx(),
                                    style = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(4.dp.toPx(), 4.dp.toPx())
                                        )
                                    )
                                )
                            }
                        }
                        Text(
                            text = number.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (current) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(top = 4.dp)
                        .drawBehind {
                            drawLine(
                                color = if (current) primary.copy(alpha = 0.45f) else outline,
                                start = Offset(size.width / 2f, 0f),
                                end = Offset(size.width / 2f, size.height),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(4.dp.toPx(), 5.dp.toPx())
                                )
                            )
                        }
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 6.dp, bottom = if (showConnector) 14.dp else 2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (chip != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = chip,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// C · 数据瓦片
// ---------------------------------------------------------------------------

@Composable
private fun DataTilesEmptyState(copyDensity: String, modifier: Modifier = Modifier) {
    val entered = rememberEnterProgress()
    EmptyStateLayout(
        copyDensity = copyDensity,
        eyebrow = StatisticsEmptyCopy.EYEBROW_C,
        title = StatisticsEmptyCopy.TITLE_C,
        accent = StatisticsEmptyCopy.ACCENT_C,
        body = "规律性、周期长度、症状与情绪，会一块块亮起来。",
        modifier = modifier
    ) { compactHeight ->
        DataTiles(progress = entered, compact = compactHeight)
    }
}

@Composable
private fun DataTiles(progress: Float, compact: Boolean) {
    if (compact) {
        // 矮窗（手机横屏）：瓦片不排成 3 窄列，改为"1 宽 + 2 半"的压缩版，避免标题逐字折行
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RegularityGhostTile(
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .enterEffect(progress, delay = 0.05f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                AverageCycleGhostTile(
                    compact = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .enterEffect(progress, delay = 0.15f)
                )
                SymptomMoodGhostTile(
                    compact = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .enterEffect(progress, delay = 0.25f)
                )
            }
        }
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RegularityGhostTile(
            modifier = Modifier
                .fillMaxWidth()
                .enterEffect(progress, delay = 0.05f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            AverageCycleGhostTile(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .enterEffect(progress, delay = 0.18f)
            )
            SymptomMoodGhostTile(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .enterEffect(progress, delay = 0.28f)
            )
        }
    }
}

@Composable
private fun RegularityGhostTile(modifier: Modifier = Modifier, compact: Boolean = false) {
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 18.dp else 20.dp,
                vertical = if (compact) 14.dp else 18.dp
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = StatisticsEmptyCopy.TILE_REGULARITY,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = onContainer,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Insights,
                    contentDescription = null,
                    tint = onContainer,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
            }
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = StatisticsEmptyCopy.TILE_REGULARITY_VALUE,
                    style = AppType.statValue(if (compact) 28.sp else 34.sp),
                    color = onContainer
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = StatisticsEmptyCopy.TILE_INSUFFICIENT,
                    style = MaterialTheme.typography.labelMedium,
                    color = extendedColors.onPrimaryContainerSupporting,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))
            GhostSegments(
                count = 5,
                color = onContainer.copy(alpha = 0.38f),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))
            Text(
                text = StatisticsEmptyCopy.TILE_REGULARITY_BODY,
                style = MaterialTheme.typography.labelSmall,
                color = extendedColors.onPrimaryContainerSupporting
            )
        }
    }
}

@Composable
private fun AverageCycleGhostTile(modifier: Modifier = Modifier, compact: Boolean = false) {
    val onContainer = MaterialTheme.colorScheme.onTertiaryContainer
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(if (compact) 12.dp else 14.dp)) {
            Icon(
                imageVector = Icons.Rounded.Repeat,
                contentDescription = null,
                tint = onContainer,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
            Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))
            Text(
                text = StatisticsEmptyCopy.TILE_AVERAGE,
                style = MaterialTheme.typography.labelMedium,
                color = onContainer
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "—",
                    style = AppType.statValue(if (compact) 22.sp else 26.sp),
                    color = onContainer
                )
                Text(
                    text = " 天",
                    style = MaterialTheme.typography.labelLarge,
                    color = onContainer,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))
            GhostBars(
                fractions = listOf(0.45f, 0.72f, 0.58f, 0.9f, 0.5f),
                color = onContainer.copy(alpha = 0.32f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 18.dp else 24.dp)
            )
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))
            Text(
                text = StatisticsEmptyCopy.TILE_AVERAGE_BODY,
                style = MaterialTheme.typography.labelSmall,
                color = onContainer
            )
        }
    }
}

@Composable
private fun SymptomMoodGhostTile(modifier: Modifier = Modifier, compact: Boolean = false) {
    val track = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(if (compact) 12.dp else 14.dp)) {
            Icon(
                imageVector = Icons.Rounded.Mood,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
            Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))
            Text(
                text = StatisticsEmptyCopy.TILE_SYMPTOM,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "—",
                style = AppType.statValue(if (compact) 22.sp else 26.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)) {
                GhostTrack(color = extendedColors.moodCalm, track = track)
                GhostTrack(color = extendedColors.moodHappy, track = track)
                GhostTrack(color = extendedColors.moodAnxious, track = track)
            }
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))
            Text(
                text = StatisticsEmptyCopy.TILE_SYMPTOM_BODY,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GhostSegments(
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(count) {
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
            ) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(size.height / 2f),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(5.dp.toPx(), 4.dp.toPx())
                        )
                    )
                )
            }
        }
    }
}

@Composable
private fun GhostBars(
    fractions: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barWidth = 8.dp.toPx()
        val gap = 8.dp.toPx()
        val totalWidth = barWidth * fractions.size + gap * (fractions.size - 1)
        val startX = (size.width - totalWidth) / 2f
        fractions.forEachIndexed { index, fraction ->
            val barHeight = (size.height * fraction).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = color,
                topLeft = Offset(startX + index * (barWidth + gap), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
    }
}

@Composable
private fun GhostTrack(color: Color, track: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
        ) {
            drawRoundRect(
                color = track,
                topLeft = Offset(0f, 1.dp.toPx()),
                size = Size(size.width, size.height - 2.dp.toPx()),
                cornerRadius = CornerRadius(size.height / 2f),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(4.dp.toPx(), 4.dp.toPx())
                    )
                )
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 共用：自适应空态骨架 + 文案块 + 主 CTA + 入场
// ---------------------------------------------------------------------------

@Composable
private fun EmptyStateLayout(
    copyDensity: String,
    eyebrow: String,
    title: String,
    accent: String,
    body: String,
    modifier: Modifier = Modifier,
    visual: @Composable (compactHeight: Boolean) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
    ) {
        val viewportHeight = maxHeight
        val wide = maxWidth >= ContentWidthPolicy.DashboardWideMinContentWidth
        val compactHeight = maxHeight < 480.dp
        if (wide) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(40.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).widthIn(max = 420.dp)) {
                        EmptyTextBlock(
                            copyDensity = copyDensity,
                            eyebrow = eyebrow,
                            title = title,
                            accent = accent,
                            body = body,
                            titleSize = 34.sp,
                            centered = false
                        )
                        Spacer(modifier = Modifier.height(28.dp))
                        PrimaryCta(modifier = Modifier.fillMaxWidth())
                    }
                    Box(modifier = Modifier.weight(1f).widthIn(max = WideVisualMaxWidth)) {
                        visual(compactHeight)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(
                        horizontal = ScreenPadding,
                        vertical = if (compactHeight) 12.dp else 20.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = PhoneContentMaxWidth)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EmptyTextBlock(
                        copyDensity = copyDensity,
                        eyebrow = eyebrow,
                        title = title,
                        accent = accent,
                        body = body,
                        titleSize = 32.sp,
                        centered = true
                    )
                    Spacer(modifier = Modifier.height(if (compactHeight) 16.dp else 22.dp))
                    visual(compactHeight)
                    Spacer(modifier = Modifier.height(if (compactHeight) 16.dp else 22.dp))
                    PrimaryCta(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun EmptyTextBlock(
    copyDensity: String,
    eyebrow: String,
    title: String,
    accent: String,
    body: String,
    titleSize: TextUnit,
    centered: Boolean
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    Column(horizontalAlignment = alignment) {
        if (copyDensity != "headline") {
            EmptyStateLabel(text = eyebrow)
            Spacer(modifier = Modifier.height(8.dp))
        }
        Text(
            text = buildAnnotatedString {
                append(title)
                append("\n")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                    append(accent)
                }
            },
            style = AppType.historyPageTitle(titleSize),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.semantics { heading() }
        )
        if (copyDensity == "full") {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.widthIn(max = 350.dp)
            )
        }
    }
}


@Composable
private fun PrimaryCta(modifier: Modifier = Modifier) {
    Button(
        onClick = {},
        shape = CircleShape,
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.home_cta_record),
            style = AppType.flowCta()
        )
    }
}

@Composable
private fun rememberEnterProgress(): Float {
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(
        targetValue = if (entered || reducedMotion) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "statisticsEmptyEnter"
    )
    return progress
}

private fun Modifier.enterEffect(entered: Float, delay: Float): Modifier = graphicsLayer {
    val progress = ((entered - delay) / (1f - delay)).coerceIn(0f, 1f)
    alpha = progress
    translationY = (1f - progress) * 18.dp.toPx()
}

private fun smoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (index in 0 until points.lastIndex) {
        val p0 = points[(index - 1).coerceAtLeast(0)]
        val p1 = points[index]
        val p2 = points[index + 1]
        val p3 = points[(index + 2).coerceAtMost(points.lastIndex)]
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

// ---------------------------------------------------------------------------
// Android Studio @Preview
// ---------------------------------------------------------------------------

@Preview(name = "现状 · 浅色", widthDp = 393, heightDp = 970, showBackground = true)
@Composable
private fun BeforeLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "before")
    }
}

@Preview(
    name = "A · 生长线 · 浅色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun GrowthLineLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "a")
    }
}

@Preview(
    name = "A · 生长线 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun GrowthLineDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        StatisticsEmptyDesignPreview(variant = "a")
    }
}

@Preview(name = "B · 解锁阶梯 · 浅色", widthDp = 393, heightDp = 970, showBackground = true)
@Composable
private fun UnlockLadderLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "b")
    }
}

@Preview(
    name = "B · 解锁阶梯 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun UnlockLadderDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        StatisticsEmptyDesignPreview(variant = "b")
    }
}

@Preview(name = "C · 数据瓦片 · 浅色", widthDp = 393, heightDp = 970, showBackground = true)
@Composable
private fun DataTilesLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "c")
    }
}

@Preview(
    name = "C · 数据瓦片 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun DataTilesDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        StatisticsEmptyDesignPreview(variant = "c")
    }
}

@Preview(name = "A · 精简（只留标题 + 中等卡片）", widthDp = 393, heightDp = 970, showBackground = true)
@Composable
private fun GrowthLineLeanPreview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "a", copyDensity = "lean")
    }
}

@Preview(name = "A · 极简（标题 + 纯图表卡）", widthDp = 393, heightDp = 970, showBackground = true)
@Composable
private fun GrowthLineHeadlinePreview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "a", copyDensity = "headline")
    }
}

@Preview(name = "A · 宽窗（平板 1000×800）", widthDp = 1000, heightDp = 800, showBackground = true)
@Composable
private fun GrowthLineWidePreview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "a")
    }
}

@Preview(name = "A · 横屏（844×390）", widthDp = 844, heightDp = 390, showBackground = true)
@Composable
private fun GrowthLineLandscapePreview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "a")
    }
}

@Preview(
    name = "A · 系统字号 2×",
    widthDp = 393,
    heightDp = 970,
    fontScale = 2f,
    showBackground = true
)
@Composable
private fun GrowthLineFont2Preview() {
    PeriodVibeTheme(darkTheme = false) {
        StatisticsEmptyDesignPreview(variant = "a")
    }
}
