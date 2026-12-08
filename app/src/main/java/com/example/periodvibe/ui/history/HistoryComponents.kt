package com.example.periodvibe.ui.history

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.ui.components.AppMenu
import com.example.periodvibe.ui.components.AppMenuItem
import com.example.periodvibe.ui.components.ContentWidthPolicy
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.historyDisplayNameRes
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.utils.AppDateFormats
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

// ============================================================================
// 历史页列表与详情页共用的件：可左滑的行 / 节奏柱状图 / 删除弹窗 / 数字格式化。
//
// 列表只负责"扫读"（日期 / 周期长度 / 经期天数与经量）+ 左滑删除整次经期，
// 每日记录行与删除确认细节在详情页；两边共用同一套滑动行，避免交互漂移。
// ============================================================================


/**
 * 历史列表与详情共用的内容列宽：取 ContentWidthPolicy.ReadingMaxWidth（640dp）。
 *
 * M3 Lists – Adaptive design（Line length）：容器变宽时应限制行宽或改多列，而不是把单行
 * 拉满整屏。两页共用同一列宽后，横屏单栏下不再出现"列表通栏、详情收窄"的跳变；
 * 竖屏（<640dp）内容仍是全宽，平板双栏仍走 list/detail 策略。
 */
internal val HistoryContentMaxWidth = ContentWidthPolicy.ReadingMaxWidth

/** 点径上限：点带的行高按它对齐，避免量少的点把行高拉低 */
internal val FlowDotMaxSize: Dp = 11.dp

/** 经量点的固定不透明度：primary@0.78 对卡片 4.70:1（浅）/ 6.39:1（深），过非文本 3:1 */
internal const val FlowDotAlpha = 0.78f

internal fun flowDotSize(level: FlowLevel?): Dp = when (level) {
    FlowLevel.LIGHT -> 5.dp
    FlowLevel.MEDIUM -> 8.dp
    FlowLevel.HEAVY -> FlowDotMaxSize
    null -> 5.dp
}

/**
 * 迷你周期节奏柱状图：每根柱子 = 一个已完结周期的长度。
 * 纯视觉摘要（详细趋势在分析页），对读屏清空语义，数值由上方摘要与列表承担。
 */
@Composable
internal fun CycleRhythmBars(
    lengths: List<Int>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        if (lengths.isEmpty()) return@Canvas
        val minLength = lengths.min()
        val maxLength = lengths.max()
        val span = (maxLength - minLength).coerceAtLeast(6)
        val slot = size.width / lengths.size
        // 柱宽只占槽位的 42%：留白让柱条读作"柱状图"，而不是一排色块
        val barWidth = (slot * 0.42f).coerceAtLeast(3f)
        val corner = 3.dp.toPx().coerceAtMost(barWidth / 2f)
        lengths.forEachIndexed { index, length ->
            val fraction = ((length - minLength).toFloat() / span).coerceIn(0f, 1f)
            // 最低也有 26% 的高度，柱条不会因为"最小值"缩成一根线
            val barHeight = size.height * (0.26f + 0.74f * fraction)
            val left = index * slot + (slot - barWidth) / 2f
            val isLatest = index == lengths.lastIndex
            drawRoundRect(
                color = color.copy(alpha = if (isLatest) 0.95f else 0.4f),
                topLeft = androidx.compose.ui.geometry.Offset(left, size.height - barHeight),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner)
            )
        }
    }
}

/**
 * 数字按用户语言格式化（阿拉伯语 / 印地语等会把数字渲染成本地字形）。
 *
 * 关掉分组：年份（"2026"）不能被写成 "2,026"；本页的计数最大也就三位数，
 * 关掉分组不影响可读性。
 */
internal fun localizedNumber(value: Int, locale: Locale): String =
    NumberFormat.getIntegerInstance(locale)
        .apply { isGroupingUsed = false }
        .format(value)

// ============================================================================
// M3 Expressive 分段列表：分段行形变 + 分段间隙
//
// 规格（Lists – Specs）：
// - Expressive list 是推荐变体：segmented 样式 + 圆角；
// - 未选中：内侧 4dp / 外侧 16dp；选中：16dp 全圆（shape morphing）；
// - 有容器/分组用 gap 定义组，divider 只留给无容器或复杂列表。
// 行本身按 M3 基线双行度量：行高 72dp、label 左 16dp、trailing 左 16dp / 右 24dp、
// 触达目标 ≥48dp。
// ============================================================================

/** 分段之间的间隙：用 gap 而不是 divider 划分列表组 */
internal val HistorySegmentGap = 2.dp

private val SegmentOuterRadius = 16.dp
private val SegmentInnerRadius = 4.dp

