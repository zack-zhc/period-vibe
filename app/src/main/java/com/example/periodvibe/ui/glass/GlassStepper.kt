package com.example.periodvibe.ui.glass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.ui.theme.isDarkTheme

// ============================================================================
// 玻璃步进器（− 数值 +）——组件库里的 stepper 入口。
//
// 与开关同一个结论：**29dp 的小控件不套整片磨砂**。整片玻璃在近白卡面上会淡到看不见
// （实测就是这么退化成"两个蓝色符号"的），所以这里用"玻璃片"的确定性画法：
// 淡色底（主色 10%，按下 16%）+ 组件库那道边光（rim），深浅色都读得出是一枚可按的圆片；
// 数值仍是 16sp SemiBold 等宽数字，拖动/点按的语义与原来一致。
//
// 交互：点一下 ±1，到边界自然禁用（半透明 + 不响应）；按下缩到 0.92（与全站按钮同一档手感）。
// ============================================================================

/**
 * 玻璃步进器：`−  12 天  +`。
 *
 * @param value 当前值
 * @param range 允许区间（到边界时对应按钮禁用）
 * @param valueText 中间的值文案（带单位的本地化串）
 * @param onValueChange 值变化回调
 */
@Composable
fun GlassStepper(
    value: Int,
    range: IntRange,
    valueText: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val dark = isDarkTheme()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StepChip(
            glyph = "−",
            enabled = enabled && value > range.first,
            dark = dark
        ) { onValueChange((value - 1).coerceIn(range)) }
        Text(
            text = valueText,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 44.dp)
        )
        StepChip(
            glyph = "+",
            enabled = enabled && value < range.last,
            dark = dark
        ) { onValueChange((value + 1).coerceIn(range)) }
    }
}

/**
 * 一枚步进圆片：**淡色底 + 玻璃边光**（不是整片磨砂）。
 *
 * 29dp 是设计稿给的直径（小到整片玻璃会消失），所以只取玻璃组件库的"边"这一半：
 * `LiquidGlassRim.button` 的暗线 + 顶部高光把圆片勾出来，底色用主色 10% 表意，
 * 按下加深到 16% 并缩到 0.92——和 [GlassButton] 的按压手感同一档。
 */
@Composable
private fun StepChip(
    glyph: String,
    enabled: Boolean,
    dark: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(90),
        label = "stepChipPress"
    )
    val colors = MaterialTheme.colorScheme
    val glyphColor = if (enabled) colors.primary else colors.onSurface.copy(alpha = 0.30f)
    Box(
        modifier = Modifier
            // clickable 放在 minimumInteractiveComponentSize **之外**：命中区是补足到
            // 48dp 的那块（视觉仍是 29dp 圆片，居中放置）——29dp 裸奔连 iOS 的 44 口径
            // 都不够，更不提 Material 48dp 最小交互尺寸
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .size(29.dp)
            .clip(RoundedCornerShape(50))
            .background(
                colors.primary.copy(alpha = if (pressed) 0.16f else 0.10f)
            )
            .liquidGlassRim(LiquidGlassRim.button(dark)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = glyphColor
        )
    }
}
