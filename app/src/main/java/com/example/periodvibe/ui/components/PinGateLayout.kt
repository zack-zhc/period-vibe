package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
 *
 * @param fillHeight **满高**态（手机贴屏抽屉：竖屏 / 横屏矮窗，与记录抽屉同档）：
 *   表头 + 键盘作为**一整块竖直居中**——只按内容包裹会让它贴在卡顶、下面留一大片空玻璃，
 *   而上下拉开（键盘沉底）又会让点阵与键盘之间空得不像一组。
 *   要求父级高度有界（满高抽屉即是）；高度无界时与包裹态一致。
 */
@Composable
fun PinGateLayout(
    horizontal: Boolean,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
    head: @Composable (horizontal: Boolean) -> Unit,
    keyboard: @Composable () -> Unit
) {
    if (horizontal) {
        // 横排：满高档（横屏贴屏抽屉与竖屏同档）时整行在卡内竖直居中；
        // 包裹档（平板 form sheet 等）仍是紧凑的一行
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) { head(true) }
                keyboard()
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
            // 满高档：整块（表头 + 点阵 + 键盘）在卡内竖直居中，上下留白均分
            verticalArrangement = if (fillHeight) Arrangement.Center else Arrangement.Top
        ) {
            head(false)
            Spacer(modifier = Modifier.height(16.dp))
            keyboard()
        }
    }
}
