package com.example.periodvibe.designpreview

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.home.PeriodBottomNavigation
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.phaseData
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// ============================================================================
// 历史页 · 空态改版设计稿（三案，都在完整页面上下文里预览）
//
// 现状问题：空态主体是一朵「相位绽放花」+ 居中三行字。花与「历史记录」这个页面语义
// 没有关系，纯装饰；在 700dp 的空白里一个大头像 + 居中排版也显得空。
//
// 改版方向（M3 Expressive）：大字号排版 + 有功能含义的图形 + 有层级的容器 + 弹簧动效。
// 图形全部用「历史 / 周期」自己的语汇，不用装饰性插画：
//   A. 时间轴：把列表将来长成的样子先画出来（今天 = 实心锚点，未来 = 虚线），图形即说明。
//   B. 记录册：三张叠放卡片弹簧扇形展开，第一张是虚线「第 01 次」空卡，读作"越记越厚"。
//   C. 周期环：四相位色环，第一次记录后从这里开始轮转，颜色是内容（相位）不是装饰。
//
// 本文件只在 debug 源集，正式页一行未改。色值/字体/形状全部走现有令牌；
// 草案文案集中放在 EmptyCopy，确认方案后随实现一起抽进 strings.xml。
// ============================================================================

// ---------------------------------------------------------------------------
// 草案文案（确认方案后抽到 res/values/strings.xml）
// ---------------------------------------------------------------------------
private object EmptyCopy {
    const val EYEBROW = "还没有记录"

    const val TITLE_A = "从今天起，"
    const val TITLE_A_ACCENT = "每一次都算数。"
    const val BODY_A = "记录第一次经期，周期长度、经量与症状\n会按时间归档，慢慢连成你的节律。"

    const val TITLE_B = "每一次经期，"
    const val TITLE_B_ACCENT = "都会在这里留下一页。"
    const val BODY_B = "从第一条开始，按年、按月，\n慢慢叠成只属于你的记录册。"

    const val TITLE_C = "记录第一次，"
    const val TITLE_C_ACCENT = "看见完整的周期。"
    const val BODY_C = "经期、卵泡期、排卵期、黄体期，\n会从这一天开始轮换。"

    const val TODAY_SUPPORTING = "第一条记录从现在开始"
    const val TODAY_CHIP = "第 1 天"
    const val NEXT_PERIOD = "下一次经期"
    const val NEXT_PERIOD_SUPPORTING = "记录后自动预测日期"
    const val CYCLE_LENGTH = "周期长度"
    const val CYCLE_LENGTH_SUPPORTING = "满两次记录后自动累计"

    const val DECK_FIRST = "第 01 次"
    const val DECK_TODAY = "今天"
    const val DECK_CAPTION = "记录越多，这本册子越厚。"
    const val DECK_FLOW_HINT = "经期天数"

    const val RING_CENTER_LABEL = "等待第一次记录"
    const val RING_UNIT = "第 1 个周期"

    val RING_LEGEND = listOf(
        CyclePhase.MENSTRATION to "经期",
        CyclePhase.FOLLICULAR to "卵泡期",
        CyclePhase.OVULATION to "排卵期",
        CyclePhase.LUTEAL to "黄体期"
    )
}

