package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.glass.FilledGlassWashAlpha
import com.example.periodvibe.ui.glass.GlassButton
import com.example.periodvibe.ui.glass.GlassButtonVariant
import com.example.periodvibe.ui.glass.LocalGlassButtonContentColor
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.PillShape

// ============================================================================
// 周期动作按钮：**全站只有这一套**。
//
// 首页 Hero 卡的动作槽、日历的选中日动作条、首页/分析的空态 CTA 都用这里的三件套，
// 于是"记录 / 编辑 / 开始周期 / 结束周期"在任何页面都是同一种长相——同一枚药丸、
// 同一档字号（15sp SemiBold）、同一个图标盒（18dp）、同一支配色。
// 高度由调用方按机位给（首页/日历 44、矮窗 38），宽度随文字走、不撑满容器：
// 撑满会把它读成"一条横幅"，而它其实是卡片里的一个动作。
// ============================================================================

/** 主操作：记录 / 编辑 / 开始周期（主色实底玻璃胶囊） */
@Composable
fun CyclePrimaryButton(
    label: String,
    icon: ImageVector,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * 在场度（0..1）：淡入 / 淡出**走这一档**，不要用 `Modifier.alpha` /
     * `graphicsLayer { alpha }` 淡化玻璃件（外层图层 alpha 会让 AGSL 玻璃的形状在过渡帧塌掉）。
     */
    presence: Float = 1f
) {
    GlassButton(
        onClick = onClick,
        variant = GlassButtonVariant.Filled,
        modifier = modifier,
        shape = PillShape,
        height = height,
        wash = MaterialTheme.colorScheme.primary.copy(alpha = FilledGlassWashAlpha),
        contentPadding = PaddingValues(horizontal = AppSpacing.lg),
        presence = presence
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LocalGlassButtonContentColor.current,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(AppSpacing.xs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
            fontWeight = FontWeight.SemiBold,
            color = LocalGlassButtonContentColor.current
        )
    }
}

/**
 * 次要动作：结束周期（浅红药丸 + 破坏性色文字）。
 *
 * 读得出是"收拾这一轮"，又不和主操作抢注意力；真正的误触拦截仍是点开后的二次确认框。
 */
@Composable
fun EndCycleChip(
    onClick: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
        contentColor = MaterialTheme.colorScheme.error,
        onClick = onClick,
        modifier = modifier.height(height)
    ) {
        // 包住文字即可（不 fillMaxWidth）：它是主操作旁边的次要药丸，
        // 撑满剩余宽度会读成"第二个主按钮"
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.cal_end_cycle),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = AppSpacing.lg)
            )
        }
    }
}

/**
 * 一行周期动作：主操作 [+ 结束周期（可选）]。
 *
 * 首页 Hero 卡与日历选中日动作条共用这一行，所以两处的排布、间距、先后顺序只有一份。
 *
 * @param showEndCycle 有没有活动周期可结束（没有就只出主操作，整行自然收窄成单枚）
 */
@Composable
fun CycleActionRow(
    primaryLabel: String,
    primaryIcon: ImageVector,
    onPrimaryClick: () -> Unit,
    showEndCycle: Boolean,
    onEndCycleClick: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CyclePrimaryButton(
            label = primaryLabel,
            icon = primaryIcon,
            height = height,
            onClick = onPrimaryClick
        )
        if (showEndCycle) {
            EndCycleChip(onClick = onEndCycleClick, height = height)
        }
    }
}