/**
 * 分段行形状：
 * - 未选中：组内首行上两角 16dp、末行下两角 16dp，其余 4dp；
 * - 选中：16dp 全部（M3 Expressive shape morphing，用空间动效过渡）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun historySegmentShape(
    index: Int,
    lastIndex: Int,
    selected: Boolean
): Shape {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
    val first = index == 0
    val last = index == lastIndex
    val topRadius by animateDpAsState(
        targetValue = if (selected || first) SegmentOuterRadius else SegmentInnerRadius,
        animationSpec = spatialSpec,
        label = "historySegmentTop"
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (selected || last) SegmentOuterRadius else SegmentInnerRadius,
        animationSpec = spatialSpec,
        label = "historySegmentBottom"
    )
    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomEnd = bottomRadius,
        bottomStart = bottomRadius
    )
}

// ============================================================================
// 可左滑的行（M3 Lists – Swipe，按文档里的按钮式 swipe actions）
//
// 历史列表（删除一次经期）与详情页（编辑 / 删除每日记录）共用这套滑动行为：
// - 左滑把行拉开，end 侧露出动作按钮：次要动作用 tonal（编辑），
//   主操作必须是 end 侧最后一个按钮，用 error（删除）；
// - 整行滑出（拉开后继续滑到底）→ 直接触发主操作；
// - 可滑动行必须留一条非手势入口：详情页行尾 ⋮ 菜单里的「编辑 / 删除」；
// - 动作按钮滑开后停住、可以点，不是"滑完就弹回"的假按钮。
// 删除仍走确认框（与菜单同一条路径），取消即回到原位。
// ============================================================================

/** 一个滑出的动作按钮：icon + 无障碍标签 + M3 按钮配色 */
internal class HistorySwipeAction(
    val icon: ImageVector,
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val onClick: () -> Unit
)

/** 动作按钮的基准尺寸：M3 swipe action 的 56dp */
private val SwipeActionSize = 56.dp

/** 动作按钮之间的间距（也是行内容与动作区的间距） */
private val SwipeActionGap = 8.dp

/** 每个动作占用的基准宽度（按钮 + 一处间距） */
private val SwipeActionStride = SwipeActionSize + SwipeActionGap

/** 行被拉到的三个位置：收起 / 露出动作 / 整行滑出（松手即触发主操作） */
private enum class SwipeState { Settled, Revealed, Dismissed }

/** 松手后的归位 / 露出动画：220ms 标准减速 */
private val SwipeSnapSpec = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HistorySwipeRow(
    shape: Shape,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onContentClick: () -> Unit,
    onDismissed: () -> Unit,
    actions: List<HistorySwipeAction>,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier, () -> Unit) -> Unit
) {
    require(actions.isNotEmpty()) { "A swipe row needs at least one action" }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // end 方向：LTR 向左（负偏移），RTL 向右（正偏移）
    val endSign = if (isRtl) 1f else -1f
    val revealWidthPx = with(LocalDensity.current) {
        (SwipeActionStride * actions.size).toPx()
    }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var rowWidthPx by remember { mutableFloatStateOf(0f) }
    // 行沿 end 方向被拉开的距离（0..行宽）。不用 AnchoredDraggable：它在这版
    // Compose 里 settle 后会把 isAnimationRunning 卡在 true，下一次点击的 DOWN
    // 会被拖动节点在 Initial 阶段消费，整行的点击（编辑）就再也收不到了。
    var revealedAmount by remember { mutableFloatStateOf(0f) }
    var settledState by remember { mutableStateOf(SwipeState.Settled) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    fun settleTo(target: SwipeState) {
        settleJob?.cancel()
        when (target) {
            SwipeState.Settled -> {
                settledState = SwipeState.Settled
                settleJob = scope.launch {
                    animate(revealedAmount, 0f, animationSpec = SwipeSnapSpec) { value, _ ->
                        revealedAmount = value
                    }
                    onRevealedChange(false)
                }
            }

            SwipeState.Revealed -> {
                settledState = SwipeState.Revealed
                settleJob = scope.launch {
                    animate(
                        revealedAmount,
                        revealWidthPx,
                        animationSpec = SwipeSnapSpec
                    ) { value, _ ->
                        revealedAmount = value
                    }
                    onRevealedChange(true)
                }
            }

            SwipeState.Dismissed -> {
                // 整行滑出：松手即触发主操作（删除确认），然后回到原位
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDismissed()
                settleTo(SwipeState.Settled)
            }
        }
    }

    // 别的行滑开时，这一行自动收起（同一组里只留一行露出动作）
    LaunchedEffect(revealed) {
        if (!revealed && settledState == SwipeState.Revealed) {
            settleTo(SwipeState.Settled)
        }
    }

    // 动作按钮只在行被拉开时参与组合：收起态它们被行盖住，不该进读屏与命中测试
    val actionsVisible = revealedAmount > 0.5f

    fun closeThen(action: () -> Unit) {
        action()
        settleTo(SwipeState.Settled)
    }

    val draggableState = rememberDraggableState { delta ->
        settleJob?.cancel()
        revealedAmount = (revealedAmount + delta * endSign).coerceIn(0f, rowWidthPx)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .onSizeChanged { rowWidthPx = it.width.toFloat() }
    ) {
        if (actionsVisible) {
            SwipeActionsLayer(
                actions = actions,
                modifier = Modifier.matchParentSize(),
                // 在测量阶段读偏移：拖动时按钮尺寸逐帧跟随，但只重新布局、不重组
                gapPx = { revealedAmount },
                isRtl = isRtl,
                onActionClick = { action -> closeThen(action.onClick) }
            )
        }
        content(
            Modifier
                .offset { IntOffset((endSign * revealedAmount).roundToInt(), 0) }
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        settleJob?.cancel()
                        val width = rowWidthPx.coerceAtLeast(revealWidthPx)
                        // 松手时按「当前拉开距离 + 速度投影」选落点
                        val projected =
                            (revealedAmount + velocity * endSign * 0.1f).coerceAtLeast(0f)
                        when {
                            projected >= width * 0.6f ->
                                settleTo(SwipeState.Dismissed)

                            projected >= revealWidthPx * 0.45f ->
                                settleTo(SwipeState.Revealed)

                            else -> settleTo(SwipeState.Settled)
                        }
                    }
                ),
            // 动作已露出时点行先收起；收起态点行才触发内容点击
            {
                if (settledState == SwipeState.Revealed) {
                    settleTo(SwipeState.Settled)
                } else {
                    onContentClick()
                }
            }
        )
    }
}

