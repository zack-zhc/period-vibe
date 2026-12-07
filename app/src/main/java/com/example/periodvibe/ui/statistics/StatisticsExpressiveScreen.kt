package com.example.periodvibe.ui.statistics

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.ConnectedButtonGroup
import com.example.periodvibe.ui.components.ContentWidthPolicy
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.ui.components.EmptyStateLabel
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalTopBarInset
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.isCompactHeightWindow
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.home.RecordSheetM3
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// ============================================================================
// 分析页 · Material 3 Expressive 版（旧 iOS 版及其图表/卡片已删除）。
//
// 这不是"给旧页换圆角"，而是把信息结构、组件语义与自适应一起换成 M3：
// 1. 顶栏用 M3 的 LargeFlexibleTopAppBar（大标题 + 副标题随滚动收起），
//    页面动作收进 M3 DropdownMenu；矮窗（横屏手机等）降级为单行 TopAppBar。
// 2. 规律性 hero 是全页唯一的高饱和容器（primaryContainer）：大字号评分、
//    5 段刻度、样本量徽标——颜色 + 字号 + 容器三种杠杆共同建立首屏优先级。
// 3. 指标从 4 张卡收成一张"数据卡"（竖屏 2×2 / 宽屏 1×4），用分隔线分组，
//    避免"每一块都包一张卡"的模板感。
// 4. 范围切换用 connected button group（单选语义、选中项形变为全圆胶囊，不影响相邻按钮）。
// 5. 趋势图重画为 M3 折线：圆滑曲线 + 主色渐变面积 + 正常范围带 + 平均虚线；
//    分类同时由图例文字与纵轴刻度表达，不只靠颜色。
// 6. 症状频率用 M3 的 LinearProgressIndicator（圆头比例条，密集数据里长度可比较）；
//    情绪分布 = 堆叠比例条 + 图例行；两卡共用同一时间区间。
// 7. 自适应：宽度断点与上限统一读 ContentWidthPolicy（内容宽口径，与历史/设置同一张表）：
//    宽窗重排（指标 1×4、症状/情绪并排、图表加高）不设页宽上限，双栏合计超过可读上限
//    才限宽居中，窄窗单列按阅读列宽 640dp；矮窗判定读 isCompactHeightWindow()
//    （WSC 高度 Compact，<480dp），纵向度量压缩，优先保证一屏能读到结论。
// 8. 无障碍：可点区 ≥48dp；装饰图形不进读屏（clearAndSetSemantics）；
//    图表有整体描述、读数与图例都是真实文字；不写死文本高度（支持字体放大）；
//    深浅色两套主题全部走语义角色。
// ============================================================================

// 数据点范围：默认"最近12个"，点数不足时回落到"全部"
private const val DEFAULT_RANGE_COUNT = 12
private const val MIN_POINTS_FOR_RANGE_SWITCH = 6
private const val MIN_POINTS_FOR_REGULARITY = 3

