package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.components.GlassButton
import com.example.periodvibe.ui.components.GlassButtonTone
import com.example.periodvibe.ui.components.GlassButtonVariant
import com.example.periodvibe.ui.components.LocalGlassButtonContentColor
import androidx.compose.foundation.layout.PaddingValues

// ============================================================================
// PIN 界面三件套的外层布局族（此前三屏各一份手抄）：
// - PinGateLayout：横屏矮高度"左表头右键盘"一行放尽 / 其余纵向堆叠的容器
// - PinCancelPill：取消胶囊（seg 轨道底 + 主色文字），锁屏竖排常客
// ============================================================================

/**
 * PIN 界面横竖排容器：
 * [horizontal] = 横屏矮高度（metrics.pinHorizontalLayout / 锁屏 gate 同款）——
 * 表头贴左占 weight、键盘贴右一行放尽，居中对齐变起始对齐；
 * 否则纵向堆叠居中。表头/键盘由调用方提供（PinSetupScreen 的 pinHead、
 * 设置验证 PIN 的 VerifyHead、锁屏的 gateHead 各自内容不同）。
 */
@Composable
fun PinGateLayout(
    horizontal: Boolean,
    head: @Composable (horizontal: Boolean) -> Unit,
    keyboard: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    if (horizontal) {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) { head(true) }
            keyboard()
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            head(false)
            Spacer(modifier = Modifier.height(16.dp))
            keyboard()
        }
    }
}

/** 取消胶囊：seg 轨道底 + 主色文字（预览 .pin-cancel；原三屏各一份同款） */
@Composable
fun PinCancelPill(
    text: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 取消胶囊 = 通用玻璃按钮的 Plain 主色档（seg 轨道色 wash、主色字）
    GlassButton(
        onClick = onCancel,
        variant = GlassButtonVariant.Plain,
        tone = GlassButtonTone.Accent,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        height = 44.dp,
        wash = extendedColors.segTrack,
        contentPadding = PaddingValues(0.dp),
        pressScale = 0.97f
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
            ),
            color = LocalGlassButtonContentColor.current,
            textAlign = TextAlign.Center
        )
    }
}
