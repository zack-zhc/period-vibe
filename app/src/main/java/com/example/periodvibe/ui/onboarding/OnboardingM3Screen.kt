package com.example.periodvibe.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

// ============================================================================
// 引导页 · Material 3 Expressive（原 iOS 玻璃分页版 OnboardingScreen.kt 保留）。
//
// 交互从"自绘 1:1 拖拽 + 动量投射"换成 M3 的 HorizontalPager：分页、吸附、
// 边界回弹、无障碍翻页手势都由系统承担；页内视觉仍随 pager 偏移做视差，
// 反馈没有丢，只是不再自己维护一套物理。
//
// 三个 expressive 落点（其余保持安静）：
// 1. 插画放进 primaryContainer 的柔光里，随页面做轻微缩放/上浮；
// 2. 页码指示器把"当前点"拉成胶囊（宽度动画，走 MotionScheme 的 spatial spec），
//    非当前点是 outline 中性圆点（对比 ≥3:1，不再用几乎看不见的 outlineVariant）；
// 3. CTA 文字随页切换（下一步 → 开始使用），用 AnimatedContent 交叉淡入。
//
// 自适应：双列只在 Tablet（≥840×≥600）或 WideCompact（矮窗）成立；Wide（600–839）
// 与竖屏回落单列 + 560dp 限宽居中（不再把 700dp 切成两条 302dp 窄栏）。
//
// 无障碍：系统返回映射为"上一步"（BackHandler）；标题带 heading 语义；页码播报
// "第 X 页，共 Y 页"；"移除动画"开启时插画静态呈现。
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingM3Screen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    // 完成/跳过统一由 ViewModel 写标记，这里只做导航（不再重复 markOnboardingCompleted）。
    val onCompleteEvent by viewModel.onComplete.collectAsStateWithLifecycle()
    LaunchedEffect(onCompleteEvent) {
        if (onCompleteEvent) onComplete()
    }

    OnboardingM3Content(
        pages = viewModel.pages,
        onCompleteClick = viewModel::onComplete,
        modifier = modifier
    )
}

@Composable
internal fun OnboardingM3Content(
    pages: List<OnboardingPage>,
    onCompleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex
    val reducedMotion = rememberReducedMotion()
    // 时钟只在允许动效时创建；"移除动画"下为 0，插画静态呈现
    val illustrationTime = if (reducedMotion) 0f else rememberIllustrationTime()
    val metrics = LocalAppFormFactorMetrics.current
    // 双列门限与项目自适应权威一致（AppFormFactor）：Tablet / WideCompact 才横向分栏，
    // Wide（600–839dp）回落单列限宽，避免 302dp 窄栏与大片留白。
    val twoColumn = metrics.isTabletForm || metrics.isCompactHeight

    val goPrevious: () -> Unit = {
        scope.launch {
            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
        }
    }
    // 系统返回 = 上一步；第 1 页不拦截，交给系统退出（与页内箭头同一路径）
    BackHandler(enabled = pagerState.currentPage > 0, onBack = goPrevious)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(
                    top = inner.calculateTopPadding(),
                    bottom = inner.calculateBottomPadding()
                )
        ) {
            // 顶行：返回（非首页）+ 跳过。两者都是"导航"而不是主行动
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    IconButton(onClick = goPrevious) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.onb_previous),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onCompleteClick,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(text = stringResource(R.string.onb_skip))
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                pageSpacing = 16.dp
            ) { page ->
                OnboardingM3Page(
                    page = pages[page],
                    timeSec = illustrationTime,
                    // 与该页的"距离"：0 = 居中；用于插画视差与淡出（-1..1）
                    pageOffset = (pagerState.currentPage - page) +
                        pagerState.currentPageOffsetFraction,
                    twoColumn = twoColumn
                )
            }

            OnboardingM3Footer(
                pageCount = pages.size,
                currentPage = pagerState.currentPage,
                isLastPage = isLastPage,
                onNext = {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                onCompleteClick = onCompleteClick
            )
        }
    }
}

/**
 * 插画循环时钟（24s/圈，与预览稿 orbit/ripple 同源）。
 * 只在允许动效时调用；调用方负责把"移除动画"映射为静态值 0f。
 */
@Composable
private fun rememberIllustrationTime(): Float {
    val infinite = rememberInfiniteTransition(label = "onboardingIllustration")
    val timeSec by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
        label = "illustrationTime"
    )
    return timeSec
}