// ---------------------------------------------------------------------------
// 入口
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryEmptyDesignPreview(
    variant: String,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val wash = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
    // 整页底的暖色洗光（与正式页同一套）：顶栏用 M3 自带的不透明容器色，洗光到标题栏下缘为止
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(wash, Color.Transparent),
                        center = Offset(size.width / 2f, 0f),
                        radius = size.width * 1.05f
                    )
                )
            }
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            // 顶栏/底栏各自消费系统栏 inset（与正式页 + 宿主的布局关系一致）
            contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            topBar = { HistoryPreviewTopBar(scrollBehavior) },
            bottomBar = {
                PeriodBottomNavigation(
                    currentTopLevel = Screen.Calendar,
                    onNavigate = {}
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (variant.lowercase(Locale.ROOT)) {
                    "b", "deck" -> DeckEmptyState(modifier = Modifier.fillMaxSize())
                    "c", "ring" -> RingEmptyState(modifier = Modifier.fillMaxSize())
                    "d", "aplus", "a+" -> TimelineStackedEmptyState(modifier = Modifier.fillMaxSize())
                    "e", "lean" -> TimelineStackedLeanEmptyState(modifier = Modifier.fillMaxSize())
                    "f", "min" -> TimelineStackedHeadlineOnlyEmptyState(modifier = Modifier.fillMaxSize())
                    else -> TimelineEmptyState(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HistoryPreviewTopBar(scrollBehavior: TopAppBarScrollBehavior) {
    LargeFlexibleTopAppBar(
        title = {
            Text(
                text = stringResource(R.string.history_title),
                modifier = Modifier.semantics { heading() }
            )
        },
        subtitle = {
            Text(
                text = stringResource(R.string.history_large_sub),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        navigationIcon = {
            IconButton(onClick = {}) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.history_back)
                )
            }
        },
        actions = {
            IconButton(onClick = {}) {
                Icon(
                    imageVector = Icons.Rounded.EditCalendar,
                    contentDescription = stringResource(R.string.history_backfill_action)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        scrollBehavior = scrollBehavior
    )
}

// ---------------------------------------------------------------------------
// A. 时间轴：把"将来会出现的列表"先画出来
// ---------------------------------------------------------------------------

@Composable
private fun TimelineEmptyState(modifier: Modifier = Modifier) {
    TimelineEmptyBody(modifier = modifier, withPages = false)
}

/** A+：A 的信息结构 + B 的叠页质感（「一本记录册的第一页」） */
@Composable
private fun TimelineStackedEmptyState(modifier: Modifier = Modifier) {
    TimelineEmptyBody(modifier = modifier, withPages = true, showEyebrow = true, showBody = true)
}

/** e：A+ 去掉正文，只留 eyebrow + 两行标题（叠页卡片不动） */
@Composable
private fun TimelineStackedLeanEmptyState(modifier: Modifier = Modifier) {
    TimelineEmptyBody(modifier = modifier, withPages = true, showEyebrow = true, showBody = false)
}

/** f：A+ 只留标题（eyebrow 与正文都收掉） */
@Composable
private fun TimelineStackedHeadlineOnlyEmptyState(modifier: Modifier = Modifier) {
    TimelineEmptyBody(modifier = modifier, withPages = true, showEyebrow = false, showBody = false)
}

@Composable
private fun TimelineEmptyBody(
    modifier: Modifier,
    withPages: Boolean,
    showEyebrow: Boolean = true,
    showBody: Boolean = true
) {
    val entered = rememberEnterProgress()
    val sizing = rememberSizingScale()
    EmptyStateLayout(modifier = modifier) {
        if (showEyebrow) {
            Eyebrow(text = EmptyCopy.EYEBROW)
        }
        EmptyHeadline(title = EmptyCopy.TITLE_A, accent = EmptyCopy.TITLE_A_ACCENT)
        if (showBody) {
            Spacer(modifier = Modifier.height(12.dp))
            EmptyBodyText(text = EmptyCopy.BODY_A)
        }
        Spacer(modifier = Modifier.height(if (showBody) 26.dp else 30.dp))
        if (withPages) {
            LedgerWithPages(entered = entered, sizing = sizing)
        } else {
            TimelineLedger(entered = entered, sizing = sizing)
        }
        Spacer(modifier = Modifier.height(26.dp))
        EmptyPrimaryCta()
        EmptySecondaryCta()
    }
}

@Composable
private fun LedgerWithPages(
    entered: Float,
    sizing: Float,
    modifier: Modifier = Modifier
) {
    val luteal = phaseData(CyclePhase.LUTEAL)
    val ovulation = phaseData(CyclePhase.OVULATION)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    rotationZ = -2.4f * entered
                    translationY = 10.dp.toPx() * entered
                }
                .clip(RoundedCornerShape(32.dp))
                .background(luteal.container)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    rotationZ = 1.3f * entered
                    translationY = 5.dp.toPx() * entered
                }
                .clip(RoundedCornerShape(32.dp))
                .background(ovulation.container)
        )
        TimelineLedger(entered = entered, sizing = sizing)
    }
}

@Composable
private fun TimelineLedger(
    entered: Float,
    sizing: Float,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]
    val dateLabel = remember(today, locale) {
        "今天 · " + today.format(DateTimeFormatter.ofPattern("M月d日", locale))
    }
    val accent = MaterialTheme.colorScheme.primary
    val connector = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entered
                translationY = (1f - entered) * 24.dp.toPx()
            },
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp)
        ) {
            TimelineAnchorRow(
                dateLabel = dateLabel,
                dayOfMonth = today.dayOfMonth,
                accent = accent,
                connector = connector,
                sizing = sizing
            )
            TimelineGhostRow(
                title = EmptyCopy.NEXT_PERIOD,
                supporting = EmptyCopy.NEXT_PERIOD_SUPPORTING,
                icon = Icons.Rounded.CalendarMonth,
                sizing = sizing,
                showConnector = true
            )
            TimelineGhostRow(
                title = EmptyCopy.CYCLE_LENGTH,
                supporting = EmptyCopy.CYCLE_LENGTH_SUPPORTING,
                icon = Icons.Rounded.Insights,
                sizing = sizing,
                showConnector = false
            )
        }
    }
}

