package com.example.periodvibe.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.theme.HomeCardShape
import com.example.periodvibe.ui.theme.cardBorderStroke

// 获取怀孕几率信息（中性表述：受孕期/非受孕期）
data class PregnancyInfo(
    val isFertile: Boolean,
    val labelRes: Int
)

fun getPregnancyInfo(currentPhase: CyclePhase): PregnancyInfo {
    return when (currentPhase) {
        CyclePhase.OVULATION, CyclePhase.FERTILE ->
            PregnancyInfo(isFertile = true, labelRes = R.string.home_pregnancy_fertile)
        else ->
            PregnancyInfo(isFertile = false, labelRes = R.string.home_pregnancy_not_fertile)
    }
}

// 获取今日贴士（按阶段从 string-array 中随机取一条，返回资源 ID 数组由组合侧解析）
fun getTodayTipResArray(phase: CyclePhase): Int {
    return when (phase) {
        CyclePhase.MENSTRATION -> R.array.home_tips_menstruation
        CyclePhase.FOLLICULAR -> R.array.home_tips_follicular
        CyclePhase.OVULATION -> R.array.home_tips_ovulation
        CyclePhase.FERTILE -> R.array.home_tips_fertile
        CyclePhase.LUTEAL -> R.array.home_tips_luteal
        CyclePhase.SAFE -> R.array.home_tips_safe
    }
}

// 内容宽度达到该值时 tile 双栏并排，否则竖排全宽（避免窄屏/英文长文案被挤压）
private val TwoColumnMinWidth = 500.dp

// 合并信息卡片：下一阶段 + 受孕状态 + 今日贴士
@Composable
fun CombinedInfoCard(
    phase: CyclePhase,
    nextPhaseName: String = "",
    daysUntilNextPhase: Int = 0,
    modifier: Modifier = Modifier
) {
    val pregnancyInfo = getPregnancyInfo(phase)
    // 同阶段内贴士保持稳定，避免重组时随机跳变
    val tipsArray = stringArrayResource(getTodayTipResArray(phase))
    val todayTip = remember(phase, tipsArray) { tipsArray.random() }

    Card(
        modifier = modifier,
        shape = HomeCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = cardBorderStroke()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 上半：两栏信息 tile（宽屏并排，窄屏自动堆叠）
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (maxWidth >= TwoColumnMinWidth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (nextPhaseName.isNotEmpty()) {
                            NextPhaseInfoTile(
                                nextPhaseName = nextPhaseName,
                                daysUntilNextPhase = daysUntilNextPhase,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        PregnancyInfoTile(
                            isFertile = pregnancyInfo.isFertile,
                            labelRes = pregnancyInfo.labelRes,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (nextPhaseName.isNotEmpty()) {
                            NextPhaseInfoTile(
                                nextPhaseName = nextPhaseName,
                                daysUntilNextPhase = daysUntilNextPhase
                            )
                        }
                        PregnancyInfoTile(
                            isFertile = pregnancyInfo.isFertile,
                            labelRes = pregnancyInfo.labelRes
                        )
                    }
                }
            }

            // 分隔线
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // 今日贴士
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = stringResource(R.string.home_today_tip),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = todayTip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

@Composable
private fun NextPhaseInfoTile(
    nextPhaseName: String,
    daysUntilNextPhase: Int,
    modifier: Modifier = Modifier
) {
    InfoTile(
        icon = Icons.Rounded.EventRepeat,
        iconColor = MaterialTheme.colorScheme.primary,
        title = stringResource(R.string.home_next_phase),
        modifier = modifier,
        trailing = {
            DaysUntilPill(days = daysUntilNextPhase)
        }
    ) {
        Text(
            text = nextPhaseName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PregnancyInfoTile(
    isFertile: Boolean,
    labelRes: Int,
    modifier: Modifier = Modifier
) {
    InfoTile(
        icon = Icons.Rounded.BubbleChart,
        iconColor = MaterialTheme.colorScheme.tertiary,
        title = stringResource(R.string.home_pregnancy_status),
        containerColor = if (isFertile) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = modifier
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (isFertile) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DaysUntilPill(days: Int) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        contentColor = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(50),
        tonalElevation = 0.dp
    ) {
        Text(
            text = if (days == 0) {
                stringResource(R.string.cal_today)
            } else {
                stringResource(R.string.home_days_later, days)
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun InfoTile(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    trailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val tileShape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(containerColor)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = tileShape
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            trailing()
        }
        content()
    }
}

// 空状态功能预告卡片
@Composable
fun FeaturePreviewCard(
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = HomeCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = cardBorderStroke()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.home_feature_preview_title).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.5.sp
                )
            }

            // 功能列表
            FeatureItem(
                icon = Icons.Rounded.EventRepeat,
                title = stringResource(R.string.home_feature_prediction),
                description = stringResource(R.string.home_feature_prediction_desc)
            )
            FeatureItem(
                icon = Icons.Rounded.Lightbulb,
                title = stringResource(R.string.home_feature_tips),
                description = stringResource(R.string.home_feature_tips_desc)
            )
        }
    }
}

@Composable
private fun FeatureItem(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
