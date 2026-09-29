package com.example.periodvibe.ui.setup.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.example.periodvibe.R
import com.example.periodvibe.ui.setup.SetupMetrics
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.PI

// ============================================================================
// 实时预测环（design-preview/setup-apple-preview.html hero 同源）：
// 整圈 = 一个周期，品牌色弧段 = 经期占比；拖拽滑杆 / 选日期时由调用方每帧
// 重组驱动——反馈发生在交互中而非交互后（apple-design §1）。
// ============================================================================

/** 弧段圆头留缝（与预览稿 dash 减 6px 同源），换算为角度 */
private const val ARC_GAP_DP = 6f

@Composable
fun PredictionRing(
    cycleDays: Int,
    periodDays: Int,
    modifier: Modifier = Modifier,
    metrics: SetupMetrics = SetupMetrics.Default
) {
    val cs = MaterialTheme.colorScheme
    val trackColor = cs.onSurface.copy(alpha = 0.14f)
    val (daysScale, popDays) = rememberPopScale()
    val shownDays = cycleDays.toString()

    // 天数变化时弹一下（重组即变化，无需额外状态）
    LaunchedEffect(shownDays) { popDays(3.2f) }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(metrics.ringSize)) {
            val strokePx = metrics.ringStroke.toPx()
            val radius = size.minDimension / 2f - strokePx / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(color = trackColor, radius = radius, center = center, style = Stroke(strokePx))
            if (cycleDays > 0 && periodDays > 0) {
                val circumference = 2f * PI.toFloat() * radius
                // 留缝随环径等比缩放（预览 SVG 按 viewBox 等比缩放，dash 缝同比）
                val gapPx = ARC_GAP_DP.dp.toPx() * (size.minDimension / 104.dp.toPx())
                val gapDeg = (gapPx / circumference) * 360f
                val sweep = (periodDays.toFloat() / cycleDays * 360f - gapDeg).coerceAtLeast(0f)
                // 弧线边界内缩半个描边宽，使其中线半径与轨道圆一致（同心）；
                // drawArc 默认以整块画布为边界，半径会大半边描边而脱轨
                drawArc(
                    color = cs.primary,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(strokePx / 2f, strokePx / 2f),
                    size = androidx.compose.ui.geometry.Size(
                        size.width - strokePx,
                        size.height - strokePx
                    ),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = daysScale
                scaleY = daysScale
            }
        ) {
            Text(
                text = shownDays,
                fontSize = metrics.ringDaysFontSize,
                lineHeight = metrics.ringDaysLineHeight,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.02).em,
                color = cs.onSurface
            )
            Text(
                text = stringResource(R.string.setup_ring_unit),
                fontSize = metrics.ringLabelFontSize,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface.copy(alpha = 0.40f)
            )
        }
    }
}

/** 预测文案：下次经期日期 + 距今天数，随输入实时重算 */
@Composable
fun PredictionCopy(
    lastPeriodStart: LocalDate?,
    cycleDays: Int,
    periodDays: Int,
    modifier: Modifier = Modifier,
    metrics: SetupMetrics = SetupMetrics.Default
) {
    val cs = MaterialTheme.colorScheme
    val (nextScale, popNext) = rememberPopScale()
    val locale = LocalConfiguration.current.locales[0]
    val next = lastPeriodStart?.plusDays(cycleDays.toLong())
    val nextText = next?.let { formatSetupDate(it, locale) }
    LaunchedEffect(nextText) { if (nextText != null) popNext(3.2f) }

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.setup_hero_kicker),
            fontSize = metrics.heroKickerFontSize,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.04.em,
            color = cs.primary
        )
        Spacer(modifier = Modifier.size(5.dp))
        Text(
            text = nextText ?: stringResource(R.string.setup_hero_no_date),
            fontSize = metrics.heroNextFontSize,
            lineHeight = metrics.heroNextLineHeight,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.015).em,
            color = cs.onSurface.copy(alpha = if (nextText == null) 0.55f else 1f),
            modifier = Modifier.graphicsLayer {
                scaleX = nextScale
                scaleY = nextScale
            }
        )
        Spacer(modifier = Modifier.size(7.dp))
        val note = if (next == null) {
            stringResource(R.string.setup_hero_note_idle)
        } else {
            val diff = ChronoUnit.DAYS.between(LocalDate.now(), next)
            if (diff >= 0) {
                stringResource(R.string.setup_hero_note_days, diff.toInt(), periodDays)
            } else {
                stringResource(R.string.setup_hero_note_general)
            }
        }
        Text(
            text = note,
            fontSize = metrics.heroNoteFontSize,
            lineHeight = metrics.heroNoteLineHeight,
            color = cs.onSurface.copy(alpha = 0.62f)
        )
    }
}

/** 预测 Hero 卡：环 + 文案横排（iOS 分组卡面，度量随三机位变化） */
@Composable
fun PredictionHeroCard(
    lastPeriodStart: LocalDate?,
    cycleDays: Int,
    periodDays: Int,
    modifier: Modifier = Modifier,
    metrics: SetupMetrics = SetupMetrics.Default
) {
    Row(
        modifier = modifier.padding(
            horizontal = metrics.heroHPadding,
            vertical = metrics.heroVPadding
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(metrics.heroGap)
    ) {
        PredictionRing(
            cycleDays = cycleDays,
            periodDays = periodDays,
            metrics = metrics
        )
        PredictionCopy(
            lastPeriodStart = lastPeriodStart,
            cycleDays = cycleDays,
            periodDays = periodDays,
            metrics = metrics
        )
    }
}
