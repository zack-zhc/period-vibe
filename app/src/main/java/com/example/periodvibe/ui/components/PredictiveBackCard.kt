package com.example.periodvibe.ui.components

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope

private const val CardDurationMillis = 360
private const val CardDismissDurationMillis = 160
private const val CardScaleDelta = 0.15f
private const val CardScrimAlpha = 0.17f
private const val CardChromeFraction = 0.06f
private const val CardScrimFadeFraction = 0.35f

private val CardEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private val CardCornerRadius = 34.dp
private val CardShadowElevation = 20.dp
private val CardEdgeInset = 8.dp

@Composable
fun PredictiveBackCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = LocalNavAnimatedContentScope.current
    val cardState = LocalPredictiveBackCardState.current
    val anchoredToEnd = cardState.anchor == PredictiveBackCardAnchor.End
    val isExitingContent = scope.transition.targetState == EnterExitState.PostExit

    val cardProgress by scope.transition.animateFloat(
        transitionSpec = { tween(CardDurationMillis, easing = CardEasing) },
        label = "predictiveBackCardProgress"
    ) { state -> if (cardState.active && state == EnterExitState.PostExit) 1f else 0f }

    val cardDismiss = remember { Animatable(0f) }
    val dismissActive = cardState.isDismissActive(isExitingContent)
    LaunchedEffect(dismissActive) {
        if (dismissActive) {
            cardDismiss.animateTo(
                targetValue = 1f,
                animationSpec = tween(CardDismissDurationMillis, easing = CardEasing)
            )
        } else {
            cardDismiss.snapTo(0f)
        }
    }
    val dismiss = cardDismiss.value

    val density = LocalDensity.current
    val cornerRadiusPx = with(density) { CardCornerRadius.toPx() }
    val shadowElevationPx = with(density) { CardShadowElevation.toPx() }
    val edgeInsetPx = with(density) { CardEdgeInset.toPx() }
    val scrimColor = MaterialTheme.colorScheme.scrim

    val chrome = (cardProgress / CardChromeFraction).coerceIn(0f, 1f)
    val scrimFade = (dismiss / CardScrimFadeFraction).coerceIn(0f, 1f)

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = CardScrimAlpha * chrome * (1f - scrimFade) }
                .background(scrimColor)
        )
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = 1f - CardScaleDelta * cardProgress
                    scaleX = scale
                    scaleY = scale
                    transformOrigin =
                        TransformOrigin(if (anchoredToEnd) 1f else 0.5f, 0.5f)
                    translationX = if (anchoredToEnd) -edgeInsetPx * chrome else 0f
                    shape = RoundedCornerShape(cornerRadiusPx * chrome)
                    clip = chrome > 0.001f
                    shadowElevation = shadowElevationPx * chrome
                    alpha = 1f - dismiss
                }
        ) {
            content()
        }
    }
}
