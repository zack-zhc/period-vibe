package com.example.periodvibe.ui.applock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.data.repository.SecurityRepository
import com.example.periodvibe.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PinSetupViewModel @Inject constructor(
    private val securityRepository: SecurityRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<PinSetupUiState>(PinSetupUiState.Idle)
    val uiState: StateFlow<PinSetupUiState> = _uiState.asStateFlow()

    private val _pin = MutableStateFlow("")
    val pin: StateFlow<String> = _pin.asStateFlow()
    private val _confirmPin = MutableStateFlow("")
    val confirmPin: StateFlow<String> = _confirmPin.asStateFlow()
    private val _verifyPin = MutableStateFlow("")
    val verifyPin: StateFlow<String> = _verifyPin.asStateFlow()

    fun onPinChange(newPin: String) {
        if (newPin.length <= 4) {
            _pin.value = newPin
        }
    }

    fun onConfirmPinChange(newPin: String) {
        if (newPin.length <= 4) {
            _confirmPin.value = newPin
        }
    }

    fun onVerifyPinChange(newPin: String) {
        if (newPin.length <= 4) {
            _verifyPin.value = newPin
        }
    }

    fun resetVerifyPin() {
        _verifyPin.value = ""
    }

    /** 验证当前 PIN（修改 PIN / 关闭应用锁场景），同步返回是否匹配 */
    fun verifyCurrentPin(): Boolean = securityRepository.getPin() == _verifyPin.value

    fun onSetPin() {
        if (_pin.value.length < 4) {
            android.util.Log.d("PinFlowDebug", "onSetPin: 拒绝（长度不足）")
            _uiState.value = PinSetupUiState.Error(com.example.periodvibe.R.string.pin_error_length)
            return
        }

        if (_pin.value != _confirmPin.value) {
            android.util.Log.d("PinFlowDebug", "onSetPin: 拒绝（两次不一致）→ Error + resetPin")
            _uiState.value = PinSetupUiState.Error(com.example.periodvibe.R.string.pin_error_mismatch)
            return
        }

        viewModelScope.launch {
            android.util.Log.d("PinFlowDebug", "onSetPin: 开始保存 PIN → appLockEnabled=true")
            _uiState.value = PinSetupUiState.Loading
            securityRepository.savePin(_pin.value)
            val currentSettings = settingsRepository.getSettingsSync()
            currentSettings?.let {
                val updatedSettings = it.copy(appLockEnabled = true)
                settingsRepository.updateSettings(updatedSettings)
            }
            android.util.Log.d("PinFlowDebug", "onSetPin: 保存完成 → uiState=PinSet")
            _uiState.value = PinSetupUiState.PinSet
        }
    }

    fun resetPin() {
        android.util.Log.d("PinFlowDebug", "resetPin: uiState=${_uiState.value::class.simpleName} → Idle，清空输入")
        _pin.value = ""
        _confirmPin.value = ""
        _uiState.value = PinSetupUiState.Idle
    }

    fun resetErrorState() {
        _uiState.value = PinSetupUiState.Idle
    }
}

sealed class PinSetupUiState {
    object Idle : PinSetupUiState()
    object Loading : PinSetupUiState()
    object PinSet : PinSetupUiState()
    data class Error(val messageRes: Int) : PinSetupUiState()
}
