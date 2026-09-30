package com.example.periodvibe.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.ui.theme.extendedColors

// ============================================================================
// iOS 分段控件统一实现（预览 .segmented）：灰轨道 + 实底弹簧滑块 +
// 按压缩放文案。三处独立实现（设置 AppleSegmented、统计 RangeSegmentedControl、
// 导入模式 IosTwoChoiceSegmented）收敛至此：切档速度曲线以统计页真机调校版为
// 准（Animatable 继承当前速度，飞行途中可重定目标反向，§3/§5）；
// 御览差异（轨道/滑块圆角、高、字号、内边距）经参数表达，不再复制实现。
// ============================================================================

/** 滑块弹簧：response ≈ 0.32s → stiffness = (2π/0.32)² ≈ 385；无过冲 */
private val SegPillSpring = spring<Float>(dampingRatio = 1f, stiffness = 385f)

@Composable
fun IosSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 34.dp,
    fontSize: TextUnit = 13.5.sp,
    contentPadding: Dp = 3.dp,
    hPadding: Dp = 0.dp,
    trackShape: RoundedCornerShape = RoundedCornerShape(14.dp),
    pillShape: RoundedCornerShape = RoundedCornerShape(11.dp),
    labelStyle: TextStyle = MaterialTheme.typography.titleSmall
) {
    val colors = extendedColors
    val selectedColor = MaterialTheme.colorScheme.onSurface
    val unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant

    // 弹簧滑块（以档位索引为单位）：切档时从当前位置/速度出发（可中断，§3）
    val pillPosition = remember { Animatable(selectedIndex.toFloat()) }
    LaunchedEffect(selectedIndex) {
        pillPosition.animateTo(
            targetValue = selectedIndex.toFloat(),
            animationSpec = SegPillSpring,
            initialVelocity = pillPosition.velocity
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = hPadding)
            .clip(trackShape)
            .background(colors.segTrack)
            .padding(contentPadding)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val pillWidth = maxWidth / options.size
            val density = LocalDensity.current
            val pillWidthPx = with(density) { pillWidth.toPx() }

            // 实底滑块：浅色纯白 / 深色 #48484A + 轻阴影（预览 .seg-pill）
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = pillPosition.value * pillWidthPx
                    }
                    .width(pillWidth)
                    .height(height)
                    .shadow(2.dp, pillShape)
                    .clip(pillShape)
                    .background(colors.segPill)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEachIndexed { index, option ->
                    val interaction = remember { MutableInteractionSource() }
                    val labelScale = rememberPressScale(interaction, 0.94f, enabled)
                    val labelColor by animateColorAsState(
                        targetValue = if (index == selectedIndex) selectedColor else unselectedColor,
                        animationSpec = tween(200),
                        label = "segBtnColor$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                enabled = enabled,
                                role = Role.Tab,
                                onClick = { onSelect(index) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option,
                            style = labelStyle.copy(
                                fontSize = fontSize,
                                letterSpacing = 0.14.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = labelColor,
                            modifier = Modifier.graphicsLayer {
                                scaleX = labelScale
                                scaleY = labelScale
                            }
                        )
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 外观族 A：导入/导出对话框二选一分段（轨道 9dp 圆角、滑块 7dp、高 32、13sp）
// （原 SettingsComponents 私有实现，收敛至此）
// ----------------------------------------------------------------------------
@Composable
fun IosTwoChoiceSegmented(
    selectedIndex: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IosSegmented(
        options = labels,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        enabled = enabled,
        height = 32.dp,
        fontSize = 13.sp,
        contentPadding = 2.dp,
        trackShape = RoundedCornerShape(9.dp),
        pillShape = RoundedCornerShape(7.dp),
        labelStyle = MaterialTheme.typography.bodySmall
    )
}

// ----------------------------------------------------------------------------
// 外观族 B：Apple 设置分段（轨道 12dp 圆角、滑块 10dp、高 36、14sp、内边距 2dp）
// （原 AppleSettingsComponents 实现，收敛至此）
// ----------------------------------------------------------------------------
@Composable
fun AppleSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IosSegmented(
        options = options,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        enabled = enabled,
        height = 36.dp,
        fontSize = 14.sp,
        contentPadding = 2.dp,
        trackShape = RoundedCornerShape(12.dp),
        pillShape = RoundedCornerShape(10.dp),
        labelStyle = MaterialTheme.typography.labelLarge
    )
}

// 分段控件块：设置卡内 padding（预览 .segblock 10/14/14）
@Composable
fun AppleSegmentedBlock(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, top = 10.dp, end = 14.dp, bottom = 14.dp)
    ) {
        AppleSegmented(
            options = options,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            enabled = enabled
        )
    }
}
