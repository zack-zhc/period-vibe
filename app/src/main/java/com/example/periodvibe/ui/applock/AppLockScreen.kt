package com.example.periodvibe.ui.applock

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.util.AppLockGuard
import kotlinx.coroutines.delay

/**
 * 沿 ContextWrapper 链向上查找 FragmentActivity。
 * 全屏 Modal（ModalBottomSheet）会包裹 ContextThemeWrapper，
 * LocalContext.current 不再是 Activity，直接强转会 ClassCastException。
 */
private fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is FragmentActivity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun AppLockScreen(
    onUnlock: () -> Unit,
    // 设置中的"生物识别解锁"开关（默认关闭，需用户手动开启）
    biometricEnabled: Boolean = false,
    viewModel: AppLockViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lockoutRemainingSeconds by viewModel.lockoutRemainingSeconds.collectAsStateWithLifecycle()
    val pin by viewModel.pin.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // 进入锁屏页时若残留 Unlocked（AppLock 的 ViewModel 可能被复用，携带上次解锁状态），
    // 重置为 Idle 显示 PIN 页，避免"自动锁定后被秒解"
    var staleUnlockedOnEntry by remember { mutableStateOf(uiState is AppLockUiState.Unlocked) }
    if (staleUnlockedOnEntry) {
        staleUnlockedOnEntry = false
        LaunchedEffect(Unit) {
            viewModel.resetToIdle()
        }
    }

    // 解锁跳转：仅当状态由"非解锁"变为"解锁"（本次会话内用户验证成功）才触发，
    // 排除进入时即残留 Unlocked 的情况
    var previousWasUnlocked by remember { mutableStateOf(uiState is AppLockUiState.Unlocked) }
    LaunchedEffect(uiState) {
        val unlockedNow = uiState is AppLockUiState.Unlocked
        if (unlockedNow && !previousWasUnlocked) {
            onUnlock()
        }
        previousWasUnlocked = unlockedNow
    }

    when (uiState) {
        is AppLockUiState.Unlocked -> {
            // 不做任何事：Unlocked 只用于触发 onUnlock（见上方 LaunchedEffect），
            // 残留状态已在进入时重置
        }
        else -> {
            // 设备是否支持生物识别（指纹等），组合期间不会变化
            val biometricAvailable = remember {
                BiometricManager.from(context.applicationContext).canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG
                ) == BiometricManager.BIOMETRIC_SUCCESS
            }

            // 自动弹生物识别：等 Activity 进入 RESUMED 后再弹，
            // 避免自动锁定（切后台）场景在 STOP 状态弹窗失败；取消后不重复弹，
            // 仅当再次回前台（生命周期重新进入 RESUMED）时才会重新弹出
            LaunchedEffect(biometricEnabled, biometricAvailable) {
                val activity = context.findFragmentActivity() ?: return@LaunchedEffect
                val shouldPrompt = AppLockGuard.shouldPromptBiometric(
                    biometricEnabled = biometricEnabled,
                    biometricAvailable = biometricAvailable,
                    hasPin = viewModel.hasPin(),
                    lockoutActive = viewModel.isLockoutActive()
                )
                if (shouldPrompt) {
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        viewModel.showBiometricPrompt(activity)
                    }
                }
            }

            // PIN 错误提示后自动清空，方便重新输入
            LaunchedEffect(uiState) {
                if (uiState is AppLockUiState.Error) {
                    delay(1200)
                    viewModel.clearError()
                    viewModel.onPinChange("")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.applock_enter_pin_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.pin_privacy_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(32.dp))
                PinDotRow(entered = pin.length)
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.height(24.dp)) {
                    if (lockoutRemainingSeconds > 0L) {
                        Text(
                            text = stringResource(R.string.applock_lockout_message, lockoutRemainingSeconds),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else if (uiState is AppLockUiState.Error) {
                        val error = uiState as AppLockUiState.Error
                        Text(
                            text = error.messageRes?.let { stringResource(it) } ?: error.message ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                PinKeyboard(
                    enabled = lockoutRemainingSeconds <= 0L,
                    onNumberClick = { digit ->
                        if (viewModel.pin.value.length < PIN_LENGTH) {
                            viewModel.onPinChange(viewModel.pin.value + digit)
                            // 输满 4 位自动校验
                            if (viewModel.pin.value.length == PIN_LENGTH) {
                                viewModel.onPinEntered()
                            }
                        }
                    },
                    onBackspaceClick = {
                        viewModel.onPinChange(viewModel.pin.value.dropLast(1))
                    }
                )

                // 手动触发生物识别（设置开启且设备支持时显示），锁定期间也可用（设备级验证，不受 PIN 倒计时限制）
                if (biometricEnabled && biometricAvailable) {
                    Spacer(modifier = Modifier.height(24.dp))
                    TextButton(
                        onClick = {
                            context.findFragmentActivity()?.let { activity ->
                                viewModel.showBiometricPrompt(activity)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.applock_unlock_with_fingerprint))
                    }
                }
            }
        }
    }
}
