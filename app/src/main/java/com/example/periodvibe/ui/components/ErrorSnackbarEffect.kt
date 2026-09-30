package com.example.periodvibe.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow

// ============================================================================
// 错误 Snackbar 展示副作用（Home/History/Calendar 三屏同型样板的收敛）：
// errorMessageRes(@StringRes) 出现 → 解析文案 → 弹 Snackbar → consume。
// 资源 ID 经 stringResource 在窗口外解析，Dialog/语言重建场景文案不串语言。
// ViewModel 侧保留各自 `_errorMessage: MutableStateFlow<Int?> + consumeError()`
// （各屏语义命名不同：consumeError 名称在调用点可读性更好）。
// ============================================================================

@Composable
fun ErrorSnackbarEffect(
    errorMessageRes: StateFlow<Int?>,
    snackbarHostState: SnackbarHostState,
    onConsumed: () -> Unit
) {
    val messageRes by errorMessageRes.collectAsStateWithLifecycle()
    val messageText = messageRes?.let { stringResource(it) }
    LaunchedEffect(messageText) {
        messageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            onConsumed()
        }
    }
}
