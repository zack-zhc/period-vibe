package com.example.periodvibe.ui.calendar

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.IosConfirmAlert

// 结束周期确认对话框（破坏性操作二次确认；首页与日历页共用）
@Composable
fun EndCycleConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    IosConfirmAlert(
        title = stringResource(R.string.cal_end_cycle),
        message = stringResource(R.string.cal_end_cycle_message),
        confirmText = stringResource(R.string.cal_confirm),
        cancelText = stringResource(R.string.cal_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
