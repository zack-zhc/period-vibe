package com.example.periodvibe.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.components.rememberPressState
import com.example.periodvibe.ui.components.AppleSegmented
import com.example.periodvibe.ui.components.AppleSegmentedBlock
import com.example.periodvibe.ui.components.iosLargeTitleCollapse
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.Icon
import com.example.periodvibe.ui.components.FrostedTopBar
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.components.rememberPressScale

// ============================================================================
// iOS 设置组件库（design-preview/settings-apple-preview.html 同源）：
// 分组白卡 + 组头小字 + 图标瓷贴行 + 发丝分隔 + iOS 开关 / 步进器 / 分段控件，
// 以及滚动驱动的悬浮导航层（材质渐显 + 标题渐显 + 返回圆钮）。
// 行/组度量读 LocalSettingsMetrics（页面脚手架按机位提供，默认竖屏现状值）。
// ============================================================================

/** 当前机位度量：SettingsContent / AppleSubPage 提供；组件缺省竖屏（现状不变） */
val LocalSettingsMetrics = staticCompositionLocalOf { SettingsMetrics.Default }

/**
 * 设置页是否运行在 list/detail 双栏场景（仅 Tablet 档常规大屏，由 PeriodVibeNavHost 提供）：
 * - 列表栏 = 设置根页（SettingsContent），详情栏 = 5 个设置子页（AppleSubPage）
 * - 为 true 时两侧面板按**面板自身**宽高取档（SettingsMetrics.forPaneSize），
 *   而非整窗 WSC——双栏面板宽远小于窗口，整窗档会把平板度量塞进 ~400dp 窄栏
 * - 详情栏不再显示返回箭头（Material list/detail 约定：返回交给列表栏与系统返回）
 * 其余档位（手机竖/横、折叠展开、桌面矮窗）该策略不生效，本值恒为 false，
 * 渲染与改造前逐帧一致（横屏仍走 WideCompact 双列零滚动 + 纵向压缩）。
 */
val LocalSettingsListDetailPane = staticCompositionLocalOf { false }

// ----------------------------------------------------------------------------
// iOS 系统色助手（值统一注册在 theme/ExtendedColors.kt，由 PeriodVibeTheme 提供；
// systemBlue = colorScheme.secondary、systemPurple = colorScheme.tertiary、
// systemRed = colorScheme.error 不另设扩展令牌，直接读语义槽）
// ----------------------------------------------------------------------------
@Composable
fun sysGreen(): Color = extendedColors.sysGreen

@Composable
fun sysIndigo(): Color = extendedColors.sysIndigo

@Composable
fun sysTeal(): Color = extendedColors.sysTeal

@Composable
fun sysOrange(): Color = extendedColors.sysOrange

@Composable
fun sysBlue(): Color = MaterialTheme.colorScheme.secondary

@Composable
fun sysPurple(): Color = MaterialTheme.colorScheme.tertiary

@Composable
fun sysRed(): Color = MaterialTheme.colorScheme.error

// iOS labelTertiary（45%）、控件轨道与分段控件色（扩展令牌）
@Composable
fun textFaint(): Color = extendedColors.textFaint

@Composable
private fun segTrackColor(): Color = extendedColors.segTrack

@Composable
private fun switchTrackColor(): Color = extendedColors.track

// ----------------------------------------------------------------------------
// 分组卡：组头小字 + 白卡容器（组间距 26dp，同预览 .sgrp）
// ----------------------------------------------------------------------------
@Composable
fun AppleGroup(
    modifier: Modifier = Modifier,
    header: String? = null,
    dimmed: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val metrics = LocalSettingsMetrics.current
    val cardAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.35f else 1f,
        animationSpec = tween(260),
        label = "appleGroupDim"
    )
    Column(modifier = modifier.fillMaxWidth().padding(bottom = metrics.groupBottomPad)) {
        if (header != null) {
            Text(
                text = header.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = metrics.groupHeaderSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                ),
                color = textFaint(),
                modifier = Modifier.padding(start = 16.dp, bottom = metrics.groupHeaderBottomPad)
            )
        }
        Box {
            Surface(
                shape = metrics.groupShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = cardAlpha }
            ) {
                Column { content() }
            }
            // dimmed 时盖一层透明点击吞噬层：整组不可点（预览 pointer-events:none）
            if (dimmed) {
                Spacer(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                )
            }
        }
    }
}

