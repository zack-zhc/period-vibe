package com.example.periodvibe.ui.applock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.ui.components.rememberReducedMotion
import kotlin.math.sin

const val PIN_LENGTH = 4

private val MaxKeypadWidth = 280.dp
private val MaxKeySize = 160.dp
private val KeySpacing = 16.dp

@Composable
fun PinKeyboard(
    onNumberClick: (Int) -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keySizeCap: Dp? = null,
    keySpacing: Dp = KeySpacing
) {
    BoxWithConstraints(
        modifier = modifier
            .widthIn(max = MaxKeypadWidth)
            .then(if (keySizeCap == null) Modifier.fillMaxWidth() else Modifier)
    ) {
        var keySize = ((maxWidth - keySpacing * 2) / 3f).coerceAtMost(MaxKeySize)
        if (keySizeCap != null) keySize = keySize.coerceAtMost(keySizeCap)
        val fillWidth = keySizeCap == null
        val rowModifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier

        Column(
            modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
            verticalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                PinKey(size = keySize, number = 1, enabled = enabled, onClick = { onNumberClick(1) })
                PinKey(size = keySize, number = 2, enabled = enabled, onClick = { onNumberClick(2) })
                PinKey(size = keySize, number = 3, enabled = enabled, onClick = { onNumberClick(3) })
            }
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                PinKey(size = keySize, number = 4, enabled = enabled, onClick = { onNumberClick(4) })
                PinKey(size = keySize, number = 5, enabled = enabled, onClick = { onNumberClick(5) })
                PinKey(size = keySize, number = 6, enabled = enabled, onClick = { onNumberClick(6) })
            }
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                PinKey(size = keySize, number = 7, enabled = enabled, onClick = { onNumberClick(7) })
                PinKey(size = keySize, number = 8, enabled = enabled, onClick = { onNumberClick(8) })
                PinKey(size = keySize, number = 9, enabled = enabled, onClick = { onNumberClick(9) })
            }
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                Spacer(modifier = Modifier.size(keySize))
                PinKey(size = keySize, number = 0, enabled = enabled, onClick = { onNumberClick(0) })
                BackspaceKey(size = keySize, enabled = enabled, onClick = onBackspaceClick)
            }
        }
    }
}

@Composable
private fun PinKey(size: Dp, number: Int, enabled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val currentOnClick by rememberUpdatedState(onClick)
    val stableOnClick = remember(haptic) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnClick()
        }
    }

    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }

    Surface(
        onClick = stableOnClick,
        enabled = enabled,
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = (size.value * 0.44f).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = contentColor
            )
        }
    }
}

@Composable
private fun BackspaceKey(size: Dp, enabled: Boolean, onClick: () -> Unit) {
    val currentOnClick by rememberUpdatedState(onClick)
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }

    Surface(
        onClick = { currentOnClick() },
        enabled = enabled,
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = contentColor
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = stringResource(com.example.periodvibe.R.string.pin_backspace),
                tint = contentColor,
                modifier = Modifier.size(size * 0.42f)
            )
        }
    }
}

@Composable
fun PinDotRow(
    entered: Int,
    total: Int = PIN_LENGTH,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { index ->
            PinDot(filled = index < entered)
        }
    }
}

@Stable
class PinDotShake internal constructor(
    internal val progress: Animatable<Float, AnimationVector1D> = Animatable(0f),
    private val reducedMotion: Boolean = false
) {
    val value: Float get() = progress.value

    suspend fun play() {
        if (reducedMotion) {
            progress.snapTo(0f)
            return
        }
        progress.animateTo(1f, tween(460, easing = LinearEasing))
        progress.snapTo(0f)
    }
}

@Composable
fun rememberPinDotShake(): PinDotShake {
    val reducedMotion = rememberReducedMotion()
    return remember(reducedMotion) { PinDotShake(reducedMotion = reducedMotion) }
}

@Composable
fun Modifier.pinDotShake(shake: PinDotShake): Modifier {
    val density = LocalDensity.current
    return graphicsLayer {
        translationX = sin(shake.value * 18f) * 10f * (1f - shake.value) * density.density
    }
}

@Composable
private fun PinDot(filled: Boolean) {
    val reducedMotion = rememberReducedMotion()
    val scale = remember { Animatable(1f) }
    val scaleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(filled, reducedMotion) {
        if (filled) {
            if (reducedMotion) {
                scale.snapTo(1f)
            } else {
                scale.snapTo(0.4f)
                scale.animateTo(1f, scaleSpec)
            }
        } else {
            scale.snapTo(1f)
        }
    }
    Box(
        modifier = Modifier
            .size(15.dp)
            .graphicsLayer {
                val s = scale.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(if (filled) MaterialTheme.colorScheme.primary else Color.Transparent)
            .border(
                width = 2.dp,
                color = if (filled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = CircleShape
            )
    )
}