@Composable
private fun TimelineAnchorRow(
    dateLabel: String,
    dayOfMonth: Int,
    accent: Color,
    connector: Color,
    sizing: Float,
    modifier: Modifier = Modifier
) {
    val anchorSize = TimelineAnchorSize * sizing
    val innerSize = (TimelineAnchorSize - 12.dp) * sizing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(TimelineNodeColumnWidth * sizing)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(anchorSize)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.24f),
                                    accent.copy(alpha = 0f)
                                ),
                                center = center,
                                radius = size.minDimension / 2f
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(innerSize),
                    shape = CircleShape,
                    color = accent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = dayOfMonth.toString(),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .width(TimelineRailWidth)
                    .weight(1f)
                    .padding(top = 4.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.55f), connector)
                        ),
                        shape = CircleShape
                    )
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 10.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = EmptyCopy.TODAY_CHIP,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = EmptyCopy.TODAY_SUPPORTING,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun TimelineGhostRow(
    title: String,
    supporting: String,
    icon: ImageVector,
    sizing: Float,
    showConnector: Boolean,
    modifier: Modifier = Modifier
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    val ghostSize = TimelineGhostSize * sizing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier
                .width(TimelineNodeColumnWidth * sizing)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(ghostSize)
                    .drawBehind {
                        drawCircle(
                            color = outline,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(5.dp.toPx(), 4.dp.toPx())
                                )
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp * sizing)
                )
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(top = 4.dp)
                        .drawBehind {
                            drawLine(
                                color = outline,
                                start = Offset(size.width / 2f, 0f),
                                end = Offset(size.width / 2f, size.height),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(5.dp.toPx(), 6.dp.toPx())
                                )
                            )
                        }
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = if (showConnector) 20.dp else 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

private val TimelineNodeColumnWidth: Dp = 56.dp
private val TimelineAnchorSize: Dp = 56.dp
private val TimelineGhostSize: Dp = 38.dp
private val TimelineRailWidth: Dp = 3.dp

// ---------------------------------------------------------------------------
// B. 记录册：卡片叠 + 弹簧扇形展开
// ---------------------------------------------------------------------------

@Composable
private fun DeckEmptyState(modifier: Modifier = Modifier) {
    val entered = rememberEnterProgress()
    val today = LocalDate.now()
    val locale = LocalConfiguration.current.locales[0]
    val dateLabel = remember(today, locale) {
        today.format(DateTimeFormatter.ofPattern("M月d日", locale))
    }
    val weekday = remember(today, locale) {
        today.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
    }
    EmptyStateLayout(modifier = modifier) {
        Eyebrow(text = EmptyCopy.EYEBROW)
        EmptyHeadline(title = EmptyCopy.TITLE_B, accent = EmptyCopy.TITLE_B_ACCENT)
        Spacer(modifier = Modifier.height(12.dp))
        EmptyBodyText(text = EmptyCopy.BODY_B)
        Spacer(modifier = Modifier.height(8.dp))
        DeckStack(entered = entered, dateLabel = dateLabel, weekday = weekday)
        Text(
            text = EmptyCopy.DECK_CAPTION,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        EmptyPrimaryCta()
        EmptySecondaryCta()
    }
}

@Composable
private fun DeckStack(
    entered: Float,
    dateLabel: String,
    weekday: String,
    modifier: Modifier = Modifier
) {
    val luteal = phaseData(CyclePhase.LUTEAL)
    val ovulation = phaseData(CyclePhase.OVULATION)
    val primary = MaterialTheme.colorScheme.primary

    val fontScale = LocalDensity.current.fontScale
    val cardHeight = DeckCardHeight * fontScale.coerceIn(1f, 1.6f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = cardHeight + 76.dp),
        contentAlignment = Alignment.Center
    ) {
        DeckPage(
            color = luteal.container,
            barColor = luteal.onContainer,
            rotation = -7f * entered,
            offsetX = (-10).dp * entered,
            offsetY = 22.dp * entered,
            cardHeight = cardHeight
        )
        DeckPage(
            color = ovulation.container,
            barColor = ovulation.onContainer,
            rotation = 5f * entered,
            offsetX = 10.dp * entered,
            offsetY = 10.dp * entered,
            cardHeight = cardHeight
        )
        DeckFrontCard(
            dateLabel = dateLabel,
            weekday = weekday,
            surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow,
            borderColor = primary.copy(alpha = 0.45f),
            cardHeight = cardHeight,
            modifier = Modifier.graphicsLayer {
                translationY = (1f - entered) * 30.dp.toPx()
                rotationZ = -4f * (1f - entered)
            }
        )
    }
}

