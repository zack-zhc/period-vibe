package com.example.periodvibe.ui.history

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.example.periodvibe.ui.components.rememberReducedMotion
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

internal val HistoryContentMaxWidth = ContentWidthPolicy.ReadingMaxWidth

internal val FlowDotMaxSize: Dp = 11.dp

internal const val FlowDotAlpha = 0.78f

internal fun flowDotSize(level: FlowLevel?): Dp = when (level) {
    FlowLevel.LIGHT -> 5.dp
    FlowLevel.MEDIUM -> 8.dp
    FlowLevel.HEAVY -> FlowDotMaxSize
    null -> 5.dp
}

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
        val barWidth = (slot * 0.42f).coerceAtLeast(3f)
        val corner = 3.dp.toPx().coerceAtMost(barWidth / 2f)
        lengths.forEachIndexed { index, length ->
            val fraction = ((length - minLength).toFloat() / span).coerceIn(0f, 1f)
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

internal fun localizedNumber(value: Int, locale: Locale): String =
    NumberFormat.getIntegerInstance(locale)
        .apply { isGroupingUsed = false }
        .format(value)

internal val HistorySegmentGap = 2.dp

private val SegmentOuterRadius = 16.dp
private val SegmentInnerRadius = 4.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun historySegmentShape(
    index: Int,
    lastIndex: Int,
    selected: Boolean
): Shape {
    val reducedMotion = rememberReducedMotion()
    val spatialSpec = if (reducedMotion) {
        snap<Dp>()
    } else {
        MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
    }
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

@Immutable
internal data class HistorySwipeAction(
    val icon: ImageVector,
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val onClick: () -> Unit
)

private val SwipeActionSize = 56.dp

private val SwipeActionGap = 8.dp

private val SwipeActionStride = SwipeActionSize + SwipeActionGap

private enum class SwipeState { Settled, Revealed, Dismissed }

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HistorySwipeRow(
    shape: Shape,
    revealed: Boolean,
    onRevealedChange: (Boolean) -> Unit,
    onContentClick: () -> Unit,
    onDismissed: () -> Unit,
    actions: List<HistorySwipeAction>,
    modifier: Modifier = Modifier,
    content: @Composable (contentModifier: Modifier, onClick: () -> Unit) -> Unit
) {
    require(actions.isNotEmpty()) { "A swipe row needs at least one action" }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val endSign = if (isRtl) 1f else -1f
    val motion = MaterialTheme.motionScheme
    val reducedMotion = rememberReducedMotion()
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

    fun settleTo(target: SwipeState, releaseVelocity: Float = 0f) {
        settleJob?.cancel()
        when (target) {
            SwipeState.Settled -> {
                settledState = SwipeState.Settled
                if (reducedMotion) {
                    revealedAmount = 0f
                    onRevealedChange(false)
                } else {
                    settleJob = scope.launch {
                        Animatable(
                            initialValue = revealedAmount,
                            visibilityThreshold = 0.5f
                        ).animateTo(
                            targetValue = 0f,
                            animationSpec = motion.defaultSpatialSpec<Float>(),
                            initialVelocity = releaseVelocity
                        ) {
                            revealedAmount = value.coerceIn(0f, rowWidthPx)
                        }
                        onRevealedChange(false)
                    }
                }
            }

            SwipeState.Revealed -> {
                settledState = SwipeState.Revealed
                if (reducedMotion) {
                    revealedAmount = revealWidthPx.coerceIn(0f, rowWidthPx)
                    onRevealedChange(true)
                } else {
                    settleJob = scope.launch {
                        Animatable(
                            initialValue = revealedAmount,
                            visibilityThreshold = 0.5f
                        ).animateTo(
                            targetValue = revealWidthPx,
                            animationSpec = motion.defaultSpatialSpec<Float>(),
                            initialVelocity = releaseVelocity
                        ) {
                            revealedAmount = value.coerceIn(0f, rowWidthPx)
                        }
                        onRevealedChange(true)
                    }
                }
            }

            SwipeState.Dismissed -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDismissed()
                settleTo(SwipeState.Settled)
            }
        }
    }

    LaunchedEffect(revealed) {
        if (!revealed && settledState == SwipeState.Revealed) {
            settleTo(SwipeState.Settled)
        }
    }

    val actionsVisible by remember { derivedStateOf { revealedAmount > 0.5f } }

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
                        val projected =
                            (revealedAmount + velocity * endSign * 0.1f).coerceAtLeast(0f)
                        val releaseVelocity = velocity * endSign
                        when {
                            projected >= width * 0.6f ->
                                settleTo(SwipeState.Dismissed, releaseVelocity)

                            projected >= revealWidthPx * 0.45f ->
                                settleTo(SwipeState.Revealed, releaseVelocity)

                            else -> settleTo(SwipeState.Settled, releaseVelocity)
                        }
                    }
                ),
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
    val currentEditClick by rememberUpdatedState(onEditClick)
    val currentDeleteClick by rememberUpdatedState(onDeleteClick)
    val editContainerColor = MaterialTheme.colorScheme.secondaryContainer
    val editContentColor = MaterialTheme.colorScheme.onSecondaryContainer
    val deleteContainerColor = MaterialTheme.colorScheme.error
    val deleteContentColor = MaterialTheme.colorScheme.onError
    val actions = remember(
        editLabel,
        deleteLabel,
        editContainerColor,
        editContentColor,
        deleteContainerColor,
        deleteContentColor
    ) {
        listOf(
            HistorySwipeAction(
                icon = Icons.Rounded.Edit,
                label = editLabel,
                containerColor = editContainerColor,
                contentColor = editContentColor,
                onClick = { currentEditClick() }
            ),
            HistorySwipeAction(
                icon = Icons.Rounded.Delete,
                label = deleteLabel,
                containerColor = deleteContainerColor,
                contentColor = deleteContentColor,
                onClick = { currentDeleteClick() }
            )
        )
    }
    HistorySwipeRow(
        shape = shape,
        revealed = revealed,
        onRevealedChange = onRevealedChange,
        onContentClick = onEditClick,
        onDismissed = onDeleteClick,
        actions = actions,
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
        val spacing = SwipeActionGap.toPx() * progress
        val available = (gap - spacing * actions.size).coerceAtLeast(0f)
        val secondaryWidth = minOf(available / actions.size, SwipeActionSize.toPx()).roundToInt()
        val primaryWidth = (available - secondaryWidth.toFloat() * (actions.size - 1))
            .roundToInt()
            .coerceAtLeast(0)
        val height = constraints.maxHeight
        val placeables = measurables.mapIndexed { index, measurable ->
            val width = if (index == actions.lastIndex) primaryWidth else secondaryWidth
            measurable.measure(Constraints.fixed(width, height))
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            val spacingPx = spacing.roundToInt()
            if (isRtl) {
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

@Composable
private fun SwipeActionButton(
    action: HistorySwipeAction,
    onClick: () -> Unit
) {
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
