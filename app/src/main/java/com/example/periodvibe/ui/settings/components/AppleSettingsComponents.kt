package com.example.periodvibe.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.periodvibe.ui.glass.rememberPressState
import com.example.periodvibe.ui.glass.AppleSegmented
import com.example.periodvibe.ui.glass.AppleSegmentedBlock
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.Icon
import com.example.periodvibe.ui.glass.FrostedTopBar
import com.example.periodvibe.ui.components.IosRubberBandState
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.theme.extendedColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.example.periodvibe.ui.glass.LocalPageHazeState
import com.example.periodvibe.ui.glass.GlassButton
import com.example.periodvibe.ui.glass.GlassButtonTone
import com.example.periodvibe.ui.glass.GlassButtonVariant
import com.example.periodvibe.ui.glass.LocalGlassButtonContentColor
import com.example.periodvibe.ui.glass.GlassIconButton
import com.example.periodvibe.ui.glass.NavGlassActionIconSize
import com.example.periodvibe.ui.glass.NavGlassActionSize
import androidx.compose.foundation.layout.PaddingValues
import com.example.periodvibe.ui.glass.ElasticMaxGrowth
import com.example.periodvibe.ui.glass.IosTwoChoiceSegmented
import com.example.periodvibe.ui.glass.IosSegmented
import com.example.periodvibe.ui.glass.GlassSwitch
import com.example.periodvibe.ui.glass.GlassStepper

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
                // 内容层**不再做纵向内缩**：按压高亮是按"整行 = 一整格"画的，
                // 组再往里缩 8dp 会让首/末行的高亮离卡沿留一条白边（实测 8dp），
                // 看起来"灰没充满"。呼吸感交给行自己的 rowVPad（10dp），
                // 首末行的圆角由 Surface 的形状裁剪顺手完成。
                Column(modifier = Modifier) { content() }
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
// 行按压高亮：pointer-down 帧出现（tween 0）、松手 220ms 淡出。
// 与预览 .pressing 一致：列表行按压只做底色高亮，不做缩放/位移（行不位移下沉）。
// ----------------------------------------------------------------------------
@Composable
private fun Modifier.rowPressHighlight(pressed: Boolean): Modifier {
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.12f else 0f,
        animationSpec = tween(if (pressed) 0 else 220),
        label = "rowPressAlpha"
    )
    return this.background(MaterialTheme.colorScheme.onSurface.copy(alpha = pressAlpha))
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
        GlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = !dimmed,
            trackColorOn = sysGreen(),
            trackColorOff = switchTrackColor()
        )
    }
}

/**
 * 行内分段：左标签 + 右侧一枚紧凑分段控件；副标题另起一行、占满整行宽。
 *
 * 与 [AppleSwitchRow] 同一套行度量（行高/左右内边距/字级）。分段控件定宽而不是 fillMaxWidth：
 * 它挂在行的尾部，占满会把标签挤成两行（"玻璃效果"这类 4 字标签要留出整行宽度）。
 * 副标题不塞进标签列——那样只剩半行宽，一句说明会被折成三行，行高撑得比其它行高一倍。
 */
@Composable
fun AppleSegmentedRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    segmentWidth: Dp = 132.dp
) {
    val metrics = LocalSettingsMetrics.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = metrics.rowMinHeight)
            .padding(horizontal = metrics.rowHPad, vertical = metrics.rowVPad)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
            AppleSegmented(
                options = options,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                modifier = Modifier.width(segmentWidth)
            )
        }
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = metrics.descSize,
                    letterSpacing = 0.sp
                ),
                color = textFaint(),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