// 规律性五级 → 5 段刻度的实心段数
private val RegularitySegments = mapOf(
    CycleStatistics.RegularityScore.VERY_REGULAR to 5,
    CycleStatistics.RegularityScore.REGULAR to 4,
    CycleStatistics.RegularityScore.SOMEWHAT_REGULAR to 3,
    CycleStatistics.RegularityScore.IRREGULAR to 2,
    CycleStatistics.RegularityScore.VERY_IRREGULAR to 1
)

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun StatisticsExpressiveScreen(
    // 本页是底栏的顶部级 tab（无可返回的上级页）：默认不出返回钮；
    // 传非空回调时按"压栈子页面"渲染，供需要时复用
    onNavigateBack: (() -> Unit)? = null,
    // 顶栏 3 点菜单里的"设置"：与首页/日历同一路径（设置作为子页面压栈）
    onNavigateToSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.statisticsData.collectAsStateWithLifecycle()
    val showRecordSheet by viewModel.showRecordSheet.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

        StatisticsExpressiveScaffold(
            uiState = uiState,
            onNavigateBack = onNavigateBack,
            onNavigateToSettings = onNavigateToSettings,
            onRecordClick = { viewModel.showRecordSheet() },
            snackbarHostState = snackbarHostState,
            modifier = modifier
        )

    if (showRecordSheet) {
        // 空态"去记录"：就地弹记录弹窗（与首页/历史/日历同一张 M3 RecordSheetM3）。
        // 空态必然还没有任何周期 → hasCurrentCycle = false，保存走 AUTO 模式；
        // 统计是 Flow 订阅，落库后本页自动从空态切到有数据，不需要跳回首页
        RecordSheetM3(
            hasCurrentCycle = false,
            onDismiss = { viewModel.hideRecordSheet() },
            onSave = { date, flowLevel, symptoms, mood, note ->
                viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatisticsExpressiveScaffold(
    uiState: StatisticsUiState,
    onNavigateBack: (() -> Unit)?,
    onNavigateToSettings: () -> Unit,
    onRecordClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val compactHeight = isCompactHeightWindow()
    // 矮窗的单行顶栏用 pinned：exitUntilCollapsed 在"本身就已是收起态"的小顶栏上
    // 会整条随滚动移出屏幕，页面失去标题、内容还会钻到状态栏下面
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior: TopAppBarScrollBehavior = if (compactHeight) {
        TopAppBarDefaults.pinnedScrollBehavior(topAppBarState)
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    }
    // 大屏 chrome（顶部悬浮胶囊）是整窗浮层：页面顶栏要让到胶囊下沿，
    // 否则大标题会与胶囊同排（与设置根页同一条规则）
    val topBarExtraTop = statisticsTopBarExtraTop()
    val title = stringResource(R.string.stat_title)
    var menuExpanded by remember { mutableStateOf(false) }
    // 空态才铺的品牌色洗光：顶栏容器随之透明，否则洗光会在标题栏下缘切出一条硬边。
    // 有数据 / 加载 / 错误态 alpha = 0，页面仍是纯 surface（与历史页空态同一套做法）。
    val emptyState = uiState is StatisticsUiState.Success && !uiState.hasData
    val emptyWash by animateFloatAsState(
        targetValue = if (emptyState) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "statisticsEmptyWash"
    )
    val darkTheme = isDarkTheme()
    val pageSurfaceColor = MaterialTheme.colorScheme.surface
    val washPrimary = MaterialTheme.colorScheme.primary
    val washTertiary = MaterialTheme.colorScheme.tertiary
    val appBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
    )

    // 顶栏动作：只有"设置"。它是导航 / 次级动作，不应该做成页内 CTA。
    // 用 M3 的 DropdownMenu 而不是自绘悬浮菜单——锚点、焦点、返回键关闭都由组件承担
    val appBarActions: @Composable RowScope.() -> Unit = {
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.home_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                AppMenuItem(
                    text = stringResource(R.string.set_title),
                    leadingIcon = Icons.Rounded.Settings,
                    onClick = {
                        menuExpanded = false
                        onNavigateToSettings()
                    }
                )
            }
        }
    }

    val navigationIcon: @Composable () -> Unit = {
        if (onNavigateBack != null) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.stat_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .drawBehind {
                drawRect(pageSurfaceColor)
                if (emptyWash > 0f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                washPrimary.copy(
                                    alpha = (if (darkTheme) 0.15f else 0.10f) * emptyWash
                                ),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, 0f),
                            radius = size.width * 1.05f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                washTertiary.copy(
                                    alpha = (if (darkTheme) 0.09f else 0.05f) * emptyWash
                                ),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.94f, size.height * 0.66f),
                            radius = size.width * 0.72f
                        )
                    )
                }
            },
        containerColor = Color.Transparent,
        // 底部 inset 并进 Scaffold：滚动体让位、内容可滑到玻璃底栏上沿之下
        contentWindowInsets = bottomBarContentWindowInsets(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (compactHeight) {
                // 矮窗：单行顶栏。M3 的大标题栏在紧凑高度下会把正文挤到导航条下面
                TopAppBar(
                    title = {
                        Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = navigationIcon,
                    actions = appBarActions,
                    colors = appBarColors,
                    scrollBehavior = scrollBehavior,
                    modifier = Modifier.padding(top = topBarExtraTop)
                )
            } else {
                LargeFlexibleTopAppBar(
                    // 标题/副标题不覆盖 style：组件自己按展开/收起插值文本样式
                    title = {
                        Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    subtitle = {
                        Text(
                            text = stringResource(R.string.stat_large_sub),
                            // 显式给色：默认副标题走 onSurfaceVariant，本主题该角色
                            // 是 60% 标签色，压在 surface 上不足 4.5:1
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = navigationIcon,
                    actions = appBarActions,
                    colors = appBarColors,
                    scrollBehavior = scrollBehavior,
                    modifier = Modifier.padding(top = topBarExtraTop)
                )
            }
        }
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        Box(modifier = Modifier.fillMaxSize()) {
            when (uiState) {
                is StatisticsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalCutoutInsets(),
                        contentAlignment = Alignment.Center
                    ) {
                        // M3 Expressive 的形变加载指示器（与设置根页同款）
                        LoadingIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                is StatisticsUiState.Success -> {
                    if (uiState.hasData) {
                        StatisticsExpressiveContent(
                            state = uiState,
                            topInset = topInset,
                            bottomInset = bottomInset
                        )
                    } else {
                        StatisticsExpressiveEmptyState(
                            topInset = topInset,
                            bottomInset = bottomInset,
                            onRecordClick = onRecordClick
                        )
                    }
                }
            }
        }
    }
}

/**
 * 顶部 chrome 占位：宽屏已改为左侧导航轨，顶部不再有悬浮胶囊（恒为 0）。
 * 与其它页一样读 [LocalTopBarInset]。
 */
@Composable
private fun statisticsTopBarExtraTop(): Dp = LocalTopBarInset.current

// ============================================================================
// 有数据的内容：单列瀑布流（≤719dp）/ 宽窗重排（≥720dp）
// ============================================================================

@Composable
private fun StatisticsExpressiveContent(
    state: StatisticsUiState.Success,
    topInset: Dp,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    // 范围切换为纯 UI 状态：默认"最近12个"，点数不足时回落到"全部"
    var range by rememberSaveable {
        mutableStateOf(
            if (state.trendPoints.size > DEFAULT_RANGE_COUNT) TrendRange.LAST_12 else TrendRange.ALL
        )
    }
    val visiblePoints = remember(state.trendPoints, range) {
        range.count?.let { state.trendPoints.takeLast(it) } ?: state.trendPoints
    }
    // 症状/情绪统计与趋势图共用区间：以第 N 新周期的起始日为日期下限
    val visibleRecords = remember(state.dailyRecords, state.trendPoints, range) {
        val cutoff = state.trendPoints.symptomRangeStartDate(range)
        if (cutoff == null) {
            state.dailyRecords
        } else {
            state.dailyRecords.filter { !it.date.isBefore(cutoff) }
        }
    }
    val showRange = state.trendPoints.size > MIN_POINTS_FOR_RANGE_SWITCH

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // 内容宽断点（= 已扣左侧导航轨的可用宽）决定"换布局还是换列"，阈值统一在
        // ContentWidthPolicy；窗口形态归 AppFormFactor，这里不再另写窗口断点。
        val wide = maxWidth >= ContentWidthPolicy.DashboardWideMinContentWidth
        // 展开档：双栏（左摘要 / 右明细），宽窗承担"对照"而不只是"拉宽"
        val twoPane = maxWidth >= ContentWidthPolicy.DashboardTwoPaneMinContentWidth
        // 矮窗（手机横屏 / 分屏）纵向压缩：横屏不是"把竖屏拉宽"，一屏读得到结论更重要
        val compactHeight = isCompactHeightWindow()
        val horizontalPadding = if (maxWidth >= 600.dp) 24.dp else 16.dp
        // 宽窗单列不设页宽上限：多出来的宽度用于重排（指标 1×4 / 两卡并排 / 图表加高），
        // 不做"把手机版拉宽"；只有双栏合计超过可读上限时才限宽居中。
        val contentWidthModifier = when {
            twoPane -> Modifier.widthIn(max = ContentWidthPolicy.DashboardTwoPaneMaxWidth)
            wide -> Modifier
            else -> Modifier.widthIn(max = ContentWidthPolicy.ReadingMaxWidth)
        }
        val itemSpacing = when {
            compactHeight -> 12.dp
            wide -> 20.dp
            else -> 16.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // 横向挖孔在内容列消费，顶栏材质通栏贴齐屏边
                .horizontalCutoutInsets(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = contentWidthModifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .padding(top = topInset + 8.dp, bottom = bottomInset + 32.dp),
                verticalArrangement = Arrangement.spacedBy(itemSpacing)
            ) {
                if (twoPane) {
                    // 展开档（≥1000dp）：双栏分工——左 = 全量摘要（规律性 + 指标），
                    // 右 = 与"时间范围"联动的明细（趋势 + 症状 + 情绪）。
                    // 宽窗因此不是把手机版拉宽，而是让摘要与明细同时可对照
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.width(380.dp),
                            verticalArrangement = Arrangement.spacedBy(itemSpacing)
                        ) {
                            RegularityHeroCard(
                                state = state,
                                wide = false,
                                compactHeight = compactHeight
                            )
                            MetricSummaryCard(
                                state = state,
                                columns = 2,
                                compactHeight = compactHeight
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(itemSpacing)
                        ) {
                            TrendSection(
                                points = visiblePoints,
                                averageCycleLength = state.statistics.averageCycleLength,
                                range = range,
                                onRangeChange = { range = it },
                                showRange = showRange,
                                wide = false,
                                compactHeight = compactHeight
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                                verticalAlignment = Alignment.Top
                            ) {
                                SymptomStatsCard(
                                    records = visibleRecords,
                                    modifier = Modifier.weight(1f)
                                )
                                MoodStatsCard(
                                    records = visibleRecords,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    // 1. 规律性 hero：全页唯一的强表达
                    RegularityHeroCard(
                        state = state,
                        wide = wide,
                        compactHeight = compactHeight
                    )

                    // 2. 关键指标：竖屏 2×2 / 中宽屏 1×4 的一整张数据卡
                    MetricSummaryCard(
                        state = state,
                        columns = if (wide) 4 else 2,
                        compactHeight = compactHeight
                    )

                    // 3. 范围 + 趋势（M3 折线，点按/横向拖动选中）
                    TrendSection(
                        points = visiblePoints,
                        averageCycleLength = state.statistics.averageCycleLength,
                        range = range,
                        onRangeChange = { range = it },
                        showRange = showRange,
                        wide = wide,
                        compactHeight = compactHeight
                    )

                    // 4. 症状 / 情绪：宽屏并排（同一区间，方便对照）
                    if (wide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                            verticalAlignment = Alignment.Top
                        ) {
                            SymptomStatsCard(
                                records = visibleRecords,
                                modifier = Modifier.weight(1f)
                            )
                            MoodStatsCard(
                                records = visibleRecords,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        SymptomStatsCard(records = visibleRecords)
                        MoodStatsCard(records = visibleRecords)
                    }
                }
            }
        }
    }
}

// ============================================================================
// 规律性 hero（primaryContainer）
// ============================================================================

@Composable
private fun RegularityHeroCard(
    state: StatisticsUiState.Success,
    wide: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val sufficient = state.validCycleCount >= MIN_POINTS_FOR_REGULARITY
    // 数据不足时不用高饱和容器：没有结论就不该占据"最重要"的位置
    val containerColor = if (sufficient) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (sufficient) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val supportingColor = contentColor.copy(alpha = 0.78f)
    val segments = if (sufficient) RegularitySegments[state.statistics.regularityScore] ?: 3 else 0

    Surface(
        shape = CardShape,
        color = containerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (wide) 28.dp else 24.dp,
                vertical = when {
                    compactHeight -> 18.dp
                    wide -> 28.dp
                    else -> 24.dp
                }
            )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stat_regularity_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = supportingColor
                )
                if (sufficient) {
                    // 样本量徽标：告诉用户这个结论建立在多少周期上（非交互，不是 chip）
                    Surface(
                        shape = CircleShape,
                        color = contentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.stat_hero_basis_format,
                                state.validCycleCount
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (sufficient) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = when {
                                compactHeight -> 4.dp
                                wide -> 14.dp
                                else -> 10.dp
                            }
                        ),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = stringResource(state.statistics.regularityScore.displayNameRes()),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = when {
                                compactHeight -> 32.sp
                                wide -> 44.sp
                                else -> 40.sp
                            },
                            lineHeight = when {
                                compactHeight -> 36.sp
                                wide -> 50.sp
                                else -> 46.sp
                            },
                            letterSpacing = (-0.8).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    // 数值化同一结论（非颜色表达）：读屏与色觉差异用户都能拿到"4 / 5"
                    Text(
                        text = stringResource(
                            R.string.stat_regularity_score_format,
                            segments,
                            5
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = supportingColor
                    )
                }
                val average = state.avgCycleLength
                    ?: state.statistics.averageCycleLength.roundToInt()
                val deviation = state.statistics.cycleLengthStandardDeviation
                Text(
                    text = stringResource(
                        R.string.stat_regularity_meta,
                        average,
                        (average - deviation).roundToInt().coerceAtLeast(1),
                        (average + deviation).roundToInt()
                    ),
                    style = if (compactHeight) {
                        MaterialTheme.typography.bodySmall
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = supportingColor,
                    modifier = Modifier.padding(top = if (compactHeight) 2.dp else 6.dp)
                )
            } else {
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient),
                    style = MaterialTheme.typography.headlineSmall,
                    color = contentColor,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            RegularityMeter(
                filledSegments = segments,
                activeColor = contentColor,
                trackColor = contentColor.copy(alpha = 0.16f),
                modifier = Modifier.padding(
                    top = when {
                        compactHeight -> 10.dp
                        wide -> 22.dp
                        else -> 18.dp
                    }
                )
            )
        }
    }
}

/**
 * 5 段规律性刻度：每段是一枚胶囊。颜色随数据变化做一次短过渡（不是持续动画），
 * 状态同时由 hero 的文字（"规律"、"4 / 5"）表达，因此刻度本身对读屏是装饰。
 */
@Composable
private fun RegularityMeter(
    filledSegments: Int,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            // 刻度不必跟着宽窗拉成"进度条"：限制在一档舒适的宽度内
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(5) { index ->
            val target = if (index < filledSegments) activeColor else trackColor
            val color by animateColorAsState(
                targetValue = target,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "regularitySegment$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

// ============================================================================
// 关键指标：一张卡 + 分隔线（竖屏 2×2 / 宽屏 1×4）
// ============================================================================

private data class MetricItem(
    val label: String,
    val value: String,
    val unit: String?,
    val accent: Color
)

@Composable
private fun MetricSummaryCard(
    state: StatisticsUiState.Success,
    columns: Int,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val unitDays = stringResource(R.string.history_unit_days)
    val unitDay = stringResource(R.string.history_unit_day)
    fun dayUnitFor(count: Int?): String? = count?.let { if (it == 1) unitDay else unitDays }
    val rangeText = if (state.longestCycle != null && state.shortestCycle != null) {
        "${state.shortestCycle}–${state.longestCycle}"
    } else {
        "--"
    }
    val metrics = listOf(
        MetricItem(
            label = stringResource(R.string.history_total_cycles),
            value = "${state.totalCycles}",
            unit = null,
            accent = MaterialTheme.colorScheme.primary
        ),
        MetricItem(
            label = stringResource(R.string.history_avg_cycle),
            value = state.avgCycleLength?.toString() ?: "--",
            unit = dayUnitFor(state.avgCycleLength),
            accent = MaterialTheme.colorScheme.secondary
        ),
        MetricItem(
            label = stringResource(R.string.history_avg_period),
            value = state.avgPeriodLength?.toString() ?: "--",
            unit = dayUnitFor(state.avgPeriodLength),
            accent = MaterialTheme.colorScheme.tertiary
        ),
        MetricItem(
            label = stringResource(R.string.history_cycle_range),
            value = rangeText,
            unit = dayUnitFor(state.longestCycle),
            accent = MaterialTheme.colorScheme.outline
        )
    )
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.stat_metrics_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = if (compactHeight) 16.dp else 20.dp,
                    bottom = 4.dp
                )
            )
            if (columns >= 4) {
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    metrics.forEachIndexed { index, metric ->
                        if (index > 0) {
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                color = dividerColor
                            )
                        }
                        MetricCell(
                            metric = metric,
                            compactHeight = compactHeight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column {
                    metrics.chunked(2).forEachIndexed { rowIndex, rowMetrics ->
                        if (rowIndex > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                color = dividerColor
                            )
                        }
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            rowMetrics.forEachIndexed { index, metric ->
                                if (index > 0) {
                                    VerticalDivider(
                                        modifier = Modifier.fillMaxHeight(),
                                        color = dividerColor
                                    )
                                }
                                MetricCell(
                                    metric = metric,
                                    compactHeight = compactHeight,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCell(
    metric: MetricItem,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    // 说明文字用 onSurface 的透明度档：本主题的 onSurfaceVariant 是 60% 标签色，
    // 12sp 小字压在卡面上不到 4.5:1，这里按无障碍要求收紧
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = if (compactHeight) 72.dp else 88.dp)
            .padding(
                horizontal = 20.dp,
                vertical = if (compactHeight) 12.dp else 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 色点是分类提示（装饰），标签文字本身已经说明是哪一项
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(metric.accent)
            )
            Text(
                text = metric.label,
                style = MaterialTheme.typography.labelMedium,
                color = supportingColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = metric.value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (compactHeight) 26.sp else 30.sp,
                    lineHeight = if (compactHeight) 30.sp else 34.sp,
                    letterSpacing = (-0.6).sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (metric.unit != null) {
                Text(
                    text = metric.unit,
                    style = MaterialTheme.typography.labelLarge,
                    color = supportingColor,
                    modifier = Modifier.padding(start = 4.dp, bottom = 3.dp)
                )
            }
        }
    }
}

// ============================================================================
// 范围 + 趋势
// ============================================================================

@Composable
private fun TrendSection(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    range: TrendRange,
    onRangeChange: (TrendRange) -> Unit,
    showRange: Boolean,
    wide: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 12.dp)
    ) {
        if (wide) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                TrendHeader(modifier = Modifier.weight(1f))
                if (showRange) {
                    RangeSelector(
                        range = range,
                        onRangeChange = onRangeChange,
                        modifier = Modifier.widthIn(max = 420.dp)
                    )
                }
            }
        } else {
            TrendHeader()
            if (showRange) {
                RangeSelector(range = range, onRangeChange = onRangeChange)
            }
        }
        TrendCard(
            points = points,
            averageCycleLength = averageCycleLength,
            wide = wide,
            compactHeight = compactHeight
        )
    }
}

@Composable
private fun TrendHeader(modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.stat_trend_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.stat_trend_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun RangeSelector(
    range: TrendRange,
    onRangeChange: (TrendRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        TrendRange.LAST_6 to R.string.stat_range_last_6,
        TrendRange.LAST_12 to R.string.stat_range_last_12,
        TrendRange.ALL to R.string.stat_range_all
    )
    val selectedIndex = options.indexOfFirst { it.first == range }.coerceAtLeast(0)
    // 限宽：双栏明细栏很宽时，分段控件不该被拉成三段巨型按钮
    Column(modifier = modifier.widthIn(max = 480.dp).fillMaxWidth()) {
        Text(
            text = stringResource(R.string.stat_range_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        ConnectedButtonGroup(
            options = options.map { stringResource(it.second) },
            selectedIndex = selectedIndex,
            onSelect = { index -> onRangeChange(options[index].first) }
        )
    }
}

@Composable
private fun TrendCard(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    wide: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (wide) 24.dp else 20.dp,
                vertical = when {
                    compactHeight -> 16.dp
                    wide -> 24.dp
                    else -> 20.dp
                }
            )
        ) {
            if (points.isEmpty()) {
                // 只有 1 个周期：没有趋势可画，解释"为什么还没有"而不是画一张空图
                Text(
                    text = stringResource(R.string.stat_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = supportingColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
                return@Column
            }

            var selectedIndex by remember(points) { mutableStateOf(points.lastIndex) }
            val displayIndex = selectedIndex.coerceIn(0, points.lastIndex)
            val displayPoint = points[displayIndex]
            val locale = LocalConfiguration.current.locales[0]
            val dateFormatter: DateTimeFormatter =
                remember(locale) { AppDateFormats.monthDayFormatter(locale) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayPoint.startDate.format(dateFormatter),
                        style = MaterialTheme.typography.labelLarge,
                        color = supportingColor
                    )
                    Text(
                        text = stringResource(
                            R.string.stat_selected_days,
                            displayPoint.cycleLength
                        ),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = when {
                                compactHeight -> 30.sp
                                wide -> 38.sp
                                else -> 34.sp
                            },
                            lineHeight = when {
                                compactHeight -> 34.sp
                                wide -> 42.sp
                                else -> 38.sp
                            },
                            letterSpacing = (-0.7).sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                // 平均值参照：中性容器，不抢 hero 的颜色，也不冒充"目标值"
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = stringResource(
                            R.string.stat_trend_avg_format,
                            averageCycleLength.roundToInt()
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = supportingColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            ExpressiveCycleTrendChart(
                points = points,
                averageCycleLength = averageCycleLength,
                selectedIndex = displayIndex,
                onSelectedIndexChange = { selectedIndex = it },
                chartContentDescription = stringResource(R.string.stat_chart_description),
                chartHeight = when {
                    compactHeight -> 170.dp
                    wide -> 240.dp
                    else -> 200.dp
                },
                modifier = Modifier.padding(top = if (compactHeight) 8.dp else 12.dp)
            )

            // 灰色带不是装饰：它标出 21–35 天的常见区间（与分类图例互相解释）
            Text(
                text = stringResource(R.string.stat_chart_band_hint),
                style = MaterialTheme.typography.labelSmall,
                color = supportingColor,
                modifier = Modifier.padding(top = 4.dp)
            )

            TrendLegend(
                modifier = Modifier.padding(top = if (compactHeight) 6.dp else 10.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendLegend(modifier: Modifier = Modifier) {
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    // FlowRow：窄屏/大字号下图例换行，而不是被裁掉
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(
            color = MaterialTheme.colorScheme.primary,
            label = stringResource(R.string.stat_legend_normal),
            textColor = supportingColor
        )
        LegendDot(
            color = MaterialTheme.colorScheme.secondary,
            label = stringResource(R.string.stat_legend_short),
            textColor = supportingColor
        )
        LegendDot(
            color = MaterialTheme.colorScheme.tertiary,
            label = stringResource(R.string.stat_legend_long),
            textColor = supportingColor
        )
        LegendDash(
            label = stringResource(R.string.stat_legend_average),
            textColor = supportingColor
        )
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun LegendDash(
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(textColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1
        )
    }
}

// ============================================================================
// 症状统计卡（M3 比例条）
// ============================================================================

@Composable
private fun SymptomStatsCard(
    records: List<DailyRecord>,
    modifier: Modifier = Modifier
) {
    val stats = remember(records) { records.toSymptomStats() }
    val daysWithSymptoms = remember(records) { records.count { it.symptoms.isNotEmpty() } }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant

    StatsCard(
        title = stringResource(R.string.stat_symptom_title),
        supporting = if (records.isNotEmpty()) {
            buildString {
                append(pluralStringResource(R.plurals.stat_days_logged, records.size, records.size))
                append(" · ")
                append(
                    pluralStringResource(
                        R.plurals.stat_symptom_days,
                        daysWithSymptoms,
                        daysWithSymptoms
                    )
                )
            }
        } else {
            null
        },
        modifier = modifier
    ) {
        if (stats.isEmpty()) {
            StatsCardEmptyHint(text = stringResource(R.string.stat_symptom_empty))
        } else {
            val maxCount = stats.first().count
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                stats.forEach { stat ->
                    val target = if (maxCount > 0) {
                        (stat.count.toFloat() / maxCount).coerceIn(0.04f, 1f)
                    } else {
                        0f
                    }
                    // 范围切换时从当前长度平滑过渡（可中断），不是重新"长出来"
                    val fraction by animateFloatAsState(
                        targetValue = target,
                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                        label = "symptomBar"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = stringResource(stat.symptom.displayNameRes()),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.stat_occurrences_format,
                                    stat.count,
                                    stat.count
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = supportingColor
                            )
                        }
                        // 比例条承载"相对频率"的视觉比例，数字由上面的文本给出：
                        // 对读屏清空语义，避免把归一化比例误读成百分比
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clearAndSetSemantics {},
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round,
                            // 这是"比例条"不是"进度目标"：不画轨道末端那枚 stop 指示点，
                            // 否则会被读成"目标值"
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 情绪分布卡（堆叠比例条 + 图例）
// ============================================================================

@Composable
private fun MoodStatsCard(
    records: List<DailyRecord>,
    modifier: Modifier = Modifier
) {
    val stats = remember(records) { records.toMoodStats() }
    val daysWithMood = remember(records) { records.count { it.mood != null } }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant

    StatsCard(
        title = stringResource(R.string.stat_mood_title),
        supporting = if (daysWithMood > 0) {
            pluralStringResource(R.plurals.stat_mood_subtitle, daysWithMood, daysWithMood)
        } else {
            null
        },
        modifier = modifier
    ) {
        if (stats.isEmpty()) {
            StatsCardEmptyHint(text = stringResource(R.string.stat_mood_empty))
        } else {
            MoodDistributionBar(stats = stats)
            Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                stats.forEach { stat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(stat.mood.statsColor())
                        )
                        Text(
                            text = stat.mood.emoji(),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(stat.mood.displayNameRes()),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.stat_mood_legend_format,
                                stat.count,
                                stat.count,
                                (stat.ratio * 100).toInt()
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = supportingColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * 情绪堆叠比例条：每段是该情绪的占比，段与段之间留 2dp 呼吸。
 * 纯视觉元素，各段占比由图例文字承载（读屏读图例行即可）。
 */
@Composable
private fun MoodDistributionBar(stats: List<MoodStat>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        stats.forEach { stat ->
            Box(
                modifier = Modifier
                    .weight(stat.ratio.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(stat.mood.statsColor())
            )
        }
    }
}

// ============================================================================
// 卡片壳与空提示（分析页内共用）
// ============================================================================

@Composable
private fun StatsCard(
    title: String,
    supporting: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun StatsCardEmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 20.dp)
    )
}

// ============================================================================
// 空态：生长线
//
// 图形即说明：今天 = 实心锚点，虚线 = 趋势将来长成的样子，两个虚线节点分别标出
// 「满 1 个周期 / 满 3 个周期」——与趋势卡同一套语言，数据到达后只是把虚线填实。
// 文案只留两行标题 + 卡片标题/计数 + 节点标签，首屏一眼读得完。
// ============================================================================

@Composable
private fun StatisticsExpressiveEmptyState(
    topInset: Dp,
    bottomInset: Dp,
    onRecordClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entered = rememberStatisticsEmptyEnter()
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
    ) {
        val viewportHeight = maxHeight
        val wide = maxWidth >= ContentWidthPolicy.DashboardWideMinContentWidth
        val compactHeight = isCompactHeightWindow()
        if (wide) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight)
                    .padding(top = topInset + 20.dp, bottom = bottomInset + 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(40.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).widthIn(max = 420.dp)) {
                        EmptyStateLabel(text = stringResource(R.string.stat_empty_status))
                        Spacer(modifier = Modifier.height(12.dp))
                        StatisticsEmptyHeadline(centered = false, titleSize = 34.sp)
                        Spacer(modifier = Modifier.height(28.dp))
                        StatisticsEmptyCta(
                            onRecordClick = onRecordClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(modifier = Modifier.weight(1f).widthIn(max = 560.dp)) {
                        StatisticsEmptyTrendCard(
                            progress = entered,
                            compact = compactHeight,
                            modifier = Modifier.enterEffect(entered, delay = 0.1f)
                        )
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
                        start = 24.dp,
                        end = 24.dp,
                        top = topInset + if (compactHeight) 12.dp else 20.dp,
                        bottom = bottomInset + if (compactHeight) 12.dp else 20.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EmptyStateLabel(text = stringResource(R.string.stat_empty_status))
                    Spacer(modifier = Modifier.height(10.dp))
                    StatisticsEmptyHeadline(centered = true, titleSize = 32.sp)
                    Spacer(modifier = Modifier.height(if (compactHeight) 16.dp else 22.dp))
                    StatisticsEmptyTrendCard(
                        progress = entered,
                        compact = compactHeight,
                        modifier = Modifier.enterEffect(entered, delay = 0.1f)
                    )
                    Spacer(modifier = Modifier.height(if (compactHeight) 16.dp else 22.dp))
                    StatisticsEmptyCta(
                        onRecordClick = onRecordClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun StatisticsEmptyHeadline(centered: Boolean, titleSize: TextUnit) {
    Text(
        text = buildAnnotatedString {
            append(stringResource(R.string.stat_empty_headline_first))
            append("\n")
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                append(stringResource(R.string.stat_empty_headline_accent))
            }
        },
        style = AppType.statisticsPageTitle(titleSize),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun StatisticsEmptyCta(onRecordClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onRecordClick,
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
private fun StatisticsEmptyTrendCard(
    progress: Float,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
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
                Text(
                    text = stringResource(R.string.stat_trend_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.stat_empty_completed_cycles,
                            0,
                            0
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))
            StatisticsEmptyTrendChart(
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
                    text = stringResource(R.string.stat_empty_node_today),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.stat_empty_node_one_cycle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.stat_empty_node_three_cycles),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatisticsEmptyTrendChart(progress: Float, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLow
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val edge = 12.dp.toPx()
        val left = edge
        val right = size.width - edge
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
        val linePath = emptyTrendPath(nodes)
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

private fun emptyTrendPath(points: List<Offset>): Path {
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

@Composable
private fun rememberStatisticsEmptyEnter(): Float {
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

private fun Modifier.enterEffect(entered: Float, delay: Float = 0f): Modifier = graphicsLayer {
    val progress = ((entered - delay) / (1f - delay)).coerceIn(0f, 1f)
    alpha = progress
    translationY = (1f - progress) * 18.dp.toPx()
}

// ============================================================================
// 预览（手机 / 深色 / 宽窗 / 空态）
// ============================================================================

private fun expressivePreviewPoints(
    lengths: List<Int>,
    base: LocalDate
): List<CycleTrendPoint> = lengths.mapIndexed { index, length ->
    val start = if (index == 0) {
        base
    } else {
        base.plusDays(lengths.subList(0, index).sum().toLong())
    }
    CycleTrendPoint(
        startDate = start,
        cycleLength = length,
        category = classifyCycleLength(length)
    )
}

private fun expressivePreviewState(): StatisticsUiState.Success {
    val lengths = listOf(28, 30, 26, 33, 28, 22, 29, 31, 27, 28, 34, 29)
    val points = expressivePreviewPoints(lengths, LocalDate.of(2026, 3, 12))
    val symptoms = listOf(
        Symptom.CRAMPS,
        Symptom.FATIGUE,
        Symptom.HEADACHE,
        Symptom.BLOATING,
        Symptom.INSOMNIA
    )
    val moods = Mood.entries
    val records = (0 until 300).map { offset ->
        DailyRecord(
            id = offset.toLong() + 1,
            date = points.first().startDate.plusDays(offset.toLong()),
            cycleId = (offset / 28 + 1).toLong(),
            isPeriod = offset % 28 < 5,
            flowLevel = if (offset % 28 < 5) FlowLevel.MEDIUM else null,
            symptoms = if (offset % 3 == 0) {
                setOf(symptoms[offset % symptoms.size])
            } else {
                emptySet()
            },
            mood = if (offset % 2 == 0) moods[offset % moods.size] else null,
            note = null
        )
    }
    return StatisticsUiState.Success(
        trendPoints = points,
        statistics = CycleStatistics.fromCycleLengths(
            cycleLengths = lengths,
            periodLengths = lengths.map { 5 }
        ),
        totalCycles = lengths.size + 1,
        hasData = true,
        avgCycleLength = lengths.average().roundToInt(),
        longestCycle = lengths.max(),
        shortestCycle = lengths.min(),
        avgPeriodLength = 5,
        validCycleCount = lengths.size,
        dailyRecords = records
    )
}

@Preview(showBackground = true, name = "分析 · M3E")
@Composable
private fun StatisticsExpressivePreview() {
    PeriodVibeTheme {
        StatisticsExpressiveScaffold(
            uiState = expressivePreviewState(),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(
    showBackground = true,
    name = "分析 · M3E 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun StatisticsExpressiveDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        StatisticsExpressiveScaffold(
            uiState = expressivePreviewState(),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(
    showBackground = true,
    name = "分析 · M3E 宽窗",
    widthDp = 1000,
    heightDp = 800
)
@Composable
private fun StatisticsExpressiveWidePreview() {
    PeriodVibeTheme {
        StatisticsExpressiveScaffold(
            uiState = expressivePreviewState(),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(showBackground = true, name = "分析 · M3E 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun StatisticsExpressiveLandscapePreview() {
    PeriodVibeTheme {
        StatisticsExpressiveScaffold(
            uiState = expressivePreviewState(),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(showBackground = true, name = "分析 · M3E 空态")
@Composable
private fun StatisticsExpressiveEmptyPreview() {
    PeriodVibeTheme {
        StatisticsExpressiveScaffold(
            uiState = StatisticsUiState.Success(
                trendPoints = emptyList(),
                statistics = CycleStatistics.fromCycleLengths(
                    cycleLengths = emptyList(),
                    periodLengths = emptyList()
                ),
                totalCycles = 0,
                hasData = false
            ),
            onNavigateBack = null,
            onNavigateToSettings = {},
            onRecordClick = {},
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

/** 趋势图显示范围 */
enum class TrendRange(val count: Int?) {
    LAST_6(6),
    LAST_12(12),
    ALL(null)
}

