package com.example.periodvibe.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.utils.OnboardingManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val onboardingManager: OnboardingManager,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    
    private val _showOnboarding = MutableStateFlow<Boolean?>(null)
    val showOnboarding: StateFlow<Boolean?> = _showOnboarding.asStateFlow()

    init {
        checkOnboardingStatus()
    }

    private fun checkOnboardingStatus() {
        viewModelScope.launch {
            // 全新安装时数据库没有设置数据，先创建默认设置，
            // 否则导航逻辑会因为 settings 为 null 而一直停留在空白 Loading 页
            if (settingsRepository.getSettingsSync() == null) {
                settingsRepository.insertSettings(Settings())
            }
            _showOnboarding.value = onboardingManager.shouldShowOnboarding()
        }
    }
    
    fun markOnboardingCompleted() {
        viewModelScope.launch {
            onboardingManager.markOnboardingCompleted()
            _showOnboarding.value = false
        }
    }

    fun resetOnboarding(onComplete: () -> Unit) {
        // android.util.Log.d("MainViewModel", "resetOnboarding called")
        viewModelScope.launch {
            onboardingManager.resetOnboarding()
            // android.util.Log.d("MainViewModel", "Database reset complete")
            _showOnboarding.value = true
            // android.util.Log.d("MainViewModel", "showOnboarding set to true")
            onComplete()
            // android.util.Log.d("MainViewModel", "onComplete callback called")
        }
    }

    val settings: StateFlow<Settings?> = settingsRepository.getSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
