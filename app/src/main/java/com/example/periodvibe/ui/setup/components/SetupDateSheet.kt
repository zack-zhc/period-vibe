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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.rememberPressState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ============================================================================
// 日期选择底部 sheet（design-preview/setup-apple-preview.html sheet 同源）：
// 展开/收起弹簧阻尼比 0.85；把手与空白区下拉 1:1 跟手、顶部橡皮筋（§9）；
// 松手按速度符号 + 动量投射双判据决定关闭或弹回（§6），全程可打断（§3）。
// ============================================================================

private const val SHEET_SPRING_STIFFNESS = 300f

@Composable
fun SetupDateSheet(
    visible: Boolean,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val posAnim = remember { Animatable(1f) }   // 1 = 完全收起，0 = 展开
    var sheetHeightPx by remember { mutableFloatStateOf(1f) }
    var animJob by remember { mutableStateOf<Job?>(null) }
    val today = LocalDate.now()
    var viewMonth by remember { mutableStateOf(YearMonth.from(selected ?: today)) }

    LaunchedEffect(visible) {
        animJob?.cancel()
        animJob = launch {
            if (visible) {
                viewMonth = YearMonth.from(selected ?: today)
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
    val isChinese = locale.language == Locale.CHINESE.language

    // 收起且静止时整棵子树退出组合：alpha=0 的图层仍会命中测试，
    // 不留节点才能避免全屏遮罩吞掉下层触摸
    if (!visible && pos >= 0.999f) return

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
                .fillMaxWidth()
                .onSizeChanged { sheetHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .graphicsLayer { translationY = pos * sheetHeightPx * 1.05f }
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(cs.surfaceContainerLow)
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
                .padding(start = 22.dp, end = 22.dp, bottom = 34.dp)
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
                Text(
                    text = stringResource(R.string.setup_sheet_clear),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.secondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onClear() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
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
                    onClick = { viewMonth = viewMonth.minusMonths(1) }
                )
                Text(
                    text = viewMonth.format(
                        DateTimeFormatter.ofPattern(if (isChinese) "yyyy年M月" else "MMMM yyyy", locale)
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
                    onClick = { viewMonth = viewMonth.plusMonths(1) }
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

            // 日期网格：6 行 × 7 列，跨月日淡化、未来日禁用
            val first = viewMonth.atDay(1)
            val startOffset = first.dayOfWeek.value % 7
            for (week in 0 until 6) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    for (dow in 0 until 7) {
                        val date = first.minusDays(startOffset.toLong()).plusDays((week * 7 + dow).toLong())
                        DayCell(
                            date = date,
                            inMonth = date.month == viewMonth.month,
                            isToday = date == today,
                            isSelected = date == selected,
                            enabled = !date.isAfter(today),
                            onClick = { onSelect(date) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthArrow(
    icon: ImageVector,
    desc: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(32.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.25f }
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = desc, tint = cs.secondary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    // 按下即时缩放（apple-design §1：反馈在 pointer-down，不等抬起）
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interactionSource)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 700f),
        label = "dayPress"
    )
    Box(
        modifier = modifier
            .aspectRatio(1f)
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
