package com.example.periodvibe.ui.setup.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.IosFormSheet
import com.example.periodvibe.ui.components.GlassButtonSize
import com.example.periodvibe.ui.components.GlassButtonTone
import com.example.periodvibe.ui.components.GlassButtonVariant
import com.example.periodvibe.ui.components.GlassIconButton
import com.example.periodvibe.ui.components.GlassTextButton
import com.example.periodvibe.ui.components.NavGlassActionIconSize
import com.example.periodvibe.ui.components.NavGlassActionSize
import com.example.periodvibe.ui.components.panelGlass
import com.example.periodvibe.ui.components.rememberIosFormSheetState
import com.example.periodvibe.ui.components.rememberPressState
import com.example.periodvibe.ui.setup.SetupMetrics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

import com.example.periodvibe.utils.AppDateFormats
import com.example.periodvibe.ui.components.rememberPressScale

// ============================================================================
// 日期选择 sheet（design-preview/setup-adaptive-preview.html 三机位同源）：
// - 竖屏：全宽底部抽屉，展开/收起弹簧阻尼比 0.85；把手与空白区下拉 1:1 跟手、
//   顶部橡皮筋（§9）；松手按速度符号 + 动量投射双判据决定关闭或弹回（§6）
// - 横屏（宽屏）：同款抽屉限宽 600 居中，日历网格限宽压扁一屏放尽
// - 平板：升级为 iPad 式居中 form sheet（IosFormSheet：遮罩渐暗 + 四角圆角 +
//   缩放上浮 materialize，拖拽条仍可抓取中断 §3）
// 选中日期后短驻留 160ms 让选择被看见再收起（关闭时机统一收敛在本组件内）。
// ============================================================================

private const val SHEET_SPRING_STIFFNESS = 300f

/** 抽屉顶圆角（面板表面与内缘收边共用） */
private val SetupSheetCornerRadius = 26.dp

/** 选中短驻留：让选择被看见再收起（与应用首页记录抽屉同节奏） */
private const val SELECT_DWELL_MS = 160L

