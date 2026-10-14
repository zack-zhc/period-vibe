package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// ============================================================================
// PIN 界面三件套的外层布局族（此前三屏各一份手抄）：
// - PinGateLayout：横屏矮高度"左表头右键盘"一行放尽 / 其余纵向堆叠的容器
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
