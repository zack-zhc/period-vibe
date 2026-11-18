package com.example.periodvibe.ui.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import com.example.periodvibe.ui.glass.AdaptiveSheet
import com.example.periodvibe.ui.glass.SheetDragHandleStyle
import com.example.periodvibe.ui.components.CyclePrimaryButton
import com.example.periodvibe.ui.components.ErrorSnackbarEffect
import com.example.periodvibe.ui.components.StatTile
import com.example.periodvibe.ui.glass.IosConfirmAlert
import com.example.periodvibe.ui.glass.rememberPressState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.example.periodvibe.ui.glass.FrostedTopBar
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.iosLargeTitleCollapse
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.ui.components.StatCard
import com.example.periodvibe.ui.history.components.DailyRecordRow
import com.example.periodvibe.ui.home.PhaseBloomFlower
import com.example.periodvibe.ui.home.RecordBottomSheetContent
import com.example.periodvibe.ui.home.RecordSheetHeightFraction
import com.example.periodvibe.ui.theme.CalendarOvulationDark
import com.example.periodvibe.ui.theme.CalendarOvulationLight
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import com.example.periodvibe.ui.theme.CardContentInset
import com.example.periodvibe.ui.theme.OnCalendarPeriodDark
import com.example.periodvibe.ui.theme.OnCalendarPeriodLight
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.SuperellipseShape
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.MaterialThemeCalendarColors
import com.example.periodvibe.utils.AppDateFormats
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.CompositionLocalProvider
import com.example.periodvibe.ui.glass.LocalPageHazeState
import com.example.periodvibe.ui.glass.GlassButtonVariant
import com.example.periodvibe.ui.glass.GlassIconButton
import com.example.periodvibe.ui.glass.NavGlassActionIconSize
import com.example.periodvibe.ui.glass.NavGlassActionSize
import com.example.periodvibe.ui.glass.GlassButtonTone
import com.example.periodvibe.ui.glass.GlassAction
import com.example.periodvibe.ui.glass.GlassActionGroup

// 编辑模式显隐统计卡/年份分组头的 spring 过渡（已降低弹性，临界阻尼不反弹）
private val editModeEnter = expandVertically(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
) + fadeIn(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
)

private val editModeExit = shrinkVertically(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
) + fadeOut(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
)

// 上面两支参数同时被"一镜到底"的几何动画复用（同一条曲线、只是量纲不同）：
// expandHorizontally / animateDpAsState / fade 各自要自己的量纲，写死同一组弹簧参数即可
private val editMorphFloatSpec: FiniteAnimationSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)
private val editMorphSizeSpec: FiniteAnimationSpec<IntSize> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

private val editMorphDpSpec: AnimationSpec<Dp> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

// ============================================================================
// 空态 ⇄ 有数据的整页交接（一镜到底）
//
// 两套 body 不是"换一屏"，而是同一次镜头运动：
// - 一支进度 [dataRevealSpec] 从 0 走到 1，空态按 1−p 淡出、有数据按 p 淡入，
//   两层在过渡期同时在场（见 HistoryScreen 的 showDataBody / showEmptyBody）；
// - 各块再按**错峰**分段：空态的花先让位 → 引导文案随后 → 有数据的标题就位 →
//   统计摘要浮现 → 卡片列表落定。用 [stage] 把整页进度切段即可，
//   所以"谁先谁后"只由几条数字决定，不需要另写一套编排。
// ============================================================================

/** 整页交接时长（两层驻留时间与它同长） */
private const val DataRevealMillis = 560

/**
 * 加载指示的登场延迟：短于这个时长的加载**不画任何指示**，只留页面底色。
 * Room 的首个快照通常几十毫秒就到，先冒一朵加载花再被数据顶掉，读作"闪了一下空态"。
 */
private const val LoadingIndicatorDelayMillis = 200L

private val dataRevealSpec: AnimationSpec<Float> = tween(
    durationMillis = DataRevealMillis,
    // 标准 ease-in-out：交接是"镜头移动"，不是"点一下就换"——起收都留一点余量，
    // 交叉淡入的中段才不会被一次冲过去
    easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
)

/** 把整页进度 [p] 的 [from]…[to] 段映射成这一块自己的 0→1（错峰用） */
private fun stage(p: Float, from: Float, to: Float): Float =
    ((p - from) / (to - from)).coerceIn(0f, 1f)

/**
 * 入场块：按 [stage] 从下方 [rise] 就位、并由 0.985 微放大到 1（绘制期读进度，逐帧不重组）。
 *
 * **这里不碰 alpha**：整页的淡入淡出由外层那一支 root alpha 负责（空态 1−p / 有数据 p）。
 * 两处都乘会得到"两头都在半透明"的中间帧——实测整屏会空一下（每块只剩 2~30% 不透明度）。
 *
 * @param progress 整页交接进度（State 的读取器，别在组合期求值）
 */
private fun Modifier.stageIn(
    progress: () -> Float,
    from: Float,
    to: Float,
    rise: Dp = 26.dp
): Modifier = this.graphicsLayer {
    val t = stage(progress(), from, to)
    translationY = rise.toPx() * (1f - t)
    val s = 0.985f + 0.015f * t
    scaleX = s
    scaleY = s
}

/**
 * 退场块：与 [stageIn] 同一支进度反向走——向上让开并微缩（同样只管几何，不管透明度）。
 * 空态的花与文案用它，读作"被有数据的内容顶上去"，而不是原地消失。
 */