@Composable
fun SetupDateSheet(
    visible: Boolean,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    metrics: SetupMetrics = SetupMetrics.Default
) {
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    var viewMonth by remember { mutableStateOf(YearMonth.from(selected ?: today)) }
    LaunchedEffect(visible) {
        if (visible) viewMonth = YearMonth.from(selected ?: today)
    }

    // 选中 → 短驻留 → 按机位形态收起；调用方只负责写数据与弹跳反馈
    fun selectAndClose(date: LocalDate, close: () -> Unit) {
        onSelect(date)
        scope.launch {
            delay(SELECT_DWELL_MS)
            close()
        }
    }

    // ---------------- 平板：iPad 式居中 form sheet ----------------
    if (metrics.useCenteredFormSheet) {
        val formState = rememberIosFormSheetState()
        // 收起动画播完（isClosed）才退出组合：visible=false 后仍要播完下沉淡出
        if (visible || !formState.isClosed) {
            IosFormSheet(
                state = formState,
                onDismissRequest = onDismiss,
                // 设置页宽屏无顶栏，卡片直接居中全窗
                contentStartInset = 0.dp
            ) {
                SetupDateSheetContent(
                    selected = selected,
                    viewMonth = viewMonth,
                    onMonthChange = { viewMonth = it },
                    onSelect = { date ->
                        selectAndClose(date) {
                            scope.launch {
                                formState.hide()
                                onDismiss()
                            }
                        }
                    },
                    onClear = onClear,
                    metrics = metrics,
                    modifier = Modifier
                        .padding(horizontal = metrics.sheetHPadding)
                        .padding(bottom = 20.dp)
                )
            }
        }
        return
    }

    // ---------------- 竖屏 / 横屏：自绘弹簧底部抽屉 ----------------
    val cs = MaterialTheme.colorScheme
    val posAnim = remember { Animatable(1f) }   // 1 = 完全收起，0 = 展开
    var sheetHeightPx by remember { mutableFloatStateOf(1f) }
    var animJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(visible) {
        animJob?.cancel()
        animJob = launch {
            if (visible) {
                posAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = SHEET_SPRING_STIFFNESS),
                    initialVelocity = -1.6f
                )
            } else {
                posAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 1f, stiffness = SHEET_SPRING_STIFFNESS)
                )
            }
        }
    }

    val pos = posAnim.value
    // app UI 语言（含用户设置的语言）由 LocalizedContext 包装注入 Configuration；
    // Locale.getDefault() 是系统语言，会与 app 内语言设置分叉
    val locale = LocalConfiguration.current.locales[0]

    // 收起且静止时整棵子树退出组合：alpha=0 的图层仍会命中测试，
    // 不留节点才能避免全屏遮罩吞掉下层触摸
    if (!visible && pos >= 0.999f) return

    val sheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

    Box(modifier = modifier.fillMaxSize()) {
        // 遮罩：随 pos 连续淡入淡出
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (1f - pos).coerceIn(0f, 1f) }
                .background(cs.scrim.copy(alpha = 0.4f))
                .clickable(enabled = visible && pos < 0.5f, onClick = onDismiss)
        )

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                // 宽屏限宽 600 居中（BottomCenter 承载）；竖屏通栏
                .then(
                    if (metrics.sheetMaxWidth != Dp.Unspecified) {
                        Modifier.widthIn(max = metrics.sheetMaxWidth)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .onSizeChanged { sheetHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .graphicsLayer { translationY = pos * sheetHeightPx * 1.05f }
                // 面板表面先画、再 clip 子内容（顺序与 AdaptiveSheetPanel 一致）
                // 抽屉面板 = 不透明容器色 + 内缘收边：背后页面（光斑 / CTA 主色光晕）一律不透
                .panelGlass(shape = sheetShape, cornerRadius = SetupSheetCornerRadius)
                .clip(sheetShape)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var acc = 0f
                            val slopChange = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                                change.consume()
                                acc += over
                            }
                            if (slopChange == null) continue
                            animJob?.cancel()
                            val startPos = posAnim.value
                            val tracker = VelocityTracker()
                            tracker.addPosition(slopChange.uptimeMillis, slopChange.position)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                change.consume()
                                acc += change.positionChange().y
                                tracker.addPosition(change.uptimeMillis, change.position)
                                val raw = startPos + acc / sheetHeightPx
                                val rubber = if (raw < 0f) {
                                    raw * 1f * 0.4f / (1f + 0.4f * abs(raw))   // 顶部橡皮筋
                                } else raw
                                scope.launch { posAnim.snapTo(rubber.coerceAtMost(1f)) }
                            }
                            val vNorm = tracker.calculateVelocity().y / sheetHeightPx  // 归一化/秒
                            val projected = posAnim.value + vNorm / 1000f * 0.998f / (1f - 0.998f)
                            animJob = scope.launch {
                                if (vNorm > 0.55f || projected > 0.4f) {
                                    posAnim.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(1f, SHEET_SPRING_STIFFNESS),
                                        initialVelocity = vNorm
                                    )
                                    onDismiss()
                                } else {
                                    posAnim.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(0.85f, SHEET_SPRING_STIFFNESS),
                                        initialVelocity = vNorm
                                    )
                                }
                            }
                        }
                    }
                }
                .padding(
                    start = metrics.sheetHPadding,
                    end = metrics.sheetHPadding,
                    bottom = 34.dp
                )
        ) {
            // 把手
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp, bottom = 12.dp)
                    .width(36.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(cs.onSurface.copy(alpha = 0.16f))
            )

            SetupDateSheetContent(
                selected = selected,
                viewMonth = viewMonth,
                onMonthChange = { viewMonth = it },
                onSelect = { date ->
                    selectAndClose(date) {
                        scope.launch {
                            posAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(1f, SHEET_SPRING_STIFFNESS),
                                initialVelocity = 0.5f
                            )
                            onDismiss()
                        }
                    }
                },
                onClear = onClear,
                metrics = metrics
            )
        }
    }
}

