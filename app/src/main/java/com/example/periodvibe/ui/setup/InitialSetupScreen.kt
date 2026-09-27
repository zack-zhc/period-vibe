package com.example.periodvibe.ui.setup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.components.rememberPressState
import com.example.periodvibe.ui.setup.components.DetentSlider
import com.example.periodvibe.ui.setup.components.PredictionHeroCard
import com.example.periodvibe.ui.setup.components.SetupDateSheet
import com.example.periodvibe.ui.setup.components.formatSetupDate
import com.example.periodvibe.ui.setup.components.rememberPopScale
import com.example.periodvibe.ui.theme.HomeHeroShape
import com.example.periodvibe.ui.theme.HomeListShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ============================================================================
// 初始设置（design-preview/setup-apple-preview.html 同源重设计）
//
// 表单改为「直接操纵」：detent 滑杆 1:1 跟手 + 刻度触觉脉冲 + 松手速度投射
// 弹簧归位；顶部预测环在拖拽过程中每帧重组更新——反馈发生在交互中而非
// 交互后（apple-design §1）。日期用可拖拽底部 sheet（1:1 + 橡皮筋 + 投射
// 关闭判据）。滑杆未触碰前只展示建议默认值、不写 VM，保留「不设置则按历史
// 记录自动计算」语义。入场交错弹簧浮现；滚动过界橡皮筋复用全站组件。
// ============================================================================

private const val DEFAULT_CYCLE = 28
private const val DEFAULT_PERIOD = 5

@Composable
fun InitialSetupScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InitialSetupViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.resetState() }
    val setupData by viewModel.setupData.collectAsStateWithLifecycle()
    val onCompleteEvent by viewModel.onComplete.collectAsStateWithLifecycle()
    LaunchedEffect(onCompleteEvent) {
        if (onCompleteEvent) onComplete()
    }

    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var showSheet by remember { mutableStateOf(false) }

    // 滑杆显示值：触碰才写 VM（autoCalculateCycle 语义不变）
    var cycleDisplay by remember { mutableIntStateOf(setupData.cycleLength ?: DEFAULT_CYCLE) }
    var periodDisplay by remember { mutableIntStateOf(setupData.periodLength ?: DEFAULT_PERIOD) }
    val (cyclePopScale, popCycle) = rememberPopScale()
    val (periodPopScale, popPeriod) = rememberPopScale()
    val (datePopScale, popDate) = rememberPopScale()

    val scrollState = rememberScrollState()
    val band = rememberIosRubberBand(scrollState)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.surface)
    ) {
        SetupGlow()

        Column(modifier = Modifier.fillMaxSize()) {
            val insets = WindowInsets.safeDrawing.asPaddingValues()
            val hInsets = WindowInsets.safeDrawing
                .only(WindowInsetsSides.Horizontal)
                .asPaddingValues()
            val layoutDirection = LocalLayoutDirection.current
            val hStart = hInsets.calculateStartPadding(layoutDirection)
            val hEnd = hInsets.calculateEndPadding(layoutDirection)

            // 顶栏：跳过（右）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = insets.calculateTopPadding())
                    .padding(start = hStart + 14.dp, end = hEnd + 14.dp)
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = stringResource(R.string.setup_skip),
                    color = cs.secondary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.skip() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                // 滚动内容：大标题 → 预测环 → 日期组 → 滑杆组 → 弱提示
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .iosRubberBandSource(band)
                        .verticalScroll(scrollState)
                        .padding(start = hStart + 20.dp, end = hEnd + 20.dp)
                        .padding(bottom = 170.dp)
                ) {
                    EnterReveal(index = 0) {
                        Column(modifier = Modifier.padding(top = 8.dp, start = 4.dp)) {
                            Text(
                                text = stringResource(R.string.setup_title),
                                fontSize = 31.sp,
                                lineHeight = 35.sp,
                                letterSpacing = (-0.022).em,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.setup_subtitle),
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    EnterReveal(index = 1) {
                        PredictionHeroCard(
                            lastPeriodStart = setupData.lastPeriodStartDate,
                            cycleDays = cycleDisplay,
                            periodDays = periodDisplay,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(HomeHeroShape)
                                .background(cs.surfaceContainerLow)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    EnterReveal(index = 2) {
                        DateGroupCard(
                            selectedText = setupData.lastPeriodStartDate?.let {
                                formatSetupDate(it, LocalConfiguration.current.locales[0])
                            },
                            valueScale = datePopScale,
                            onClick = { showSheet = true }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    EnterReveal(index = 3) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(HomeListShape)
                                .background(cs.surfaceContainerLow)
                        ) {
                            SliderCell(
                                label = stringResource(R.string.setup_cycle_length_label),
                                display = cycleDisplay,
                                popScale = cyclePopScale,
                                range = 21..35,
                                onValueChange = { v ->
                                    cycleDisplay = v
                                    viewModel.updateCycleLength(v)
                                    popCycle(2.4f)
                                },
                                onDetent = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            )
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(cs.onSurface.copy(alpha = 0.12f))
                            )
                            SliderCell(
                                label = stringResource(R.string.setup_period_length_label),
                                display = periodDisplay,
                                popScale = periodPopScale,
                                range = 3..7,
                                onValueChange = { v ->
                                    periodDisplay = v
                                    viewModel.updatePeriodLength(v)
                                    popPeriod(2.4f)
                                },
                                onDetent = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    EnterReveal(index = 4) {
                        Text(
                            text = stringResource(R.string.setup_optional_hint),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = cs.onSurface.copy(alpha = 0.40f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }

                // 底部：滚动边缘渐隐 + 浮动 CTA（内容从渐隐下穿过，不用硬分割线）
                Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, cs.surface))
                            )
                    )
                    Column(
                        modifier = Modifier.padding(
                            start = hStart + 26.dp,
                            end = hEnd + 26.dp,
                            bottom = insets.calculateBottomPadding() + 22.dp
                        )
                    ) {
                        SetupCta(onClick = viewModel::onComplete)
                    }
                }
            }
        }

        SetupDateSheet(
            visible = showSheet,
            selected = setupData.lastPeriodStartDate,
            onSelect = { date ->
                viewModel.updateLastPeriodStartDate(date)
                popDate(3.6f)
                scope.launch {
                    delay(160)   // 选中短驻留，让选择被看见再收起
                    showSheet = false
                }
            },
            onClear = { viewModel.clearLastPeriodStartDate() },
            onDismiss = { showSheet = false }
        )
    }
}

/* ---------------- 日期分组卡：瓷贴图标 + 值 + 披露箭头 ---------------- */
@Composable
private fun DateGroupCard(
    selectedText: String?,
    valueScale: Float,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interactionSource)
    val rowScale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 700f),
        label = "dateRowPress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HomeListShape)
            .background(cs.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = rowScale
                    scaleY = rowScale
                }
                .background(if (pressed) cs.surfaceContainerHigh else Color.Transparent)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(listOf(cs.inversePrimary, cs.primary))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.setup_last_period_label),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurface.copy(alpha = 0.62f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = selectedText ?: stringResource(R.string.setup_date_placeholder),
                    fontSize = 17.sp,
                    fontWeight = if (selectedText != null) FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = (-0.01).em,
                    color = if (selectedText != null) cs.onSurface else cs.onSurface.copy(alpha = 0.40f),
                    modifier = Modifier.graphicsLayer {
                        scaleX = valueScale
                        scaleY = valueScale
                    }
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = cs.onSurface.copy(alpha = 0.40f),
                modifier = Modifier.size(16.dp)
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = 64.dp)
                .height(1.dp)
                .background(cs.onSurface.copy(alpha = 0.12f))
        )
        Text(
            text = stringResource(R.string.setup_no_date_hint),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = cs.onSurface.copy(alpha = 0.40f),
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 14.dp)
        )
    }
}

