package com.example.periodvibe.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope as lifecycleViewModelScope
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.NotificationType
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.utils.AlarmScheduler
import com.example.periodvibe.utils.NotificationManager
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeveloperOptionsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notificationScheduler: NotificationScheduler,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val notificationManager = NotificationManager(context)
    private val alarmScheduler = AlarmScheduler(context)
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // 玻璃效果档位（普通 / 通透）：本页是它唯一的入口，改完立刻落库，
    // MainActivity 的 collect 会把新基材注入全站玻璃件
    private val _glassEffect = MutableStateFlow(Settings.GlassEffect.REGULAR)
    val glassEffect: StateFlow<Settings.GlassEffect> = _glassEffect.asStateFlow()

    init {
        // 用 **androidx 的 viewModelScope**（onCleared 时取消）：本类自建的那个 scope 不随
        // ViewModel 取消，在里面长期收 Room Flow 会一直泄漏，每进一次本页多一份收集器
        lifecycleViewModelScope.launch {
            settingsRepository.getSettings().collect { settings ->
                settings?.let { _glassEffect.value = it.glassEffect }
            }
        }
    }

    fun setGlassEffect(effect: Settings.GlassEffect) {
        viewModelScope.launch {
            settingsRepository.getSettingsSync()?.let {
                settingsRepository.updateSettings(it.copy(glassEffect = effect))
            }
        }
    }

    fun sendTestNotification() {
        notificationManager.showNotification(
            context.getString(com.example.periodvibe.R.string.dev_test_notification_title),
            context.getString(com.example.periodvibe.R.string.dev_test_notification_message)
        )
    }

    fun sendTestPrivacyNotification() {
        viewModelScope.launch {
            val settings = settingsRepository.getSettingsSync()
            val isPrivacyMode = settings?.privacyModeEnabled ?: false
            notificationManager.showNotification(
                context.getString(com.example.periodvibe.R.string.notif_period_title),
                context.getString(com.example.periodvibe.R.string.notif_period_message_default),
                isPrivacyMode
            )
        }
    }

    fun sendTestDelayedNotification(seconds: Long = 10) {
        alarmScheduler.scheduleInSeconds(
            NotificationType.PERIOD_START,
            seconds,
            context.getString(com.example.periodvibe.R.string.dev_test_delayed_title),
            context.getString(com.example.periodvibe.R.string.dev_test_delayed_message, seconds)
        )
    }

    fun sendTestOvulationNotification(seconds: Long = 10) {
        alarmScheduler.scheduleInSeconds(
            NotificationType.OVULATION,
            seconds,
            context.getString(com.example.periodvibe.R.string.notif_ovulation_title),
            context.getString(com.example.periodvibe.R.string.notif_ovulation_message)
        )
    }

    fun rescheduleNotification() {
        viewModelScope.launch {
            notificationScheduler.rescheduleAllNotifications()
        }
    }

    fun togglePrivacyMode(enabled: Boolean) {
        viewModelScope.launch {
            val settings = settingsRepository.getSettingsSync()
            settings?.let {
                val updatedSettings = it.copy(privacyModeEnabled = enabled)
                settingsRepository.updateSettings(updatedSettings)
            }
        }
    }
}