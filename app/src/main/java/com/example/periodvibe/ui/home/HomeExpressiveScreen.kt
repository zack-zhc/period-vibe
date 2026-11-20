package com.example.periodvibe.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.EndPeriodDialog
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.LocalTopBarInset
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.phaseData
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// ============================================================================
// 首页 · Material 3 Expressive 版（旧 iOS 玻璃版 HomeScreen.kt 保留可回滚）
//
// 设计意图（先定信息，再定样式）：
//   用户在首页只问两件事——「我现在处在周期的哪儿」「今天该做什么」。
//   因此首屏只有一个高饱和焦点（相位着色的 Hero 卡：相位环 + 大号日数 + 动作），
//   其余内容（下次经期 / 预计排卵 / 今日贴士）保持平静，作为可扫读的支撑信息。
//
// 信息结构：
//   1. 顶栏 = LargeFlexibleTopAppBar：问候语大标题 + 「日期 · 相位」副标题，滚动收起；
//      应用级动作（设置）收进 3 点溢出菜单——周期动作不属于导航 chrome。
//   2. Hero = 相位色 12% 底的卡片（CardShape 34dp 连续圆角）：
//      可擦洗相位环 + 环心「相位 / 第 N 天 / 共 N 天」+ 主次两枚动作。
//      相位色底随相位（擦洗时随预览日）平滑换色：颜色在这里解释状态，而不是装饰。
//   3. 今日概览 = 两枚等宽统计瓦片（下次经期 / 预计排卵），大数字 + 单位 + 日期。
//   4. 今日贴士 = 一张可点卡片：相位图标 + 当日贴士 + chevron，
//      点开 M3 底部弹窗读阶段说明与更多贴士。
//   5. 空态 = primaryContainer 高饱和 Hero（绽放花插画 + 一句主标题 + 开始按钮）
//      + 两张功能预告卡；加载态用 M3 形变加载指示器。
//
// 自适应：≥720dp 双列（左 Hero / 右概览与贴士），窄窗单列限宽 640dp；
//   矮窗（横屏等）压缩环形与顶栏，减少一屏内的滚动量。宽屏内容限宽 1080dp 居中。
//
// 无障碍：动作按钮 ≥52dp、图标钮 48dp、可点卡片 ≥72dp；所有着色文字用相位
//   accentText（文字安全变体）或 onSurface 72% 档；装饰图标 contentDescription=null；
//   环/统计瓦片/贴士的语义由文字承担；深色主题全部走语义角色，不写死颜色。
// ============================================================================

/** 窄窗内容限宽：行长可读，留白即层级 */
private val CompactContentMaxWidth = 640.dp

/** 宽窗内容限宽：双列也不把正文拉成超长行 */
private val WideContentMaxWidth = 1080.dp

/** 双列断点：与历史/设置页一致（720dp） */
private val TwoColumnBreakpoint = 720.dp