// 行间发丝分隔线：insetStart = 瓷贴行 58dp / 纯文本行 14dp（预览 .srow+.srow::before）
@Composable
fun AppleRowDivider(insetStart: Dp = 14.dp, modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(start = insetStart),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline
    )
}

// ----------------------------------------------------------------------------
// 行按压高亮：pointer-down 帧出现（tween 0）、松手 250ms 淡出（预览 .pressing）
// ----------------------------------------------------------------------------
@Composable
private fun Modifier.rowPressHighlight(pressed: Boolean): Modifier {
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.12f else 0f,
        animationSpec = tween(if (pressed) 0 else 220),
        label = "rowPressAlpha"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(if (pressed) 60 else 180),
        label = "rowPressScale"
    )
    return this
        .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }
        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = pressAlpha))
}

// ----------------------------------------------------------------------------
// 图标瓷贴：30dp 圆角 8dp 系统色底 + 白色图标（预览 .rtile）
// ----------------------------------------------------------------------------
@Composable
fun AppleIconTile(icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    val metrics = LocalSettingsMetrics.current
    Box(
        modifier = modifier
            .size(metrics.tileSize)
            .clip(metrics.tileShape)
            .background(tint),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}

// ----------------------------------------------------------------------------
// 导航行：瓷贴图标 + 标签/描述 + 可选值 + chevron（预览 .srow[data-to]）
// ----------------------------------------------------------------------------
@Composable
fun AppleNavRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    description: String? = null,
    value: String? = null,
    destructive: Boolean = false,
    showChevron: Boolean = true,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val metrics = LocalSettingsMetrics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = metrics.rowMinHeight)
            .rowPressHighlight(pressed && enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = metrics.rowHPad, vertical = metrics.rowVPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(metrics.rowGap)
    ) {
        if (icon != null) {
            AppleIconTile(icon = icon, tint = iconTint)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = metrics.labelSize,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.24).sp
                ),
                color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = metrics.descSize,
                        letterSpacing = 0.sp
                    ),
                    color = textFaint(),
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = metrics.labelSize,
                    fontFeatureSettings = "tnum"
                ),
                color = textFaint()
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = textFaint().copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ----------------------------------------------------------------------------
// iOS 开关：51×31，knob 27dp 白圆 + 阴影，弹簧驱动（≈ response 0.28），
// 轨道色 200ms 交叉淡入；animateDpAsState 天然可中断，连拨从中途反向
// ----------------------------------------------------------------------------
@Composable
fun AppleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) sysGreen() else switchTrackColor(),
        animationSpec = tween(200),
        label = "appleSwitchTrack"
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 500f
        ),
        label = "appleSwitchKnob"
    )
    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(27.dp)
                .shadow(
                    elevation = 2.dp,
                    shape = CircleShape,
                    spotColor = Color.Black.copy(alpha = 0.22f),
                    ambientColor = Color.Black.copy(alpha = 0.22f)
                )
                .background(Color.White, CircleShape)
        )
    }
}

// ----------------------------------------------------------------------------
// 开关行：标签/描述 + iOS 开关；dimmed = 行级依赖淡出（预览 .srow.dimmed）
// ----------------------------------------------------------------------------
@Composable
fun AppleSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    dimmed: Boolean = false
) {
    val rowAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.35f else 1f,
        animationSpec = tween(260),
        label = "switchRowDim"
    )
    val metrics = LocalSettingsMetrics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = metrics.rowMinHeight)
            .graphicsLayer { alpha = rowAlpha }
            .padding(horizontal = metrics.rowHPad, vertical = metrics.rowVPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(metrics.rowGap)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = metrics.labelSize,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.24).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = metrics.descSize,
                        letterSpacing = 0.sp
                    ),
                    color = textFaint(),
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        AppleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = !dimmed
        )
    }
}

