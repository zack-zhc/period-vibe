package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 引导流程（引导页 / 初始设置）共用的顶部动作行：左端可选「返回」，右端固定「跳过」。
 *
 * 两个页面各自摆放时，「跳过」的内缩不同（引导页 8/4dp，初始设置落在内容列 20/16dp 或
 * 平板 32dp 里），同一枚按钮在两页之间会横向差 ~12dp、纵向差 ~12dp，切换页面时明显跳位。
 * 这里把几何收成一份：跳过按钮的位置只由本组件决定，两个页面必须用它。
 *
 * @param skipLabel 「跳过」文案（各页字符串资源不同，由调用方传入）
 * @param onSkip 跳过回调
 * @param skipEnabled 提交中禁用跳过的页面传 false
 * @param onBack 非空时左端显示返回按钮（引导页非首页）；为空则左端留空
 * @param backContentDescription 返回按钮的无障碍描述
 */
@Composable
fun FlowTopActions(
    skipLabel: String,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    skipEnabled: Boolean = true,
    onBack: (() -> Unit)? = null,
    backContentDescription: String = ""
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = backContentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.weight(1f))
        TextButton(
            onClick = onSkip,
            enabled = skipEnabled,
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(text = skipLabel)
        }
    }
}
