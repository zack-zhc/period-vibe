package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// ============================================================================
// 确认对话框（M3 Expressive）：取代原 iOS 玻璃警示框（IosConfirmAlert）。
//
// - 表面：`surfaceContainerHigh` + 主题 `extraLarge` 圆角（Expressive 的大圆角）
// - 标题：`headlineSmall`；正文：`bodyMedium` + `onSurfaceVariant`
// - 动作：M3 `TextButton`（确认在右）；破坏性动作改用 `error` 字色，
//   但文案本身写明后果——不靠颜色单独传达语义
// - 语义：`AlertDialog` 自带 role=dialog、焦点陷阱、返回键与外点关闭
// ============================================================================

/**
 * 只有"确认 / 取消"两档的阻断式对话框。
 *
 * @param destructive 破坏性动作（清空数据 / 忘记 PIN）：确认按钮走 error 字色
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    // onSurfaceVariant 现在是不透明 tone 30：落在 surfaceContainerHigh 上约 6.6:1，
                    // 已是正文级对比度，直接走语义角色即可（旧实现是 60% 墨色，只有 3.2:1）
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (content != null) {
                    content()
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            ) {
                Text(text = confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = cancelText)
            }
        },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp
    )
}
