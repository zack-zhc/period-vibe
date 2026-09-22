package com.example.periodvibe.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier,
    onComplete: (() -> Unit)? = null,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.resetState()
    }

    val currentPage by viewModel.currentPage.collectAsStateWithLifecycle()
    val onCompleteEvent by viewModel.onComplete.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { viewModel.totalPages }
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(onCompleteEvent) {
        if (onCompleteEvent) {
            onGetStarted()
            onComplete?.invoke()
        }
    }

    LaunchedEffect(currentPage) {
        if (currentPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(currentPage)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (currentPage != pagerState.currentPage) {
            viewModel.onPageChanged(pagerState.currentPage)
        }
    }

    val systemBarPadding = WindowInsets.safeDrawing.asPaddingValues()
    // edge-to-edge：横向挖孔/系统栏为永久遮挡，与 24dp 页边距叠加避开（背景光斑仍铺满全屏）
    val horizontalSafePadding = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Horizontal)
        .asPaddingValues()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Aura Flow 氛围背景光斑（右上柔粉、左下浅红）
        BackgroundGlow()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = systemBarPadding.calculateTopPadding() + 24.dp,
                    bottom = systemBarPadding.calculateBottomPadding() + 24.dp,
                    start = horizontalSafePadding.calculateStartPadding(LocalLayoutDirection.current) + 24.dp,
                    end = horizontalSafePadding.calculateEndPadding(LocalLayoutDirection.current) + 24.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                OnboardingPageContent(
                    page = viewModel.pages[page],
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            PageIndicator(
                currentPage = currentPage,
                totalPages = viewModel.totalPages,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentPage > 0) {
                    TextButton(
                        onClick = {
                            viewModel.previousPage()
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(currentPage - 1)
                            }
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.onb_previous),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Button(
                    onClick = {
                        if (viewModel.isLastPage()) {
                            viewModel.onComplete()
                        } else {
                            viewModel.nextPage()
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .padding(start = if (currentPage > 0) 16.dp else 0.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = CircleShape
                ) {
                    Text(
                        text = if (viewModel.isLastPage()) stringResource(R.string.onb_start) else stringResource(R.string.onb_next),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BackgroundGlow() {
    val density = LocalDensity.current
    val topRightRadius = with(density) { 260.dp.toPx() }
    val bottomLeftRadius = with(density) { 280.dp.toPx() }

    Box(modifier = Modifier.fillMaxSize()) {
        // 右上：柔粉色径向渐变光斑
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(560.dp)
                .offset(x = 60.dp, y = (-80).dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryFixed.copy(alpha = 0.5f),
                            MaterialTheme.colorScheme.secondaryFixed.copy(alpha = 0f)
                        ),
                        center = Offset(0.5f, 0.5f),
                        radius = topRightRadius
                    ),
                    shape = CircleShape
                )
        )
        // 左下：浅红色径向渐变光斑
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(600.dp)
                .offset(x = (-60).dp, y = 80.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryFixed.copy(alpha = 0.4f),
                            MaterialTheme.colorScheme.primaryFixed.copy(alpha = 0f)
                        ),
                        center = Offset(0.5f, 0.5f),
                        radius = bottomLeftRadius
                    ),
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun OnboardingPageContent(
    page: OnboardingPage,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 品牌插图：占据上部弹性空间并居中（每页一致）
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            BrandIllustration(icon = getIconForPage(page.iconRes))
        }

        // 文案：位于进度指示器上方（页内下部）
        Text(
            text = stringResource(page.titleRes),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(page.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
    }
}

@Composable
private fun BrandIllustration(icon: ImageVector) {
    val density = LocalDensity.current
    val haloRadius = with(density) { 140.dp.toPx() }

    // 外层光圈呼吸动画（对应设计稿的 animate-pulse），图标恒定不透明
    val transition = rememberInfiniteTransition(label = "illustrationGlow")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Box(
        modifier = Modifier.size(280.dp),
        contentAlignment = Alignment.Center
    ) {
        // icon 周围：径向渐变光圈（柔粉 → 浅红 → 透明）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryFixed.copy(alpha = glowAlpha * 0.55f),
                            MaterialTheme.colorScheme.primaryFixed.copy(alpha = glowAlpha * 0.3f),
                            MaterialTheme.colorScheme.secondaryFixed.copy(alpha = 0f)
                        ),
                        center = Offset(0.5f, 0.5f),
                        radius = haloRadius
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(200.dp)
                .shadow(elevation = 6.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(104.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun getIconForPage(iconRes: String): ImageVector {
    return when (iconRes) {
        "calendar" -> Icons.Filled.Spa
        "prediction" -> Icons.Filled.AutoAwesome
        "health" -> Icons.Filled.MonitorHeart
        "notification" -> Icons.Filled.NotificationsActive
        else -> Icons.Filled.Spa
    }
}