// ----------------------------------------------------------------------------
// 步进器：−/+ 圆钮 29dp（seg 轨道底 + 主色字形，按压缩放 0.86）+ 值文本
// ----------------------------------------------------------------------------
// 步进器：视觉与交互都在组件库（ui/glass/GlassStepper.kt），这里只留签名兼容
@Composable
fun AppleStepper(
    value: Int,
    range: IntRange,
    valueText: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    GlassStepper(
        value = value,
        range = range,
        valueText = valueText,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled
    )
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
// 进度模糊材质随滚动渐显（无底缘渐隐线）+ 玻璃返回圆钮 + 渐显居中标题。
// scrollY 为滚动体像素偏移；材质/标题渐显曲线由 FrostedTopBar 内置。
// ----------------------------------------------------------------------------
@Composable
fun AppleSettingsNav(
    scrollY: Int,
    topInset: Dp,
    title: String,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    rubberBand: IosRubberBandState? = null,
    onBack: (() -> Unit)? = null
) {
    FrostedTopBar(
        scrollPx = { scrollY.toFloat() },
        topInset = topInset,
        hazeState = hazeState,
        modifier = modifier,
        rubberBand = rubberBand,
        leading = {
            if (onBack != null) {
                AppleNavBackButton(hazeState = hazeState, onBack = onBack)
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

// 返回圆钮：玻璃材质（haze glass 共享组件），采样本页滚动体（hazeSource）
@Composable
private fun AppleNavBackButton(
    hazeState: HazeState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 圆形玻璃返回钮（通用 GlassButton 的 Plain 中性档）；本脚手架独立于 FrostedTopBar，
    // 采样源显式下发（组件只读 LocalPageHazeState）
    CompositionLocalProvider(LocalPageHazeState provides hazeState) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.set_back),
            variant = GlassButtonVariant.Plain,
            tone = GlassButtonTone.Neutral,
            onClick = onBack,
            modifier = modifier,
            diameter = NavGlassActionSize,
            iconSize = NavGlassActionIconSize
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
        snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) },
        // 悬浮底栏占位并进内容 inset：滚动体 padding 与 Snackbar 自动让位，
        // 内容从玻璃下滚过、滚到末尾不被胶囊永久遮挡
        contentWindowInsets = bottomBarContentWindowInsets()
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
    // 玻璃返回钮的采样源：本页滚动体（见 Column 的 hazeSource）
    val hazeState = rememberHazeState()
    BoxWithConstraints(
        // **横向挖孔不在这里消费**：这个 Box 里同时装着顶栏材质（AppleSettingsNav 的模糊带）。
        // 在外层消费会把顶栏一起推内缩，屏幕侧边留下一道没糊的缝——实测横屏可见。
        // 挖孔让位下放到内容列（见下方 Column），顶栏的模糊照旧通栏，
        // 顶栏里的按钮/标题由 FrostedTopBar 自己的 inset 让开。
        modifier = modifier.fillMaxSize()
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
        // LocalPageHazeState：本页采样源借 CompositionLocal 下发给内容槽——
        // 子页内打开的抽屉（如验证 PIN）是独立窗口，据此拿到同一源画玻璃面板
        CompositionLocalProvider(
            LocalSettingsMetrics provides metrics,
            LocalPageHazeState provides hazeState
        ) {
            // 采样源 + 实心底色铺**整窗**（不是只盖 640dp 内容列）：
            // 横屏/平板上内容列居中、两侧留白，而顶栏玻璃钮贴在屏边（返回钮离左边 12dp），
            // 源不覆盖留白 → 玻璃钮采不到任何背景（通透档的色散会把"空采样"拆成纯绿，
            // 见 LiquidGlassShader 的色散段）。留白本来就画不东西，让它进源只是把
            // 页面底色一并交给玻璃采样，版式不变。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = metrics.subMaxWidth)
                        // 撑满视口：内容下方的空白区也属于滚动体，任意位置拖拽都有橡皮筋
                        .fillMaxSize()
                        .iosRubberBandSource(rubberBand)
                        .verticalScroll(scrollState)
                        // 内容让开横向挖孔（顶栏材质不受影响）
                        .horizontalCutoutInsets()
                        .padding(
                            start = 20.dp,
                            // 静止时页题避开状态栏 + 46dp 导航带（预览 .content padding-top 100）
                            top = metrics.subTopPadding(topInset),
                            end = 20.dp,
                            bottom = metrics.subBottomPadding(bottomInset)
                        )
                ) {
                    // 页题（预览 .view-title 24px/700）：随滚动渐隐（不缩放），收进磨砂顶栏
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
        }
        AppleSettingsNav(
            scrollY = scrollState.value,
            topInset = topInset,
            title = title,
            hazeState = hazeState,
            rubberBand = rubberBand,
            onBack = onBack
        )
    }
}