@Composable
private fun DeckPage(
    color: Color,
    barColor: Color,
    rotation: Float,
    offsetX: Dp,
    offsetY: Dp,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(DeckCardWidth)
            .height(cardHeight)
            .offset(x = offsetX, y = offsetY)
            .rotate(rotation)
            .clip(DeckCardShape)
            .background(color)
            .padding(horizontal = 24.dp, vertical = 26.dp)
            .clearAndSetSemantics {}
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .width(76.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(barColor.copy(alpha = 0.22f))
            )
            Box(
                Modifier
                    .fillMaxWidth(0.7f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(barColor.copy(alpha = 0.16f))
            )
            Box(
                Modifier
                    .fillMaxWidth(0.45f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(barColor.copy(alpha = 0.13f))
            )
        }
    }
}

@Composable
private fun DeckFrontCard(
    dateLabel: String,
    weekday: String,
    surfaceColor: Color,
    borderColor: Color,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .width(DeckCardWidth)
            .height(cardHeight),
        shape = DeckCardShape,
        color = surfaceColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .dashedRoundedBorder(color = borderColor, radius = DeckCardRadius)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = EmptyCopy.DECK_FIRST,
                        style = AppType.eyebrow(),
                        color = primary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = EmptyCopy.DECK_TODAY,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        letterSpacing = (-0.6).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$weekday · 从这里开始记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { index ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == 0) {
                                        primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = EmptyCopy.DECK_FLOW_HINT,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private val DeckCardWidth: Dp = 292.dp
private val DeckCardHeight: Dp = 216.dp
private val DeckCardRadius: Dp = 32.dp
private val DeckCardShape = RoundedCornerShape(DeckCardRadius)

// ---------------------------------------------------------------------------
// C. 周期环：四相位色环
// ---------------------------------------------------------------------------

@Composable
private fun RingEmptyState(modifier: Modifier = Modifier) {
    val entered = rememberEnterProgress()
    EmptyStateLayout(modifier = modifier) {
        Eyebrow(text = EmptyCopy.EYEBROW)
        EmptyHeadline(title = EmptyCopy.TITLE_C, accent = EmptyCopy.TITLE_C_ACCENT)
        Spacer(modifier = Modifier.height(12.dp))
        EmptyBodyText(text = EmptyCopy.BODY_C)
        Spacer(modifier = Modifier.height(22.dp))
        PhaseRing(entered = entered)
        Spacer(modifier = Modifier.height(18.dp))
        PhaseLegend()
        Spacer(modifier = Modifier.height(26.dp))
        EmptyPrimaryCta()
        EmptySecondaryCta()
    }
}

@Composable
private fun PhaseRing(
    entered: Float,
    modifier: Modifier = Modifier
) {
    val phaseColors = EmptyCopy.RING_LEGEND.map { (phase, _) -> phaseData(phase).accent }
    Box(
        modifier = modifier
            .size(PhaseRingSize)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            phaseColors.first().copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.62f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = PhaseRingStroke.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f
            )
            val arcSize = Size(diameter, diameter)
            val gap = 9f
            val sweep = 90f - gap
            phaseColors.forEachIndexed { index, color ->
                val progress = ((entered - index * 0.08f) / 0.7f).coerceIn(0f, 1f)
                drawArc(
                    color = color,
                    startAngle = -90f + index * 90f + gap / 2f,
                    sweepAngle = sweep * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = EmptyCopy.RING_UNIT,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "01",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 62.sp,
                    lineHeight = 64.sp,
                    letterSpacing = (-2).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = EmptyCopy.RING_CENTER_LABEL,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PhaseLegend(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmptyCopy.RING_LEGEND.forEach { (phase, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(phaseData(phase).accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private val PhaseRingSize: Dp = 248.dp
private val PhaseRingStroke: Dp = 22.dp

// ---------------------------------------------------------------------------
// 共用件
// ---------------------------------------------------------------------------

@Composable
private fun EmptyStateLayout(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

@Composable
private fun Eyebrow(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 18.dp, height = 2.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = AppType.eyebrow(),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun EmptyHeadline(
    title: String,
    accent: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            append(title)
            append("\n")
            withStyle(SpanStyle(color = primary)) { append(accent) }
        },
        style = AppType.historyPageTitle(34.sp),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
private fun EmptyBodyText(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.widthIn(max = 340.dp)
    )
}

@Composable
private fun EmptyPrimaryCta(modifier: Modifier = Modifier) {
    Button(
        onClick = {},
        shape = CircleShape,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.home_cta_record),
            style = AppType.flowCta()
        )
    }
}

@Composable
private fun EmptySecondaryCta(modifier: Modifier = Modifier) {
    TextButton(
        onClick = {},
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.EditCalendar,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.history_backfill_empty_action))
    }
}

@Composable
private fun rememberSizingScale(): Float = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)

@Composable
private fun rememberEnterProgress(): Float {
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(
        targetValue = if (entered || reducedMotion) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 0)
        } else {
            spring(
                dampingRatio = 0.8f,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "emptyStateEnter"
    )
    return progress
}

private fun Modifier.dashedRoundedBorder(
    color: Color,
    radius: Dp,
    strokeWidth: Dp = 1.5.dp
): Modifier = drawBehind {
    val stroke = strokeWidth.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(11.dp.toPx(), 8.dp.toPx())
            )
        )
    )
}

// ---------------------------------------------------------------------------
// Android Studio @Preview（浅 / 深各一张）
// ---------------------------------------------------------------------------

@Preview(
    name = "A · 时间轴 · 浅色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun TimelineLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        HistoryEmptyDesignPreview(variant = "a")
    }
}

@Preview(
    name = "A · 时间轴 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun TimelineDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryEmptyDesignPreview(variant = "a")
    }
}

