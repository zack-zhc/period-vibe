package com.example.periodvibe.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.glass.rememberPressState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.glass.FilledGlassWashAlpha
import com.example.periodvibe.ui.glass.GlassButton
import com.example.periodvibe.ui.glass.GlassButtonSize
import com.example.periodvibe.ui.glass.GlassButtonTone
import com.example.periodvibe.ui.glass.GlassButtonVariant
import com.example.periodvibe.ui.glass.GlassIconButton
import com.example.periodvibe.ui.glass.GlassPaneStyle
import com.example.periodvibe.ui.glass.GlassTextButton
import com.example.periodvibe.ui.glass.LiquidGlassRim
import com.example.periodvibe.ui.glass.LocalPageHazeState
import com.example.periodvibe.ui.glass.hazeGlassButton
import com.example.periodvibe.ui.glass.NavGlassActionIconSize
import com.example.periodvibe.ui.glass.NavGlassActionSize
import androidx.compose.foundation.layout.PaddingValues
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

// ============================================================================
// 引导页（design-preview/onboarding-apple-preview.html 同源重设计）
//
// 手势物理（apple-design skill）：拖拽 1:1 跟手；首尾边界橡皮筋渐进阻尼（§9）；
// 松手按指数衰减曲线做动量投射选落点（§6），弹簧继承释放速度（§5）；
// 甩动才带弹性（阻尼比 0.8），程序化翻页临界阻尼；动画全程可打断（§3）。
// 所有视觉（页视差、指示点阵、顶栏出入场、CTA 文案交叉淡入、光斑色相）
// 由连续 pos 每帧驱动——反馈跟手而非离散跳变。无自动播放。
//
// 骨架：底色 + 氛围光斑单独成层，**登记为本页采样源**（pageHaze），
// 内容列（分页视口 / 底栏）与顶栏玻璃件整列浮在源层之上，玻璃件据此取背后材质。
// ============================================================================

private const val SPRING_STIFFNESS = 300f          // response ≈ 0.4s
private const val FLING_VELOCITY_PX = 260f         // 甩动判定门槛（px/s）
private const val DECEL_RATE = 0.998f              // Apple 滚动减速率

/** Apple 橡皮筋公式（§9）：越拉越沉 */
private fun rubberband(over: Float, dim: Float, c: Float = 0.55f): Float =
    if (dim <= 0f) 0f else over * dim * c / (dim + c * abs(over))

/** 动量投射（§6）：指数衰减形式，非 v²/2a */
private fun project(velocityPx: Float): Float =
    velocityPx / 1000f * DECEL_RATE / (1f - DECEL_RATE)

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier,
    onComplete: (() -> Unit)? = null,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.resetState() }
    val onCompleteEvent by viewModel.onComplete.collectAsStateWithLifecycle()
    LaunchedEffect(onCompleteEvent) {
        if (onCompleteEvent) {
            onGetStarted()
            onComplete?.invoke()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 三机位度量按整窗 Material Window Size Class 取档（design-preview/onboarding-adaptive-preview.html）：
        // 宽 Compact → 纵向构图；宽 Medium → 页内横排双列；宽 Expanded → 900 限宽居中 + 放大构图；
        // 高 Compact → 横排双列压缩度量 + 底栏合并一行。引导页无顶栏/底栏，整窗即内容区。
        // Activity 走系统默认销毁重建（manifest 无 configChanges），WSC 配置链路每次重建都新鲜
        val onboardingWindowClass =
            calculateWindowSizeClass(LocalContext.current as android.app.Activity)
        val metrics = remember(onboardingWindowClass) {
            OnboardingMetrics.forWindowSizeClass(onboardingWindowClass)
        }
        OnboardingContent(
            pages = viewModel.pages,
            metrics = metrics,
            onCompleteClick = { viewModel.onComplete() },
            modifier = Modifier.fillMaxSize()
        )
    }
}