/* ---------------- 滑杆单元：标签 + 弹跳数值 + detent 滑杆 ---------------- */
@Composable
private fun SliderCell(
    label: String,
    display: Int,
    popScale: Float,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    onDetent: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface.copy(alpha = 0.62f),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = display.toString(),
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.015).em,
                color = cs.onSurface,
                modifier = Modifier.graphicsLayer {
                    scaleX = popScale
                    scaleY = popScale
                }
            )
            Text(
                text = stringResource(R.string.setup_unit_days),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = cs.onSurface.copy(alpha = 0.62f),
                modifier = Modifier.padding(start = 2.dp, bottom = 1.dp)
            )
        }
        DetentSlider(
            value = display,
            valueRange = range,
            onValueChange = onValueChange,
            onDetent = onDetent
        )
    }
}

/* ---------------- 浮动 CTA：按压即时缩放 + 品牌色投影 ---------------- */
@Composable
private fun SetupCta(onClick: () -> Unit) {
    val pink = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 700f),
        label = "ctaPress"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = pink.copy(alpha = 0.35f),
                spotColor = pink.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(pink)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.setup_done),
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.01).em
        )
    }
}

/* ---------------- 入场：交错弹簧浮现（与预览稿 enter 同源） ---------------- */
@Composable
private fun EnterReveal(index: Int, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 85L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 170f),
            initialVelocity = 0.4f
        )
    }
    val p = progress.value.coerceIn(0f, 1f)
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = p
            translationY = with(density) { ((1f - progress.value.coerceIn(0f, 1.15f)) * 22).dp.toPx() }
        }
    ) { content() }
}

/* ---------------- 氛围光斑（与引导页首屏同色） ---------------- */
@Composable
private fun SetupGlow() {
    val cs = MaterialTheme.colorScheme
    val dark = cs.surface.luminance() < 0.5f
    val a = cs.primary.copy(alpha = if (dark) 0.26f else 0.16f)
    val b = cs.inversePrimary.copy(alpha = if (dark) 0.14f else 0.24f)
    val density = LocalDensity.current
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(460.dp)
                .offset(x = 130.dp, y = (-120).dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(a, a.copy(alpha = 0f)),
                        radius = with(density) { 230.dp.toPx() }
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(480.dp)
                .offset(x = (-150).dp, y = 140.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(b, b.copy(alpha = 0f)),
                        radius = with(density) { 240.dp.toPx() }
                    ),
                    shape = CircleShape
                )
        )
    }
}
