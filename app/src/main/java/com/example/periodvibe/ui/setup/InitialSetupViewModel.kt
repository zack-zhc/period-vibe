package com.example.periodvibe.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.R
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.usecase.SaveInitialSetupUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class InitialSetupViewModel @Inject constructor(
    private val saveInitialSetupUseCase: SaveInitialSetupUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _setupData = MutableStateFlow(InitialSetupData())
    val setupData: StateFlow<InitialSetupData> = _setupData.asStateFlow()

    private val _onComplete = MutableStateFlow(false)
    val onComplete: StateFlow<Boolean> = _onComplete.asStateFlow()

    /** 提交中：CTA 禁用 + 显示进度，防重复提交（审查报告必改 4）。 */
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    /** 一次性错误（写库失败），由页面展示并提供"再试一次"路径。 */
    private val _error = MutableStateFlow<Int?>(null)
    val error: StateFlow<Int?> = _error.asStateFlow()

    fun updateLastPeriodStartDate(date: LocalDate) {
        // 防御性校验：上次经期开始不可能在未来。
        // UI 的 selectableDates 已限制可选日期，这里兜住其它入口/进程恢复的脏数据。
        if (date <= LocalDate.now()) {
            _setupData.value = _setupData.value.copy(lastPeriodStartDate = date)
        }
    }

    fun clearLastPeriodStartDate() {
        _setupData.value = _setupData.value.copy(lastPeriodStartDate = null)
    }

    fun updateCycleLength(length: Int) {
        if (length in SetupLimits.CYCLE_RANGE) {
            _setupData.value = _setupData.value.copy(cycleLength = length)
        }
    }

    fun updatePeriodLength(length: Int) {
        if (length in SetupLimits.PERIOD_RANGE) {
            _setupData.value = _setupData.value.copy(periodLength = length)
        }
    }

    fun onComplete() {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _error.value = null
            val data = _setupData.value
            if (!data.isValid()) {
                // 滑杆已经限定区间，正常不可达；保持与写库失败同一条恢复路径
                _error.value = R.string.setup_save_failed
                _isSaving.value = false
                return@launch
            }
            runCatching {
                saveInitialSetupUseCase(
                    lastPeriodStartDate = data.lastPeriodStartDate,
                    cycleLength = data.cycleLength,
                    periodLength = data.periodLength,
                    autoCalculateCycle = !data.hasCycleOrPeriodData()
                )
            }.onSuccess {
                _onComplete.value = true
            }.onFailure {
                _error.value = R.string.setup_save_failed
            }
            _isSaving.value = false
        }
    }

    fun skip() {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            _error.value = null
            runCatching { settingsRepository.setAutoCalculateCycle(true) }
                .onSuccess { _onComplete.value = true }
                .onFailure { _error.value = R.string.setup_save_failed }
            _isSaving.value = false
        }
    }
}