/* ---------------- 视觉构图：顶栏 / 分页视口 / 底栏（度量驱动三机位重排） ---------------- */
@Composable
internal fun OnboardingContent(
    pages: List<OnboardingPage>,
    metrics: OnboardingMetrics = OnboardingMetrics.Default,
    onCompleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pageCount = pages.size
    val scope = rememberCoroutineScope()
    val posAnim = remember { Animatable(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val pos = posAnim.value

    /** 弹簧落页：继承当前速度续接（可打断重定向） */
    fun settleTo(target: Int, velocity: Float = posAnim.velocity, bounce: Boolean = false, stiffness: Float = SPRING_STIFFNESS) {
        val clamped = target.coerceIn(0, pageCount - 1)
        settleJob = scope.launch {
            posAnim.animateTo(
                targetValue = clamped.toFloat(),
                animationSpec = spring(
                    dampingRatio = if (bounce) 0.8f else 1f,
                    stiffness = stiffness,
                    visibilityThreshold = 0.001f
                ),
                initialVelocity = velocity
            )
        }
    }

    val density = LocalDensity.current
    val dark = isDarkTheme()
    // 本页玻璃件（返回 / 跳过 / CTA）的采样源 = 底色 + 氛围光斑这一层。
    // 源必须与玻璃件**同级**：Haze 2 的 Behind 选择会排除「玻璃件的祖先源」，而 NavHost
    // 下发的整页源（见 PeriodVibeNavHost 的 LocalPageHazeState）正是页内玻璃件的祖先——
    // 本页此前取不到任何材质，跳过 / 返回因此都渲染成一枚实底片（读不出玻璃）。
    // 内容列（分页视口 / 底栏）整列浮在源层之上，故三件都能取到背后材质。
    val pageHaze = rememberHazeState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 采样源层：底色 + 氛围光斑（源节点自带实心底色，采样层不透明）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(pageHaze)
                .background(MaterialTheme.colorScheme.background)
        ) {
            GlowBackground(pos = pos, pageCount = pageCount, dark = dark, scale = metrics.glowScale)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            val insets = WindowInsets.safeDrawing.asPaddingValues()
            val hInsets = WindowInsets.safeDrawing
                .only(WindowInsetsSides.Horizontal)
                .asPaddingValues()
            val layoutDirection = LocalLayoutDirection.current

            // 顶栏：返回（pos>0 渐显）/ 跳过（末页渐隐），出入场仍由 pos 连续驱动。
            // 两件都是导航层玻璃件（Plain 档，与各页返回钮同一物件）；采样源 = 本页源层
            // （底色 + 光斑），故两件真画玻璃而不是实底片。
            // 注意 enabled 保持 true：玻璃件的禁用档会自己压到 0.4 透明（DisabledAlpha），
            // 与这里的连续淡入叠加会读成"先亮四成再跳亮"，故可见度判定放进 onClick
            CompositionLocalProvider(LocalPageHazeState provides pageHaze) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = insets.calculateTopPadding())
                    .padding(
                        start = hInsets.calculateStartPadding(layoutDirection) + 14.dp,
                        end = hInsets.calculateEndPadding(layoutDirection) + 14.dp
                    )
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val backVis = (pos * 2.2f).coerceIn(0f, 1f)
                GlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.onb_previous),
                    onClick = {
                        if (backVis > 0.5f) settleTo(pos.roundToInt() - 1, velocity = -1.2f, bounce = true)
                    },
                    variant = GlassButtonVariant.Plain,
                    tone = GlassButtonTone.Neutral,
                    modifier = Modifier.graphicsLayer {
                        alpha = backVis
                        scaleX = 0.6f + 0.4f * backVis
                        scaleY = 0.6f + 0.4f * backVis
                    },
                    diameter = NavGlassActionSize,
                    iconSize = NavGlassActionIconSize
                )
                Spacer(modifier = Modifier.weight(1f))
                val skipVis = ((pageCount - 1 - pos) * 2.2f).coerceIn(0f, 1f)
                GlassTextButton(
                    text = stringResource(R.string.onb_skip),
                    onClick = {
                        if (skipVis > 0.5f) settleTo(pageCount - 1, velocity = 0f, stiffness = 180f)
                    },
                    variant = GlassButtonVariant.Plain,
                    tone = GlassButtonTone.Accent,
                    // 与日期 sheet 的 Clear / 各圆钮同档：44dp 文字胶囊 + Large 内边距 + 16sp
                    size = GlassButtonSize.Large,
                    modifier = Modifier.graphicsLayer {
                        alpha = skipVis
                        scaleX = 0.6f + 0.4f * skipVis
                        scaleY = 0.6f + 0.4f * skipVis
                    },
                    height = NavGlassActionSize,
                    fontSize = 16.sp
                )
            }
            }

            // 分页视口：手势 1:1 驱动 pos；页面整体平移 + 页内视差
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val widthPx = with(density) { maxWidth.toPx() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .onboardingDrag(
                            pageCount = pageCount,
                            widthPx = { widthPx },
                            posOf = { posAnim.value },
                            onDragStart = { settleJob?.cancel() },
                            onDragTo = { newPos -> scope.launch { posAnim.snapTo(newPos) } },
                            onRelease = { startPage, velocityPx ->
                                // 动量投射只决定"翻不翻/往哪翻"：一次手势最多一页（分页语义）
                                val projected = posAnim.value * widthPx + project(-velocityPx)
                                val target = (projected / widthPx).roundToInt()
                                    .coerceIn(startPage - 1, startPage + 1)
                                    .coerceIn(0, pageCount - 1)
                                val flick = abs(velocityPx) > FLING_VELOCITY_PX
                                settleTo(
                                    target = target,
                                    velocity = -velocityPx / widthPx,
                                    bounce = flick
                                )
                            }
                        )
                ) {
                    // 每页独立图层按 (i - pos)×W 平移：图层边界与页自身尺寸一致，
                    // 避免整条 Row 做大平移层时子内容被层边界裁剪
                    pages.forEachIndexed { index, page ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { translationX = (index - pos) * widthPx }
                        ) {
                            OnboardingPageContent(
                                page = page,
                                index = index,
                                pos = pos,
                                metrics = metrics,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // 底部：连续指示药丸 + CTA；矮高度合并一行（指示器居左 / CTA 限宽居右，拇指热区）。
            // CTA 也是玻璃件（Filled 档），同样采样本页源层
            CompositionLocalProvider(LocalPageHazeState provides pageHaze) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = hInsets.calculateStartPadding(layoutDirection) + metrics.bottomHPadding,
                        end = hInsets.calculateEndPadding(layoutDirection) + metrics.bottomHPadding,
                        bottom = insets.calculateBottomPadding() + metrics.bottomBottomPadding
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val indicator: @Composable () -> Unit = {
                    PageStepIndicator(
                        pos = pos,
                        pageCount = pageCount,
                        modifier = Modifier.padding(bottom = metrics.indicatorBottomPadding)
                    )
                }
                val cta: @Composable () -> Unit = {
                    OnboardingCta(
                        pos = pos,
                        pageCount = pageCount,
                        metrics = metrics,
                        onNext = { settleTo(pos.roundToInt() + 1, velocity = 1.2f, bounce = true) },
                        onComplete = onCompleteClick
                    )
                }
                if (metrics.bottomIsRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        indicator()
                        Spacer(modifier = Modifier.weight(1f))
                        cta()
                    }
                } else {
                    indicator()
                    cta()
                }
            }
            }
        }
    }
}

