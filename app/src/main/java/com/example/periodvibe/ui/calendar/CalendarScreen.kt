package com.example.periodvibe.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.periodvibe.ui.components.CycleActionRow
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.CalendarDay
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.history.HistoryMetrics
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.glass.AdaptiveSheet
import com.example.periodvibe.ui.glass.SheetDragHandleStyle
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.glass.rememberTopBarBlurMaterial
import com.example.periodvibe.ui.home.NewCycleConfirmationDialog
import com.example.periodvibe.ui.home.RecordBottomSheetContent
import com.example.periodvibe.ui.home.RecordSheetHeightFraction
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.LocalDate
import java.time.YearMonth
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.CompositionLocalProvider
import com.example.periodvibe.ui.glass.LocalPageHazeState
import com.example.periodvibe.ui.glass.FrostedTopBar
import com.example.periodvibe.ui.glass.GlassMenu
import com.example.periodvibe.ui.glass.GlassMenuItem
import com.example.periodvibe.ui.glass.AppTopBarHeight
import com.example.periodvibe.ui.glass.NavGlassActionSize

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun CalendarScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onDateClick: (java.time.LocalDate) -> Unit,
    /** 日历页当前是否在最上层（宿主按当前目的地算）：离开时收起临时浮层（3 点菜单） */
    isCurrent: Boolean = true,
    // edge-to-edge：Scaffold insets 交给滚动体 contentPadding 与 FAB 避让，不在外层裁剪视口
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val calendarPages by viewModel.calendarPages.collectAsStateWithLifecycle()
    val currentYearMonth by viewModel.currentYearMonth.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val activeCycle by viewModel.activeCycle.collectAsStateWithLifecycle()
    val showEndCycleDialog by viewModel.showEndCycleDialog.collectAsStateWithLifecycle()
    val showNewCycleConfirmation by viewModel.showNewCycleConfirmation.collectAsStateWithLifecycle()
    // 底部"本月记录"卡的数据源：历史页同一份周期 + 记录
    val historyCycles by viewModel.historyCycles.collectAsStateWithLifecycle()
    var showRecordSheet by rememberSaveable { mutableStateOf(false) }
    var recordDate by rememberSaveable { mutableStateOf(java.time.LocalDate.now()) }
    var recordMode by rememberSaveable { mutableStateOf(RecordMode.AUTO) }
    // 月头部右端的 3 点菜单（与首页同一套玻璃钮 + 悬浮菜单）：
    // 装"历史"与"设置"两项（历史从头部圆钮挪进来，见下方 GlassMenu）
    var showOverflowMenu by remember { mutableStateOf(false) }

    // 离开日历页（切 tab / 进二级页）时收起：它挂在日历页组合上，不收起会带着
    // "已展开 + 返回键被它吃掉"的状态回到别的页面
    LaunchedEffect(isCurrent) {
        if (!isCurrent) showOverflowMenu = false
    }

    val hasCurrentCycle = activeCycle?.isCurrentCycle == true

    val snackbarHostState = remember { SnackbarHostState() }
    // 错误 Snackbar 展示（共享副作用组件，收值不收流）
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )


    // 回到前台时刷新缓存的月份数据，避免其他页面（如历史页）修改后被旧缓存覆盖
    LifecycleResumeEffect(Unit) {
        viewModel.refreshAllCachedMonths()
        onPauseOrDispose { }
    }

    // 生成一个足够大的月份范围作为 Pager 的页面
    val startMonth = remember { YearMonth.now().minusMonths(120) } // 10年前
    val endMonth = remember { YearMonth.now().plusMonths(120) }  // 10年后
    val totalMonths = remember {
        val years = endMonth.year - startMonth.year
        years * 12 + (endMonth.monthValue - startMonth.monthValue + 1)
    }
    val initialPage = remember {
        val now = YearMonth.now()
        val years = now.year - startMonth.year
        years * 12 + (now.monthValue - startMonth.monthValue)
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        initialPageOffsetFraction = 0f,
        pageCount = { totalMonths }
    )

    // 当前页面显示的 YearMonth
    val currentPageYearMonth by remember {
        derivedStateOf {
            startMonth.plusMonths(pagerState.currentPage.toLong())
        }
    }

    // 底部"本月记录"卡：按 pager 当前页取子集（跟着手指翻页即时切换，不等停稳）
    val monthRecords = remember(historyCycles, currentPageYearMonth) {
        cyclesWithRecordsInMonth(historyCycles, currentPageYearMonth)
    }

    // 获取选中日期的记录
    val selectedDateRecord = remember(selectedDate, currentPageYearMonth, calendarPages) {
        selectedDate?.let { date ->
            val yearMonth = YearMonth.from(date)
            val uiState = calendarPages[yearMonth]
            if (uiState is CalendarUiState.Success) {
                uiState.days
                    .filterIsInstance<CalendarDay.Data>()
                    .find { it.date == date }
                    ?.record
            } else {
                null
            }
        }
    }

    // 当 Pager 页面停稳后通知 ViewModel，避免动画/快速滑动时逐页重复触发
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage to pagerState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { (page, isScrolling) ->
                if (!isScrolling) {
                    viewModel.onPageChanged(startMonth.plusMonths(page.toLong()))
                }
            }
    }

    // 当 ViewModel 的 currentYearMonth 变化时（比如点击"今天"按钮），同步 Pager
    LaunchedEffect(currentYearMonth) {
        val targetPage = (currentYearMonth.year - startMonth.year) * 12 +
            (currentYearMonth.monthValue - startMonth.monthValue)
        if (targetPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    // "今天"随页面翻动刷新：跨午夜停留时以翻页为失效键，避免整月陈旧
    val todayYearMonth = remember(currentPageYearMonth) { YearMonth.now() }
    val isCurrentMonth = currentPageYearMonth == todayYearMonth

    Box(
        // edge-to-edge：纵向 inset 交给滚动体；横向挖孔 inset 见下方 Column（按机位条件消费）
        modifier = modifier
            .fillMaxSize()
    ) {
        // 机位度量按整窗 Material Window Size Class 取档（design-preview/calendar-adaptive-preview.html）：
        // 宽 Compact → 单栏；宽 Medium（Fold 档）→ 标准双栏（侧栏 260，日历列伸缩填满）；
        // 宽 Expanded → 924 限宽居中双栏 + 居中 form sheet；高 Compact → 压缩双栏一屏放尽。
        // twoPane = 宽度档非 Compact（与 MainActivity ≥600dp 门槛一致），
        // 旧内容区 700dp 下限废弃；记录抽屉与页面内容共用同一档位。
        // Activity 走系统默认销毁重建（manifest 无 configChanges），WSC 配置链路每次重建都新鲜
        val activity = LocalContext.current as android.app.Activity
        val windowSizeClass = calculateWindowSizeClass(activity)
        val metrics = remember(windowSizeClass) { CalendarMetrics.forWindowSizeClass(windowSizeClass) }
        val twoPane = metrics.twoPane
        // 本月记录卡就是历史页那张周期卡：度量也走历史页同一档（同一整窗 WSC，
        // 圆角/内边距/字号与历史页逐像素一致）
        val historyMetrics = remember(windowSizeClass) {
            HistoryMetrics.forWindowSizeClass(windowSizeClass)
        }
        // 页面级 haze 采样源（顶栏进度模糊 + 记录抽屉玻璃面板共用一份）：
        // 抽屉是独立窗口，靠 CompositionLocal 把源送进去
        val hazeState = rememberHazeState()

        Column(
            // edge-to-edge：底部 inset 挂进滚动体之后的 padding，视口延伸到屏幕底边；
            // 悬浮头部紧贴状态栏 inset，滚动内容从头部材质层下起滚
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = if (twoPane) Alignment.CenterHorizontally else Alignment.Start
        ) {
            CalendarContent(
                twoPane = twoPane,
                metrics = metrics,
                topInset = contentPadding.calculateTopPadding(),
                pagerState = pagerState,
                startMonth = startMonth,
                currentPageYearMonth = currentPageYearMonth,
                calendarPages = calendarPages,
                selectedDate = selectedDate,
                activeCycle = activeCycle,
                onDateClick = { date ->
                    viewModel.selectDate(date)
                    onDateClick(date)
                },
                onRecordClick = { date ->
                    recordDate = date
                    recordMode = RecordMode.AUTO
                    showRecordSheet = true
                },
                onEndCycleClick = { viewModel.showEndCycleDialog() },
                onNewCycleClick = { date ->
                    recordDate = date
                    recordMode = RecordMode.NEW_CYCLE
                    showRecordSheet = true
                },
                onEditClick = { date ->
                    recordDate = date
                    recordMode = RecordMode.EDIT
                    showRecordSheet = true
                },
                hazeState = hazeState,
                // 3 点浮层钮的槽位：浮层圆钮画在页面浮层里（展开后就是菜单本体），
                // 头部行只负责撑出这枚槽，保证两者同一条竖线
                trailingSlotWidth = NavGlassActionSize,
                // 底部"本月记录"：当前月的周期卡（历史页同一张卡、同一份数据）
                monthRecords = monthRecords,
                historyMetrics = historyMetrics,
                isDark = isDarkTheme(),
                // "回到今天"胶囊浮在内容之上：滚动体底部同步留出它的身位
                contentBottomInset = contentPadding.calculateBottomPadding() +
                    if (!isCurrentMonth) CalendarTodayButtonReservedSpace else 0.dp
            )
        }

        // 记录抽屉（AdaptiveSheet 三形态统一外壳）：平板 = iPad 式居中 form sheet
        // （整窗居中）；宽屏 = 限宽底部抽屉（Fold 520 / 横屏 600，横屏沉底）；
        // 竖屏 = M3 底部抽屉。档位与页面内容同一整窗 WSC
        if (showRecordSheet) {
            val hideRecordSheet = { showRecordSheet = false }
            // 页面采样源随 CompositionLocal 进到抽屉窗口：面板玻璃材质与头部进度模糊同源
            CompositionLocalProvider(LocalPageHazeState provides hazeState) {
            AdaptiveSheet(
                onDismissRequest = hideRecordSheet,
                metrics = metrics,
                // 与首页/历史同一张记录抽屉：手柄走 Figma 稿（60×4 中性灰）
                dragHandleStyle = SheetDragHandleStyle.Design,
                // 与首页记录抽屉同档（竖屏占满状态栏以下，见 RecordSheetHeightFraction）
                phoneHeightFraction = RecordSheetHeightFraction
            ) { sheetScope ->
                RecordBottomSheetContent(
                    initialDate = recordDate,
                    hasCurrentCycle = hasCurrentCycle,
                    existingRecord = selectedDateRecord,
                    onDismiss = { sheetScope.dismissAfterAnimation { hideRecordSheet() } },
                    onSave = { date, flowLevel, symptoms, mood, note ->
                        sheetScope.dismissAfterAnimation {
                            viewModel.saveRecord(
                                date = date,
                                mode = recordMode,
                                flowLevel = flowLevel,
                                existingRecord = selectedDateRecord,
                                symptoms = symptoms,
                                mood = mood,
                                note = note
                            )
                            hideRecordSheet()
                        }
                    }
                )
            }
            }
        }

        // 操作失败的 Snackbar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // 悬浮底栏不裁剪页面视口：Snackbar 抬到玻璃胶囊之上
                .padding(bottom = 24.dp + LocalBottomBarInset.current)
        )

        // "回到今天"：离开当前月时，在底栏之上浮起一枚浅蓝玻璃胶囊（白字 "今天 / Today"）。
        // 原先是月头部右端那枚日历图标钮——那位置现在归"记录动作组"，
        // 而"回到今天"是**页面级**的导航动作，落在拇指区更好按。
        // 内容区底部同步留出它的身位（见下方 contentBottomInset），滚到末尾不会压在卡上。
        //
        // 进出场**不给图层挂 alpha**（`AnimatedVisibility` 的 fadeOut / `Modifier.alpha` 都算）：
        // 外层图层透明会把玻璃那块 RenderEffect 先合成进上层图层再整体淡化，
        // 形状在那几帧会塌成小圆角矩形（胶囊"先变方再消失"，实机可复现）。
        // 现在淡出走材质自己的 `presence`（玻璃图层 alpha + 白字 + 柔影），
        // 位移照旧用 translationY——玻璃的尺寸与圆角全程不变。
        val todayShown = !isCurrentMonth
        val todayPresence by animateFloatAsState(
            targetValue = if (todayShown) 1f else 0f,
            animationSpec = tween(if (todayShown) 200 else 150),
            label = "calendarTodayPresence"
        )
        val todayRise by animateDpAsState(
            targetValue = if (todayShown) 0.dp else 14.dp,
            animationSpec = tween(if (todayShown) 220 else 150),
            label = "calendarTodayRise"
        )
        if (todayPresence > 0.01f) {
            CalendarTodayButton(
                onClick = { viewModel.navigateToToday() },
                presence = todayPresence,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LocalBottomBarInset.current + CalendarTodayButtonBottomGap)
                    .graphicsLayer { translationY = todayRise.toPx() }
            )
        }

        // 3 点玻璃钮 + 悬浮菜单（与首页同一组件、同一条 morph）：
        // 收起时就是月头部右端那枚圆钮（槽位由头部行用 Spacer 撑出），
        // 展开后是同一枚长成的玻璃菜单；玻璃采样源 = 页面滚动体。
        // 两项：历史（原月头部的圆钮，收进菜单后头部整条留给月名 / 记录动作）
        // 与设置（子页面压栈）
        CompositionLocalProvider(LocalPageHazeState provides hazeState) {
            GlassMenu(
                expanded = showOverflowMenu,
                onExpandedChange = { showOverflowMenu = it },
                items = listOf(
                    GlassMenuItem(
                        label = stringResource(R.string.history_title),
                        icon = Icons.Rounded.History,
                        onClick = {
                            showOverflowMenu = false
                            onNavigateToHistory()
                        }
                    ),
                    GlassMenuItem(
                        label = stringResource(R.string.set_title),
                        icon = Icons.Rounded.Settings,
                        onClick = {
                            showOverflowMenu = false
                            onNavigateToSettings()
                        }
                    )
                ),
                // 圆钮在**标准导航带**里垂直居中：上沿 = 导航带上沿 + (46 − 44) / 2。
                // 与首页 FrostedTopBar 的槽位行同一套几何（那条栏也是 46dp 高），
                // 于是同一个圆钮在首页/日历切 tab 时不会上下跳
                anchorTop = contentPadding.calculateTopPadding() +
                    (AppTopBarHeight - NavGlassActionSize) * 0.5f,
                // 与头部行的水平内边距同档（见 CalendarHeaderHPadding）
                anchorEndInset = CalendarHeaderHPadding,
                icon = Icons.Rounded.MoreVert,
                iconDescription = stringResource(R.string.home_more),
                closeDescription = stringResource(R.string.home_menu_close)
            )
        }
    }

    if (showEndCycleDialog) {
        EndCycleConfirmationDialog(
            onDismiss = { viewModel.hideEndCycleDialog() },
            onConfirm = {
                selectedDate?.let { date ->
                    viewModel.endCycle(date)
                }
            }
        )
    }

    if (showNewCycleConfirmation) {
        NewCycleConfirmationDialog(
            onDismiss = { viewModel.cancelNewCycle() },
            onConfirm = { viewModel.confirmNewCycle() }
        )
    }
}


