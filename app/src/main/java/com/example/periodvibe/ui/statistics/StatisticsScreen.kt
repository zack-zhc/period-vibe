package com.example.periodvibe.ui.statistics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.example.periodvibe.ui.glass.IosSegmented
import com.example.periodvibe.ui.components.StatTile
import com.example.periodvibe.ui.components.iosLargeTitleCollapse
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.ui.glass.AdaptiveSheet
import com.example.periodvibe.ui.glass.AppTopBarHeight
import com.example.periodvibe.ui.glass.FrostedTopBar
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.home.RecordBottomSheetContent
import com.example.periodvibe.ui.home.RecordSheetHeightFraction
import com.example.periodvibe.ui.glass.GlassAction
import com.example.periodvibe.ui.glass.GlassActionGroup
import com.example.periodvibe.ui.glass.GlassIconButton
import com.example.periodvibe.ui.glass.GlassMenu
import com.example.periodvibe.ui.glass.GlassMenuItem
import com.example.periodvibe.ui.glass.LocalPageHazeState
import com.example.periodvibe.ui.glass.NavGlassActionGap
import com.example.periodvibe.ui.glass.NavGlassActionIconSize
import com.example.periodvibe.ui.glass.NavGlassActionSize
import com.example.periodvibe.ui.glass.SheetDragHandleStyle
import com.example.periodvibe.ui.glass.GlassButtonVariant
import com.example.periodvibe.ui.glass.GlassButtonTone
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.SegPillDark
import com.example.periodvibe.ui.theme.SegPillLight
import com.example.periodvibe.ui.theme.SegTrackDark
import com.example.periodvibe.ui.theme.SegTrackLight
import com.example.periodvibe.ui.theme.SysIndigoDark
import com.example.periodvibe.ui.theme.SysIndigoLight
import com.example.periodvibe.ui.theme.SysOrangeDark
import com.example.periodvibe.ui.theme.SysOrangeLight
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.utils.AppDateFormats
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

// ============================================================================
// 分析页（Apple 风格重设计，design-preview/statistics-apple-preview.html）：
// 悬浮材质导航 + iOS 大标题收缩、规律性 hero 卡（主色洗色渐变 + 错峰弹出圆点）、
// 2×2 指标瓷砖、弹簧滑块分段控件、可擦洗趋势图、弹簧数据条症状/情绪卡。
// ============================================================================

// 卡片圆角随 StatisticsMetrics 机位变化（预览 .card 22 / .stat-tile 20 / .segmented 14）

// 数据点最小间距与图表范围默认档位
private const val DEFAULT_RANGE_COUNT = 12
private const val MIN_POINTS_FOR_REGULARITY = 3
private const val MIN_POINTS_FOR_RANGE_SWITCH = 6

// 规律性评分（五级）映射到 1-5 的实心圆点数
private val REGULARITY_DOTS = mapOf(
    CycleStatistics.RegularityScore.VERY_REGULAR to 5,
    CycleStatistics.RegularityScore.REGULAR to 4,
    CycleStatistics.RegularityScore.SOMEWHAT_REGULAR to 3,
    CycleStatistics.RegularityScore.IRREGULAR to 2,
    CycleStatistics.RegularityScore.VERY_IRREGULAR to 1
)

/** 趋势图显示范围 */
enum class TrendRange(val count: Int?) {
    LAST_6(6),
    LAST_12(12),
    ALL(null)
}