/* ---------------- 手势层：1:1 拖拽 + 橡皮筋 + 速度跟踪 ---------------- */
private fun Modifier.onboardingDrag(
    pageCount: Int,
    widthPx: () -> Float,
    posOf: () -> Float,
    onDragStart: () -> Unit,
    onDragTo: (Float) -> Unit,
    onRelease: (startPage: Int, velocityPx: Float) -> Unit
): Modifier = pointerInput(pageCount) {
    val tracker = VelocityTracker()
    awaitPointerEventScope {
        while (true) {
            val down = awaitFirstDown(requireUnconsumed = false)
            onDragStart()
            tracker.resetTracking()
            val w = widthPx()
            val startPos = posOf()
            val startPage = startPos.roundToInt()
            var acc = 0f

            fun applyDrag() {
                if (w <= 0f) return
                val rawPx = startPos * w - acc
                val maxPx = (pageCount - 1) * w
                val px = when {
                    rawPx < 0f -> rubberband(rawPx, w)
                    rawPx > maxPx -> maxPx + rubberband(rawPx - maxPx, w)
                    else -> rawPx
                }
                onDragTo(px / w)
            }

            val slopChange = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                change.consume()
                acc += over
                applyDrag()
                tracker.addPosition(change.uptimeMillis, change.position)
            }
            if (slopChange != null) {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    val dx = change.positionChange().x
                    change.consume()
                    acc += dx
                    applyDrag()
                    tracker.addPosition(change.uptimeMillis, change.position)
                }
            }
            onRelease(startPage, tracker.calculateVelocity().x)
        }
    }
}