@Composable
internal fun HistoryRecordRow(
    record: DailyRecord,
    shape: Shape,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val editLabel = stringResource(R.string.history_edit)
    val deleteLabel = stringResource(R.string.history_delete)
    HistorySwipeRow(
        shape = shape,
        revealed = revealed,
        onRevealedChange = onRevealedChange,
        onContentClick = onEditClick,
        onDismissed = onDeleteClick,
        actions = listOf(
            HistorySwipeAction(
                icon = Icons.Rounded.Edit,
                label = editLabel,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onEditClick
            ),
            HistorySwipeAction(
                icon = Icons.Rounded.Delete,
                label = deleteLabel,
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
                onClick = onDeleteClick
            )
        ),
        modifier = modifier
    ) { contentModifier, onClick ->
        RecordRowSurface(
            record = record,
            shape = shape,
            onClick = onClick,
            onEditClick = onEditClick,
            onDeleteClick = onDeleteClick,
            modifier = contentModifier
        )
    }
}

/**
 * 动作按钮层：高度始终等于行高，只有宽度跟随行被拉开的距离（= end 侧露出的空隙）增长。
 *
 * 张开到「动作数 × 基准宽度」之前，所有按钮一起变宽；过了基准之后
 * 次要动作封顶（保持基准宽度），只有主操作（end 侧最后一个）继续变大。
 */
@Composable
private fun SwipeActionsLayer(
    actions: List<HistorySwipeAction>,
    gapPx: () -> Float,
    isRtl: Boolean,
    onActionClick: (HistorySwipeAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier,
        content = {
            actions.forEach { action ->
                SwipeActionButton(action = action, onClick = { onActionClick(action) })
            }
        }
    ) { measurables, constraints ->
        val gap = gapPx().coerceIn(0f, constraints.maxWidth.toFloat())
        val revealPx = SwipeActionStride.toPx() * actions.size
        val progress = (gap / revealPx).coerceIn(0f, 1f)
        // 间隔随拖动一起长出来：行内容与首个动作之间、每两个动作之间各留一处
        val spacing = SwipeActionGap.toPx() * progress
        val available = (gap - spacing * actions.size).coerceAtLeast(0f)
        // 次要动作宽到基准尺寸就不再长；主操作拿剩下的宽度
        val secondaryWidth = minOf(available / actions.size, SwipeActionSize.toPx()).roundToInt()
        val primaryWidth = (available - secondaryWidth.toFloat() * (actions.size - 1))
            .roundToInt()
            .coerceAtLeast(0)
        // 高度不参与动画：按钮从出现起就是行高
        val height = constraints.maxHeight
        val placeables = measurables.mapIndexed { index, measurable ->
            val width = if (index == actions.lastIndex) primaryWidth else secondaryWidth
            measurable.measure(Constraints.fixed(width, height))
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            val spacingPx = spacing.roundToInt()
            if (isRtl) {
                // RTL：主操作贴在 end（左）侧，其余动作向右排，末尾留出与内容的间距
                var cursor = 0
                for (index in actions.lastIndex downTo 0) {
                    placeables[index].place(cursor, 0)
                    cursor += placeables[index].width
                    if (index > 0) cursor += spacingPx
                }
            } else {
                var cursor = constraints.maxWidth
                for (index in actions.lastIndex downTo 0) {
                    cursor -= placeables[index].width
                    placeables[index].place(cursor, 0)
                    if (index > 0) cursor -= spacingPx
                }
            }
        }
    }
}

