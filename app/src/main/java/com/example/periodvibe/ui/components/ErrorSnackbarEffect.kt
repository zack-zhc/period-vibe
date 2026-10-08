package com.example.periodvibe.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource

// ============================================================================
// 错误 Snackbar 展示副作用（Home/History/Calendar 三屏同型样板的收敛）：
// errorMessageRes(@StringRes) 出现 → 解析文案 → 弹 Snackbar → consume。
// 资源 ID 经 stringResource 在窗口外解析，Dialog/语言重建场景文案不串语言。
// 参数收值不收流：收集职责留在各屏入口（collectAsStateWithLifecycle），
// 组件只消费 [errorMessageRes] 当前值。
// ============================================================================

@Composable
fun ErrorSnackbarEffect(
    errorMessageRes: Int?,
    snackbarHostState: SnackbarHostState,
    onConsumed: () -> Unit
) {
    val messageText = errorMessageRes?.let { stringResource(it) }
    LaunchedEffect(messageText) {
        messageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            onConsumed()
        }
    }
}
