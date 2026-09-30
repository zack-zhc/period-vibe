package com.example.periodvibe.ui.applock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.components.rememberPressScale

const val PIN_LENGTH = 4

// 折叠屏/平板等宽屏下限制键盘尺寸，避免按键随行宽无限放大导致布局溢出
private val MaxKeypadWidth = 280.dp
// 按键最大尺寸，宽屏下封顶
private val MaxKeySize = 160.dp
// 键间间隙（设计稿 16px）
private val KeySpacing = 16.dp

@Composable
fun PinKeyboard(
    onNumberClick: (Int) -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** 按键尺寸上限：null = 随可用宽自适应（现状）；横屏/平板抽屉传入压缩档 */
    keySizeCap: Dp? = null,
    keySpacing: Dp = KeySpacing,
    /** 裸键形态（抽屉内）：静止无底色、按压显灰底（预览 .key:active）；默认灰瓷贴（锁屏页） */
    bareKeys: Boolean = false
) {
    BoxWithConstraints(
        // 键径封顶档（抽屉/横屏门）：包裹内容宽，避免键块两侧隐形空白破坏居中；
        // 自适应档（锁屏竖屏等）维持铺满取键径
        modifier = modifier
            .widthIn(max = MaxKeypadWidth)
            .then(if (keySizeCap == null) Modifier.fillMaxWidth() else Modifier)
    ) {
        // 按键尺寸 = (可用宽度 - 两个键间间隙) / 3，宽屏封顶。
        // 显式固定尺寸，不依赖 weight/aspectRatio，保证圆形与间隙在所有设备上一致
        var keySize = ((maxWidth - keySpacing * 2) / 3f).coerceAtMost(MaxKeySize)
        if (keySizeCap != null) keySize = keySize.coerceAtMost(keySizeCap)
        // 键尺寸被压缩档封顶时行宽 < 可用宽：包裹内容居中，不拉伸留白
        val fillWidth = keySizeCap == null
        val rowModifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier
        // 按压灰底 = 预览 --track（浅 16% / 深 32% onSurface）
        val pressTint = MaterialTheme.colorScheme.onSurface.copy(
            alpha = if (isDarkTheme()) 0.32f else 0.16f
        )

        Column(
            modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
            verticalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                PinKey(size = keySize, number = 1, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(1) })
                PinKey(size = keySize, number = 2, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(2) })
                PinKey(size = keySize, number = 3, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(3) })
            }
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                PinKey(size = keySize, number = 4, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(4) })
                PinKey(size = keySize, number = 5, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(5) })
                PinKey(size = keySize, number = 6, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(6) })
            }
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                PinKey(size = keySize, number = 7, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(7) })
                PinKey(size = keySize, number = 8, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(8) })
                PinKey(size = keySize, number = 9, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(9) })
            }
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                // 空白占位，让 0 居中于 8 下方
                Spacer(modifier = Modifier.size(keySize))
                PinKey(size = keySize, number = 0, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = { onNumberClick(0) })
                BackspaceKey(size = keySize, enabled = enabled, bare = bareKeys, pressTint = pressTint, onClick = onBackspaceClick)
            }
        }
    }
}

@Composable
private fun PinKey(size: Dp, number: Int, enabled: Boolean, bare: Boolean, pressTint: Color, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interactionSource)
    // 裸键：静止透明底、按压灰底（预览 .key / .key:active）；瓷贴键：常驻灰圆底
    val restColor = if (bare) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer
    // 按压动画对齐预览 .key：缩放 0.93 / 100ms；灰底 150ms 淡入淡出
    val scale = rememberPressScale(interactionSource, 0.93f, enabled, tween(100))
    val bgColor by animateColorAsState(
        targetValue = if (pressed && enabled) pressTint else restColor,
        animationSpec = tween(150),
        label = "pinKeyBg"
    )
    // clickable 以 onClick lambda 为 pointerInput key：输入数字引发重组时新 lambda 会重启
    // 手势、丢失当次 Release，按压态永久卡住——用稳定 lambda + updatedState 保住释放事件
    val currentOnClick by rememberUpdatedState(onClick)
    val stableOnClick = remember(haptic) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnClick()
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .scale(scale)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = stableOnClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            // 字号随键径缩放（预览 .key font-size = key × 0.44），字重 600
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = (size.value * 0.44f).sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun BackspaceKey(size: Dp, enabled: Boolean, bare: Boolean, pressTint: Color, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interactionSource)
    val scale = rememberPressScale(interactionSource, 0.93f, enabled, tween(100))
    val bgColor by animateColorAsState(
        targetValue = if (pressed && enabled) pressTint else Color.Transparent,
        animationSpec = tween(150),
        label = "backspaceBg"
    )
    val currentOnClick by rememberUpdatedState(onClick)
    val stableOnClick = remember { { currentOnClick() } }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .scale(scale)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = stableOnClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.Backspace,
            contentDescription = stringResource(com.example.periodvibe.R.string.pin_backspace),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(if (bare) size * 0.42f else 28.dp)
        )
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

// ----------------------------------------------------------------------------
// 错码摇晃（锁屏门 / 设置抽屉 / 验证抽屉共用，与预览 shakeDots 同参数）：
// 0→1 驱动 sin 衰减波形，play() 挂起至摇完，调用方在同一协程里接续清空输入（因果同拍）
// ----------------------------------------------------------------------------
@Stable
class PinDotShake internal constructor(
    internal val progress: Animatable<Float, AnimationVector1D> = Animatable(0f)
) {
    val value: Float get() = progress.value

    suspend fun play() {
        progress.animateTo(1f, tween(460, easing = LinearEasing))
        progress.snapTo(0f)
    }
}

@Composable
fun rememberPinDotShake(): PinDotShake = remember { PinDotShake() }

@Composable
fun Modifier.pinDotShake(shake: PinDotShake): Modifier {
    val density = LocalDensity.current
    return graphicsLayer {
        translationX = sin(shake.value * 18f) * 10f * (1f - shake.value) * density.density
    }
}

// 单颗点阵：点亮时 pop 入（§1 即时反馈，damping 0.55 轻弹）；熄灭直接落位
@Composable
private fun PinDot(filled: Boolean) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(filled) {
        if (filled) {
            scale.snapTo(0.4f)
            scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 200f))
        } else {
            scale.snapTo(1f)
        }
    }
    Box(
        modifier = Modifier
            .size(15.dp)
            .scale(scale.value)
            .clip(CircleShape)
            .background(if (filled) MaterialTheme.colorScheme.primary else Color.Transparent)
            .border(
                width = 2.dp,
                color = if (filled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                },
                shape = CircleShape
            )
    )
}
