package com.example.periodvibe.ui.onboarding

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor() : ViewModel() {

    private val _onComplete = MutableStateFlow(false)
    val onComplete: StateFlow<Boolean> = _onComplete.asStateFlow()

    val pages = listOf(
        OnboardingPage(
            titleRes = com.example.periodvibe.R.string.onb_welcome_title,
            descriptionRes = com.example.periodvibe.R.string.onb_welcome_desc,
            iconRes = "calendar"
        ),
        OnboardingPage(
            titleRes = com.example.periodvibe.R.string.onb_prediction_title,
            descriptionRes = com.example.periodvibe.R.string.onb_prediction_desc,
            iconRes = "prediction"
        ),
        OnboardingPage(
            titleRes = com.example.periodvibe.R.string.onb_health_title,
            descriptionRes = com.example.periodvibe.R.string.onb_health_desc,
            iconRes = "health"
        ),
        OnboardingPage(
            titleRes = com.example.periodvibe.R.string.onb_reminder_title,
            descriptionRes = com.example.periodvibe.R.string.onb_reminder_desc,
            iconRes = "notification"
        )
    )

    /**
     * 完成/跳过只发导航事件；完成标记由 NavHost 的 onComplete 调
     * `MainViewModel.markOnboardingCompleted()` 写一次（同时更新 showOnboarding 流），
     * 避免"屏幕回调 + ViewModel"各写一遍。
     */
    fun onComplete() {
        _onComplete.value = true
    }
}
