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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.Icon
import com.example.periodvibe.ui.components.FrostedTopBar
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
import com.example.periodvibe.ui.components.LocalPageHazeState
import com.example.periodvibe.ui.components.GlassButton
import com.example.periodvibe.ui.components.GlassButtonTone
import com.example.periodvibe.ui.components.GlassButtonVariant
import com.example.periodvibe.ui.components.LocalGlassButtonContentColor
import com.example.periodvibe.ui.components.GlassIconButton
import com.example.periodvibe.ui.components.NavGlassActionIconSize
import com.example.periodvibe.ui.components.NavGlassActionSize
import androidx.compose.foundation.layout.PaddingValues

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
                // 内容层内缩（大圆角卡的光学边，见 CardContentInset）：首末行不压在角的圆弧上
                Column(modifier = Modifier.padding(vertical = metrics.groupContentVPad)) { content() }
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
// iOS 开关（按 Figma 组件库「iOS 26 Toggle (Liquid Glass)」逐档实测重制）：
//
// 静止（Selected=假/真, State=Default）：轨道 68×30、旋钮 38×25、内缩 2.5，
// 关位 2.5 / 开位 27.5 —— 折算到本工程沿用的 25dp 轨高即 **轨道 56×25、旋钮 32×21、
// 内缩 2、关位 2 / 开位 22**（比例逐项对齐：轨宽高比 2.27、旋钮高占轨高 0.83、
// 旋钮宽占轨宽 0.56）。旋钮本体是**不透明白**（文件里是 white→white 渐变填充）
// 加一道 0.5px 偏移 / 1px 模糊 / 3% 黑的发丝投影；轨道纯色。
//
// 动态（Selected=真, State=Pressed + 松手帧）：旋钮**原地胀成放大镜玻璃片**——
// 等比 1.56×（38×25 → 60×40，折算 32×21 → 50×33，比轨高还高、上下溢出轨道），
// 填 10% 白→#00FF66 的玻璃 + 白色内辉 + 12%→8% 的暗收边；轨道保持原色，
// 但在旋钮离开的那一侧多一道白色收边高光。松手后玻璃片**边收边滑**向目标侧，
// 落位凝实回不透明白 —— 途中"宽而透"的一帧就是那张动态参考图。
//
// 取色：开态绿仍用本工程既有的 iOS 令牌 sysGreen(#34C759)（与静态参考图实测的
// (52,199,89) 完全一致；文件那支自定义绿 #00CA48 不入令牌体系），关态轨道 = track 灰。
// ----------------------------------------------------------------------------
private val SwitchTrackWidth = 56.dp
private val SwitchTrackHeight = 25.dp
private val SwitchKnobWidth = 32.dp
private val SwitchKnobHeight = 21.dp
private val SwitchKnobInset = 2.dp

/** 触控热区高：视觉轨道只有 25dp，点击区补到 44dp（= 行最小高，不撑高行） */
private val SwitchTouchHeight = 44.dp

/** 按下胀成玻璃片的等比放大（文件 38×25 → 60×40 = 1.56×） */
private const val SWITCH_LENS_SCALE = 1.56f

/** 玻璃片填充不透明度：静止 1（不透明白），满胀 0.42（轨道色透上来读作浅绿玻璃） */
private const val SWITCH_LENS_ALPHA = 0.42f

/** 开关形状（全圆胶囊；轨道与旋钮共用一份，避免逐帧构造 Shape） */
private val SwitchShape = RoundedCornerShape(50)

/** 拨动弹簧：damping 1.0 / stiffness 500（≈ 预览 makeSpring(response 0.28)） */
private val SwitchSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 500f
)