@OptIn(
    ExperimentalMaterial3WindowSizeClassApi::class,
    // AdaptiveSheet 的 ModalBottomSheet 外壳（记录抽屉）仍属实验 API
    ExperimentalMaterial3Api::class
)
@Composable
fun StatisticsScreen(
    // 本页是底部导航栏的顶部级 tab（无可返回的上级页）：默认不出返回钮。
    // 传非空回调时按"压栈子页面"渲染（顶栏左侧玻璃返回钮），供需要时复用
    onNavigateBack: (() -> Unit)? = null,
    // 顶栏 3 点菜单里的"设置"：与首页/日历同一路径（设置作为子页面压栈）
    onNavigateToSettings: () -> Unit = {},
    darkTheme: Boolean = isDarkTheme(),
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.statisticsData.collectAsStateWithLifecycle()
    // 空态（还没有足够周期）：顶栏那枚"去记录"的 + 只在空态出现（与历史页同一约定）
    val loadedState = uiState as? StatisticsUiState.Success
    val isEmpty = loadedState != null && !loadedState.hasData
    // 空态"去记录"抽屉：就地弹（与首页/历史/日历同一张记录抽屉），不再跳回首页
    val showRecordSheet by viewModel.showRecordSheet.collectAsStateWithLifecycle()
    // 保存失败提示（共享副作用组件，收值不收流）
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )
    // 记录抽屉按**整窗** WSC 取档（模态抽屉盖满全窗，与页面内容度量不是一套）
    val sheetWindowClass = calculateWindowSizeClass(LocalContext.current as android.app.Activity)
    val sheetMetrics = remember(sheetWindowClass) {
        StatisticsMetrics.forWindowSizeClass(sheetWindowClass)
    }
    // 滚动偏移同时驱动大标题收缩与导航材质渐显（预览 chromeTick）
    val scrollState = rememberScrollState()
    // iOS 橡皮筋过滚（共享组件）
    val rubberBand = rememberIosRubberBand(scrollState)
    // 玻璃件（返回钮 / 动作组 / 3 点圆钮 / 悬浮菜单）的采样源：本页滚动体
    // （见两个内容分支的 hazeSource）
    val hazeState = rememberHazeState()
    // 3 点悬浮菜单的展开态（页面常驻状态：收起态它就是顶栏右端那枚圆钮）
    var showOverflowMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        // 悬浮底栏占位并进内容 inset：滚动体 padding 自动让位，
        // 内容从玻璃下滚过、滚到末尾不被胶囊永久遮挡
        contentWindowInsets = bottomBarContentWindowInsets(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        // 顶部 inset 不再在外层裁掉：材质层与模糊带上延覆盖状态栏区，
        // 屏幕顶部与导航行成为同一条连续材质（消除两段底色之间的接缝）
        val topInset = paddingValues.calculateTopPadding()
        BoxWithConstraints(
            // edge-to-edge：底部 inset 交给滚动体 padding；横向挖孔不在这里消费——
            // 顶栏材质层得以通栏贴齐屏边（与历史页/日历页同款 inset 归属规则），
            // 改由各内容分支（双列 Box / 竖屏滚动列 / 空态 / 加载）自行消费
            modifier = Modifier.fillMaxSize()
        ) {
            // 机位度量按整窗 Material Window Size Class 取档（design-preview/statistics-adaptive-preview.html）：
            // 宽 Compact → 单列瀑布流；宽 Medium → 双列分工（左列摘要常驻 / 右列明细独立滚动）；
            // 宽 Expanded → 924 限宽居中双列；高 Compact → 纵向度量全压缩。
            // Activity 走系统默认销毁重建（manifest 无 configChanges），WSC 配置链路每次重建都新鲜。
            // BoxWithConstraints 保留只为 maxHeight：WideCompact 档内的超矮/基础/放松
            // 三小档按扣除顶栏后的可用高（布局派生）细分，与档位判定解耦
            val metrics = StatisticsMetrics.forWindowSizeClass(
                windowSizeClass = calculateWindowSizeClass(LocalContext.current as android.app.Activity),
                chromeFreeHeight = (maxHeight - topInset).coerceAtLeast(0.dp)
            )
            // 宽屏右列独立滚动体；左列摘要溢出时的兜底滚动体（竖屏不使用）。
            // 顶栏材质跟随两列中较大的滚动量渐显：任一列滚动都把裁剪线藏进材质带
            val rightScroll = rememberScrollState()
            val sideScroll = rememberScrollState()
            val rightBand = rememberIosRubberBand(rightScroll)
            val drivingScroll = if (metrics.isWide) rightScroll else scrollState
            val drivingBand = if (metrics.isWide) rightBand else rubberBand
            when (val state = uiState) {
                is StatisticsUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalCutoutInsets()
                            .padding(top = paddingValues.calculateTopPadding()),
                        contentAlignment = Alignment.Center
                    ) {
                        BloomLoadingIndicator()
                    }
                }
                is StatisticsUiState.Success -> {
                    if (state.hasData) {
                        StatisticsContent(
                            state = state,
                            isDark = darkTheme,
                            rubberBand = drivingBand,
                            scrollState = drivingScroll,
                            sideScrollState = sideScroll,
                            topInset = topInset,
                            // edge-to-edge：底部 inset 进滚动体 padding，内容可滑到屏幕底边
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            metrics = metrics,
                            // 玻璃返回钮采样源：源节点自带实心底色，静止时采样层不透明
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(hazeState)
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    } else {
                        StatisticsEmptyState(
                            scrollState = scrollState,
                            band = rubberBand,
                            contentTopInset = topInset,
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            metrics = metrics,
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(hazeState)
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
                }
            }

            // 顶栏（共享组件）：不透明纯色材质 + 返回圆钮 + 滚动渐显居中标题。
            // 宽屏材质跟随两列中较大的滚动量：左列兜底滚动时裁剪线同样藏进材质带
            FrostedTopBar(
                scrollPx = {
                    if (metrics.isWide) {
                        maxOf(rightScroll.value, sideScroll.value).toFloat()
                    } else {
                        scrollState.value.toFloat()
                    }
                },
                topInset = topInset,
                hazeState = hazeState,
                rubberBand = drivingBand,
                leading = {
                    // tab 根页没有上级页：不画返回钮（切回首页交给底栏/系统返回）
                    onNavigateBack?.let { back ->
                        GlassIconButton(
                            variant = GlassButtonVariant.Plain,
                            tone = GlassButtonTone.Neutral,
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.stat_back),
                            onClick = back,
                            diameter = NavGlassActionSize,
                            iconSize = NavGlassActionIconSize
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(R.string.stat_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            letterSpacing = (-0.17).sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(NavGlassActionGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 空态才出现的"去记录"（与历史页同一约定：有数据后收起）。
                        // 分析页是只读的，常驻 + 会被读成这一页的主操作；空态时它补上
                        // "为什么空 → 去哪补数据"的动线，**就地**弹本页的记录抽屉
                        GlassActionGroup(
                            hazeState = hazeState,
                            actions = listOf(
                                GlassAction(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.history_go_record),
                                    onClick = { viewModel.showRecordSheet() },
                                    visible = isEmpty
                                )
                            )
                        )
                        // 3 点的槽位：那枚圆钮由下面的 [GlassMenu] 画（它展开后就是菜单本体，
                        // 不能困在 46dp 高的顶栏行里），这里只负责撑出位置
                        Spacer(modifier = Modifier.width(NavGlassActionSize))
                    }
                }
            )

            // 3 点玻璃钮 + 悬浮菜单（与首页/日历同一组件、同一条 morph）：
            // 收起时是本页顶栏右端那枚圆钮，展开后是同一枚长成的玻璃菜单；
            // 玻璃采样源 = 本页滚动体（与顶栏材质、返回钮同一份）
            CompositionLocalProvider(LocalPageHazeState provides hazeState) {
                GlassMenu(
                    expanded = showOverflowMenu,
                    onExpandedChange = { showOverflowMenu = it },
                    items = listOf(
                        GlassMenuItem(
                            label = stringResource(R.string.set_title),
                            icon = Icons.Rounded.Settings,
                            onClick = {
                                showOverflowMenu = false
                                onNavigateToSettings()
                            }
                        )
                    ),
                    // 与首页/日历同一条标准导航带：圆钮在 46dp 行里垂直居中
                    // （上沿 = 顶部 inset + (46 − 44) / 2），右端留白 = 槽位行内边距 12dp
                    anchorTop = topInset + (AppTopBarHeight - NavGlassActionSize) * 0.5f,
                    icon = Icons.Rounded.MoreVert,
                    iconDescription = stringResource(R.string.home_more),
                    closeDescription = stringResource(R.string.home_menu_close)
                )
            }
        }
    }

    if (showRecordSheet) {
        // 空态"去记录"：就地弹记录抽屉（与首页/历史/日历同一张 RecordBottomSheetContent）。
        // 空态必然还没有任何周期 → hasCurrentCycle = false（标题读"开始新周期"），
        // 保存走 AUTO 模式（use case 先开新周期再落记录）；统计是 Flow 订阅，
        // 落库后本页自动从空态切到有数据，不需要跳回首页
        CompositionLocalProvider(LocalPageHazeState provides hazeState) {
            AdaptiveSheet(
                onDismissRequest = { viewModel.hideRecordSheet() },
                metrics = sheetMetrics,
                dragHandleStyle = SheetDragHandleStyle.Design,
                phoneHeightFraction = RecordSheetHeightFraction
            ) { sheetScope ->
                RecordBottomSheetContent(
                    hasCurrentCycle = false,
                    onDismiss = {
                        sheetScope.dismissAfterAnimation { viewModel.hideRecordSheet() }
                    },
                    onSave = { date, flowLevel, symptoms, mood, note ->
                        sheetScope.dismissAfterAnimation {
                            viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatisticsContent(
    state: StatisticsUiState.Success,
    isDark: Boolean,
    rubberBand: IosRubberBandState,
    scrollState: ScrollState = rememberScrollState(),
    sideScrollState: ScrollState = rememberScrollState(),
    topInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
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

    if (metrics.isWide) {
        // 宽屏双列分工（预览 statistics-adaptive-preview.html 横屏/平板机位）：
        // 左列大标题 + 规律性 hero + 指标 2×2 常驻固定，右列范围分段 + 趋势 + 症状 + 情绪
        // 独立滚动——核心结论常驻可见，翻明细时摘要不跟着滚走。
        // 真实机型横屏高度连续变化（不等同设计稿 390dp）：左列度量已按超矮档压缩，
        // 仍放不下时左列自身可滚兜底。注意左列不接橡皮筋：共享橡皮筋会把整个裁剪窗
        // （含顶栏留白区）一起平移，底部过滚将把摘要推进半透明顶栏区；右列因材质
        // 渐显后不透明而天然遮住同款位移，左列没有这层遮盖，故只做普通滚动硬停
        Box(
            modifier = modifier
                .fillMaxSize()
                // 横向挖孔在内容列消费：顶栏材质通栏贴齐屏边（历史页同款）
                .horizontalCutoutInsets()
                .padding(horizontal = metrics.screenHPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .fillMaxSize()
                    .padding(top = topInset + metrics.contentTopReserve),
                horizontalArrangement = Arrangement.spacedBy(metrics.columnGap)
            ) {
                Column(
                    modifier = Modifier
                        .width(metrics.sideColumnWidth)
                        .fillMaxHeight()
                        .verticalScroll(sideScrollState)
                        .padding(bottom = contentBottomInset + 8.dp),
                    verticalArrangement = Arrangement.spacedBy(metrics.columnItemSpacing)
                ) {
                    LargeTitle(metrics = metrics)
                    RegularityHeroCard(state = state, metrics = metrics)
                    StatsGrid(state = state, isDark = isDark, metrics = metrics)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .iosRubberBandSource(rubberBand)
                        .verticalScroll(scrollState)
                        .padding(bottom = contentBottomInset + metrics.contentBottomReserve),
                    verticalArrangement = Arrangement.spacedBy(metrics.columnItemSpacing)
                ) {
                    // 范围切换（点数不足 6 个时无切换意义，隐藏）：作用于趋势图与症状/情绪统计
                    if (state.trendPoints.size > MIN_POINTS_FOR_RANGE_SWITCH) {
                        RangeSegmentedControl(
                            range = range,
                            onRangeChange = { range = it },
                            metrics = metrics,
                            modifier = Modifier.padding(
                                top = metrics.segmentedTopMargin,
                                bottom = metrics.segmentedBottomMargin
                            )
                        )
                    }
                    TrendSection(
                        visiblePoints = visiblePoints,
                        averageCycleLength = state.statistics.averageCycleLength,
                        metrics = metrics
                    )
                    SymptomStatsCard(records = visibleRecords, metrics = metrics)
                    MoodStatsCard(records = visibleRecords, metrics = metrics)
                }
            }
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            // 横向挖孔在滚动体消费：顶栏材质通栏贴齐屏边（历史页同款）
            .horizontalCutoutInsets()
            .iosRubberBandSource(rubberBand)
            .verticalScroll(scrollState)
            .widthIn(max = 720.dp)
            .padding(horizontal = metrics.screenHPadding)
            // 顶部让出状态栏 + 悬浮导航（46dp）+ 8dp 呼吸；底部 inset 进滚动体
            .padding(
                top = topInset + metrics.contentTopReserve,
                bottom = contentBottomInset + metrics.contentBottomReserve
            ),
        verticalArrangement = Arrangement.spacedBy(metrics.columnItemSpacing)
    ) {
        // iOS 大标题：随滚动收缩、淡出（预览 .large-title-wrap）
        LargeTitle(scrollState = scrollState, metrics = metrics)

        // 1. 规律性 hero 卡：主色轻染洗色 + 评分 + 5 分圆点
        RegularityHeroCard(state = state, metrics = metrics)

        // 2. 2×2 指标瓷砖（与历史页同款）
        StatsGrid(state = state, isDark = isDark, metrics = metrics)

        // 3. 范围切换（点数不足 6 个时无切换意义，隐藏）：作用于趋势图与症状/情绪统计
        if (state.trendPoints.size > MIN_POINTS_FOR_RANGE_SWITCH) {
            RangeSegmentedControl(
                range = range,
                onRangeChange = { range = it },
                metrics = metrics,
                modifier = Modifier.padding(top = metrics.segmentedTopMargin, bottom = metrics.segmentedBottomMargin)
            )
        }

        // 4. 趋势折线图（擦洗交互）+ 读数 + 图例
        TrendSection(
            visiblePoints = visiblePoints,
            averageCycleLength = state.statistics.averageCycleLength,
            metrics = metrics
        )

        // 5. 症状统计 + 情绪分布（与趋势图共用同一区间：取第 N 新周期起始日为下限）
        SymptomStatsCard(records = visibleRecords, metrics = metrics)
        MoodStatsCard(records = visibleRecords, metrics = metrics)
    }
}

// 趋势区：折线卡（擦洗交互）或单周期引导文案卡
@Composable
private fun TrendSection(
    visiblePoints: List<CycleTrendPoint>,
    averageCycleLength: Double,
    metrics: StatisticsMetrics
) {
    if (visiblePoints.isNotEmpty()) {
        TrendCard(points = visiblePoints, averageCycleLength = averageCycleLength, metrics = metrics)
    } else {
        // 只有 1 个周期：无趋势可显，引导文案
        Surface(
            shape = metrics.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.stat_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(
                    horizontal = metrics.cardHPadding + 4.dp,
                    vertical = 32.dp
                )
            )
        }
    }
}

// iOS 大标题 + 副标题：视差上移 + 渐隐（不缩放），由滚动量逐帧驱动（§1/§7，预览 chromeTick）。
// 宽屏左列静态常驻：调用方不传 scrollState 时不做视差（与 HistoryLargeTitle 同款拆分）
@Composable
private fun LargeTitle(
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    scrollState: ScrollState? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 4.dp,
                end = 4.dp,
                top = metrics.largeTitleTopPadding,
                bottom = metrics.largeTitleBottomPadding
            )
            // iOS 大标题收缩（共享公式；scrollState 为 null = 宽屏左列常驻不收缩）
            .iosLargeTitleCollapse(scrollState),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.stat_title),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = metrics.largeTitleFontSize,
                lineHeight = metrics.largeTitleFontSize * 1.09f,
                letterSpacing = (-0.75).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        // 矮高度横屏（含超矮）隐藏装饰性副标题：左列摘要在真实机型横屏高度内完整常驻
        // （§16 Simplicity：紧凑环境先让位给信息本体）；竖屏/平板保留
        if (!metrics.isCompactHeight) {
            Text(
                text = stringResource(R.string.stat_large_sub),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = metrics.largeSubFontSize,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// 卡片小标签（预览 .card-label）：12sp SemiBold 三级色 + 0.04em 正字距（§15）
@Composable
internal fun StatCardLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        modifier = modifier
    )
}

// ============================================================================
// 规律性 hero 卡（预览 .hero）：白卡 + 主色洗色渐变（72% 处淡出），
// 评分 30sp 负字距，5 分圆点错峰弹出（damping 0.55 弹簧）；
// 数据不足态：评分文案降级为次级色、隐藏圆点
// ============================================================================

@Composable
private fun RegularityHeroCard(
    state: StatisticsUiState.Success,
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val isDark = isDarkTheme()
    val sufficient = state.validCycleCount >= MIN_POINTS_FOR_REGULARITY

    Surface(
        shape = metrics.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to primary.copy(alpha = if (isDark) 0.10f else 0.07f),
                            0.72f to Color.Transparent
                        )
                    )
                )
                .padding(
                    start = metrics.heroHPadding,
                    end = metrics.heroHPadding,
                    top = metrics.heroTopPadding,
                    bottom = metrics.heroBottomPadding
                )
        ) {
            StatCardLabel(text = stringResource(R.string.stat_regularity_title))
            if (sufficient) {
                Text(
                    text = stringResource(state.statistics.regularityScore.displayNameRes()),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = metrics.heroScoreFontSize,
                        lineHeight = metrics.heroScoreFontSize * 1.13f,
                        letterSpacing = (-0.6).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
                // 平均 ± 标准差 作为"通常范围"（超矮横屏隐藏，为左列让出纵向空间）
                val avg = state.avgCycleLength
                    ?: state.statistics.averageCycleLength.roundToInt()
                val std = state.statistics.cycleLengthStandardDeviation
                if (metrics.showHeroMeta) {
                    Text(
                        text = stringResource(
                            R.string.stat_regularity_meta,
                            avg,
                            (avg - std).roundToInt().coerceAtLeast(1),
                            (avg + std).roundToInt()
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = metrics.heroMetaFontSize,
                            letterSpacing = 0.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                RegularityDots(
                    filled = REGULARITY_DOTS[state.statistics.regularityScore] ?: 3,
                    metrics = metrics
                )
            } else {
                // 数据不足态：主文案降级为次级色，弱化"评分"存在感
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = metrics.heroScoreFontSize,
                        lineHeight = metrics.heroScoreFontSize * 1.13f,
                        letterSpacing = (-0.6).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    text = stringResource(R.string.stat_regularity_insufficient_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = metrics.heroMetaFontSize,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

// 5 分圆点：错峰弹出（120ms 起、每颗 +70ms，damping 0.55 弹簧带一次过冲）
@Composable
private fun RegularityDots(
    filled: Int,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = Modifier.padding(top = metrics.dotsTopPadding),
        horizontalArrangement = Arrangement.spacedBy(metrics.dotGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { index ->
            val scale = remember { Animatable(0.3f) }
            LaunchedEffect(filled) {
                kotlinx.coroutines.delay(120L + index * 70L)
                scale.snapTo(0.3f)
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 224f)
                )
            }
            Box(
                modifier = Modifier
                    .size(metrics.dotSize)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .clip(CircleShape)
                    .background(
                        if (index < filled) MaterialTheme.colorScheme.primary else track
                    )
            )
        }
    }
}

// ============================================================================
// 2×2 指标瓷砖（预览 .stats-grid/.stat-tile，与历史页同款）：白卡 20dp 圆角，
// 标签行 = 8dp 彩点 + 12sp SemiBold 浅色；数值 27sp Bold 负字距，单位 13sp 浅色
// ============================================================================

@Composable
private fun StatsGrid(
    state: StatisticsUiState.Success,
    isDark: Boolean,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    val primary = MaterialTheme.colorScheme.primary
    val shortColor = extendedColors.sysOrange
    val longColor = extendedColors.sysIndigo
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val unitDays = stringResource(R.string.history_unit_days)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(metrics.statGridGap)
    ) {
        // 行内等高（IntrinsicSize.Max + fillMaxHeight）+ 跨行最小高（statTileMinHeight）：
        // 有无单位、数值字号不同的四块瓷砖视觉高度统一（问题3修复）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(metrics.statGridGap)
        ) {
            StatTile(
                label = stringResource(R.string.history_total_cycles),
                chipColor = primary,
                value = "${state.totalCycles}",
                valueColor = primary,
                metrics = metrics.statTileMetrics(),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatTile(
                label = stringResource(R.string.history_avg_cycle),
                chipColor = shortColor,
                value = state.avgCycleLength?.toString() ?: "--",
                unit = unitDays,
                metrics = metrics.statTileMetrics(),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(metrics.statGridGap)
        ) {
            StatTile(
                label = stringResource(R.string.history_avg_period),
                chipColor = longColor,
                value = state.avgPeriodLength?.toString() ?: "--",
                unit = unitDays,
                metrics = metrics.statTileMetrics(),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatTile(
                label = stringResource(R.string.history_cycle_range),
                chipColor = faint,
                value = if (state.longestCycle != null && state.shortestCycle != null) {
                    "${state.shortestCycle} – ${state.longestCycle}"
                } else {
                    "--"
                },
                unit = unitDays,
                valueSize = metrics.statRangeFontSize,
                metrics = metrics.statTileMetrics(),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}


// ============================================================================
// iOS 分段控件（预览 .segmented）：实底弹簧滑块可中断续滑（§3/§5）；
// 实现统一在 ui/components/IosSegmented.kt，本页只做 TrendRange 映射与机位度量
// ============================================================================

@Composable
private fun RangeSegmentedControl(
    range: TrendRange,
    onRangeChange: (TrendRange) -> Unit,
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        TrendRange.LAST_6 to R.string.stat_range_last_6,
        TrendRange.LAST_12 to R.string.stat_range_last_12,
        TrendRange.ALL to R.string.stat_range_all
    )
    val selectedIndex = options.indexOfFirst { it.first == range }.coerceAtLeast(0)
    IosSegmented(
        options = options.map { stringResource(it.second) },
        selectedIndex = selectedIndex,
        onSelect = { index -> onRangeChange(options[index].first) },
        modifier = modifier,
        height = metrics.segmentedHeight,
        fontSize = metrics.segmentedFontSize,
        contentPadding = 3.dp,
        hPadding = metrics.segmentedHPadding,
        trackShape = RoundedCornerShape(14.dp),
        pillShape = RoundedCornerShape(11.dp)
    )
}

// ============================================================================
// 趋势卡（预览 .trend-readout/.chart/.legend）：读数日期黑 · 天数主色 20sp，
// 擦洗提示 12sp，图例 = 三分类彩点 + 平均虚线
// ============================================================================

@Composable
private fun TrendCard(
    points: List<CycleTrendPoint>,
    averageCycleLength: Double,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    var selectedIndex by remember(points) { mutableStateOf(points.lastIndex) }
    var scrubIndex by remember(points) { mutableStateOf<Int?>(null) }
    val displayIndex = (scrubIndex ?: selectedIndex).coerceIn(0, points.lastIndex)
    val displayPoint = points[displayIndex]

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val isDark = isDarkTheme()

    Surface(
        shape = metrics.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                start = metrics.cardHPadding,
                end = metrics.cardHPadding,
                top = metrics.cardTopPadding,
                bottom = metrics.cardBottomPadding
            )
        ) {
            StatCardLabel(text = stringResource(R.string.stat_trend_title))

            // 选中点读数：日期（正文色） · 天数（主色），20sp Bold 负字距
            Row(modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    text = displayPoint.startDate.format(dateFormatter),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = metrics.trendReadoutFontSize,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = " · ",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = metrics.trendReadoutFontSize
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.stat_selected_days, displayPoint.cycleLength),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = metrics.trendReadoutFontSize,
                        letterSpacing = (-0.3).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.stat_trend_hint),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = metrics.trendHintFontSize,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.padding(top = 2.dp)
            )

            CycleTrendChart(
                points = points,
                averageCycleLength = averageCycleLength,
                chartContentDescription = stringResource(R.string.stat_chart_description),
                selectedIndex = selectedIndex,
                onSelectedIndexChange = { selectedIndex = it },
                onScrubIndexChange = { scrubIndex = it },
                chartHeight = metrics.chartHeight,
                chartPadTop = metrics.chartPadTop,
                chartPadBottom = metrics.chartPadBottom,
                modifier = Modifier.padding(top = 10.dp)
            )

            // 图例：正常 / 偏短 / 偏长 / 平均虚线
            FlowRow(
                modifier = Modifier.padding(top = metrics.legendTopPadding),
                horizontalArrangement = Arrangement.spacedBy(metrics.legendGap),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val normal = MaterialTheme.colorScheme.primary
                val short = extendedColors.sysOrange
                val long = extendedColors.sysIndigo
                LegendDot(
                    color = normal,
                    label = stringResource(R.string.stat_legend_normal),
                    metrics = metrics
                )
                LegendDot(
                    color = short,
                    label = stringResource(R.string.stat_legend_short),
                    metrics = metrics
                )
                LegendDot(
                    color = long,
                    label = stringResource(R.string.stat_legend_long),
                    metrics = metrics
                )
                LegendDash(label = stringResource(R.string.stat_legend_average), metrics = metrics)
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = metrics.legendFontSize,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendDash(
    label: String,
    metrics: StatisticsMetrics = StatisticsMetrics.Default
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .clip(PillShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = metrics.legendFontSize,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun StatisticsEmptyState(
    scrollState: ScrollState = rememberScrollState(),
    band: IosRubberBandState = rememberIosRubberBand(scrollState),
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    metrics: StatisticsMetrics = StatisticsMetrics.Default,
    modifier: Modifier = Modifier
) {
    val entered = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered.value = true }

    // 入场只做两件事：整块淡入上浮一次，三根柱从基线依次长出。
    // （原先"卡片升起 → 圆底过冲 → 文案逐条排队"是模板化空态的写法，这里收掉）
    val riseEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val growEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f) // back-out：生长带一点过冲
    val blockRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(520, 40, riseEasing),
        label = "statEmptyBlockRise"
    )
    val barProgress = (0 until 3).map { index ->
        animateFloatAsState(
            targetValue = if (entered.value) 1f else 0f,
            animationSpec = tween(480, 120 + index * 90, growEasing),
            label = "statEmptyBar$index"
        )
    }

    // 内容不足一屏时保持垂直居中，高于一屏自然滚动（与历史页空状态同款）
    val density = LocalDensity.current
    var viewportHeight by remember { mutableStateOf(0.dp) }
    Column(
        modifier = modifier
            .fillMaxSize()
            // 横向挖孔在内容列消费：顶栏材质通栏贴齐屏边（历史页同款）
            .horizontalCutoutInsets()
            .onSizeChanged { viewportHeight = with(density) { it.height.toDp() } }
            // 与有数据页同一套：接橡皮筋，内容不足一屏时仍可拖拽过滚回弹
            .iosRubberBandSource(band)
            .verticalScroll(scrollState)
            // edge-to-edge：顶部预留顶栏高度（状态栏 + 46dp），内容不钻到顶栏下；
            // 底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
            .padding(
                start = metrics.screenHPadding,
                end = metrics.screenHPadding,
                top = contentTopInset + 46.dp + 16.dp,
                bottom = 24.dp + contentBottomInset
            )
            .defaultMinSize(
                minHeight = (viewportHeight - contentTopInset - 46.dp - 40.dp - contentBottomInset)
                    .coerceAtLeast(0.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 空态正文直接铺在页面底色上：没有引导卡、没有色底圆、没有光晕投影。
        // 空态是这一页的留白，不是一张贴在页面中央的模板化卡片
        Column(
            modifier = Modifier
                .widthIn(max = metrics.emptyContentMaxWidth)
                .graphicsLayer {
                    alpha = blockRise
                    translationY = 14.dp.toPx() * (1f - blockRise)
                },
            horizontalAlignment = if (metrics.isWide) Alignment.Start else Alignment.CenterHorizontally
        ) {
            if (metrics.isWide) {
                // 宽屏：三柱在左、文案在右（同一块内容横排，仍然不套卡片）
                Row(
                    horizontalArrangement = Arrangement.spacedBy(metrics.emptyColumnGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmptyStatArt(metrics = metrics, progress = barProgress.map { it.value })
                    EmptyStatTexts(
                        metrics = metrics,
                        horizontalAlignment = Alignment.Start,
                        textAlign = TextAlign.Start
                    )
                }
            } else {
                EmptyStatArt(metrics = metrics, progress = barProgress.map { it.value })
                Spacer(modifier = Modifier.height(metrics.emptyTitleTopPadding))
                EmptyStatTexts(
                    metrics = metrics,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * 空态图形：三柱 + 基线直接画在页面底色上（主色、无圆底、无投影）。
 * 柱条从基线依次长出，入场只此一处动效。
 */
@Composable
private fun EmptyStatArt(
    metrics: StatisticsMetrics,
    progress: List<Float>
) {
    EmptyStatBars(
        progress = progress,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(metrics.emptyArtSize)
    )
}

/**
 * 空态文案：标题 + 一句说明（讲清"为什么空、什么时候会有"）。
 * "去记录"不放在正文里：入口是顶栏右上角那枚只在空态出现的 +（与历史页同一条约定），
 * 页面正文不再重复第二个添加入口。
 */
@Composable
private fun EmptyStatTexts(
    metrics: StatisticsMetrics,
    horizontalAlignment: Alignment.Horizontal,
    textAlign: TextAlign
) {
    Column(horizontalAlignment = horizontalAlignment) {
        Text(
            text = stringResource(R.string.stat_empty_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = metrics.emptyTitleFontSize,
                letterSpacing = (-0.44).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(metrics.emptyMsgTopPadding))
        Text(
            text = stringResource(R.string.stat_empty_message),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = metrics.emptyMsgFontSize,
                lineHeight = metrics.emptyMsgFontSize * 1.5f,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = textAlign,
            modifier = Modifier.widthIn(max = metrics.emptyMsgMaxWidth)
        )
    }
}

/**
 * 空态图形：三根柱条从基线依次向上"生长"（历史页四弧 draw-in 的统计版翻译）。
 * 几何与预览 .empty-icon 的 svg 同构（24×24 视口：基线 y=20.4，三柱 x/高 = 5.4/6.2、10.3/10.6、15.2/8.4）；
 * 用圆头线绘制，柱底圆帽与基线圆帽底缘对齐，生长过冲时顶部自然越过原位。
 */
@Composable
private fun EmptyStatBars(
    progress: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val u = size.width / 24f
        val stroke = 1.8f * u
        drawLine(
            color = color,
            start = Offset(3.6f * u, 20.4f * u),
            end = Offset(20.4f * u, 20.4f * u),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val bars = listOf(5.4f to 6.2f, 10.3f to 10.6f, 15.2f to 8.4f)
        bars.forEachIndexed { index, (x, height) ->
            val p = progress.getOrElse(index) { 1f }.coerceAtLeast(0f)
            if (p <= 0.01f) return@forEachIndexed
            val bottomY = 19.6f * u // 柱底圆帽底缘与基线圆帽底缘（21.3u）对齐
            drawLine(
                color = color,
                start = Offset((x + 1.7f) * u, bottomY),
                end = Offset((x + 1.7f) * u, bottomY - height * u * p),
                strokeWidth = 3.4f * u,
                cap = StrokeCap.Round
            )
        }
    }
}