@Composable
private fun OnboardingM3Page(
    page: OnboardingPage,
    timeSec: Float,
    pageOffset: Float,
    twoColumn: Boolean
) {
    // 视差：页面滑走时插画轻微缩小、文字上浮淡出（幅度小，避免"抖"）
    val artScale = 1f - (abs(pageOffset) * 0.06f).coerceIn(0f, 0.06f)
    val textAlpha = 1f - (abs(pageOffset) * 0.35f).coerceIn(0f, 0.35f)
    val title = stringResource(page.titleRes)
    val description = stringResource(page.descriptionRes)

    if (twoColumn) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            IllustrationBloom(
                index = page.iconRes.toArtIndex(),
                timeSec = timeSec,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(0.8f)
                    .graphicsLayer {
                        scaleX = artScale
                        scaleY = artScale
                    }
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { alpha = textAlpha },
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = AppType.onboardingTitle(),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = description,
                    style = AppType.onboardingBody(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    } else {
        // 单列：竖屏 / Wide（600–839dp）共用，最多 560dp 宽并居中
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(0.8f))
                IllustrationBloom(
                    index = page.iconRes.toArtIndex(),
                    timeSec = timeSec,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(2.6f)
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                        }
                )
                Spacer(modifier = Modifier.weight(0.5f))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer { alpha = textAlpha }
                ) {
                    Text(
                        text = title,
                        style = AppType.onboardingTitle(),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = description,
                        style = AppType.onboardingBody(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(0.9f))
            }
        }
    }
}

/**
 * 插画容器：柔光（primaryContainer → 透明）+ 插画本体。
 * 插画是品牌资产（Canvas 绘制），M3 化只改"托着它的容器"，不动画本身。
 */
@Composable
private fun IllustrationBloom(
    index: Int,
    timeSec: Float,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // 插画是正方形 Canvas（按 minDimension 定标）：显式给边长，
        // 否则 Canvas 只拿到宽度约束、高度塌成 0（画不出来）。
        // 上限 340dp：再宽也不放大，多余空间留给文案与呼吸位
        val artSize = minOf(minOf(maxWidth, maxHeight) * 0.88f, 340.dp)
        Box(
            modifier = Modifier
                .size(artSize * 1.12f)
                .clip(CardShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            Color.Transparent
                        )
                    )
                )
        )
        OnboardingIllustration(
            index = index,
            timeSec = timeSec,
            modifier = Modifier.size(artSize)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingM3Footer(
    pageCount: Int,
    currentPage: Int,
    isLastPage: Boolean,
    onNext: () -> Unit,
    onCompleteClick: () -> Unit
) {
    // 形变走主题的 M3E 动效令牌；不再用 animateDpAsState 的默认弹簧
    val indicatorSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
    val labelSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val pageIndicator = stringResource(R.string.onb_page_indicator, currentPage + 1, pageCount)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 页码：当前页那枚点拉成胶囊（M3E 的形状表达），其余是中性圆点。
        // 整行合成一个节点并播报"第 X 页，共 Y 页"，读屏不再只看到一排无标签的 Box。
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = pageIndicator
            }
        ) {
            repeat(pageCount) { index ->
                val active = index == currentPage
                val width by animateDpAsState(
                    targetValue = if (active) 28.dp else 8.dp,
                    animationSpec = indicatorSpec,
                    label = "indicatorWidth"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(
                            if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                // outline 对 surface ≥3:1（outlineVariant 只有 1.46/1.99，读不出来）
                                MaterialTheme.colorScheme.outline
                            }
                        )
                )
            }
        }
        Button(
            onClick = if (isLastPage) onCompleteClick else onNext,
            modifier = Modifier
                .padding(top = 24.dp)
                // widthIn 在外、fillMaxWidth 在内：约束先收到 480dp，再在其中铺满，
                // 顺序反过来会变成"整窗通栏"（横屏时读作一根长条）
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                // 固定 56dp 在 2× 字号下只剩几像素余量；最小高度给字体缩放留空间
                .heightIn(min = 56.dp),
            shape = CircleShape
        ) {
            AnimatedContent(
                targetState = isLastPage,
                transitionSpec = { fadeIn(labelSpec) togetherWith fadeOut(labelSpec) },
                label = "ctaLabel"
            ) { last ->
                Text(
                    text = stringResource(if (last) R.string.onb_start else R.string.onb_next),
                    style = AppType.flowCta()
                )
            }
        }
    }
}

/** pages 的 iconRes 字符串 → 插画索引（与旧版 OnboardingArt 常量一致） */
private fun String.toArtIndex(): Int = when (this) {
    "prediction" -> 1
    "health" -> 2
    "notification" -> 3
    else -> 0
}

@Preview(showBackground = true, name = "引导页 · M3E")
@Composable
private fun OnboardingM3Preview() {
    PeriodVibeTheme {
        val pages = listOf(
            OnboardingPage(R.string.onb_welcome_title, R.string.onb_welcome_desc, "calendar"),
            OnboardingPage(R.string.onb_prediction_title, R.string.onb_prediction_desc, "prediction")
        )
        OnboardingM3Content(pages = pages, onCompleteClick = {})
    }
}
