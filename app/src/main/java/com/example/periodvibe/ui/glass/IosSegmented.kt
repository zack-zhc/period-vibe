package com.example.periodvibe.ui.glass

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
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.graphics.Color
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
import com.example.periodvibe.ui.glass.rememberPressScale

// ============================================================================
// iOS 分段控件统一实现（预览 .segmented）：灰轨道 + 实底弹簧滑块 +
// 按压缩放文案。三处独立实现（设置 AppleSegmented、统计 RangeSegmentedControl、
// 导入模式 IosTwoChoiceSegmented）收敛至此：切档速度曲线以统计页真机调校版为
// 准（Animatable 继承当前速度，飞行途中可重定目标反向，§3/§5）；
// 预览差异（轨道/滑块圆角、高、字号、内边距、档间距、未选中文案色/字重）
// 经参数表达，不再复制实现。
//
// 配色 token 与 Apple Figma「Segmented Controls」（iOS & iPadOS 27 Community
// 文件，node 507:24683 / 组件 10460:145）同源：
//   轨道 = Fills/Tertiary rgba(118,118,128,0.12)（深色档 0.24）→ extendedColors.segTrack
//   滑块 = Miscellaneous/Segmented Control - Selected Fill = 浅色纯白 / 深色 #48484A
//     → extendedColors.segPill
// 该组件把"小号"档的参数（轨道 32 / 滑块 28 / 内边距 2 / 档间距 4 / 全圆 /
// 13.33px / 未选中 Medium 且同为 labels/primary 文案色）记在 AppleSegmented 上。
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
    // 档间距（Figma 的 Segments gap，小号 4dp）；0 = 各档紧邻（旧预览口径）
    segGap: Dp = 0.dp,
    // 未选中文案色：Figma 的未选中档用 labels/primary（不弱化），靠字重拉开层级；
    // 旧预览口径是弱化灰字，故做成参数、按族给值
    unselectedColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedFontWeight: FontWeight = FontWeight.SemiBold,
    labelStyle: TextStyle = MaterialTheme.typography.titleSmall
) {
    val colors = extendedColors
    val selectedColor = MaterialTheme.colorScheme.onSurface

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
            // 档宽 = (内宽 - 各档间距) / 档数；位移按"档宽 + 间距"推进
            val pillWidth = (maxWidth - segGap * (options.size - 1)) / options.size
            val density = LocalDensity.current
            val pillWidthPx = with(density) { (pillWidth + segGap).toPx() }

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
                horizontalArrangement = Arrangement.spacedBy(segGap),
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
                            fontWeight = if (index == selectedIndex) {
                                FontWeight.SemiBold
                            } else {
                                unselectedFontWeight
                            },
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
// 外观族 B：Apple 设置分段（设置页「玻璃效果」/「自动锁定」用）——
// 按 Figma「Segmented Controls」小号档（组件 10460:145 的 Size=Small）重制：
//   轨道高 32（= 档高 28 + 内边距 2×2）、档间距 4、轨道与滑块**全圆**（radius 100，
//   不再是 12/10 的圆角矩形）、文案 13.5sp、未选中档 Medium 且用 labels/primary 色
//   （不弱化，靠字重与白色滑块拉开层级）。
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
        height = 28.dp,
        fontSize = 13.5.sp,
        contentPadding = 2.dp,
        segGap = 4.dp,
        trackShape = RoundedCornerShape(50),
        pillShape = RoundedCornerShape(50),
        unselectedColor = MaterialTheme.colorScheme.onSurface,
        unselectedFontWeight = FontWeight.Medium,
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