/** 环心文案的系统字号放大上限（环是固定直径图形，与旧首页同一条规则） */
private const val RingTextFontScaleCap = 1.3f

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun HomeExpressiveScreen(
    // 首页 3 点菜单里的「设置」：设置作为子页面压栈（返回即回首页）
    onSettingsClick: () -> Unit,
    /** 首页条目当前是否在最上层：离开时收起临时浮层（溢出菜单） */
    isCurrent: Boolean = true,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val homeData by viewModel.homeData.collectAsStateWithLifecycle()
    val showRecordSheet by viewModel.showRecordSheet.collectAsStateWithLifecycle()
    val showNewCycleSheet by viewModel.showNewCycleSheet.collectAsStateWithLifecycle()
    val endPeriodInfo by viewModel.endPeriodInfo.collectAsStateWithLifecycle()
    val showNewCycleConfirmation by viewModel.showNewCycleConfirmation.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val existingRecord by viewModel.existingRecord.collectAsStateWithLifecycle()

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showPhaseDetail by rememberSaveable { mutableStateOf(false) }

    // 离开首页（切 tab / 进二级页）时收起菜单，避免带着展开态回到别的页面
    LaunchedEffect(isCurrent) {
        if (!isCurrent) showOverflowMenu = false
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    // 记录/新周期弹窗已改为 M3 ModalBottomSheet（RecordSheetM3），不再需要按整窗
    // 取抽屉度量。

    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    val topAppBarState = rememberTopAppBarState()
    // 矮窗用单行顶栏 + pinned：单行栏配 exitUntilCollapsed 会整条滚出视口，
    // 横屏时就完全没有页名了（大标题栏则收敛到 64dp，可以滚走）
    val scrollBehavior = if (compactHeight) {
        TopAppBarDefaults.pinnedScrollBehavior(topAppBarState)
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    }

    val successState = homeData as? HomeUiState.Success
    // 顶栏文案：有数据 = 问候 + 日期·相位；空态 = 欢迎；加载 = 应用名
    val titleText = when {
        successState != null -> stringResource(homeGreetingRes())
        homeData is HomeUiState.NoData -> stringResource(R.string.home_welcome)
        else -> stringResource(R.string.app_name)
    }
    val subtitleText = when {
        successState != null -> {
            val locale = LocalConfiguration.current.locales[0]
            val dateText = remember(locale) {
                LocalDate.now().format(AppDateFormats.monthDayWeekdayFormatter(locale))
            }
            dateText + " · " + stringResource(successState.phase.displayNameRes())
        }
        homeData is HomeUiState.NoData -> stringResource(R.string.home_welcome_subtitle)
        else -> stringResource(R.string.home_loading)
    }

    // 底部让位：有悬浮底栏时它的占位已含导航条；无底栏（宽屏顶栏档）时补手势条 inset
    val bottomBarInset = LocalBottomBarInset.current
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = if (bottomBarInset > 0.dp) bottomBarInset else navBarInset

    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography
    ) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surface,
            // inset 由顶栏、滚动体与 Snackbar 各自消费，这里不再裁视口
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = bottomInset)
                )
            },
            topBar = {
                val extraTop = homeTopBarExtraTop()
                val appBarColors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
                val actions: @Composable RowScope.() -> Unit = {
                    HomeOverflowMenu(
                        expanded = showOverflowMenu,
                        onExpandedChange = { showOverflowMenu = it },
                        onSettingsClick = onSettingsClick
                    )
                }
                if (compactHeight) {
                    // 矮窗：单行顶栏，大标题栏会把正文挤到导航条下面
                    TopAppBar(
                        title = {
                            Text(
                                text = titleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = actions,
                        colors = appBarColors,
                        scrollBehavior = scrollBehavior,
                        modifier = Modifier.padding(top = extraTop)
                    )
                } else {
                    LargeFlexibleTopAppBar(
                        // 标题/副标题不写死字号：大标题栏自己按展开/收起插值文本样式
                        title = {
                            Text(
                                text = titleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        subtitle = {
                            Text(
                                text = subtitleText,
                                // 副标题默认 onSurfaceVariant（本主题是 60% 标签色），
                                // 压在 surface 上不足 4.5:1，收紧到 onSurface 透明度档
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = actions,
                        colors = appBarColors,
                        scrollBehavior = scrollBehavior,
                        modifier = Modifier.padding(top = extraTop)
                    )
                }
            }
        ) { innerPadding ->
            val topInset = innerPadding.calculateTopPadding()
            when (val state = homeData) {
                is HomeUiState.Loading -> HomeLoading(
                    topInset = topInset,
                    bottomInset = bottomInset,
                    modifier = Modifier.fillMaxSize()
                )

                is HomeUiState.NoData -> HomeEmptyBody(
                    topInset = topInset,
                    bottomInset = bottomInset,
                    scrollState = scrollState,
                    onStartClick = { viewModel.showNewCycleSheet() }
                )

                is HomeUiState.Success -> HomeDataBody(
                    state = state,
                    topInset = topInset,
                    bottomInset = bottomInset,
                    scrollState = scrollState,
                    onRecordClick = { viewModel.showRecordSheet() },
                    onStartCycleClick = { viewModel.showNewCycleSheet() },
                    onEndCycleClick = { viewModel.showEndCycleDialog() },
                    onPhaseClick = { showPhaseDetail = true }
                )
            }
        }

        // ---------------- 记录 / 新周期弹窗（M3 Expressive 底部弹窗） ----------------
        if (showRecordSheet || showNewCycleSheet) {
            RecordSheetM3(
                initialDate = selectedDate,
                hasCurrentCycle = successState?.hasCurrentCycle == true,
                existingRecord = existingRecord,
                onDismiss = {
                    if (showRecordSheet) viewModel.hideRecordSheet()
                    else viewModel.hideNewCycleSheet()
                },
                onSave = { date, flowLevel, symptoms, mood, note ->
                    if (showNewCycleSheet) {
                        viewModel.saveNewCycle(date, flowLevel, symptoms, mood, note)
                    } else {
                        viewModel.saveDailyRecord(date, flowLevel, symptoms, mood, note)
                    }
                }
            )
        }

        if (endPeriodInfo != null) {
            EndPeriodDialog(
                info = endPeriodInfo!!,
                onConfirm = { endDate -> viewModel.endCycle(endDate) },
                onDismiss = { viewModel.hideEndCycleDialog() }
            )
        }

        if (showNewCycleConfirmation) {
            HomeConfirmDialog(
                title = stringResource(R.string.home_new_cycle_title),
                message = stringResource(R.string.home_new_cycle_message),
                icon = Icons.Rounded.PlayArrow,
                confirmText = stringResource(R.string.cal_start_cycle),
                cancelText = stringResource(R.string.home_cancel),
                onConfirm = { viewModel.confirmNewCycle() },
                onDismiss = { viewModel.cancelNewCycle() }
            )
        }

        // ---------------- 阶段详情：M3 底部弹窗 ----------------
        if (showPhaseDetail && successState != null) {
            val cycleDay = successState.cycleDay
            val phaseDayIndex = remember(cycleDay, successState.cycleLength, successState.periodLength) {
                buildPhaseSegments(successState.cycleLength, successState.periodLength)
                    .firstOrNull { cycleDay in it.startDay..it.endDay }
                    ?.let { cycleDay - it.startDay + 1 } ?: cycleDay
            }
            PhaseDetailSheet(
                phase = successState.phase,
                phaseDayIndex = phaseDayIndex,
                cycleLength = successState.cycleLength,
                onDismiss = { showPhaseDetail = false }
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 顶栏溢出菜单：应用级动作（设置）。周期动作住在 Hero 卡里，不占导航 chrome。
// ----------------------------------------------------------------------------
@Composable
private fun HomeOverflowMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit
) {
    Box {
        IconButton(onClick = { onExpandedChange(true) }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.home_more),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        AppMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) }
        ) {
            AppMenuItem(
                text = stringResource(R.string.set_title),
                leadingIcon = Icons.Rounded.Settings,
                onClick = {
                    onExpandedChange(false)
                    onSettingsClick()
                }
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 有数据：Hero + 今日概览 + 今日贴士
// ----------------------------------------------------------------------------
@Composable
private fun HomeDataBody(
    state: HomeUiState.Success,
    topInset: Dp,
    bottomInset: Dp,
    scrollState: ScrollState,
    onRecordClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    onPhaseClick: () -> Unit
) {
    // 相位环擦洗（仅当前周期存在时可擦洗；预测模式退回静态环）
    val scrubState = rememberCycleRingScrubState(
        todayDay = state.cycleDay,
        cycleLength = state.cycleLength,
        enabled = state.hasCurrentCycle
    )
    val displayDay = scrubState?.previewDay ?: state.cycleDay
    val previewing = scrubState?.isPreviewing == true
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= TwoColumnBreakpoint
        val horizontalPadding = if (wide) 24.dp else 20.dp
        val contentMaxWidth = if (wide) WideContentMaxWidth else CompactContentMaxWidth

        Column(
            modifier = Modifier
                .fillMaxSize()
                // 横向挖孔在滚动体消费：内容让开，顶栏材质自己处理
                .horizontalCutoutInsets()
                .verticalScroll(scrollState)
                .padding(top = topInset, bottom = bottomInset + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
            ) {
                if (wide) {
                    // 双列：Hero 左（主角先出场）/ 概览与贴士右；窄↔宽切换顺序不变
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        CycleHeroCard(
                            displayDay = displayDay,
                            cycleDay = state.cycleDay,
                            daysUntilPeriod = state.daysUntilPeriod,
                            phase = state.phase,
                            hasCurrentCycle = state.hasCurrentCycle,
                            hasTodayRecord = state.hasTodayRecord,
                            cycleLength = state.cycleLength,
                            periodLength = state.periodLength,
                            previewing = previewing,
                            scrubState = scrubState,
                            ringSize = if (compactHeight) 180.dp else 248.dp,
                            onRecordClick = onRecordClick,
                            onStartCycleClick = onStartCycleClick,
                            onEndCycleClick = onEndCycleClick,
                            modifier = Modifier.weight(1f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            if (state.suggestEndPeriod) {
                                EndPeriodPromptCard(
                                    dayCount = state.cycleDay,
                                    onClick = onEndCycleClick
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                            GlanceSection(
                                daysUntilPeriod = state.daysUntilPeriod,
                                overdueDays = state.overdueDays,
                                ovulationDate = state.ovulationDate,
                                confidence = state.confidence,
                                confidenceSampleCount = state.confidenceSampleCount
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            PhaseTipCard(
                                phase = state.phase,
                                onOpenPhase = onPhaseClick
                            )
                        }
                    }
                } else {
                    CycleHeroCard(
                        displayDay = displayDay,
                        cycleDay = state.cycleDay,
                        daysUntilPeriod = state.daysUntilPeriod,
                        phase = state.phase,
                        hasCurrentCycle = state.hasCurrentCycle,
                        hasTodayRecord = state.hasTodayRecord,
                        cycleLength = state.cycleLength,
                        periodLength = state.periodLength,
                        previewing = previewing,
                        scrubState = scrubState,
                        ringSize = if (compactHeight) 172.dp else 236.dp,
                        onRecordClick = onRecordClick,
                        onStartCycleClick = onStartCycleClick,
                        onEndCycleClick = onEndCycleClick
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    if (state.suggestEndPeriod) {
                        EndPeriodPromptCard(
                            dayCount = state.cycleDay,
                            onClick = onEndCycleClick
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    GlanceSection(
                        daysUntilPeriod = state.daysUntilPeriod,
                        overdueDays = state.overdueDays,
                        ovulationDate = state.ovulationDate,
                        confidence = state.confidence,
                        confidenceSampleCount = state.confidenceSampleCount
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    PhaseTipCard(
                        phase = state.phase,
                        onOpenPhase = onPhaseClick
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

// ----------------------------------------------------------------------------
// Hero：相位着色卡 + 可擦洗相位环 + 动作槽
// ----------------------------------------------------------------------------
@Composable
private fun CycleHeroCard(
    displayDay: Int,
    cycleDay: Int,
    daysUntilPeriod: Int,
    phase: CyclePhase,
    hasCurrentCycle: Boolean,
    hasTodayRecord: Boolean,
    cycleLength: Int,
    periodLength: Int,
    previewing: Boolean,
    scrubState: CycleRingScrubState?,
    ringSize: Dp,
    onRecordClick: () -> Unit,
    onStartCycleClick: () -> Unit,
    onEndCycleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isDarkTheme()
    // 强调相位：擦洗时取预览日所属弧段，平时取当前相位
    val accentPhase = if (scrubState != null) {
        phaseForDay(displayDay, cycleLength, periodLength)
    } else {
        emphasisPhaseFor(cycleDay, cycleLength, periodLength, phase)
    }
    val accentInfo = phaseData(accentPhase)
    // 相位色 12%（深色 22%）压在 surface 上：颜色随相位平滑换，文字仍用 onSurface 档
    val tintAlpha = if (isDark) 0.22f else 0.12f
    val surfaceColor = MaterialTheme.colorScheme.surface
    val container by animateColorAsState(
        targetValue = accentInfo.accent.copy(alpha = tintAlpha).compositeOver(surfaceColor),
        animationSpec = tween(320),
        label = "heroTint"
    )
    val ink by animateColorAsState(
        targetValue = accentInfo.accentText,
        animationSpec = tween(320),
        label = "heroInk"
    )

    // 入场：淡入 + 轻微缩放（spring 收尾，可被打断）
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val entryAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "heroAlpha"
    )
    val entryScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "heroScale"
    )

    // 环心大数字：settle 日变化时 spring 弹跳（拖拽途中不反复重启动画）
    val numberScale = remember { Animatable(1f) }
    val scrubbing = scrubState?.isScrubbing == true
    val settledDay = if (scrubbing) null else displayDay
    LaunchedEffect(settledDay) {
        if (settledDay != null) {
            numberScale.snapTo(1.06f)
            numberScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    // 环心数字字号随环径收缩（矮窗 / 窄屏不顶出色带）
    val numberSize = (ringSize.value * 0.27f).coerceIn(34f, 62f).sp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = entryScale
                scaleY = entryScale
                alpha = entryAlpha
            },
        shape = CardShape,
        color = container,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CyclePhaseWheel(
                cycleDay = cycleDay,
                cycleLength = cycleLength,
                periodLength = periodLength,
                currentPhase = phase,
                containerColor = container,
                size = ringSize,
                strokeWidth = if (ringSize < 200.dp) 12.dp else 15.dp,
                scrubState = scrubState,
                contentDescription = if (hasCurrentCycle) {
                    stringResource(R.string.home_cd_cycle_progress, displayDay)
                } else {
                    stringResource(R.string.home_cd_predicted, displayDay)
                }
            ) {
                when {
                    hasCurrentCycle -> RingCenter(
                        icon = accentInfo.icon,
                        label = stringResource(accentPhase.displayNameRes()),
                        numberSize = numberSize,
                        big = ringBigDayLine(
                            prefix = stringResource(R.string.home_ring_day_prefix_short),
                            number = "$displayDay",
                            suffix = stringResource(R.string.home_ring_day_suffix_short),
                            numberColor = ink
                        ),
                        sub = if (previewing) {
                            stringResource(R.string.home_expressive_preview)
                        } else {
                            stringResource(R.string.home_ring_day_sub, cycleLength)
                        },
                        subHighlighted = previewing,
                        accent = ink,
                        scale = numberScale.value
                    )

                    daysUntilPeriod > 0 -> RingCenter(
                        icon = Icons.Rounded.WaterDrop,
                        label = stringResource(R.string.home_ring_left_prefix),
                        numberSize = numberSize,
                        big = ringBigDayLine(
                            prefix = stringResource(R.string.home_ring_left_prefix_short),
                            number = "$daysUntilPeriod",
                            suffix = stringResource(R.string.home_ring_left_suffix_short),
                            numberColor = ink
                        ),
                        sub = stringResource(R.string.home_ring_left_sub),
                        subHighlighted = false,
                        accent = ink,
                        scale = numberScale.value
                    )

                    else -> RingCenter(
                        icon = Icons.Rounded.WaterDrop,
                        label = stringResource(R.string.home_ring_today_label),
                        numberSize = numberSize,
                        big = ringBigDayLine(
                            prefix = "",
                            number = stringResource(R.string.home_ring_today),
                            suffix = "",
                            numberColor = ink
                        ),
                        sub = null,
                        subHighlighted = false,
                        accent = ink,
                        scale = numberScale.value
                    )
                }
            }

            // 动作槽：固定最小高度，擦洗进出时卡片高度不变
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                contentAlignment = Alignment.Center
            ) {
                if (previewing && scrubState != null) {
                    // 擦洗中：暂时偏离今天时的返回入口（单枚，整行宽，好点）
                    FilledTonalButton(
                        onClick = { scrubState.backToToday() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = CircleShape
                    ) {
                        Text(
                            text = stringResource(R.string.home_back_to_today),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else if (hasCurrentCycle) {
                    HeroCycleActions(
                        hasTodayRecord = hasTodayRecord,
                        onRecordClick = onRecordClick,
                        onEndCycleClick = onEndCycleClick
                    )
                } else {
                    // 预测模式：主操作是开始新经期
                    Button(
                        onClick = onStartCycleClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_period_started),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

// 周期动作组：主操作（记录 / 编辑今天）+ 次要操作（结束周期）。
// 常规字号下并排（主操作略宽）；系统字号 ≥1.5× 时改为上下堆叠——
// 并排两枚在窄屏大字号下会把「结束周期」挤成省略号，堆叠保住完整文案。
@Composable
private fun HeroCycleActions(
    hasTodayRecord: Boolean,
    onRecordClick: () -> Unit,
    onEndCycleClick: () -> Unit
) {
    val stacked = LocalDensity.current.fontScale >= 1.5f
    if (stacked) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RecordTodayButton(
                hasTodayRecord = hasTodayRecord,
                onClick = onRecordClick,
                modifier = Modifier.fillMaxWidth()
            )
            EndCycleButton(
                onClick = onEndCycleClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RecordTodayButton(
                hasTodayRecord = hasTodayRecord,
                onClick = onRecordClick,
                modifier = Modifier.weight(1.25f)
            )
            EndCycleButton(
                onClick = onEndCycleClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RecordTodayButton(
    hasTodayRecord: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = if (hasTodayRecord) Icons.Rounded.Edit else Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(
                if (hasTodayRecord) R.string.cal_edit_record
                else R.string.cal_record_today
            ),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
private fun EndCycleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = CircleShape,
        border = BorderStroke(
            width = 1.dp,
            // 这枚按钮坐在相位淡底（container, tone 90/30）上，而不是普通 surface：
            // outline(tone 50/60) 是按 surface 定的，压到深色 tone-30 容器上只有 2.93:1，
            // 达不到非文本图形 3:1。onSurfaceVariant 在两种底色上都是 6.6–9:1，
            // 也是 M3 组件（芯片/分段按钮）给描边用的角色。
            color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Stop,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.cal_end_cycle),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

// 环心三段式文案：相位（图标 + 名称）/ 大号数字 / 次级说明
@Composable
private fun RingCenter(
    icon: ImageVector,
    label: String,
    big: AnnotatedString,
    sub: String?,
    subHighlighted: Boolean,
    accent: Color,
    scale: Float,
    numberSize: TextUnit = 56.sp
) {
    // 环心文案单独钳制 fontScale：环是固定直径的图形，字号无限放大会顶出色带
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density,
            fontScale = density.fontScale.coerceAtMost(RingTextFontScaleCap)
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = accent
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = big,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = numberSize,
                    lineHeight = numberSize * 1.05f,
                    letterSpacing = (-1.6).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
            )
            if (sub != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (subHighlighted) {
                        accent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

// 「第 X 天」三段式：前缀/后缀小号半粗，数字特粗放大并取相位强调色
private fun ringBigDayLine(
    prefix: String,
    number: String,
    suffix: String,
    numberColor: Color
): AnnotatedString = buildAnnotatedString {
    withStyle(
        SpanStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp
        )
    ) { append(prefix) }
    withStyle(
        SpanStyle(
            fontWeight = FontWeight.Bold,
            color = numberColor
        )
    ) { append(number) }
    withStyle(
        SpanStyle(
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp
        )
    ) { append(suffix) }
}

// ----------------------------------------------------------------------------
// 今日概览：两枚等宽统计瓦片
// ----------------------------------------------------------------------------
// ----------------------------------------------------------------------------
// 经期过长提示：超过"预测经期长度 + 2 天"时问一句"是否已经结束"
// （点开结束经期对话框，可补一个结束日——避免用户随手点结束、结果把整月补成经期）
// ----------------------------------------------------------------------------
@Composable
private fun EndPeriodPromptCard(
    dayCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = MaterialTheme.colorScheme.tertiaryContainer
    val content = MaterialTheme.colorScheme.onTertiaryContainer
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ListCardShape,
        color = container,
        contentColor = content
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(content.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_end_period_prompt_title, dayCount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = content
                )
                Text(
                    text = stringResource(R.string.home_end_period_prompt_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = content,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun GlanceSection(
    daysUntilPeriod: Int,
    overdueDays: Int?,
    ovulationDate: LocalDate?,
    confidence: Prediction.ConfidenceLevel?,
    confidenceSampleCount: Int,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val periodPhase = phaseData(CyclePhase.MENSTRATION)
    val ovulationPhase = phaseData(CyclePhase.OVULATION)

    val overdue = overdueDays?.takeIf { it > 0 }
    // 下次经期：优先推迟（用 error 色 + 文字双重表达），其次今天，再次倒计时
    val periodValue: String
    val periodSupporting: String
    val periodValueColor: Color
    when {
        overdue != null -> {
            periodValue = "$overdue"
            periodSupporting = stringResource(R.string.home_expressive_late)
            periodValueColor = MaterialTheme.colorScheme.error
        }
        daysUntilPeriod <= 0 -> {
            periodValue = stringResource(R.string.home_ring_today)
            periodSupporting = stringResource(R.string.home_next_period_today)
            periodValueColor = MaterialTheme.colorScheme.onSurface
        }
        else -> {
            val nextDate = remember(daysUntilPeriod) {
                LocalDate.now().plusDays(daysUntilPeriod.toLong())
            }
            periodValue = "$daysUntilPeriod"
            periodSupporting = nextDate.format(dateFormatter)
            periodValueColor = MaterialTheme.colorScheme.onSurface
        }
    }

    // 预计排卵：日期 + 距今天数（已过/未估算时只给能确定的那一部分）
    val ovulationDays = ovulationDate?.let {
        ChronoUnit.DAYS.between(LocalDate.now(), it).toInt()
    }
    val ovulationValue = ovulationDate?.format(dateFormatter)
    val ovulationSupporting = when {
        ovulationDate == null -> stringResource(R.string.home_expressive_not_yet)
        ovulationDays != null && ovulationDays >= 0 -> stringResource(R.string.home_days_later, ovulationDays)
        else -> stringResource(R.string.home_expressive_passed)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(text = stringResource(R.string.home_expressive_glance))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatTile(
                label = stringResource(R.string.home_next_period),
                value = periodValue,
                unit = stringResource(R.string.home_expressive_days_unit),
                supporting = periodSupporting,
                valueColor = periodValueColor,
                icon = Icons.Rounded.WaterDrop,
                iconTint = periodPhase.accentText,
                iconContainer = periodPhase.container,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            StatTile(
                label = stringResource(R.string.home_expressive_ovulation),
                value = ovulationValue ?: "—",
                unit = null,
                supporting = ovulationSupporting,
                icon = PhaseIcons.Ovulation,
                iconTint = ovulationPhase.accentText,
                iconContainer = ovulationPhase.container,
                valueSize = 26.sp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
        // 预测可信度：样本足够（≥2 个周期长度）才展示，避免"0 个周期也显示可信度中"
        if (confidence != null && confidenceSampleCount >= 2) {
            Row(
                modifier = Modifier.padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(
                        R.string.home_confidence_format,
                        stringResource(confidence.displayNameRes()),
                        confidenceSampleCount
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    unit: String?,
    supporting: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    valueSize: TextUnit = 30.sp
) {
    Surface(
        modifier = modifier,
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = valueSize,
                        lineHeight = valueSize * 1.1f,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = valueColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 3.dp, bottom = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = if (valueColor == MaterialTheme.colorScheme.error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

// ----------------------------------------------------------------------------
// 今日贴士：相位图标 + 贴士正文 + chevron（整卡一个可点目标，点开阶段详情）
// ----------------------------------------------------------------------------
@Composable
private fun PhaseTipCard(
    phase: CyclePhase,
    onOpenPhase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val info = phaseData(phase)
    val tips = stringArrayResource(getTodayTipResArray(phase))
    // 按一年中的第几天取一条：当天稳定，隔天换一条（与旧版「今日贴士」同源数据）
    val tip = remember(phase, tips.size) {
        if (tips.isEmpty()) null else tips[LocalDate.now().dayOfYear % tips.size]
    }

    Surface(
        onClick = onOpenPhase,
        modifier = modifier.fillMaxWidth(),
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(info.container),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = info.icon,
                    contentDescription = null,
                    tint = info.accentText,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_today_tip),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tip != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            lineHeight = 23.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 空态：primaryContainer 高饱和 Hero（绽放花 + 主标题 + 开始 CTA）+ 功能预告
// ----------------------------------------------------------------------------
@Composable
private fun HomeEmptyBody(
    topInset: Dp,
    bottomInset: Dp,
    scrollState: ScrollState,
    onStartClick: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= TwoColumnBreakpoint
        val horizontalPadding = if (wide) 24.dp else 20.dp
        val contentMaxWidth = if (wide) WideContentMaxWidth else CompactContentMaxWidth

        Column(
            modifier = Modifier
                .fillMaxSize()
                .horizontalCutoutInsets()
                .verticalScroll(scrollState)
                .padding(top = topInset, bottom = bottomInset + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
            ) {
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        EmptyBloomHero(
                            onStartClick = onStartClick,
                            modifier = Modifier.weight(1f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            FeaturePreviewSection()
                        }
                    }
                } else {
                    EmptyBloomHero(onStartClick = onStartClick)
                    Spacer(modifier = Modifier.height(32.dp))
                    FeaturePreviewSection()
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun EmptyBloomHero(
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 入场：淡入 + 轻微缩放（与有数据页 Hero 同一节奏）
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "emptyAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "emptyScale"
    )
    // 插画外呼吸光环：平滑往复，色取主题主色（卡面是 primaryContainer，光环用 onPrimaryContainer 更明显）
    val haloColor = MaterialTheme.colorScheme.onPrimaryContainer
    val haloTransition = rememberInfiniteTransition(label = "emptyHalo")
    val haloPhase by haloTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emptyHaloPhase"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            },
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(172.dp)
                    .drawBehind {
                        val baseRadius = size.minDimension / 2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    haloColor.copy(alpha = 0.10f * (0.8f + 0.2f * haloPhase)),
                                    haloColor.copy(alpha = 0f)
                                ),
                                center = center,
                                radius = baseRadius
                            ),
                            radius = baseRadius * (1f + 0.08f * haloPhase),
                            center = center
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                PhaseBloomFlower(size = 148.dp)
            }
            Text(
                text = stringResource(R.string.home_empty_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 20.dp)
            )
            Text(
                text = stringResource(R.string.home_empty_message),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 320.dp)
            )
            Button(
                onClick = onStartClick,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .widthIn(min = 200.dp)
                    .heightIn(min = 52.dp),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.cal_start_cycle),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun FeaturePreviewSection(modifier: Modifier = Modifier) {
    val primaryIcon = MaterialTheme.colorScheme.primary
    val tipsPhase = phaseData(CyclePhase.OVULATION)
    val tipsAccent = tipsPhase.accent
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(text = stringResource(R.string.home_feature_preview_title))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FeatureCard(
                icon = Icons.Rounded.CalendarMonth,
                iconTint = primaryIcon,
                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                title = stringResource(R.string.home_feature_prediction),
                description = stringResource(R.string.home_feature_prediction_desc),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            FeatureCard(
                icon = Icons.Rounded.AutoAwesome,
                iconTint = tipsAccent,
                iconContainer = tipsPhase.container,
                title = stringResource(R.string.home_feature_tips),
                description = stringResource(R.string.home_feature_tips_desc),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun FeatureCard(
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = ListCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 加载态：M3 形变加载指示器
// ----------------------------------------------------------------------------
@Composable
private fun HomeLoading(
    topInset: Dp,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .padding(top = topInset, bottom = bottomInset),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            LoadingIndicator(
                modifier = Modifier.size(48.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.home_loading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 阶段详情：M3 底部弹窗（说明 + 今日贴士），关闭有显式按钮
// ----------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhaseDetailSheet(
    phase: CyclePhase,
    phaseDayIndex: Int,
    cycleLength: Int,
    onDismiss: () -> Unit
) {
    val info = phaseData(phase)
    val tips = stringArrayResource(getTodayTipResArray(phase))
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(info.container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = info.icon,
                        contentDescription = null,
                        tint = info.accentText,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(phase.displayNameRes()),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.home_ring_day_unit,
                            phaseDayIndex,
                            cycleLength
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(expressivePhaseDescriptionRes(phase)),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 20.dp)
            )

            Text(
                text = stringResource(R.string.home_phase_dialog_tips),
                style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp)
            )
            tips.forEach { tip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(info.accent)
                    )
                    Text(
                        text = tip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 12.dp)
            ) {
                Text(text = stringResource(R.string.set_close))
            }
        }
    }
}

// ----------------------------------------------------------------------------
// M3 确认弹窗（结束周期 / 开始新周期）
// ----------------------------------------------------------------------------
@Composable
private fun HomeConfirmDialog(
    title: String,
    message: String,
    icon: ImageVector,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text = title) },
        text = { Text(text = message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = cancelText)
            }
        }
    )
}

// ----------------------------------------------------------------------------
// 文案映射与顶栏让位
// ----------------------------------------------------------------------------

private fun homeGreetingRes(): Int {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..11 -> R.string.home_greeting_morning
        in 12..17 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
}

private fun expressivePhaseDescriptionRes(phase: CyclePhase): Int = when (phase) {
    CyclePhase.MENSTRATION -> R.string.phase_desc_menstruation
    CyclePhase.FOLLICULAR -> R.string.phase_desc_follicular
    CyclePhase.OVULATION -> R.string.phase_desc_ovulation
    CyclePhase.FERTILE -> R.string.phase_desc_fertile
    CyclePhase.LUTEAL -> R.string.phase_desc_luteal
    CyclePhase.SAFE -> R.string.phase_desc_safe
}

/**
 * 顶部 chrome 占位：宽屏已改为左侧导航轨，顶部不再有悬浮胶囊（恒为 0）。
 * 仍读 [LocalTopBarInset]，将来若恢复顶部 chrome 不必再改各页。
 */
@Composable
private fun homeTopBarExtraTop(): Dp = LocalTopBarInset.current

// ============================================================================
// 预览
// ============================================================================

private fun previewSuccess(
    cycleDay: Int,
    daysUntilPeriod: Int,
    phase: CyclePhase,
    hasTodayRecord: Boolean = false
) = HomeUiState.Success(
    cycleDay = cycleDay,
    daysUntilPeriod = daysUntilPeriod,
    phase = phase,
    totalCycles = 8,
    hasData = true,
    hasCurrentCycle = true,
    cycleLength = 28,
    periodLength = 5,
    daysUntilNextPhase = 3,
    nextPhase = CyclePhase.OVULATION,
    ovulationDate = LocalDate.now().plusDays(9),
    overdueDays = null,
    hasTodayRecord = hasTodayRecord
)

@Preview(showBackground = true, name = "首页 M3E · 经期")
@Composable
private fun HomeExpressivePreview_Menstruation() {
    PeriodVibeTheme {
        HomeDataBody(
            state = previewSuccess(4, 24, CyclePhase.MENSTRATION, hasTodayRecord = true),
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 M3E · 黄体期")
@Composable
private fun HomeExpressivePreview_Luteal() {
    PeriodVibeTheme {
        HomeDataBody(
            state = previewSuccess(23, 5, CyclePhase.LUTEAL),
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 M3E · 空状态")
@Composable
private fun HomeExpressivePreview_Empty() {
    PeriodVibeTheme {
        HomeEmptyBody(
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            onStartClick = {}
        )
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=1180dp,height=820dp,dpi=280",
    name = "首页 M3E · 平板双列"
)
@Composable
private fun HomeExpressivePreview_Tablet() {
    PeriodVibeTheme {
        HomeDataBody(
            state = previewSuccess(23, 5, CyclePhase.LUTEAL),
            topInset = 0.dp,
            bottomInset = 0.dp,
            scrollState = rememberScrollState(),
            onRecordClick = {},
            onStartCycleClick = {},
            onEndCycleClick = {},
            onPhaseClick = {}
        )
    }
}

@Preview(showBackground = true, name = "首页 M3E · 加载")
@Composable
private fun HomeExpressivePreview_Loading() {
    PeriodVibeTheme {
        HomeLoading(topInset = 0.dp, bottomInset = 0.dp)
    }
}

// 今日贴士：按阶段取 string-array 的资源 ID
fun getTodayTipResArray(phase: CyclePhase): Int {
    return when (phase) {
        CyclePhase.MENSTRATION -> R.array.home_tips_menstruation
        CyclePhase.FOLLICULAR -> R.array.home_tips_follicular
        CyclePhase.OVULATION -> R.array.home_tips_ovulation
        CyclePhase.FERTILE -> R.array.home_tips_fertile
        CyclePhase.LUTEAL -> R.array.home_tips_luteal
        CyclePhase.SAFE -> R.array.home_tips_safe
    }
}

