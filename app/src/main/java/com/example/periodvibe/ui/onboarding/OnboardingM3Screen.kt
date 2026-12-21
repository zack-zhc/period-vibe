package com.example.periodvibe.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.FlowTopActions
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private val PageScrollAnimationSpec = tween<Float>(durationMillis = 300, easing = FastOutSlowInEasing)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingM3Screen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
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
    val metrics = LocalAppFormFactorMetrics.current
    val twoColumn = metrics.isTabletForm || metrics.isCompactHeight
    val reducedMotion = rememberReducedMotion()

    val goPrevious: () -> Unit = {
        scope.launch {
            val previousPage = (pagerState.currentPage - 1).coerceAtLeast(0)
            if (reducedMotion) {
                pagerState.scrollToPage(previousPage)
            } else {
                pagerState.animateScrollToPage(
                    previousPage,
                    animationSpec = PageScrollAnimationSpec
                )
            }
        }
    }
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
            FlowTopActions(
                skipLabel = stringResource(R.string.onb_skip),
                onSkip = onCompleteClick,
                onBack = if (pagerState.currentPage > 0) goPrevious else null,
                backContentDescription = stringResource(R.string.onb_previous)
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                pageSpacing = 16.dp
            ) { page ->
                OnboardingM3Page(
                    page = pages[page],
                    pageOffset = (pagerState.currentPage - page) +
                        pagerState.currentPageOffsetFraction,
                    twoColumn = twoColumn,
                    reducedMotion = reducedMotion
                )
            }

            OnboardingM3Footer(
                pageCount = pages.size,
                currentPage = pagerState.currentPage,
                isLastPage = isLastPage,
                reducedMotion = reducedMotion,
                onNext = {
                    scope.launch {
                        val nextPage = pagerState.currentPage + 1
                        if (reducedMotion) {
                            pagerState.scrollToPage(nextPage)
                        } else {
                            pagerState.animateScrollToPage(
                                nextPage,
                                animationSpec = PageScrollAnimationSpec
                            )
                        }
                    }
                },
                onCompleteClick = onCompleteClick
            )
        }
    }
}

@Composable
private fun rememberIllustrationTime(): State<Float> {
    val infinite = rememberInfiniteTransition(label = "onboardingIllustration")
    return infinite.animateFloat(
        initialValue = 0f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
        label = "illustrationTime"
    )
}

@Composable
private fun OnboardingM3Page(
    page: OnboardingPage,
    pageOffset: Float,
    twoColumn: Boolean,
    reducedMotion: Boolean
) {
    val artScale = if (reducedMotion) {
        1f
    } else {
        1f - (abs(pageOffset) * 0.06f).coerceIn(0f, 0.06f)
    }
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

@Composable
private fun IllustrationBloom(
    index: Int,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val illustrationTime = if (reducedMotion) null else rememberIllustrationTime()
    val timeProvider: () -> Float = { illustrationTime?.value ?: 0f }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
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
            timeProvider = timeProvider,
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
    reducedMotion: Boolean,
    onNext: () -> Unit,
    onCompleteClick: () -> Unit
) {
    val motion = MaterialTheme.motionScheme
    val indicatorSpec = if (reducedMotion) {
        snap<Dp>()
    } else {
        motion.defaultSpatialSpec<Dp>()
    }
    val labelSpec = motion.defaultEffectsSpec<Float>()
    val pageIndicator = stringResource(R.string.onb_page_indicator, currentPage + 1, pageCount)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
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
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = CircleShape
        ) {
            AnimatedContent(
                targetState = isLastPage,
                transitionSpec = {
                    (fadeIn(labelSpec) togetherWith fadeOut(labelSpec)).using(
                        if (reducedMotion) {
                            null
                        } else {
                            SizeTransform(clip = false) { _, _ ->
                                motion.defaultSpatialSpec<IntSize>()
                            }
                        }
                    )
                },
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