// ----------------------------------------------------------------------------
// 步进器：−/+ 圆钮 29dp（seg 轨道底 + 主色字形，按压缩放 0.86）+ 值文本
// ----------------------------------------------------------------------------
@Composable
fun AppleStepper(
    value: Int,
    range: IntRange,
    valueText: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppleStepButton(glyph = "−", enabled = enabled && value > range.first) {
            onValueChange((value - 1).coerceIn(range))
        }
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
        AppleStepButton(glyph = "+", enabled = enabled && value < range.last) {
            onValueChange((value + 1).coerceIn(range))
        }
    }
}

@Composable
private fun AppleStepButton(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.86f, enabled, tween(100))
    Box(
        modifier = Modifier
            .size(29.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .clip(CircleShape)
            .background(segTrackColor())
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// 步进器行：标签/描述 + 步进器
@Composable
fun AppleStepperRow(
    label: String,
    value: Int,
    range: IntRange,
    valueText: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    dimmed: Boolean = false
) {
    val rowAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.35f else 1f,
        animationSpec = tween(260),
        label = "stepperRowDim"
    )
    val metrics = LocalSettingsMetrics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = metrics.rowMinHeight)
            .graphicsLayer { alpha = rowAlpha }
            .padding(horizontal = metrics.rowHPad, vertical = metrics.rowVPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(metrics.rowGap)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = metrics.labelSize,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.24).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = metrics.descSize,
                        letterSpacing = 0.sp
                    ),
                    color = textFaint(),
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        AppleStepper(
            value = value,
            range = range,
            valueText = valueText,
            onValueChange = onValueChange,
            enabled = !dimmed
        )
    }
}

// 分段控件（AppleSegmented / AppleSegmentedBlock / IosTwoChoiceSegmented）
// 统一收敛到 ui/components/IosSegmented.kt，签名不变、视觉由参数表达

// ----------------------------------------------------------------------------
// 单选行：标签 + 选中蓝勾（预览 .srow[data-check]）
// ----------------------------------------------------------------------------
@Composable
fun AppleCheckRow(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val metrics = LocalSettingsMetrics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = metrics.rowMinHeight)
            .rowPressHighlight(pressed)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = metrics.rowHPad, vertical = metrics.rowVPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(metrics.rowGap)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = metrics.labelSize,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.24).sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (checked) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = sysBlue(),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 静态值行：标签 + 右侧值（预览 .srow static；可挂点击用于隐藏入口）
// ----------------------------------------------------------------------------
@Composable
fun AppleStaticRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val metrics = LocalSettingsMetrics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = metrics.rowMinHeight)
            .then(
                if (onClick != null) {
                    Modifier
                        .rowPressHighlight(pressed)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = metrics.rowHPad, vertical = metrics.rowVPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(metrics.rowGap)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = metrics.labelSize,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.24).sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = metrics.labelSize,
                fontFeatureSettings = "tnum"
            ),
            color = textFaint()
        )
    }
}

// ----------------------------------------------------------------------------
// 分组脚注：小图标 + 弱文本（预览 .gfoot）
// ----------------------------------------------------------------------------
@Composable
fun AppleGroupFootnote(
    icon: ImageVector,
    iconTint: Color,
    text: String,
    modifier: Modifier = Modifier
) {
    val metrics = LocalSettingsMetrics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = metrics.footnoteSize,
                lineHeight = 19.sp
            ),
            color = textFaint()
        )
    }
}

