package com.example.periodvibe.ui.calendar

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.periodvibe.R
import com.example.periodvibe.ui.theme.PillShape

// 结束周期确认对话框（破坏性操作二次确认；首页与日历页共用）
@Composable
fun EndCycleConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.cal_end_cycle),
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.cal_end_cycle_message),
                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = PillShape
            ) {
                Text(stringResource(R.string.cal_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cal_cancel))
            }
        }
    )
}