/* ---------------- 单页内容：插画视差 + 文案（宽屏页内横排双列） ---------------- */
@Composable
private fun OnboardingPageContent(
    page: OnboardingPage,
    index: Int,
    pos: Float,
    metrics: OnboardingMetrics = OnboardingMetrics.Default,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val d = pos - index
    val ad = minOf(abs(d), 1.4f)
    val dark = isDarkTheme()
    // 插画微动效时间源（秒）：呼吸/旋转/描线/脉冲共用，与预览稿 CSS 动画同源周期
    val transition = rememberInfiniteTransition(label = "pageArt")
    val artTime by transition.animateFloat(
        initialValue = 0f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "artTime"
    )
    val breathe = (0.5f + 0.5f * sin((artTime % 7f) / 7f * (2.0 * PI).toFloat())).toFloat()

    // 品牌插画：滞后视差 + 离场微缩/淡出；光圈随画框等比放大、随可见度呼吸
    val artBlock: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(metrics.artSize)
                .graphicsLayer {
                    translationX = with(density) { (-d * 46).dp.toPx() }
                    scaleX = 1f - ad * 0.10f
                    scaleY = 1f - ad * 0.10f
                    alpha = (1f - ad * 0.55f).coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.Center
        ) {
            val halo = haloColors(dark)[index]
            val vis = (1f - abs(d) * 1.2f).coerceIn(0f, 1f)
            val half = metrics.artSize / 2
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 光圈呼吸：7s 周期缩放+透明度（对应预览稿 breathe 关键帧）
                        val u = 0.94f + 0.11f * breathe
                        scaleX = u
                        scaleY = u
                        alpha = 0.75f + 0.25f * breathe
                    }
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(halo.copy(alpha = halo.alpha * vis), Color.Transparent),
                            center = with(density) { Offset(half.toPx(), (half - 10.dp).toPx()) },
                            radius = with(density) { half.toPx() }
                        )
                    )
            )
            OnboardingIllustration(index = index, timeSec = artTime, modifier = Modifier.fillMaxSize())
        }
    }

    // 文案：大标题负字距、正文舒适行高；横向微视差 + 快速淡出；宽屏左对齐（阅读起点固定）
    val copyBlock: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .graphicsLayer {
                    translationX = with(density) { (-d * 22).dp.toPx() }
                    alpha = (1f - ad * 1.7f).coerceIn(0f, 1f)
                },
            horizontalAlignment = if (metrics.copyAlignStart) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(page.titleRes),
                fontSize = metrics.titleFontSize,
                lineHeight = metrics.titleLineHeight,
                letterSpacing = (-0.022).em,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (metrics.copyAlignStart) TextAlign.Start else TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(page.descriptionRes),
                fontSize = metrics.descFontSize,
                lineHeight = metrics.descLineHeight,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (metrics.copyAlignStart) TextAlign.Start else TextAlign.Center,
                modifier = if (metrics.isWide) Modifier.widthIn(max = metrics.descMaxWidth) else Modifier
            )
        }
    }

    if (metrics.isWide) {
        // 宽屏：页内横排双列（插画左 / 文案右）垂直居中；平板再限宽居中（HIG：留白即层级）。
        // 叙事顺序不变：插画永远先于文案出场（§16 Familiarity）
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .widthIn(max = metrics.contentMaxWidth)
                    .padding(horizontal = metrics.pageHPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.pageGap)
            ) {
                artBlock()
                copyBlock()
            }
        }
    } else {
        // 竖屏现状：纵向构图（插画上 / 文案下）
        Column(
            modifier = modifier.padding(horizontal = metrics.pageHPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(metrics.artTopSpacer))
            artBlock()
            Spacer(modifier = Modifier.weight(1f))
            copyBlock()
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/* ---------------- 步骤指示器：**玻璃胶囊轨道** + 圆点 ----------------
 * 轨道原来是 12% 标签色的实色胶囊；现在换成全站玻璃件同一套材质（见 hazeGlassButton）：
 * 拿到页面采样源时是真正的玻璃——背后那层渐变光晕会透过它、边缘有一道细边光，
 * 深色档自动反相；AGSL 可用时再叠折射与色散（API 33+），否则落回 haze 近似。
 *
 * 点仍是标签色（活动 100% / 非活动 26%），画在玻璃**之上**：材质只负责"这块是玻璃"，
 * 对比交给点和标签色，深色档也不会被玻璃的白点洗淡。
 *
 * 几何沿用 iOS 27 Page Controls 的实测比（点 8 / 点距 16 / 左右内边距 12 档），
 * 只把轨道从 20dp 提到 24dp——玻璃需要一点厚度，边光与折射才读得出来。
 * 当前点由连续 pos 平滑步进（smoothstep），拖拽时能量在相邻两点间传递，全程跟手可打断。
 */
@Composable
private fun PageStepIndicator(
    pos: Float,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    val label = MaterialTheme.colorScheme.onSurface
    val inactiveAlpha = 0.26f
    val dotSize = 8.dp
    val pitch = 16.dp
    val padX = 13.dp
    val trackHeight = 24.dp
    val trackWidth = padX * 2 + pitch * (pageCount - 1) + dotSize
    val trackShape = RoundedCornerShape(trackHeight / 2)
    val dark = isDarkTheme()
    // 指示器是"薄薄一片玻璃"，不跟按钮的实底档走：
    // 浅色 = 54% 的 #FDFDFD（比页面亮一级）；深色 = 白 10%（比按钮片的 62% 薄得多，
    // 否则在纯黑页面上会读成一条不透明的灰胶囊），对比度项关掉——底下是整片渐变光晕，
    // 没有需要"加厚以防压字"的内容。
    val wash = if (dark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        GlassPaneStyle.lightTint
    }
    val paneStyle = remember(wash, dark) {
        GlassPaneStyle(
            tint = wash,
            saturation = if (dark) 1.9f else 2f,
            contrast = 0f,
            // 栏体档的边比按钮档轻：指示器是"贴着的一片玻璃"，不是可点的按钮
            rim = LiquidGlassRim.bar(dark)
        )
    }
    // 指示器不可点，交互源只为满足材质签名（pressResponse = false，材质完全不响应按压）
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(width = trackWidth, height = trackHeight)
            .hazeGlassButton(
                shape = trackShape,
                wash = wash,
                interactionSource = interaction,
                // 栏体档的边比按钮档轻：指示器是"贴着的一片玻璃"，不是可点的按钮
                rim = LiquidGlassRim.bar(dark),
                paneStyle = paneStyle,
                pressResponse = false
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = dotSize.toPx() / 2f
            val centerY = size.height / 2f
            val firstX = padX.toPx() + radius
            val step = pitch.toPx()
            repeat(pageCount) { index ->
                val t = (1f - abs(pos - index)).coerceIn(0f, 1f)
                val fill = t * t * (3f - 2f * t)   // smoothstep：常态干脆、切换过程连续
                drawCircle(
                    color = label.copy(alpha = inactiveAlpha + (1f - inactiveAlpha) * fill),
                    radius = radius,
                    center = Offset(firstX + step * index, centerY)
                )
            }
        }
    }
}

/* ---------------- CTA：按压即时缩放 + 文案随 pos 交叉淡入 ---------------- */
@Composable
private fun OnboardingCta(
    pos: Float,
    pageCount: Int,
    metrics: OnboardingMetrics = OnboardingMetrics.Default,
    onNext: () -> Unit,
    onComplete: () -> Unit
) {
    val pink = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val swap = ((pos - (pageCount - 2)) * 1.15f).coerceIn(0f, 1f)
    val ctaShape = RoundedCornerShape(metrics.ctaHeight / 2)

    // CTA = 通用玻璃按钮的 Filled 主色档（+ 主色光晕；按压/玻璃光学由组件给）
    GlassButton(
        onClick = { if (pos.roundToInt() < pageCount - 1) onNext() else onComplete() },
        variant = GlassButtonVariant.Filled,
        modifier = Modifier
            .then(
                // 矮高度：固定宽居右（拇指热区）；宽屏/平板限宽居中；竖屏全宽（现状）
                if (metrics.ctaFixedWidth != Dp.Unspecified) Modifier.width(metrics.ctaFixedWidth)
                // widthIn 须在 fillMaxWidth 之外：反之 fillMaxWidth 的 minWidth 会把
                // 内层 max 反向夹回全宽，限宽失效（预览 Tablet 档 CTA 限宽 420 居中）
                else Modifier.widthIn(max = metrics.ctaMaxWidth).fillMaxWidth()
            )
            .shadow(
                elevation = 12.dp,
                shape = ctaShape,
                ambientColor = pink.copy(alpha = 0.35f),
                spotColor = pink.copy(alpha = 0.35f)
            ),
        shape = ctaShape,
        height = metrics.ctaHeight,
        wash = pink.copy(alpha = FilledGlassWashAlpha),
        contentPadding = PaddingValues(0.dp),
        interactionSource = interactionSource
    ) {
        // 两段文案叠在同一格里交叉淡入：并排排（Row）时隐藏的那段仍占宽度，
        // 可见文案会被挤到中心一侧——叠放才能各自居中
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.onb_next),
                color = Color.White,
                fontSize = metrics.ctaFontSize,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.01).em,
                modifier = Modifier.graphicsLayer {
                    alpha = 1f - swap
                    scaleX = 1f - 0.18f * swap
                    scaleY = 1f - 0.18f * swap
                }
            )
            Text(
                text = stringResource(R.string.onb_start),
                color = Color.White,
                fontSize = metrics.ctaFontSize,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.01).em,
                modifier = Modifier.graphicsLayer {
                    alpha = swap
                    scaleX = 0.82f + 0.18f * swap
                    scaleY = 0.82f + 0.18f * swap
                }
            )
        }
    }
}