// ----------------------------------------------------------------------------
// 悬浮导航层（预览 .nav）：共享顶栏 FrostedTopBar 的设置页封装——
// 不透明纯色材质随滚动渐显 + 底缘渐隐 + 返回圆钮 + 渐显居中标题。
// scrollY 为滚动体像素偏移；材质/标题渐显曲线由 FrostedTopBar 内置。
// ----------------------------------------------------------------------------
@Composable
fun AppleSettingsNav(
    scrollY: Int,
    topInset: Dp,
    title: String,
    modifier: Modifier = Modifier,
    rubberBand: IosRubberBandState? = null,
    onBack: (() -> Unit)? = null
) {
    FrostedTopBar(
        scrollPx = { scrollY.toFloat() },
        topInset = topInset,
        modifier = modifier,
        rubberBand = rubberBand,
        // 设置页底缘渐隐沿用深色黑雾 / 浅色黑纱（预览 .nav-material::after）
        fadeColor = if (isDarkTheme()) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.07f),
        leading = {
            if (onBack != null) {
                AppleNavBackButton(onBack = onBack)
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    )
}

// 返回圆钮：36dp 圆形，主色 chevron，按压缩放 0.88 + tint-soft 底
@Composable
private fun AppleNavBackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val scale = rememberPressScale(interaction, 0.88f, true, tween(100))
    val bgAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.10f else 0f,
        animationSpec = tween(if (pressed) 0 else 150),
        label = "navBackBg"
    )
    Box(
        modifier = modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            // 导航动作色 = iOS systemBlue（色彩体系中的 secondary）
            .background(MaterialTheme.colorScheme.secondary.copy(alpha = bgAlpha))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onBack
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
            contentDescription = stringResource(R.string.set_back),
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ----------------------------------------------------------------------------
// 子页脚手架：滚动体（24sp 页题 + 内容）+ 悬浮导航层（返回 + 滚动渐显标题）。
// 横向 safeDrawing 在滚动体外消费；顶/底 inset 挂进滚动体 padding（edge-to-edge）。
// ----------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleSubPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        ApplePageBody(
            title = title,
            // 双栏详情栏不显示返回箭头：返回语义交给列表栏与系统返回（保留单栏现状）
            onBack = if (LocalSettingsListDetailPane.current) null else onBack,
            topInset = paddingValues.calculateTopPadding(),
            bottomInset = paddingValues.calculateBottomPadding(),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun ApplePageBody(
    title: String,
    onBack: (() -> Unit)?,
    topInset: Dp,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    // 悬浮顶栏渐显驱动 + iOS 橡皮筋过滚（共享组件）
    val rubberBand = rememberIosRubberBand(scrollState)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
    ) {
        // 子页不重排（§16）：沿用应用现状 640dp 限宽居中单列，横屏/平板只压缩或放大度量。
        // 度量档位：单栏按整窗 WSC 取档（与根页/抽屉同源同档）；list/detail 双栏时
        // 本页只是详情面板，按面板自身宽高取档（否则平板度量会塞进 ~400dp 窄栏）
        val subWindowClass =
            calculateWindowSizeClass(LocalContext.current as android.app.Activity)
        val listDetailPane = LocalSettingsListDetailPane.current
        val metrics = remember(subWindowClass, listDetailPane, maxWidth, maxHeight) {
            if (listDetailPane) {
                SettingsMetrics.forPaneSize(DpSize(maxWidth, maxHeight))
            } else {
                SettingsMetrics.forWindowSizeClass(subWindowClass)
            }
        }
        CompositionLocalProvider(LocalSettingsMetrics provides metrics) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = metrics.subMaxWidth)
                    // 撑满视口：内容下方的空白区也属于滚动体，任意位置拖拽都有橡皮筋
                    .fillMaxSize()
                    .iosRubberBandSource(rubberBand)
                    .verticalScroll(scrollState)
                    .padding(
                        start = 20.dp,
                        // 静止时页题避开状态栏 + 46dp 导航带（预览 .content padding-top 100）
                        top = metrics.subTopPadding(topInset),
                        end = 20.dp,
                        bottom = metrics.subBottomPadding(bottomInset)
                    )
            ) {
                // 页题（预览 .view-title 24px/700）：随滚动收缩淡出，收进磨砂顶栏
                // （§7 空间一致，与历史页大标题同款视差公式）
                Column(
                    modifier = Modifier
                        .padding(start = 4.dp, bottom = metrics.viewTitleBottomPad)
                        // 底部过滚跟手与收缩公式统一在共享修饰符内
                        .iosLargeTitleCollapse(scrollState, rubberBand)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = metrics.viewTitleSize,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.43).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                content()
            }
        }
        AppleSettingsNav(
            scrollY = scrollState.value,
            topInset = topInset,
            title = title,
            rubberBand = rubberBand,
            onBack = onBack
        )
    }
}