private fun Modifier.stageOut(
    progress: () -> Float,
    from: Float,
    to: Float,
    lift: Dp = 22.dp
): Modifier = this.graphicsLayer {
    val t = stage(progress(), from, to)
    translationY = -lift.toPx() * t
    val s = 1f - 0.04f * t
    scaleX = s
    scaleY = s
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun HistoryScreen(
    onNavigateBack: () -> Unit,
    /** 多选编辑态变化上报：宿主据此把底栏下滑收起，批量选择时保专注（删除入口在顶栏） */
    onEditModeChange: (Boolean) -> Unit = {},
    darkTheme: Boolean = isDarkTheme(),
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val historyData by viewModel.historyData.collectAsStateWithLifecycle()
    val selectedCycleId by viewModel.selectedCycleId.collectAsStateWithLifecycle()
    val showDeleteDialog by viewModel.showDeleteDialog.collectAsStateWithLifecycle()
    val showDeleteRecordDialog by viewModel.showDeleteRecordDialog.collectAsStateWithLifecycle()
    val showEditDialog by viewModel.showEditDialog.collectAsStateWithLifecycle()
    // 空态"去记录"：就地弹新建记录抽屉（不再路由回首页）
    val showRecordSheet by viewModel.showRecordSheet.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val selectedCycles by viewModel.selectedCycles.collectAsStateWithLifecycle()
    val showDeleteSelectedDialog by viewModel.showDeleteSelectedDialog.collectAsStateWithLifecycle()
    val isDark = darkTheme

    // 多选编辑态：宿主底栏下滑让位，退出编辑后恢复
    LaunchedEffect(isEditMode) { onEditModeChange(isEditMode) }

    val snackbarHostState = remember { SnackbarHostState() }
    // 列表滚动状态：驱动悬浮导航的材质层/标题渐显与大标题视差（预览 chromeTick）
    val listState = rememberSaveable(saver = androidx.compose.foundation.lazy.LazyListState.Saver) {
        androidx.compose.foundation.lazy.LazyListState()
    }
    // 滚动像素偏移（由大标题 onGloballyPositioned 实测，静止为 0）；
    // 消费方按 MutableState<Float> 读，用 Float 特化工厂免装箱
    val scrollY = remember { mutableFloatStateOf(0f) }
    // 悬浮顶栏材质渐显驱动 + iOS 橡皮筋过滚（共享组件）
    val rubberBand = rememberIosRubberBand(listState)
    // 空状态滚动体：无数据时顶栏与橡皮筋仍接入（返回钮常在、页面可拖拽过滚回弹）
    val emptyScroll = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    val emptyBand = rememberIosRubberBand(emptyScroll)
    // 玻璃返回钮的采样源：本页滚动体（见 HistoryContent / EmptyState 的 hazeSource）
    val hazeState = rememberHazeState()

    // 错误 Snackbar 展示（共享副作用组件，收值不收流）
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    ErrorSnackbarEffect(
        errorMessageRes = errorMessageRes,
        snackbarHostState = snackbarHostState,
        onConsumed = { viewModel.consumeError() }
    )

    // 检查是否有数据
    val hasData = when (val state = historyData) {
        is HistoryUiState.Success -> state.hasData
        else -> false
    }
    // 顶栏 + 号的在场判定：Loading 期间 hasData 也是 false，但那时页面还没有空态，
    // 直接拿 hasData 会让 + 号在加载那一帧闪一下就换形——要求状态已落定为 Success 且无数据

    // 空态 ⇄ 有数据的整页交接（reveal / showDataBody / showEmptyBody）整体搬进
    // HistoryUiState.Success 分支：进度必须在**首次拿到真实状态的那一帧**就从目标值起步。
    // 放在这里的话，Loading 期间 hasData 恒为 false，初值/main 目标会被钉在"空态"，
    // 数据一到再播一遍"空态 → 有数据"的交接——进页面先冒一朵花，正是要修的现象。
    // 反向交接（删到没有数据）时，退场那一层要画**最后一份有数据的样子**，而且
    // **编辑态也要按"删除前那一眼"冻住**：ViewModel 删除后会把 isEditMode 置 false，
    // 退场层若跟着退出编辑态，画面会先闪一屏有数据的浏览态列表——读作"先到有数据再到无数据"。
    // 只在"有数据"的帧里更新快照，所以数据变空那一刻取到的是删除前的样子。
    // SideEffect 在组合成功后才写，数据刚到的那一帧取到旧值也没关系（那帧 alpha≈0）。
    var lastDataSnapshot by remember { mutableStateOf(historyData) }
    var lastEditMode by remember { mutableStateOf(isEditMode) }
    SideEffect {
        val latest = historyData
        if (latest is HistoryUiState.Success && latest.hasData) {
            lastDataSnapshot = latest
            lastEditMode = isEditMode
        }
    }

    // 机位度量按整窗 Material Window Size Class 取档（design-preview/history-adaptive-preview.html）：
    // 宽 Compact → 单列瀑布流；宽 Medium → 双列分工（左列大标题+统计常驻 / 右列列表独立滚动）；
    // 宽 Expanded → 924 限宽居中双列 + 居中 form sheet；高 Compact → 纵向度量全压缩。
    // 编辑抽屉与页面内容共用同一档位（整窗口径天然覆盖抽屉，sheetMetrics 链路废弃）。
    // Activity 走系统默认销毁重建（manifest 无 configChanges），WSC 配置链路每次重建都新鲜
    val activity = LocalContext.current as android.app.Activity
    val windowSizeClass = calculateWindowSizeClass(activity)
    val metrics = remember(windowSizeClass) { HistoryMetrics.forWindowSizeClass(windowSizeClass) }
    Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        // 悬浮底栏占位并进内容 inset：列表 contentPadding 与 Snackbar 自动让位，
        // 内容从玻璃下滚过、滚到末尾不被胶囊永久遮挡
        contentWindowInsets = bottomBarContentWindowInsets()
    ) { paddingValues ->
        Box(
            // edge-to-edge：底部 inset 交给 LazyColumn contentPadding；
            // 横向挖孔 inset 下移到滚动体/内容列消费（见 HistoryContent / EmptyState），
            // 顶栏材质层得以通栏贴齐屏边（与日历页 02988fb 同款修复）：
            // 横屏挖孔在侧边垂直居中，与屏顶的顶栏行不相交，通栏不碰挖孔
            modifier = Modifier
                .fillMaxSize()
        ) {
            when (val state = historyData) {
                is HistoryUiState.Loading -> {
                    // 加载指示**延迟登场**：Room 的首个快照通常几十毫秒就到，先进页面先冒
                    // 一朵加载花、再被数据页顶掉，读起来同样是"闪了一下空态"。
                    // 所以前 [LoadingIndicatorDelayMillis] 只铺底色，真的慢才出那朵花。
                    var showLoadingIndicator by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(LoadingIndicatorDelayMillis)
                        showLoadingIndicator = true
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalCutoutInsets()
                            .padding(top = paddingValues.calculateTopPadding())
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        if (showLoadingIndicator) {
                            LoadingState(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
                is HistoryUiState.Success -> {
                    // 退场那一层画"最后一份有数据的样子"（见 lastDataSnapshot / lastEditMode）
                    val shown = if (state.hasData) state else {
                        (lastDataSnapshot as? HistoryUiState.Success) ?: state
                    }
                    val shownEditMode = if (state.hasData) isEditMode else lastEditMode
                    // 整页交接进度：0 = 空态在场、1 = 有数据在场。
                    // 初值直接取**首个真实状态**（Loading 期间本分支根本不组合），所以进页面时
                    // 有数据就已经是 1（有数据那一层落位、空态层不参与），不再从空态那一帧开始播；
                    // 只有在本页里真的发生 空 ⇄ 有数据（第一次记录 / 删到没有）才 animateTo。
                    val reveal = remember { Animatable(if (state.hasData) 1f else 0f) }
                    // 绘制期读取器：各家只在 graphicsLayer / Modifier 里调用，组合期不解引用 ——
                    // 逐帧推进的只是绘制层，整页（尤其列表）不重组
                    val revealProgress: () -> Float = remember { { reveal.value } }
                    // 过渡期两层都留在组合里（退场那层靠 alpha 让位），走完再拆——
                    // 直接用 if (state.hasData) 二选一会在切换的那一帧先空一屏
                    var showDataBody by remember { mutableStateOf(state.hasData) }
                    var showEmptyBody by remember { mutableStateOf(!state.hasData) }
                    LaunchedEffect(state.hasData) {
                        val target = if (state.hasData) 1f else 0f
                        // 首次就位（或已经在位）：不播动画，两层标记也已按初值摆好
                        if (reveal.value == target) return@LaunchedEffect
                        if (state.hasData) {
                            showDataBody = true
                            reveal.animateTo(target, dataRevealSpec)
                            showEmptyBody = false
                        } else {
                            showEmptyBody = true
                            reveal.animateTo(target, dataRevealSpec)
                            showDataBody = false
                        }
                    }
                    // 空态 ⇄ 有数据：两套 body 在过渡期**同时在位**，由同一支进度 reveal 交接。
                    //
                    // 层序 = 退场那层在下、进场那层在上，且**只有进场那层带 alpha**：
                    // 两层各自半透明会叠成"两边都 40%"，中段整屏发白（实测过）；
                    // 上面这层从透明淡到不透明、下面那层始终不透明，才是干净的交叉溶解。
                    // 两端各自多留一帧（showXxx 标记），过渡走完再把退场层拆掉。
                    val emptyBody: @Composable () -> Unit = {
                        EmptyState(
                            scrollState = emptyScroll,
                            band = emptyBand,
                            contentTopInset = paddingValues.calculateTopPadding(),
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            metrics = metrics,
                            // 空态的"去记录"就在正文里（全站同一枚 CTA）：
                            // 顶栏不再挂空态动作，只剩返回 / 编辑
                            onRecordClick = { viewModel.showRecordSheet() },
                            // 空态这一侧的错峰：花先让位、引导文案随后（几何在绘制期算）。
                            // 只在"退场"时吃进度；它作为进场方时保持静止，动的是它自己的入场动线
                            reveal = if (state.hasData) revealProgress else { { 0f } },
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(hazeState)
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }
                    val dataBody: @Composable () -> Unit = {
                        HistoryContent(
                            listState = listState,
                            scrollYState = scrollY,
                            rubberBand = rubberBand,
                            topInset = paddingValues.calculateTopPadding(),
                            cycles = shown.cycles,
                            selectedCycleId = selectedCycleId,
                            // 退场时保持"删除前那一眼"的编辑态（见 lastEditMode）
                            isEditMode = shownEditMode,
                            selectedCycles = selectedCycles,
                            onCycleClick = { cycleId ->
                                if (shownEditMode) {
                                    viewModel.toggleCycleSelection(cycleId)
                                } else {
                                    if (selectedCycleId == cycleId) {
                                        viewModel.deselectCycle()
                                    } else {
                                        viewModel.selectCycle(cycleId)
                                    }
                                }
                            },
                            onCycleLongClick = { cycleId ->
                                if (!shownEditMode) {
                                    viewModel.enterEditModeWithSelection(cycleId)
                                }
                            },
                            onRecordEditClick = { record ->
                                viewModel.showEditDialog(record)
                            },
                            onRecordDeleteClick = { recordId ->
                                viewModel.showDeleteRecordDialog(recordId)
                            },
                            avgCycleLength = shown.avgCycleLength,
                            longestCycle = shown.longestCycle,
                            shortestCycle = shown.shortestCycle,
                            avgPeriodLength = shown.avgPeriodLength,
                            isDark = isDark,
                            metrics = metrics,
                            // edge-to-edge：底部 inset 进 LazyColumn contentPadding，列表可滑到屏幕底边
                            contentBottomInset = paddingValues.calculateBottomPadding(),
                            // 有数据这一侧的错峰：标题先就位 → 摘要浮现 → 卡片落定。
                            // 只在它进场/在场时吃进度；退场时几何冻在已就位的样子（否则会反向播一遍）
                            reveal = if (state.hasData) revealProgress else { { 1f } },
                            // 玻璃返回钮采样源：源节点自带实心底色，静止时采样层不透明
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(hazeState)
                                .background(MaterialTheme.colorScheme.surface)
                        )
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (state.hasData) {
                            // 进场：有数据压在上面，从透明渐显（底下的空态始终不透明）
                            if (showEmptyBody) emptyBody()
                            if (showDataBody) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = revealProgress() }
                                ) { dataBody() }
                            }
                        } else {
                            // 退场：空态压在上面渐显，底下的数据保持不透明
                            if (showDataBody) dataBody()
                            if (showEmptyBody) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = 1f - revealProgress() }
                                ) { emptyBody() }
                            }
                        }
                    }
                }
            }

            // 顶栏（共享组件）：不透明纯色材质 + 返回/统计圆钮 + 编辑胶囊 + 渐显标题；
            // 空状态换接空状态滚动体——返回钮常在，材质跟空状态滚动/过滚渐显
            FrostedTopBar(
                // 两种滚动体类型不同（LazyColumn / Column），走 scrollPx 基础重载统一驱动
                scrollPx = {
                    if (hasData) {
                        if (listState.firstVisibleItemIndex > 0) {
                            Float.POSITIVE_INFINITY
                        } else {
                            listState.firstVisibleItemScrollOffset.toFloat()
                        }
                    } else {
                        emptyScroll.value.toFloat()
                    }
                },
                topInset = paddingValues.calculateTopPadding(),
                hazeState = hazeState,
                rubberBand = if (hasData) rubberBand else emptyBand,
                leading = {
                    GlassIconButton(
                        variant = GlassButtonVariant.Plain,
                        tone = GlassButtonTone.Neutral,
                        // 浏览态 = 返回；批量编辑态 = 关闭（✕ 退出编辑并清空选中，
                        // 底部删除条已撤，退出编辑的入口只剩这枚）
                        icon = if (isEditMode) Icons.Rounded.Close else Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(
                            if (isEditMode) R.string.history_cancel else R.string.history_back
                        ),
                        onClick = {
                            if (isEditMode) viewModel.toggleEditMode() else onNavigateBack()
                        },
                        diameter = NavGlassActionSize,
                        iconSize = NavGlassActionIconSize
                    )
                },
                trailing = {
                    // 相邻动作合并进同一枚玻璃胶囊（GlassActionGroup）：导航层只画一块玻璃，
                    // 而不是每颗动作各画一圈；进场/退场由组统一做横向展开/收拢
                    GlassActionGroup(
                        hazeState = hazeState,
                        actions = listOf(
                            // 编辑/删除：同一枚图标动作随编辑态换形（铅笔 ↔ 垃圾桶）。
                            // 空态的"去记录"已经移进正文（见 EmptyState），顶栏不再挂空态动作——
                            // 与首页/日历/分析同一条规矩：动作挨着它要解决的问题
                            GlassAction(
                                icon = if (isEditMode) Icons.Rounded.Delete else Icons.Rounded.Edit,
                                contentDescription = stringResource(
                                    if (isEditMode) R.string.history_delete else R.string.history_edit
                                ),
                                tint = if (isEditMode) MaterialTheme.colorScheme.error else null,
                                onClick = {
                                    if (isEditMode) {
                                        if (selectedCycles.isNotEmpty()) {
                                            viewModel.showDeleteSelectedDialog()
                                        }
                                    } else {
                                        viewModel.toggleEditMode()
                                    }
                                },
                                visible = hasData
                            )
                        )
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            letterSpacing = (-0.17).sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            )
        }
    }

    if (showDeleteDialog != null) {
        IosConfirmAlert(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(R.string.history_delete_cycle_message),
            confirmText = stringResource(R.string.history_delete),
            cancelText = stringResource(R.string.history_cancel),
            destructive = true,
            onConfirm = {
                viewModel.deleteCycle(showDeleteDialog!!)
            },
            onDismiss = {
                viewModel.hideDeleteDialog()
            }
        )
    }

    if (showDeleteSelectedDialog) {
        IosConfirmAlert(
            title = stringResource(R.string.history_delete_cycle_title),
            message = stringResource(R.string.history_delete_selected_message, selectedCycles.size),
            confirmText = stringResource(R.string.history_delete),
            cancelText = stringResource(R.string.history_cancel),
            destructive = true,
            onConfirm = { viewModel.deleteSelectedCycles() },
            onDismiss = { viewModel.hideDeleteSelectedDialog() }
        )
    }

    if (showDeleteRecordDialog != null) {
        IosConfirmAlert(
            title = stringResource(R.string.history_delete_record_title),
            message = stringResource(R.string.history_delete_record_message),
            confirmText = stringResource(R.string.history_delete),
            cancelText = stringResource(R.string.history_cancel),
            destructive = true,
            onConfirm = {
                viewModel.deleteDailyRecord(showDeleteRecordDialog!!)
            },
            onDismiss = {
                viewModel.hideDeleteRecordDialog()
            }
        )
    }

    if (showEditDialog != null) {
        // 编辑记录抽屉（AdaptiveSheet 三形态统一外壳）：平板 = 居中 form sheet；
        // 宽屏 = 限宽 600 居中；竖屏 = M3 底部抽屉。
        // 档位与页面内容同一整窗 WSC；页面采样源经 CompositionLocal 进抽屉窗口
        CompositionLocalProvider(LocalPageHazeState provides hazeState) {
        AdaptiveSheet(
            onDismissRequest = { viewModel.hideEditDialog() },
            metrics = metrics,
            // 与首页/日历同一张记录抽屉：手柄走 Figma 稿（60×4 中性灰）
            dragHandleStyle = SheetDragHandleStyle.Design,
            // 与首页/日历记录抽屉同一高度档（竖屏占满状态栏以下，见 RecordSheetHeightFraction）
            phoneHeightFraction = RecordSheetHeightFraction
        ) { sheetScope ->
            RecordBottomSheetContent(
                initialDate = showEditDialog!!.date,
                initialFlowLevel = showEditDialog!!.flowLevel,
                hasCurrentCycle = true,
                existingRecord = showEditDialog,
                onDismiss = { sheetScope.dismissAfterAnimation { viewModel.hideEditDialog() } },
                onSave = { date, flowLevel, symptoms, mood, note ->
                    sheetScope.dismissAfterAnimation {
                        val updatedRecord = showEditDialog!!.copy(
                            date = date,
                            flowLevel = flowLevel,
                            symptoms = symptoms,
                            mood = mood,
                            note = note
                        )
                        viewModel.updateDailyRecord(updatedRecord)
                    }
                }
            )
        }
        }
    }

    if (showRecordSheet) {
        // 空态"去记录"抽屉：就地新建（与首页/日历同一张 RecordBottomSheetContent），
        // 不再路由回首页。空态必然无任何周期，hasCurrentCycle = false → 标题读"开始新周期"，
        // 保存走 VM 的 AUTO 模式（use case 自动开新周期再落记录）
        CompositionLocalProvider(LocalPageHazeState provides hazeState) {
            AdaptiveSheet(
                onDismissRequest = { viewModel.hideRecordSheet() },
                metrics = metrics,
                dragHandleStyle = SheetDragHandleStyle.Design,
                phoneHeightFraction = RecordSheetHeightFraction
            ) { sheetScope ->
                RecordBottomSheetContent(
                    hasCurrentCycle = false,
                    onDismiss = { sheetScope.dismissAfterAnimation { viewModel.hideRecordSheet() } },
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
}

@Composable
internal fun HistoryContent(
    listState: androidx.compose.foundation.lazy.LazyListState,
    scrollYState: androidx.compose.runtime.MutableState<Float>,
    rubberBand: IosRubberBandState,
    topInset: Dp = 0.dp,
    cycles: List<CycleWithRecords>,
    selectedCycleId: Long?,
    isEditMode: Boolean,
    selectedCycles: Set<Long>,
    onCycleClick: (Long) -> Unit,
    onCycleLongClick: (Long) -> Unit,
    onRecordEditClick: (DailyRecord) -> Unit,
    onRecordDeleteClick: (Long) -> Unit,
    avgCycleLength: Int?,
    longestCycle: Int?,
    shortestCycle: Int?,
    avgPeriodLength: Int?,
    isDark: Boolean,
    metrics: HistoryMetrics = HistoryMetrics.Default,
    contentBottomInset: Dp = 0.dp,
    // 空态 ⇄ 有数据的整页交接进度（绘制期读取；缺省 1 = 已就位，预览/单测不跑交接）
    reveal: () -> Float = { 1f },
    modifier: Modifier = Modifier
) {
    val cyclesByYear = remember(cycles) {
        cycles.groupBy { it.year }.toSortedMap(reverseOrder())
    }
    // 大标题静止位置（首次布局记录），滚动偏移 = 静止位置 - 当前位置
    var restY by remember { mutableStateOf<Float?>(null) }

    if (metrics.isWide) {
        // 宽屏双列分工（预览 history-adaptive-preview.html 横屏/平板机位）：
        // 左列大标题 + 统计 2×2 常驻固定，右列周期卡列表独立滚动——翻列表时摘要不滚走；
        // 编辑态左列收起（统计/年份头隐藏与应用一致），选择行限宽居中
        Box(
            modifier = modifier
                .fillMaxSize()
                // 横向挖孔在内容列消费：顶栏材质通栏贴齐屏边（与日历页同款修复）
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
                // 左列（大标题 + 统计摘要）：进编辑态时横向收拢，右列随之展宽——
                // 一镜到底：整屏只做一次"让位"动作，而不是左列凭空消失、列表瞬间变宽
                AnimatedVisibility(
                    visible = !isEditMode,
                    enter = expandHorizontally(animationSpec = editMorphSizeSpec) +
                        fadeIn(animationSpec = editMorphFloatSpec),
                    exit = shrinkHorizontally(animationSpec = editMorphSizeSpec) +
                        fadeOut(animationSpec = editMorphFloatSpec)
                ) {
                    Column(modifier = Modifier.width(metrics.sideColumnWidth)) {
                        // 交接错峰：标题先就位、摘要随后浮现（与竖屏同一条分段）
                        HistoryLargeTitle(
                            metrics,
                            modifier = Modifier.stageIn(reveal, 0.10f, 0.60f)
                        )
                        StatsCards(
                            totalCycles = cycles.size,
                            avgCycleLength = avgCycleLength,
                            longestCycle = longestCycle,
                            shortestCycle = shortestCycle,
                            avgPeriodLength = avgPeriodLength,
                            isDark = isDark,
                            metrics = metrics,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .stageIn(reveal, 0.20f, 0.72f)
                        )
                    }
                }
                // 编辑态选择行限宽居中：上限从"不限"（= 左列让出的那段宽度补回来）插值到
                // editListMaxWidth，列表是一路收窄过去的，不是啪一下变窄
                val listMaxWidth by animateDpAsState(
                    targetValue = if (isEditMode) {
                        metrics.editListMaxWidth
                    } else {
                        metrics.editListMaxWidth + metrics.sideColumnWidth + metrics.columnGap
                    },
                    animationSpec = editMorphDpSpec,
                    label = "historyEditListWidth"
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .widthIn(max = listMaxWidth)
                            .fillMaxSize()
                            .iosRubberBandSource(rubberBand),
                        verticalArrangement = Arrangement.spacedBy(metrics.listItemSpacing),
                        contentPadding = PaddingValues(
                            bottom = 16.dp + contentBottomInset + if (isEditMode) 100.dp else 0.dp
                        )
                    ) {
                        historyCycleItems(
                            cyclesByYear = cyclesByYear,
                            isEditMode = isEditMode,
                            selectedCycleId = selectedCycleId,
                            selectedCycles = selectedCycles,
                            onCycleClick = onCycleClick,
                            onCycleLongClick = onCycleLongClick,
                            onRecordEditClick = onRecordEditClick,
                            onRecordDeleteClick = onRecordDeleteClick,
                            isDark = isDark,
                            metrics = metrics,
                            reveal = reveal
                        )
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            // 横向挖孔在滚动体消费：顶栏材质通栏贴齐屏边（与日历页同款修复）
            .horizontalCutoutInsets()
            .iosRubberBandSource(rubberBand),
        verticalArrangement = Arrangement.spacedBy(metrics.listItemSpacing),
        contentPadding = PaddingValues(
            top = topInset + metrics.contentTopReserve,
            // 编辑态底部不再预留删除条让位（删除入口已移进顶栏）
            bottom = 16.dp + contentBottomInset
        )
    ) {
        // 大标题 + 统计摘要 = 列表的"头部块"：进出编辑态时作为**一整块**连续收起/展开。
        // 此前大标题是 if(!isEditMode) 的条件 item——那一项会被整条移除（连测量都没了），
        // 读作"瞬间换了一屏"；合成一项后，标题与摘要沿同一条 spring 一起让位。
        // 内部用 listItemSpacing 补出原来两个 item 之间的间距，条目落位与旧版一致。
        item {
            AnimatedVisibility(
                visible = !isEditMode,
                enter = editModeEnter,
                exit = editModeExit
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // LazyColumn 无 ScrollState：滚动量经 onGloballyPositioned 反推，
                    // 收缩公式走共享 iosLargeTitleCollapse（公式唯一权威在此修饰符内）
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .onGloballyPositioned { coords ->
                                val y = coords.positionInRoot().y
                                val rest = restY ?: y.also { restY = it }
                                scrollYState.value = (rest - y).coerceAtLeast(0f)
                            }
                            .iosLargeTitleCollapse { scrollYState.value }
                            // 空态 ⇄ 有数据的交接：标题先就位
                            .stageIn(reveal, 0.10f, 0.60f),
                        horizontalAlignment = Alignment.Start
                    ) {
                        HistoryLargeTitle(metrics)
                    }
                    StatsCards(
                        totalCycles = cycles.size,
                        avgCycleLength = avgCycleLength,
                        longestCycle = longestCycle,
                        shortestCycle = shortestCycle,
                        avgPeriodLength = avgPeriodLength,
                        isDark = isDark,
                        metrics = metrics,
                        modifier = Modifier
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = metrics.listItemSpacing
                            )
                            // 摘要随后浮现
                            .stageIn(reveal, 0.20f, 0.72f)
                    )
                }
            }
        }

        historyCycleItems(
            cyclesByYear = cyclesByYear,
            isEditMode = isEditMode,
            selectedCycleId = selectedCycleId,
            selectedCycles = selectedCycles,
            onCycleClick = onCycleClick,
            onCycleLongClick = onCycleLongClick,
            onRecordEditClick = onRecordEditClick,
            onRecordDeleteClick = onRecordDeleteClick,
            isDark = isDark,
            metrics = metrics,
            reveal = reveal
        )
    }
}

// iOS 大标题 + 副标题（预览 .large-title-wrap）：宽屏左列静态常驻，
// 竖屏由调用方套视差收缩 graphicsLayer
@Composable
private fun HistoryLargeTitle(metrics: HistoryMetrics, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = stringResource(R.string.history_title),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = metrics.largeTitleFontSize,
                lineHeight = metrics.largeTitleFontSize * 1.09f,
                letterSpacing = (-0.75).sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.history_large_sub),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = metrics.largeSubFontSize,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

// 年份分组 + 周期卡 / 编辑行列表项（竖屏单列与宽屏右列共用，§16 顺序不变）
private fun LazyListScope.historyCycleItems(
    cyclesByYear: Map<Int, List<CycleWithRecords>>,
    isEditMode: Boolean,
    selectedCycleId: Long?,
    selectedCycles: Set<Long>,
    onCycleClick: (Long) -> Unit,
    onCycleLongClick: (Long) -> Unit,
    onRecordEditClick: (DailyRecord) -> Unit,
    onRecordDeleteClick: (Long) -> Unit,
    isDark: Boolean,
    metrics: HistoryMetrics,
    // 空态 ⇄ 有数据的交接进度（绘制期读取）：卡片最后落定
    reveal: () -> Float = { 1f }
) {
    cyclesByYear.forEach { (year, yearCycles) ->
        // 年份分组头：编辑模式不显示（每个卡片自带"年月"标题）
        if (!isEditMode) {
            item {
                YearGroupHeader(
                    year = year,
                    metrics = metrics,
                    // 分组头比卡片再早一档
                    modifier = Modifier
                        .padding(horizontal = metrics.cardHPadding)
                        .stageIn(reveal, 0.26f, 0.78f)
                )
            }
        }
        items(yearCycles, key = { it.cycle.id }) { cycleWithRecords ->
            CycleCard(
                cycleWithRecords = cycleWithRecords,
                isExpanded = selectedCycleId == cycleWithRecords.cycle.id,
                isEditMode = isEditMode,
                isSelected = selectedCycles.contains(cycleWithRecords.cycle.id),
                onClick = { onCycleClick(cycleWithRecords.cycle.id) },
                onLongClick = { onCycleLongClick(cycleWithRecords.cycle.id) },
                onRecordEditClick = onRecordEditClick,
                onRecordDeleteClick = onRecordDeleteClick,
                isDark = isDark,
                metrics = metrics,
                // 进出编辑态时列表会重新排布（分组头消失、摘要收起、卡片高度变化）：
                // 卡片按位置动画整体上移/下移，而不是逐帧被挤着跳；
                // 空态 → 有数据时卡片最后才落定（错峰收尾）
                modifier = Modifier
                    .animateItem(fadeInSpec = null, fadeOutSpec = null)
                    .stageIn(reveal, 0.32f, 0.86f, rise = 18.dp)
            )
        }
    }
}

// ============================================================================
// 统计 2×2 瓷砖（预览 .stats-grid/.stat-tile）：白卡 20dp 圆角，
// 标签行 = 8dp 彩点 + 12sp SemiBold 浅色；数值 27sp Bold 负字距 tabular，单位 13sp 浅色
// ============================================================================

@Composable
private fun StatsCards(
    totalCycles: Int,
    avgCycleLength: Int?,
    longestCycle: Int?,
    shortestCycle: Int?,
    avgPeriodLength: Int?,
    isDark: Boolean,
    metrics: HistoryMetrics = HistoryMetrics.Default,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val destructive = MaterialTheme.colorScheme.error
    val faint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val unitDays = stringResource(R.string.history_unit_days)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(metrics.statGridGap)
    ) {
        // 同行瓷砖等高（IntrinsicSize.Max + fillMaxHeight，与首页等高拉伸同方案）：
        // Row 默认不拉伸子项，数值/单位内容高差会让同行两卡底缘错位
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(metrics.statGridGap)
        ) {
            StatTile(                label = stringResource(R.string.history_total_cycles),
                chipColor = primary,
                value = "$totalCycles",
                valueColor = primary,
                valueSize = metrics.statValueFontSize,
                metrics = metrics.statTileMetrics(),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatTile(                label = stringResource(R.string.history_avg_cycle),
                chipColor = destructive,
                value = avgCycleLength?.toString() ?: "--",
                unit = unitDays,
                valueSize = metrics.statValueFontSize,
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
            StatTile(                label = stringResource(R.string.history_avg_period),
                chipColor = primary,
                value = avgPeriodLength?.toString() ?: "--",
                unit = unitDays,
                valueSize = metrics.statValueFontSize,
                metrics = metrics.statTileMetrics(),
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            StatTile(                label = stringResource(R.string.history_cycle_range),
                chipColor = faint,
                value = if (longestCycle != null && shortestCycle != null) {
                    "$shortestCycle – $longestCycle"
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


// iOS 芯片（预览 .chip）：11.5sp SemiBold，tint-soft 底 + 主色文字；neutral 变体 track 底 + 二级文字
@Composable
private fun HistoryChip(text: String, neutral: Boolean = false) {
    Surface(
        shape = PillShape,
        color = if (neutral) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        },
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.1.sp
            ),
            color = if (neutral) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

// 节奏点带：每个经期日一颗点，透明度 = 当日经量（light .40 / medium .70 / heavy 1.0）
private fun flowDotAlpha(level: FlowLevel?): Float = when (level) {
    FlowLevel.LIGHT -> 0.40f
    FlowLevel.MEDIUM -> 0.70f
    FlowLevel.HEAVY -> 1f
    null -> 0.40f
}

@Composable
private fun RhythmDotStrip(
    records: List<DailyRecord>,
    color: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = 9.dp,
    dotSpacing: Dp = 5.dp
) {
    val periodRecords = records.filter { it.isPeriod }
    if (periodRecords.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(dotSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        periodRecords.forEach { record ->
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(color.copy(alpha = flowDotAlpha(record.flowLevel)))
            )
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        BloomLoadingIndicator()
    }
}

@Composable
internal fun EmptyState(
    scrollState: ScrollState = rememberScrollState(),
    band: IosRubberBandState = rememberIosRubberBand(scrollState),
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    metrics: HistoryMetrics = HistoryMetrics.Default,
    /** 空态的"去记录"：与首页/分析空态同一枚 CTA，就地弹本页的新建记录抽屉 */
    onRecordClick: () -> Unit = {},
    // 空态 ⇄ 有数据的整页交接进度（绘制期读取）：空态这一侧按"花先让位、文案随后"退场。
    // 缺省 0 = 空态在位（预览/单测不跑交接）
    reveal: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val entered = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered.value = true }

    // 入场动线：绽放花由 0.82 缩放淡入"绽开"，随后标题、文案、动作依次上浮
    val drawEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val bloomRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(900, 80, drawEasing),
        label = "emptyBloomRise"
    )
    val titleRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 420, drawEasing),
        label = "emptyTitleRise"
    )
    val messageRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(600, 590, drawEasing),
        label = "emptyMessageRise"
    )
    // 动作最后出场（比文案再晚一档）：花 → 标题 → 文案 → 按钮
    val actionRise by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(520, 760, drawEasing),
        label = "emptyActionRise"
    )

    if (metrics.isWide) {
        // 宽屏空态同样双列（预览横屏/平板空态）：绽放花 + 标题居左，
        // 引导文案居右垂直居中；花缩至 120（横屏）/ 放大 190（平板）
        Box(
            modifier = modifier
                .fillMaxSize()
                // 横向挖孔在内容列消费：顶栏材质通栏贴齐屏边（与日历页同款修复）
                .horizontalCutoutInsets()
                .padding(horizontal = metrics.screenHPadding)
                .padding(
                    top = contentTopInset + metrics.contentTopReserve,
                    bottom = 16.dp + contentBottomInset
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.emptyColumnGap)
            ) {
                // 退场错峰：花先被"顶"上去，文案随后（与竖屏同一条分段）
                Box(modifier = Modifier.stageOut(reveal, 0f, 0.46f)) {
                    EmptyBloomBlock(
                        metrics = metrics,
                        bloomRise = bloomRise,
                        titleRise = titleRise
                    )
                }
                Box(modifier = Modifier.stageOut(reveal, 0.06f, 0.58f)) {
                    Column(horizontalAlignment = Alignment.Start) {
                        EmptyInfoBlock(
                            metrics = metrics,
                            messageRise = messageRise,
                            horizontalAlignment = Alignment.Start,
                            textAlign = TextAlign.Start
                        )
                        Spacer(modifier = Modifier.height(EmptyActionGap))
                        EmptyActionCta(onRecordClick = onRecordClick, actionRise = actionRise)
                    }
                }
            }
        }
        return
    }

    // 内容不足一屏时保持原设计的垂直居中，高于一屏自然滚动：
    // minHeight = 视口高 - 上下预留（顶栏高 + 原 24dp 边距 + 底部 inset）
    val density = LocalDensity.current
    var viewportHeight by remember { mutableStateOf(0.dp) }
    Column(
        modifier = modifier
            .fillMaxSize()
            // 横向挖孔在滚动体消费：顶栏材质通栏贴齐屏边（与日历页同款修复）
            .horizontalCutoutInsets()
            .onSizeChanged { viewportHeight = with(density) { it.height.toDp() } }
            // 与有数据页同一套：接橡皮筋，内容不足一屏时仍可拖拽过滚回弹
            .iosRubberBandSource(band)
            .verticalScroll(scrollState)
            // edge-to-edge：顶部预留顶栏高度（状态栏 + 46dp），环不钻到顶栏下；
            // 底部 inset 挂进 verticalScroll 之后的 padding，视口延伸到屏幕底边
            .padding(
                start = 32.dp,
                end = 32.dp,
                top = contentTopInset + 46.dp + 24.dp,
                bottom = 24.dp + contentBottomInset
            )
            .defaultMinSize(
                minHeight = (viewportHeight - contentTopInset - 46.dp - 48.dp - contentBottomInset)
                    .coerceAtLeast(0.dp)
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 退场错峰：花先让位（0→0.46 段），文案随后（0.06→0.58）——
        // 两段叠着走，读作有数据的内容把空态"顶"上去，而不是整页原地消失
        Box(modifier = Modifier.stageOut(reveal, 0f, 0.46f, lift = 30.dp)) {
            EmptyBloomBlock(
                metrics = metrics,
                bloomRise = bloomRise,
                titleRise = titleRise
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Box(modifier = Modifier.stageOut(reveal, 0.06f, 0.58f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyInfoBlock(
                    metrics = metrics,
                    messageRise = messageRise,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(EmptyActionGap))
                EmptyActionCta(onRecordClick = onRecordClick, actionRise = actionRise)
            }
        }
    }
}

/** 空态动作与文案的间距 */
private val EmptyActionGap = 24.dp

/** 空态动作按钮高度：与首页 / 日历 / 分析同一档（44dp ≥ HIG 最小可点区） */
private val EmptyCtaHeight = 44.dp

/**
 * 空态的"去记录"：全站同一枚 [CyclePrimaryButton]。
 *
 * 淡入走材质的 `presence`（不能用图层 alpha，玻璃形状会在过渡帧塌掉）；
 * 位移用 graphicsLayer 的 translationY，不影响玻璃的渲染。
 */
@Composable
private fun EmptyActionCta(
    onRecordClick: () -> Unit,
    actionRise: Float
) {
    CyclePrimaryButton(
        label = stringResource(R.string.home_cta_record),
        icon = Icons.Rounded.Add,
        height = EmptyCtaHeight,
        onClick = onRecordClick,
        presence = actionRise,
        modifier = Modifier.graphicsLayer {
            translationY = 12.dp.toPx() * (1f - actionRise)
        }
    )
}

// 绽放花插画块：PhaseBloomFlower（与首页空态同款四相位水彩花）+ 花下标题。
// 入场读作"绽开"：0.82 → 1 缩放淡入（bloomRise），标题随后上浮（titleRise）
@Composable
private fun EmptyBloomBlock(
    metrics: HistoryMetrics,
    bloomRise: Float,
    titleRise: Float
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 花自带呼吸与柔光；入场缩放/淡入挂绘制期，每帧不重组
        PhaseBloomFlower(
            size = metrics.emptyBloomSize,
            modifier = Modifier.graphicsLayer {
                alpha = bloomRise
                scaleX = 0.82f + 0.18f * bloomRise
                scaleY = 0.82f + 0.18f * bloomRise
            }
        )
        Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = metrics.emptyTitleFontSize,
                lineHeight = metrics.emptyTitleFontSize * 1.2f,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 20.dp)
                .graphicsLayer {
                    alpha = titleRise
                    translationY = 16.dp.toPx() * (1f - titleRise)
                }
        )
    }
}

// 空态引导文案（竖屏居中 / 宽屏右列左对齐，预览空态双列）。
// "去记录"的 CTA 已撤：入口改到顶栏右上角的玻璃 + 号（见 HistoryScreen 的 GlassActionGroup）
@Composable
private fun EmptyInfoBlock(
    metrics: HistoryMetrics,
    messageRise: Float,
    horizontalAlignment: Alignment.Horizontal,
    textAlign: TextAlign
) {
    Column(horizontalAlignment = horizontalAlignment) {
        Text(
            text = stringResource(R.string.history_empty_message),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = metrics.emptyMsgFontSize,
                lineHeight = metrics.emptyMsgFontSize * 1.55f,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = textAlign,
            modifier = Modifier
                .widthIn(max = metrics.emptyMsgMaxWidth)
                // 同 EmptyState 标题：rise 动画的读取放绘制期
                .graphicsLayer {
                    alpha = messageRise
                    translationY = 16.dp.toPx() * (1f - messageRise)
                }
        )
    }
}

@Composable
private fun YearGroupHeader(
    year: Int,
    metrics: HistoryMetrics = HistoryMetrics.Default,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = metrics.yearFontSize,
                fontWeight = FontWeight.Black
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        // 经期色短棒：分组语义的第二视觉锚点
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
        )
        Spacer(
            modifier = Modifier
                .height(1.dp)
                .weight(1f)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        )
    }
}

// ============================================================================
// 周期卡 = 浏览卡 + 多选编辑行：**同一张卡**的两种形态（一镜到底）。
//
// 编辑态此前走另一套 EditModeCycleRow：两套布局各自测量，切换时整屏内容瞬间换形
// （卡片消失、行出现、选择圈凭空多出来），读作"换了一屏"而不是"进了编辑"。现在编辑态
// 是这张卡自己的连续变形：
// - 左侧让出选择圈槽位（0 → 26dp 圈 + 12dp 间隙），卡片被推窄，而不是跳成另一行；
// - 水滴图标与展开箭头按同一进度缩没（腾出的横向空间正好交给那枚选择圈）；
// - 文字块在**原地**交叉淡入（日期区间 → 年月；筹码行 → "日期区间 · 经期 N 天"副标题）；
// - 节奏点带 9dp → 8dp、内边距插值到行档；卡面发丝描边与选中底色淡入。
// 于是"进入多选"读成一次变形，而不是列表换了一屏。
// ============================================================================

/** 文字块两态之间原地交叉淡入：进比出慢一档，读者先看到新内容就位 */
private val MorphEnter = tween<Float>(durationMillis = 200)
private val MorphExit = tween<Float>(durationMillis = 140)

/** 编辑态选择圈直径 / 圈与卡片的间隙（两者合起来 = 卡片被推窄的那段宽度） */
private val SelectionCheckboxSize = 26.dp
private val SelectionCheckboxGap = 12.dp
private val SelectionCheckboxSlot = SelectionCheckboxSize + SelectionCheckboxGap

/** 卡片内部各块之间的固定间隙（图标↔文字、文字↔箭头） */
private val CardBlockGap = 12.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CycleCard(
    cycleWithRecords: CycleWithRecords,
    isExpanded: Boolean,
    isEditMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    /** 长按（浏览态进多选）：null = 这张卡没有长按语义（日历页的本月记录卡就是这样） */
    onLongClick: (() -> Unit)? = null,
    onRecordEditClick: (DailyRecord) -> Unit = {},
    onRecordDeleteClick: (Long) -> Unit = {},
    isDark: Boolean,
    /** 展开后的记录行是否带"编辑 / 删除"圆钮：历史页 true；日历页只读展示 false */
    showRecordActions: Boolean = true,
    metrics: HistoryMetrics = HistoryMetrics.Default,
    modifier: Modifier = Modifier
) {
    val periodColor = MaterialThemeCalendarColors.period
    val locale = LocalConfiguration.current.locales[0]
    val monthYearText = remember(locale, cycleWithRecords.cycle.startDate) {
        cycleWithRecords.cycle.startDate.format(AppDateFormats.yearMonthFormatter(locale))
    }
    val dateRangeText = cycleWithRecords.dateRangeWithoutYear(locale)
    val periodDaysText = stringResource(
        R.string.history_period_days,
        cycleWithRecords.periodDaysCount
    )
    val periodLengthText = stringResource(
        R.string.history_period_length,
        cycleWithRecords.periodDaysCount
    )
    val flowDisplayText = when (cycleWithRecords.averageFlowLevel) {
        FlowLevel.LIGHT -> stringResource(R.string.history_flow_light)
        FlowLevel.MEDIUM -> stringResource(R.string.history_flow_medium)
        FlowLevel.HEAVY -> stringResource(R.string.history_flow_heavy)
        null -> ""
    }

    // 0 = 浏览态 / 1 = 多选编辑态：卡片几何与配色全部从这一支进度插值
    val morph by animateFloatAsState(
        targetValue = if (isEditMode) 1f else 0f,
        animationSpec = editMorphFloatSpec,
        label = "historyEditMorph"
    )
    val browse = 1f - morph

    // 卡片轮廓：编辑态变矮时圆角跟着收一档（34 → ≈25dp），否则同一个半径在矮卡上
    // 会读成胶囊——两侧弧几乎吃满卡片高度，与浏览态那张大卡"不是一种角"。
    val cardShape = remember(morph, metrics) {
        SuperellipseShape(lerp(metrics.cycleCardCorner, metrics.cycleCardEditCorner, morph))
    }

    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "arrowRotation"
    )

    // 按压缩放 0.98（预览 .cyc-card:active）
    val cardInteraction = remember { MutableInteractionSource() }
    val cardPressed = rememberPressState(cardInteraction)
    val cardScale by animateFloatAsState(
        targetValue = if (cardPressed) 0.98f else 1f,
        animationSpec = tween(120),
        label = "cycCardScale"
    )

    val primary = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLowest
    // 选中底色 / 卡面描边都走颜色动画：勾选与进出编辑态都不会"闪一下"
    val cardColor by animateColorAsState(
        targetValue = if (isSelected) primary.copy(alpha = 0.10f) else surfaceColor,
        animationSpec = tween(200),
        label = "cycCardColor"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            // 浏览态没有描边（预览 .cyc-card 无描边无阴影）；编辑态补发丝线，选中转主色
            !isEditMode -> Color.Transparent
            isSelected -> primary
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
        },
        animationSpec = tween(200),
        label = "cycCardBorder"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = metrics.cardHPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 选择圈槽位：浏览态宽 0（卡片通栏贴边），编辑态 26dp 圈 + 12dp 间隙——
        // 卡片是被这个槽位推窄的，不是跳到另一行去。
        // 槽位按宽度**裁切**（requiredWidth 让圈保持正圆、不被压成胶囊），于是圈读作
        // "从卡片底下让出来"，而不是被挤扁地长出来
        Box(
            modifier = Modifier
                .width(SelectionCheckboxSlot * morph)
                .height(SelectionCheckboxSize)
                .clipToBounds()
                .graphicsLayer { alpha = morph }
        ) {
            Row(
                modifier = Modifier.requiredWidth(SelectionCheckboxSlot),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectionCheckbox(isSelected = isSelected)
                Spacer(modifier = Modifier.width(SelectionCheckboxGap))
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                // 长按进多选只在浏览态有意义；编辑态的点击 = 勾选（语义由调用方给）
                .combinedClickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    onClick = onClick,
                    onLongClick = if (isEditMode) null else onLongClick
                ),
            shape = cardShape,
            color = cardColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 大圆角卡的光学内缩（浏览）⇄ 编辑行的行内边距（编辑）
                    .padding(
                        top = lerp(CardContentInset, 0.dp, morph),
                        bottom = lerp(CardContentInset, metrics.editRowVPadding, morph)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = lerp(metrics.cardHeadHPadding, metrics.editRowHPadding, morph),
                            end = lerp(metrics.cardHeadHPadding, metrics.editRowHPadding, morph),
                            top = lerp(metrics.cardHeadTopPadding, metrics.editRowVPadding, morph),
                            bottom = lerp(metrics.cardHeadBottomPadding, 0.dp, morph)
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 水滴图标：编辑态缩没（腾出的横向空间正好交给选择圈槽位）
                    Box(
                        modifier = Modifier
                            .size(metrics.cardIconSize * browse)
                            .graphicsLayer { alpha = browse }
                            .clip(CircleShape)
                            .background(primary.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (browse > 0.01f) {
                            Icon(
                                imageVector = Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(metrics.cardIconInnerSize)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(CardBlockGap * browse))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 标题行：日期区间（浏览）⇄ 年月（编辑）—— 原地交叉淡入，不换位置
                        AnimatedContent(
                            targetState = isEditMode,
                            transitionSpec = {
                                fadeIn(MorphEnter) togetherWith fadeOut(MorphExit)
                            },
                            label = "cycCardTitle"
                        ) { editing ->
                            Text(
                                text = if (editing) monthYearText else dateRangeText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = if (editing) 14.5.sp else metrics.cardTitleFontSize,
                                    letterSpacing = if (editing) (-0.15).sp else 0.sp
                                ),
                                fontWeight = if (editing) FontWeight.Bold else FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // 第二行：筹码行（浏览）⇄ "日期区间 · 经期 N 天"副标题（编辑）
                        AnimatedContent(
                            targetState = isEditMode,
                            transitionSpec = {
                                fadeIn(MorphEnter) togetherWith fadeOut(MorphExit)
                            },
                            label = "cycCardSubtitle"
                        ) { editing ->
                            if (editing) {
                                Text(
                                    text = "$dateRangeText · $periodLengthText",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HistoryChip(text = periodDaysText)
                                    if (flowDisplayText.isNotEmpty()) {
                                        HistoryChip(text = flowDisplayText, neutral = true)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(CardBlockGap * browse))

                    // 展开箭头：编辑态没有可展开的记录行，箭头与这段间隙一起缩没
                    Box(
                        modifier = Modifier.size(20.dp * browse),
                        contentAlignment = Alignment.Center
                    ) {
                        if (browse > 0.01f) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = stringResource(
                                    if (isExpanded) R.string.history_collapse else R.string.history_expand
                                ),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    // 展开箭头的旋转换到绘制期读：折叠动画每帧只重绘图标
                                    .graphicsLayer { rotationZ = arrowRotation }
                            )
                        }
                    }
                }

                // 节奏点带：卡片的数据指纹（点数 = 经期天数，透明度 = 当日经量）；
                // 编辑态点略小、内边距收到行档（预览 .cyc-dots / .erow-dots 同一支）
                RhythmDotStrip(
                    records = cycleWithRecords.records,
                    color = periodColor,
                    dotSize = lerp(9.dp, 8.dp, morph),
                    dotSpacing = 5.dp,
                    modifier = Modifier.padding(
                        start = lerp(metrics.dotsHPadding, metrics.editRowHPadding, morph),
                        end = lerp(metrics.dotsHPadding, metrics.editRowHPadding, morph),
                        top = 8.dp * morph,
                        bottom = lerp(metrics.dotsBottomPadding, 0.dp, morph)
                    )
                )

                // 展开的记录行（仅浏览态）：进编辑态随手收拢（展开态不必等变形走完）
                AnimatedVisibility(
                    visible = isExpanded && !isEditMode,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = metrics.cardHeadHPadding)
                            .padding(bottom = metrics.dotsBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 顶部细分隔线
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        cycleWithRecords.records.forEach { record ->
                            DailyRecordRow(
                                record = record,
                                darkTheme = isDark,
                                verticalPadding = metrics.recRowVPadding,
                                onEditClick = { onRecordEditClick(record) },
                                onDeleteClick = { onRecordDeleteClick(record.id) },
                                // 只读展示档（日历页）不出行尾的编辑/删除圆钮
                                showActions = showRecordActions
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionCheckbox(isSelected: Boolean) {
    // 对勾 pop：damping 0.55 弹簧弹入（预览 .chk svg pop）
    val pop by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "selectionPop"
    )
    // 预览 .chk：26dp 圆、2dp outline 描边；选中 = 主色实底 + 主色描边 + 白勾
    Box(
        modifier = Modifier
            .size(26.dp)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                CircleShape
            )
            .border(
                width = 2.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                },
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(15.dp)
                    // 选中 pop 的缩放读放绘制期：勾选弹簧每帧只重绘这枚勾
                    .graphicsLayer {
                        val s = pop
                        scaleX = s
                        scaleY = s
                    }
            )
        }
    }
}