@Composable
private fun CalendarContent(
    twoPane: Boolean,
    metrics: CalendarMetrics = CalendarMetrics.Default,
    topInset: Dp = 0.dp,
    pagerState: androidx.compose.foundation.pager.PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: java.time.LocalDate?,
    activeCycle: com.example.periodvibe.domain.model.Cycle?,
    onDateClick: (java.time.LocalDate) -> Unit,
    onRecordClick: (java.time.LocalDate) -> Unit,
    onEndCycleClick: () -> Unit,
    onNewCycleClick: (java.time.LocalDate) -> Unit,
    onEditClick: (java.time.LocalDate) -> Unit,
    hazeState: HazeState,
    // 3 点浮层钮的槽位（浮层由页面画，这里只撑出位置）
    trailingSlotWidth: Dp = 0.dp,
    contentBottomInset: androidx.compose.ui.unit.Dp = 0.dp,
    // 底部"本月记录"卡：当前月里有记录的周期（为空 = 这个月没有记录，整块不出现）
    monthRecords: List<CycleWithRecords> = emptyList(),
    historyMetrics: HistoryMetrics = HistoryMetrics.Default,
    isDark: Boolean = false
) {
    val currentUiState = calendarPages[currentPageYearMonth]

    // 选中日在当前月缓存里的那一格：顶栏的记录动作只对它生效
    //（翻页时 VM 会清掉选中日，所以它通常就是"当前月里选中的那天"）
    val selectedDayInMonth = if (currentUiState is CalendarUiState.Success && selectedDate != null) {
        currentUiState.days
            .filterIsInstance<CalendarDay.Data>()
            .find { it.date == selectedDate }
    } else {
        null
    }

    // 选中日的周期动作（网格下方那行动作条；未选中日期 → 整条不出）：
    // 要记录 → ＋记录这天；那天已有经期记录 → 铅笔（编辑）；选中日落在活动周期内 → 追加 ■ 结束周期
    val selectedDayActions = remember(selectedDayInMonth, activeCycle) {
        calendarTopActions(selectedDayInMonth, activeCycle)
    }

    // 数据未就绪时整页留白（不再叠加 Bloom Loading），
    // 就绪后（双栏为两栏整体、单栏为整列）随过渡一起入场，避免下方卡片先于日历出现
    androidx.compose.animation.AnimatedContent(
        targetState = currentUiState is CalendarUiState.Success,
        transitionSpec = {
            val enter = fadeIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            val exit = fadeOut(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            enter togetherWith exit
        },
        contentKey = { it },
        label = "calendar_page"
    ) { isReady ->
        if (!isReady) {
            // 元素自带入场动画，加载期留白即可，不显示 spinner
            Box(Modifier.fillMaxWidth())
        } else if (twoPane) {
            // 大屏双栏：左栏月份+日历网格（横屏限宽 332 / 平板封顶 560 / Fold 伸缩填满），
            // 右栏图例+详情卡固定宽度（横屏 280 / Fold 260 / 平板 340）
            val sidePanelWidth = metrics.sidePanelWidth
            val columnGap = metrics.columnGap
            val twoPaneScroll = rememberScrollState()
            val twoPaneBand = rememberIosRubberBand(twoPaneScroll)
            val bottomPad = 16.dp + contentBottomInset
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                // 平板：双栏在头部材质带以下的可视区安全居中——内容超高自动回退顶对齐可滚动。
                // 约束驱动（与首页 centerBlock 同手法）：居中容器最小高 = 可视区净高，
                // Box 居中内容；不用测量反馈环（onGloballyPositioned 自引用 topPad
                // 在折叠展开实测收敛到错误余白，双栏被推离顶部并溢出底部）
                val safeCenterMinHeight = if (metrics.verticalSafeCenter) {
                    (maxHeight - topInset - metrics.headerHeight -
                        metrics.headerBlurExtension - bottomPad).coerceAtLeast(0.dp)
                } else {
                    0.dp
                }
                Column(
                    // 双栏：撑满视口（空白区也可拖拽）；高度不足时可滚动兜底；内容从悬浮头部下起滚。
                    // 横向留白挂在滚动体（而非外层 Column）：悬浮头部得以通栏贴齐屏边，
                    // 留白只作用于网格与右栏（预览 html.wide .cal-header 通栏 / .cols 自带 padding）。
                    // 横向挖孔归属见 horizontalCutoutInsets：大屏导航 chrome 在顶部，横向双侧消费
                    modifier = Modifier
                        .fillMaxSize()
                        // 头部进度模糊采样源：源节点自带实心底色，保证静止时采样层不透明
                        .hazeSource(hazeState)
                        .background(MaterialTheme.colorScheme.surface)
                        .horizontalCutoutInsets()
                        .iosRubberBandSource(twoPaneBand)
                        .verticalScroll(twoPaneScroll)
                        .padding(
                            top = topInset + metrics.headerHeight + metrics.headerBlurExtension,
                            start = metrics.screenHPadding,
                            end = metrics.screenHPadding,
                            bottom = bottomPad
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = safeCenterMinHeight),
                        contentAlignment = Alignment.Center
                    ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Fold 档不限宽（Unspecified = 伸缩填满）；横屏 628 / 平板 924 封顶居中
                            .widthIn(max = metrics.twoPaneRowMaxWidth),
                        horizontalArrangement = Arrangement.spacedBy(columnGap),
                        verticalAlignment = Alignment.Top
                    ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = metrics.calendarColumnMaxWidth),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CalendarDayActionGap)
                    ) {
                    CalendarPagerArea(
                        pagerState = pagerState,
                        startMonth = startMonth,
                        currentPageYearMonth = currentPageYearMonth,
                        calendarPages = calendarPages,
                        selectedDate = selectedDate,
                        onDateClick = onDateClick,
                        metrics = metrics,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // 选中日动作条：贴着网格下沿（大屏也在左栏网格下方，与手机同构）
                    SelectedDayActions(
                        actions = selectedDayActions,
                        date = selectedDayInMonth?.date,
                        onNewCycleClick = onNewCycleClick,
                        onRecordClick = onRecordClick,
                        onEditClick = onEditClick,
                        onEndCycleClick = onEndCycleClick
                    )
                    }
                    Column(
                        modifier = Modifier.width(sidePanelWidth),
                        verticalArrangement = Arrangement.spacedBy(metrics.sideColumnGap)
                    ) {
                        CalendarLegend(metrics = metrics)
                        // 本月记录：这个月有记录的周期卡（只读、默认展开）
                        CalendarMonthRecordCards(
                            cycles = monthRecords,
                            isDark = isDark,
                            historyMetrics = historyMetrics
                        )
                    }
                }
                    }
                }
                FloatingMonthHeader(
                    yearMonth = currentPageYearMonth,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    trailingSlotWidth = trailingSlotWidth,
                    topInset = topInset,
                    headerHeight = metrics.headerHeight,
                    blurExtension = metrics.headerBlurExtension,
                    metrics = metrics,
                    hazeState = hazeState,
                    rubberBand = twoPaneBand,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        } else {
            // 手机单栏：滚动视口铺满（含空白区，任意位置可拖拽/橡皮筋），
            // 内容从头部下滚过（头部为进度模糊材质，滚过的内容透出模糊影子）。
            // 横向挖孔为永久遮挡，在滚动体上消费（头部行在屏顶不与挖孔相交）
            val phoneScroll = rememberScrollState()
            val phoneBand = rememberIosRubberBand(phoneScroll)
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // 头部进度模糊采样源：源节点自带实心底色，保证静止时采样层不透明
                        .hazeSource(hazeState)
                        .background(MaterialTheme.colorScheme.surface)
                        .horizontalCutoutInsets()
                        .iosRubberBandSource(phoneBand)
                        .verticalScroll(phoneScroll)
                        .padding(
                            top = topInset + metrics.headerHeight + metrics.headerBlurExtension,
                            bottom = 16.dp + contentBottomInset
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CalendarPagerArea(
                        pagerState = pagerState,
                        startMonth = startMonth,
                        currentPageYearMonth = currentPageYearMonth,
                        calendarPages = calendarPages,
                        selectedDate = selectedDate,
                        onDateClick = onDateClick,
                        metrics = metrics
                    )
                    // 选中日动作条：网格正下方（内容里、拇指够得到）——
                    // 未选中日期时整条不出，不占位
                    SelectedDayActions(
                        actions = selectedDayActions,
                        date = selectedDayInMonth?.date,
                        onNewCycleClick = onNewCycleClick,
                        onRecordClick = onRecordClick,
                        onEditClick = onEditClick,
                        onEndCycleClick = onEndCycleClick
                    )
                    CalendarLegend(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 0.dp),
                        metrics = metrics
                    )
                    // 本月记录：这个月有记录的周期卡（只读、默认展开；卡片自带 20dp 横内边距）
                    CalendarMonthRecordCards(
                        cycles = monthRecords,
                        isDark = isDark,
                        historyMetrics = historyMetrics
                    )
                }
                FloatingMonthHeader(
                    yearMonth = currentPageYearMonth,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    trailingSlotWidth = trailingSlotWidth,
                    topInset = topInset,
                    headerHeight = metrics.headerHeight,
                    blurExtension = metrics.headerBlurExtension,
                    metrics = metrics,
                    hazeState = hazeState,
                    rubberBand = phoneBand,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

// 悬浮月份头部：进度模糊材质层（内容从其下滚过透出模糊影子；预览 .cal-header）
@OptIn(ExperimentalHazeApi::class)
@Composable
private fun FloatingMonthHeader(
    yearMonth: YearMonth,
    pageOffsetFraction: Float,
    // 3 点浮层钮的槽位（浮层由页面画，这里只撑出位置）
    trailingSlotWidth: Dp = 0.dp,
    hazeState: HazeState,
    topInset: Dp = 0.dp,
    headerHeight: Dp = CALENDAR_HEADER_HEIGHT,
    // 模糊带下探高度（原底缘渐隐带，现并入模糊带）：带高 = 状态栏 + 头部行 + 本值
    blurExtension: Dp = CALENDAR_HEADER_BLUR_EXTENSION,
    metrics: CalendarMetrics = CalendarMetrics.Default,
    rubberBand: IosRubberBandState? = null,
    modifier: Modifier = Modifier
) {
    // 头部材质（与 FrostedTopBar 同一条清玻璃配方）：进度模糊（无实底色），
    // 也没有常在的提亮收边——页面底色在头部区原样平铺，头部只在内容滚到它下面时显形
    val blurStyle = rememberTopBarBlurMaterial()
    Column(modifier = modifier) {
        // 材质带自屏幕顶边起（含状态栏区 + 头部行 + 下探段），与 FrostedTopBar 同构；
        // 无底缘渐隐/分割线——模糊自身的渐隐就是收边
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(topInset + headerHeight + blurExtension)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .hazeBlur(
                        input = HazeInput.Sources(hazeState),
                        style = blurStyle
                    )
            )
            // 头部玻璃件（翻月胶囊 / 今天 / 历史圆钮）的采样源：与模糊带同一份页面源。
            // 头部是浮在页面之上的独立层，单动作档的 GlassIconButton 只读 LocalPageHazeState——
            // 不在这里下发，它拿到的是 NavHost 兜底的 bottomBarHazeState（采样源 = NavDisplay
            // 自身，玻璃件正画在该源内部，取不到自己的祖先源）→ 落到底下那层纯 surface 兜底
            // 采样层，玻璃读成一片实色、背后滚过的内容一律不显形（实测：纯色渐变页面上，
            // 历史钮整枚白、翻月胶囊正常透色）。手法与 FrostedTopBar 的槽位行一致。
            CompositionLocalProvider(LocalPageHazeState provides hazeState) {
            CalendarMonthHeader(
                yearMonth = yearMonth,
                pageOffsetFraction = pageOffsetFraction,
                trailingSlotWidth = trailingSlotWidth,
                metrics = metrics,
                // 头部玻璃件（记录动作组）与模糊带共用页面采样源
                hazeState = hazeState,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = topInset)
                    // 槽位行吃**标准导航带**高度而不是整条 band（HeaderHeight 含月名下方的
                    // 留白，平板 74 / Fold 58 / 竖屏 52 各不相同）：行高统一 46 后，行内玻璃件
                    // 与页面浮层里的 3 点钮（锚点同 46 档）始终同一条竖线，且与首页顶栏逐像素一致。
                    // band 高度不变 → 模糊带与下方网格的位置都不动，多出来的高度落成标题下方留白
                    .height(AppTopBarHeight)
            )
            }
        }
    }
}