@Preview(
    name = "A+ · 时间轴 + 叠页 · 浅色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun TimelineStackedLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        HistoryEmptyDesignPreview(variant = "d")
    }
}

@Preview(
    name = "A+ · 时间轴 + 叠页 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun TimelineStackedDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryEmptyDesignPreview(variant = "d")
    }
}

@Preview(
    name = "E · A+ 去正文 · 浅色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun TimelineStackedLeanLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        HistoryEmptyDesignPreview(variant = "e")
    }
}

@Preview(
    name = "E · A+ 去正文 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun TimelineStackedLeanDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryEmptyDesignPreview(variant = "e")
    }
}

@Preview(
    name = "F · A+ 只留标题 · 浅色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun TimelineStackedHeadlineOnlyLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        HistoryEmptyDesignPreview(variant = "f")
    }
}

@Preview(
    name = "F · A+ 只留标题 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun TimelineStackedHeadlineOnlyDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryEmptyDesignPreview(variant = "f")
    }
}

@Preview(
    name = "B · 记录册 · 浅色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun DeckLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        HistoryEmptyDesignPreview(variant = "b")
    }
}

@Preview(
    name = "B · 记录册 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun DeckDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryEmptyDesignPreview(variant = "b")
    }
}

@Preview(
    name = "C · 周期环 · 浅色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun RingLightPreview() {
    PeriodVibeTheme(darkTheme = false) {
        HistoryEmptyDesignPreview(variant = "c")
    }
}

@Preview(
    name = "C · 周期环 · 深色",
    widthDp = 393,
    heightDp = 970,
    showBackground = true
)
@Composable
private fun RingDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryEmptyDesignPreview(variant = "c")
    }
}