/* ---------------- 氛围光斑 ---------------- */
@Composable
private fun GlowBackground(pos: Float, pageCount: Int, dark: Boolean, scale: Float = 1f) {
    val density = LocalDensity.current
    val acc = if (dark) ACCENTS_DARK else ACCENTS_LIGHT
    val i0 = pos.toInt().coerceIn(0, pageCount - 1)
    val i1 = (i0 + 1).coerceIn(0, pageCount - 1)
    val t = (pos - i0).coerceIn(0f, 1f)
    val a = lerp(acc[i0].first, acc[i1].first, t)
    val b = lerp(acc[i0].second, acc[i1].second, t)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(460.dp * scale)
                .offset(x = 130.dp * scale, y = (-120).dp * scale)
                .graphicsLayer {
                    translationX = with(density) { (-pos * 18).dp.toPx() }
                    translationY = with(density) { (pos * 6).dp.toPx() }
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(a, a.copy(alpha = 0f)),
                        center = Offset(0.5f, 0.5f),
                        radius = with(density) { (230.dp * scale).toPx() }
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(500.dp * scale)
                .offset(x = (-150).dp * scale, y = 140.dp * scale)
                .graphicsLayer {
                    translationX = with(density) { (pos * 22).dp.toPx() }
                    translationY = with(density) { (-pos * 8).dp.toPx() }
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(b, b.copy(alpha = 0f)),
                        center = Offset(0.5f, 0.5f),
                        radius = with(density) { (250.dp * scale).toPx() }
                    ),
                    shape = CircleShape
                )
        )
    }
}