// 日历 Pager：月份网格滑动区域（头部已上移固定）
@Composable
private fun CalendarPagerArea(
    pagerState: androidx.compose.foundation.pager.PagerState,
    startMonth: YearMonth,
    currentPageYearMonth: YearMonth,
    calendarPages: Map<YearMonth, CalendarUiState>,
    selectedDate: java.time.LocalDate?,
    onDateClick: (java.time.LocalDate) -> Unit,
    metrics: CalendarMetrics = CalendarMetrics.Default,
    modifier: Modifier = Modifier
) {
    HorizontalPager(
        state = pagerState,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        key = { page -> startMonth.plusMonths(page.toLong()) }
    ) { page ->
        val yearMonth = startMonth.plusMonths(page.toLong())
        val uiState = calendarPages[yearMonth]

        // 相邻月未加载时留白占位，等数据流回填（不显示 spinner）
        when (uiState) {
            is CalendarUiState.Success -> {
                CalendarGrid(
                    yearMonth = yearMonth,
                    days = uiState.days,
                    selectedDate = if (yearMonth == currentPageYearMonth) selectedDate else null,
                    onDateClick = onDateClick,
                    metrics = metrics
                )
            }
            else -> {
                Box(Modifier.fillMaxWidth())
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 选中日动作条：贴在月历网格下沿的一行周期动作
//
// 与首页 Hero 卡的动作槽同一套语汇（同一个 CycleActionRow）：主操作「记录这天 / 编辑记录 /
// 开始周期」，有活动周期时并排一枚「结束周期」。位置从悬浮月头部搬到这里，理由和首页一样：
// 动作要对准它作用的对象（选中的那一格），并且落在拇指够得到的地方——
// 头部是整屏最远的位置，底栏则只做导航。
//
// 未选中日期 = 整条不出（没有"对象"就没有动作），也不占位。
// ---------------------------------------------------------------------------

/** 动作条按钮高度：与首页 Hero 动作槽同档（44dp，已达 HIG 最小可点区） */
private val CalendarDayActionHeight = 44.dp

/** 动作条与网格的间距 */
private val CalendarDayActionGap = 12.dp

@Composable
internal fun SelectedDayActions(
    actions: Set<CalendarTopAction>,
    date: java.time.LocalDate?,
    onNewCycleClick: (java.time.LocalDate) -> Unit,
    onRecordClick: (java.time.LocalDate) -> Unit,
    onEditClick: (java.time.LocalDate) -> Unit,
    onEndCycleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (date == null || actions.isEmpty()) return

    // 主操作随选中日的状态换：周期外且没记录 → 开始周期；已有经期记录 → 编辑；其余 → 记录这天。
    // 图标语汇沿用旧顶栏那套：单独出现时是 ＋（要记录），与 ■ 同组时记录那枚是铅笔。
    val label: String
    val icon: ImageVector
    val onPrimaryClick: () -> Unit
    val hasStop = CalendarTopAction.STOP in actions
    when {
        CalendarTopAction.NEW_CYCLE in actions -> {
            label = stringResource(R.string.cal_start_cycle)
            icon = Icons.Rounded.PlayArrow
            onPrimaryClick = { onNewCycleClick(date) }
        }

        CalendarTopAction.EDIT in actions -> {
            label = stringResource(R.string.cal_edit_record)
            icon = Icons.Rounded.Edit
            onPrimaryClick = { onEditClick(date) }
        }

        else -> {
            label = stringResource(R.string.cal_record_selected_day)
            icon = if (hasStop) Icons.Rounded.Edit else Icons.Rounded.Add
            onPrimaryClick = { onRecordClick(date) }
        }
    }

    // 居中：网格是通栏的，动作条按内容宽居中在网格下沿，
    // 与首页 Hero 卡里的动作槽同一读法（不需要跟着网格的行列走）
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        CycleActionRow(
            primaryLabel = label,
            primaryIcon = icon,
            onPrimaryClick = onPrimaryClick,
            showEndCycle = hasStop,
            onEndCycleClick = onEndCycleClick,
            height = CalendarDayActionHeight
        )
    }
}