/** 滑出的动作按钮：tonal / filled 两种 M3 按钮形态，主操作是 end 端最后一个 */
@Composable
private fun SwipeActionButton(
    action: HistorySwipeAction,
    onClick: () -> Unit
) {
    // 用 clickable 而不是 Surface(onClick)：clickable 会把图标语义并进同一个节点，
    // 读屏读到的就是"编辑 / 删除"按钮，而不是一个没名字的按钮 + 一个图标
    CompositionLocalProvider(LocalContentColor provides action.contentColor) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(action.containerColor)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.label,
                // 图标跟着按钮一起缩放，小按钮里不会被裁掉
                modifier = Modifier.fillMaxSize(0.45f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecordRowSurface(
    record: DailyRecord,
    shape: Shape,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val dayFormatter: DateTimeFormatter =
        remember(locale) { AppDateFormats.monthDayFormatter(locale) }
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val symptomText = record.symptoms
        .map { stringResource(it.displayNameRes()) }
        .joinToString(" · ")
    val editLabel = stringResource(R.string.history_edit)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        // M3 双行度量：行高 72dp；leading 16dp；trailing 图标 24dp + 右 12dp（视觉右缘 24dp）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .clickable(
                    role = Role.Button,
                    onClickLabel = editLabel,
                    onClick = onClick
                )
                .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // leading：经量点（非经期为 ghost 占位保持日期列对齐），点径表达经量
            Box(
                modifier = Modifier.size(FlowDotMaxSize),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (record.isPeriod) flowDotSize(record.flowLevel) else 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (record.isPeriod) {
                                MaterialTheme.colorScheme.primary.copy(alpha = FlowDotAlpha)
                            } else {
                                Color.Transparent
                            }
                        )
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.date.format(dayFormatter),
                    style = AppType.historyRowLabel(),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (record.isPeriod) {
                        record.flowLevel?.let { level ->
                            Text(
                                text = stringResource(level.historyDisplayNameRes()),
                                style = AppType.historyRowSupporting(),
                                color = supportingColor
                            )
                        }
                    }
                    if (symptomText.isNotEmpty()) {
                        Text(
                            text = symptomText,
                            style = AppType.historyRowSupporting(),
                            color = supportingColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    record.mood?.let { mood ->
                        Text(
                            text = mood.emoji(),
                            style = AppType.historyRowSupporting()
                        )
                    }
                    if (!record.note.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = stringResource(R.string.record_note_label),
                            tint = supportingColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                if (!record.note.isNullOrBlank()) {
                    Text(
                        text = record.note,
                        style = AppType.historyRowSupporting(),
                        color = supportingColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            // trailing 次要操作：M3 multi-action 把补充动作放 trailing，主操作仍是整行
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.history_record_actions),
                        tint = supportingColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                AppMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    AppMenuItem(
                        text = stringResource(R.string.history_edit),
                        leadingIcon = Icons.Rounded.Edit,
                        onClick = {
                            menuExpanded = false
                            onEditClick()
                        }
                    )
                    AppMenuItem(
                        text = stringResource(R.string.history_delete),
                        leadingIcon = Icons.Rounded.Delete,
                        destructive = true,
                        onClick = {
                            menuExpanded = false
                            onDeleteClick()
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// 删除确认弹窗（列表删除单次经期 / 详情删除经期 / 记录删除共用）
// ============================================================================

@Composable
internal fun HistoryDeleteDialog(
    title: String,
    message: String,
    errorMessage: String? = null,
    confirming: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!confirming) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text(text = title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // 失败原因落在框内：Snackbar 会被对话框窗口 + 遮罩压住
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        // 主操作是填充式 error 按钮、取消是中性文字按钮：
        // 品牌 primary 本身就是红色，两个 TextButton 都是"红字"时，
        // 取消读起来和删除一样危险
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !confirming,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    disabledContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.38f),
                    disabledContentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                if (confirming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = stringResource(R.string.history_delete))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !confirming,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(text = stringResource(R.string.history_cancel))
            }
        }
    )
}
