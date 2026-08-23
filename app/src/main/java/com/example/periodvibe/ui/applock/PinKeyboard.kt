package com.example.periodvibe.ui.applock

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    enabled: Boolean = true
) {
    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = MaxKeypadWidth)
            .fillMaxWidth()
    ) {
        // 按键尺寸 = (可用宽度 - 两个键间间隙) / 3，宽屏封顶。
        // 显式固定尺寸，不依赖 weight/aspectRatio，保证圆形与间隙在所有设备上一致
        val keySize = ((maxWidth - KeySpacing * 2) / 3f).coerceAtMost(MaxKeySize)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(KeySpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KeySpacing)
            ) {
                PinKey(size = keySize, number = 1, enabled = enabled, onClick = { onNumberClick(1) })
                PinKey(size = keySize, number = 2, enabled = enabled, onClick = { onNumberClick(2) })
                PinKey(size = keySize, number = 3, enabled = enabled, onClick = { onNumberClick(3) })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KeySpacing)
            ) {
                PinKey(size = keySize, number = 4, enabled = enabled, onClick = { onNumberClick(4) })
                PinKey(size = keySize, number = 5, enabled = enabled, onClick = { onNumberClick(5) })
                PinKey(size = keySize, number = 6, enabled = enabled, onClick = { onNumberClick(6) })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KeySpacing)
            ) {
                PinKey(size = keySize, number = 7, enabled = enabled, onClick = { onNumberClick(7) })
                PinKey(size = keySize, number = 8, enabled = enabled, onClick = { onNumberClick(8) })
                PinKey(size = keySize, number = 9, enabled = enabled, onClick = { onNumberClick(9) })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(KeySpacing)
            ) {
                // 空白占位，让 0 居中于 8 下方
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed) 0.95f else 1f, label = "pinKeyScale")

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .scale(scale)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun BackspaceKey(size: Dp, enabled: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed) 0.95f else 1f, label = "backspaceScale")

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.Transparent)
            .scale(scale)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = stringResource(com.example.periodvibe.R.string.pin_backspace),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp)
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
            val filled = index < entered
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (filled) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .border(
                        width = 2.dp,
                        color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
            )
        }
    }
}