private fun lerp(c1: Color, c2: Color, t: Float): Color = Color(
    red = c1.red + (c2.red - c1.red) * t,
    green = c1.green + (c2.green - c1.green) * t,
    blue = c1.blue + (c2.blue - c1.blue) * t,
    alpha = c1.alpha + (c2.alpha - c1.alpha) * t
)

/** 每页光斑色（浅/深两套），与预览稿 ACCENTS 同源 */
private val ACCENTS_LIGHT = listOf(
    Color(0x29FF2D55) to Color(0x42FFB3C5),
    Color(0x260A84FF) to Color(0x4DAED6FF),
    Color(0x26FF375F) to Color(0x47FFD6E0),
    Color(0x24AF52DE) to Color(0x4DF0E0FF)
)
private val ACCENTS_DARK = listOf(
    Color(0x42FF375F) to Color(0x24FF375F),
    Color(0x3D0A84FF) to Color(0x245E5CE6),
    Color(0x38FF453A) to Color(0x24FF375F),
    Color(0x3DBF5AF2) to Color(0x295E5CE6)
)

/** 每页插画光圈色 */
private fun haloColors(dark: Boolean) = if (dark) {
    listOf(
        Color(0x42FF375F),
        Color(0x3D0A84FF),
        Color(0x38FF453A),
        Color(0x3DBF5AF2)
    )
} else {
    listOf(
        Color(0x33FF2D55),
        Color(0x2E0A84FF),
        Color(0x2EFF375F),
        Color(0x29AF52DE)
    )
}