/** 胀起弹簧：damping 0.72（到位带一点回弹，"液体"读感）/ stiffness 700 ≈ response 0.3 */
private val SwitchLensSpring = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 700f
)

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
    // 按下胀起（玻璃片）：独立进度，松手后 rememberPressState 还会保持 120ms，
    // 正好覆盖 Release → onClick 的间隙——玻璃片收束与旋钮换边同拍，不会先凝实再滑动
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val lensProgress = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        lensProgress.animateTo(
            targetValue = if (pressed) 1f else 0f,
            animationSpec = SwitchLensSpring,
            initialVelocity = lensProgress.velocity
        )
    }
    val lens = lensProgress.value

    // 单一进度驱动（0 = 关 / 1 = 开）：位置与形变同源；换向时新动画继承当前速度
    val progress = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked) {
        progress.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = SwitchSpring,
            initialVelocity = progress.velocity
        )
    }
    val p = progress.value
    // 玻璃片参数（参考稿 Pressed 变体原参数：磨砂柔化——填充乳白、内辉柔、收边一道暗线）。
    // 此前跟随「设置 → 外观 · 玻璃效果」在 regular / clear 间切换，该设置项已取消
    // （全站单一玻璃基材，见 ui/components/GlassAppearance.kt），这里固定用 regular 档参数
    val lensFillAlpha = SWITCH_LENS_ALPHA
    val lensGlowAlpha = 0.35f
    val lensRimBrush = Brush.linearGradient(
        listOf(
            Color.Black.copy(alpha = 0.12f * lens),
            Color.Black.copy(alpha = 0.08f * lens)
        )
    )
    // 玻璃片：等比胀大（围绕旋钮中心，故左缘回退半个增量）+ 填充转半透明
    val swell = SWITCH_LENS_SCALE - 1f
    val knobWidth = SwitchKnobWidth * (1f + swell * lens)
    val knobHeight = SwitchKnobHeight * (1f + swell * lens)
    val knobAlpha = 1f - (1f - lensFillAlpha) * lens
    val restLeft = lerp(SwitchKnobInset, SwitchTrackWidth - SwitchKnobInset - SwitchKnobWidth, p)
    val knobLeft = restLeft - (knobWidth - SwitchKnobWidth) / 2
    Box(
        modifier = modifier
            .size(width = SwitchTrackWidth, height = SwitchTouchHeight)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        // 轨道与旋钮是**并列的两层**，不是父子：轨道盒只有 25dp 高，若把旋钮放进去，
        // 父约束会把胀起的玻璃片（33dp）夹回 25dp——层高由外层触控盒（44dp）给
        Box(
            modifier = Modifier
                .size(width = SwitchTrackWidth, height = SwitchTrackHeight)
                .background(trackColor, SwitchShape)
                .drawWithContent {
                    drawContent()
                    // 按下时旋钮离开的那一侧闪过一道白色收边（参考稿 Pressed 变体：
                    // 白→透明的 2.5px 描边），随胀起淡入淡出
                    if (lens > 0.01f) {
                        val w = size.width
                        drawRoundRect(
                            brush = if (checked) {
                                Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.5f * lens), Color.Transparent), startX = 0f, endX = w * 0.4f)
                            } else {
                                Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.5f * lens)), startX = w * 0.6f, endX = w)
                            },
                            style = Stroke(width = 1.dp.toPx()),
                            cornerRadius = CornerRadius(size.height / 2f),
                            topLeft = Offset(0.5f, 0.5f),
                            size = Size(w - 1f, size.height - 1f)
                        )
                    }
                }
        )
        Box(
            modifier = Modifier
                // align(CenterStart) 定死"左缘贴盒左、纵向居中"的基准，offset 才是从
                // 轨道左缘起算的位移；外层触控盒是 Center，不给基准的话旋钮会先居中
                // 再被 offset 推一次（开态会歪出去半个旋钮）
                .align(Alignment.CenterStart)
                .offset(x = knobLeft)
                .size(width = knobWidth, height = knobHeight)
                // 参考稿的旋钮投影是发丝的（0.5px 偏移 / 1px 模糊 / 3% 黑），
                // 这里留一档极轻的投影，白底上仍能读出层次又不显脏
                .shadow(
                    elevation = 1.dp,
                    shape = SwitchShape,
                    spotColor = Color.Black.copy(alpha = 0.14f),
                    ambientColor = Color.Black.copy(alpha = 0.14f)
                )
                .background(Color.White.copy(alpha = knobAlpha), SwitchShape)
                .drawWithContent {
                    drawContent()
                    // 玻璃片的白色内辉与收边（参考稿的 inset 0 1px 0 白 + 12%→8% 描边；
                    // 通透档内辉更亮、收边换白亮线——见上面的档位参数）
                    if (lens > 0.01f) {
                        val topStop = size.height * 0.55f
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = lensGlowAlpha * lens),
                                1f to Color.Transparent,
                                startY = 0f,
                                endY = topStop
                            ),
                            size = Size(size.width, topStop)
                        )
                        drawRoundRect(
                            brush = lensRimBrush,
                            style = Stroke(width = 1.dp.toPx()),
                            cornerRadius = CornerRadius(size.height / 2f),
                            topLeft = Offset(0.5f, 0.5f),
                            size = Size(size.width - 1f, size.height - 1f)
                        )
                    }
                }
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
    // 步进器圆钮 = 通用玻璃按钮的 Plain 主色档（29dp 圆片，字用主色）
    // 29dp 的圆片按弹性档给足 1/4 的比例上限（见 ElasticMaxGrowth）——小圆钮胀得明显
    GlassButton(
        onClick = onClick,
        variant = GlassButtonVariant.Plain,
        tone = GlassButtonTone.Accent,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        height = 29.dp,
        width = 29.dp,
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = LocalGlassButtonContentColor.current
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
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = metrics.subMaxWidth)
                    // 撑满视口：内容下方的空白区也属于滚动体，任意位置拖拽都有橡皮筋
                    .fillMaxSize()
                    // 玻璃返回钮采样源：源节点自带实心底色，保证静止（内容未滚到）时采样层不透明
                    .hazeSource(hazeState)
                    .background(MaterialTheme.colorScheme.surface)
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
            hazeState = hazeState,
            rubberBand = rubberBand,
            onBack = onBack
        )
    }
}
