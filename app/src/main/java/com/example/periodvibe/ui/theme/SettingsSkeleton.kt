package com.example.periodvibe.ui.theme

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 骨架占位块：带 shimmer 闪烁的圆角矩形，用于加载态占位。
 */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp
) {
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .graphicsLayer { this.alpha = alpha }
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f))
    )
}

/**
 * 设置主页面骨架屏：模拟分段列表项（图标 + 标题 + 箭头）+ 隐私信息卡。
 */
@Composable
fun SettingsSkeleton(
    itemCount: Int = 7,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AppSpacing.lg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs)) {
            repeat(itemCount) {
                SettingsItemSkeleton()
            }
        }
        Spacer(modifier = Modifier.height(AppSpacing.xl))
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
        )
        Spacer(modifier = Modifier.height(AppSpacing.lg))
        PrivacyCardSkeleton()
    }
}

@Composable
private fun SettingsItemSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        SkeletonBox(
            modifier = Modifier.size(24.dp),
            cornerRadius = 0.dp
        )
        SkeletonBox(
            modifier = Modifier
                .weight(1f)
                .height(18.dp)
        )
        SkeletonBox(modifier = Modifier.size(24.dp))
    }
}

/**
 * 设置子页面骨架屏：模拟若干分段列表项（图标 + 标题 + 开关占位）。
 */
@Composable
fun SettingsSubPageSkeleton(
    itemCount: Int = 4,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(AppSpacing.lg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xxs)) {
            repeat(itemCount) {
                SettingsItemSkeleton()
            }
        }
    }
}

@Composable
private fun PrivacyCardSkeleton() {
    androidx.compose.material3.Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.lg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            SkeletonBox(
                modifier = Modifier.size(40.dp),
                cornerRadius = 0.dp
            )
            SkeletonBox(
                modifier = Modifier
                    .weight(1f)
                    .height(16.dp)
            )
        }
    }
}