/* ---------------- sheet 内容：头部 + 月份导航 + 星期头 + 日期网格 ---------------- */
@Composable
private fun SetupDateSheetContent(
    selected: LocalDate?,
    viewMonth: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onSelect: (LocalDate) -> Unit,
    onClear: () -> Unit,
    metrics: SetupMetrics,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val today = LocalDate.now()
    // app UI 语言（含用户设置的语言）由 LocalizedContext 包装注入 Configuration
    val locale = LocalConfiguration.current.locales[0]

    Column(modifier = modifier) {
        // 头部：标题 + 清除
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.setup_sheet_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.015).em,
                color = cs.onSurface
            )
            // 清除 = 设计稿按钮族的 Plain 档文字胶囊（浅玻璃片 + 色调字）：
            // 高度与同一张卡上的圆钮同档（NavGlassActionSize 44dp）——稿里文字胶囊与圆形钮
            // 是一对、同一行里等高；内边距走 Large 档（22dp），文字比 Medium 档大一档
            GlassTextButton(
                text = stringResource(R.string.setup_sheet_clear),
                onClick = onClear,
                variant = GlassButtonVariant.Plain,
                tone = GlassButtonTone.Accent,
                size = GlassButtonSize.Large,
                height = NavGlassActionSize,
                fontSize = 16.sp
            )
        }

        // 月份导航
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonthArrow(
                icon = Icons.Rounded.ChevronLeft,
                desc = stringResource(R.string.setup_month_prev),
                enabled = true,
                onClick = { onMonthChange(viewMonth.minusMonths(1)) }
            )
            Text(
                text = viewMonth.format(
                    AppDateFormats.fullMonthYearFormatter(locale)
                ),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            MonthArrow(
                icon = Icons.Rounded.ChevronRight,
                desc = stringResource(R.string.setup_month_next),
                enabled = viewMonth < YearMonth.from(today),
                onClick = { onMonthChange(viewMonth.plusMonths(1)) }
            )
        }

        // 星期头（周日始）
        Row(Modifier.fillMaxWidth()) {
            val sundayFirst = listOf(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
            )
            sundayFirst.forEach { dow ->
                Text(
                    text = dow.getDisplayName(TextStyle.NARROW, locale),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface.copy(alpha = 0.40f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 日期网格：6 行 × 7 列，跨月日淡化、未来日禁用；
        // 横屏限宽 330 居中 + 格高固定 38（矮高度一屏放尽）
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(modifier = Modifier.widthIn(max = metrics.calGridMaxWidth)) {
                val first = viewMonth.atDay(1)
                val startOffset = first.dayOfWeek.value % 7
                for (week in 0 until 6) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        for (dow in 0 until 7) {
                            val date = first.minusDays(startOffset.toLong())
                                .plusDays((week * 7 + dow).toLong())
                            DayCell(
                                date = date,
                                inMonth = date.month == viewMonth.month,
                                isToday = date == today,
                                isSelected = date == selected,
                                enabled = !date.isAfter(today),
                                cellHeight = metrics.calDayCellHeight,
                                onClick = { onSelect(date) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 翻月钮：Plain 档玻璃圆钮（Accent 蓝字）——与记录弹窗头部 ✕ / ✓ 同一物件、同一口径：
 * 圆钮 [NavGlassActionSize] 44dp + 图标盒 [NavGlassActionIconSize] 28dp
 * （Material 字形只画盒的 ≈0.55，要落到稿里 ≈16dp 的实画就得 28dp 盒，见 AdaptiveSheet 的实测）。
 * 禁用档（下月到达当月）由组件的 enabled 给：压到 0.4 且不吃点击，不必再手写 alpha。
 */
@Composable
private fun MonthArrow(
    icon: ImageVector,
    desc: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    GlassIconButton(
        icon = icon,
        contentDescription = desc,
        onClick = onClick,
        variant = GlassButtonVariant.Plain,
        tone = GlassButtonTone.Accent,
        enabled = enabled,
        diameter = NavGlassActionSize,
        iconSize = NavGlassActionIconSize
    )
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    enabled: Boolean,
    cellHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    // 按下即时缩放（apple-design §1：反馈在 pointer-down，不等抬起）
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interactionSource)
    val scale = rememberPressScale(interactionSource, 0.88f, true, spring(dampingRatio = 1f, stiffness = 700f))
    Box(
        modifier = modifier
            // 横屏压缩：固定格高；其余机位随宽等比（aspect 1）
            .then(
                if (cellHeight != Dp.Unspecified) {
                    Modifier.height(cellHeight)
                } else {
                    Modifier.aspectRatio(1f)
                }
            )
            .padding(1.dp)
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.28f
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .then(
                if (isSelected) {
                    Modifier.background(cs.primary, CircleShape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                isSelected -> cs.onPrimary
                !inMonth -> cs.onSurface.copy(alpha = 0.40f)
                else -> cs.onSurface
            }
        )
        if (isToday && !isSelected) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
            )
        }
    }
}
