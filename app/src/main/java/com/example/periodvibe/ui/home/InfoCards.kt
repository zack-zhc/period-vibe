package com.example.periodvibe.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.FeatureCardShape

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

// 空状态功能预告区（Material 3 Expressive）：eyebrow 小节标题 + 两张双色 tonal 卡
@Composable
fun FeaturePreviewCard(
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f

    // 两张功能卡双色区分：珊瑚粉（周期预测）与薰衣草（个性化贴士），呼应相位色体系
    val predictionContainer = scheme.surfaceContainer
    val predictionIconBg = scheme.primary.copy(alpha = 0.12f)
    val predictionIcon = scheme.primary
    val tipsContainer = if (isDark) {
        scheme.tertiaryContainer.copy(alpha = 0.5f)
    } else {
        scheme.tertiaryFixed.copy(alpha = 0.55f)
    }
    val tipsIconColor = if (isDark) scheme.onTertiaryContainer else scheme.onTertiaryFixedVariant
    val tipsIconBg = tipsIconColor.copy(alpha = 0.12f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        Text(
            text = stringResource(R.string.home_feature_preview_title).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(horizontal = AppSpacing.sm)
        )

        FeatureCard(
            icon = Icons.Rounded.CalendarMonth,
            title = stringResource(R.string.home_feature_prediction),
            description = stringResource(R.string.home_feature_prediction_desc),
            containerColor = predictionContainer,
            iconBgColor = predictionIconBg,
            iconColor = predictionIcon
        )
        FeatureCard(
            icon = Icons.Rounded.AutoAwesome,
            title = stringResource(R.string.home_feature_tips),
            description = stringResource(R.string.home_feature_tips_desc),
            containerColor = tipsContainer,
            iconBgColor = tipsIconBg,
            iconColor = tipsIconColor
        )
    }
}

// 单一功能预告 tonal 卡：tonal 底色 + 大圆角，无阴影（深度靠色层表达）
@Composable
private fun FeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
    containerColor: Color,
    iconBgColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = FeatureCardShape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md + AppSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 图标圆形容器：阶段色 tonal 底 + 阶段色图标
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
