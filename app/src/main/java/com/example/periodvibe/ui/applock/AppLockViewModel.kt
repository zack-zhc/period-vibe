package com.example.periodvibe.ui.applock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.data.repository.SecurityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppLockViewModel @Inject constructor(
    private val securityRepository: SecurityRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<AppLockUiState>(AppLockUiState.Idle)

    // 锁定倒计时（秒），0 表示未在锁定中
    private val _lockoutRemainingSeconds = MutableStateFlow(0L)

    private val _pin = MutableStateFlow("")

    val screenState: StateFlow<AppLockScreenState> =
        combine(_uiState, _lockoutRemainingSeconds, _pin) { uiState, lockoutRemainingSeconds, pin ->
            AppLockScreenState(
                uiState = uiState,
                lockoutRemainingSeconds = lockoutRemainingSeconds,
                pin = pin
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            AppLockScreenState(
                uiState = _uiState.value,
                lockoutRemainingSeconds = _lockoutRemainingSeconds.value,
                pin = _pin.value
            )
        )

    val currentUiState: AppLockUiState get() = _uiState.value
    val currentPin: String get() = _pin.value

    private var lockoutTickerJob: Job? = null

    fun onPinChange(newPin: String) {
        _pin.value = newPin
    }

    fun onPinEntered() {
        viewModelScope.launch {
            // 锁定期间忽略输入
            if (securityRepository.getLockoutRemainingMillis() > 0) return@launch
            val storedPin = securityRepository.getPin()
            if (_pin.value == storedPin) {
                securityRepository.resetFailedAttempts()
                _uiState.value = AppLockUiState.Unlocked
            } else {
                securityRepository.recordFailedAttempt()
                _uiState.value = AppLockUiState.Error(messageRes = com.example.periodvibe.R.string.applock_wrong_pin)
                startLockoutTicker()
            }
        }
    }

    private fun startLockoutTicker() {
        lockoutTickerJob?.cancel()
        lockoutTickerJob = viewModelScope.launch {
            while (true) {
                val remainingMillis = securityRepository.getLockoutRemainingMillis()
                _lockoutRemainingSeconds.value = (remainingMillis + 999L) / 1000L
                if (remainingMillis <= 0L) {
                    _lockoutRemainingSeconds.value = 0L
                    break
                }
                delay(1000)
            }
        }
    }

    fun clearError() {
        _uiState.value = AppLockUiState.Idle
    }

    /** 重置为初始状态（进入锁屏页时调用，防止复用旧 ViewModel 的 Unlocked 残留导致自动解锁） */
    fun resetToIdle() {
        _uiState.value = AppLockUiState.Idle
        _pin.value = ""
    }

    fun hasPin(): Boolean {
        return securityRepository.hasPin()
    }

    /** 是否处于失败锁定倒计时（同步查询，用于进入锁屏页时判断是否自动弹生物识别） */
    fun isLockoutActive(): Boolean {
        return securityRepository.getLockoutRemainingMillis() > 0L
    }

    fun setPin(newPin: String) {
        securityRepository.savePin(newPin)
    }

    /**
     * 设备是否可用生物识别（指纹等）。
     * 仅检查生物识别本身，不包含 DEVICE_CREDENTIAL：
     * 设备刚解锁时系统凭证会秒过，导致锁屏一闪而过，因此只使用生物识别验证。
     */
    fun isBiometricAvailable(activity: FragmentActivity): Boolean {
        return BiometricManager.from(activity).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun showBiometricPrompt(activity: FragmentActivity) {
        // 防重复弹出：自动弹出与手动点击可能重叠
        if (biometricPromptActive) return
        biometricPromptActive = true
        val executor = ContextCompat.getMainExecutor(activity)
        val biometricManager = BiometricManager.from(activity)

        when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(context.getString(com.example.periodvibe.R.string.applock_biometric_title))
                    .setSubtitle(context.getString(com.example.periodvibe.R.string.applock_biometric_subtitle))
                    .setNegativeButtonText(context.getString(com.example.periodvibe.R.string.applock_biometric_negative))
                    .build()

                val biometricPrompt = BiometricPrompt(activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            biometricPromptActive = false
                            _uiState.value = AppLockUiState.Unlocked
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            super.onAuthenticationError(errorCode, errString)
                            biometricPromptActive = false
                            // 用户主动取消（如点击"使用 PIN 码"）不算错误
                            if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                                errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                                errorCode == BiometricPrompt.ERROR_CANCELED
                            ) {
                                _uiState.value = AppLockUiState.Idle
                                return
                            }
                            _uiState.value = AppLockUiState.Error(message = errString.toString())
                        }

                        override fun onAuthenticationFailed() {
                            super.onAuthenticationFailed()
                            _uiState.value = AppLockUiState.Error(messageRes = com.example.periodvibe.R.string.applock_auth_failed)
                        }
                    })

                biometricPrompt.authenticate(promptInfo)
            }
            else -> {
                // Biometric not available, fallback to PIN
                biometricPromptActive = false
            }
        }
    }

    private var biometricPromptActive = false
}

sealed class AppLockUiState {
    object Idle : AppLockUiState()
    object Unlocked : AppLockUiState()

    /** messageRes 优先（本应用文案，语言切换后自动更新）；message 为系统提供的错误文案 */
    data class Error(
        val messageRes: Int? = null,
        val message: String? = null
    ) : AppLockUiState()
}

data class AppLockScreenState(
    val uiState: AppLockUiState = AppLockUiState.Idle,
    val lockoutRemainingSeconds: Long = 0L,
    val pin: String = ""
)
