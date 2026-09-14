package com.example.periodvibe.utils

import android.content.Context
import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.NotificationType
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.domain.prediction.CyclePredictionEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val cycleRepository: CycleRepository,
    private val predictionEngine: CyclePredictionEngine
) {
    private val alarmScheduler = AlarmScheduler(context)

    suspend fun rescheduleAllNotifications() {
        withContext(Dispatchers.IO) {
            try {
                val settings = settingsRepository.getSettingsSync()
                if (settings != null && settings.notificationEnabled) {
                    val cycles = cycleRepository.getAllCyclesOnce()
                    if (cycles.isNotEmpty()) {
                        val records = cycleRepository.getAllDailyRecordsOnce()
                        val prediction = predictionEngine.predict(cycles, records, settings)
                        if (prediction != null) {
                            schedulePeriodNotification(settings, prediction)
                            scheduleOvulationNotification(settings, prediction)
                        } else {
                            alarmScheduler.cancelAll()
                        }
                    } else {
                        alarmScheduler.cancelAll()
                    }
                } else {
                    alarmScheduler.cancelAll()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private suspend fun schedulePeriodNotification(
        settings: Settings,
        prediction: com.example.periodvibe.domain.model.Prediction
    ) {
        if (!settings.periodNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.PERIOD_START)
            return
        }

        try {
            val nextPeriodDate = prediction.nextPeriodStart
            val cycleLength = prediction.predictedCycleLength.coerceAtLeast(1)
            val now = LocalDateTime.now()

            var notificationDateTime = LocalDateTime.of(
                nextPeriodDate.minusDays(settings.notificationDaysBefore.toLong()),
                settings.notificationTime
            )

            // 预测的提醒时间已过（周期推迟/数据较旧）：顺延到下一个预测周期，而不是直接取消
            if (!notificationDateTime.isAfter(now)) {
                notificationDateTime = LocalDateTime.of(
                    nextPeriodDate.plusDays(cycleLength.toLong())
                        .minusDays(settings.notificationDaysBefore.toLong()),
                    settings.notificationTime
                )
            }

            if (notificationDateTime.isAfter(now)) {
                val message = if (settings.privacyModeEnabled) {
                    context.getString(com.example.periodvibe.R.string.notif_privacy_message)
                } else {
                    context.getString(com.example.periodvibe.R.string.notif_period_message, settings.notificationDaysBefore)
                }
                alarmScheduler.schedule(
                    NotificationType.PERIOD_START,
                    notificationDateTime,
                    context.getString(com.example.periodvibe.R.string.notif_period_title),
                    message
                )
            } else {
                alarmScheduler.cancel(NotificationType.PERIOD_START)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun scheduleOvulationNotification(
        settings: Settings,
        prediction: com.example.periodvibe.domain.model.Prediction
    ) {
        if (!settings.ovulationNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.OVULATION)
            return
        }

        try {
            val ovulationDate = prediction.ovulationDate
            val cycleLength = prediction.predictedCycleLength.coerceAtLeast(1)
            val now = LocalDateTime.now()

            var notificationDateTime = LocalDateTime.of(
                ovulationDate.minusDays(settings.ovulationNotificationDaysBefore.toLong()),
                settings.notificationTime
            )

            // 预测的提醒时间已过（周期推迟/数据较旧）：顺延到下一个预测周期，而不是直接取消
            if (!notificationDateTime.isAfter(now)) {
                val nextOvulationDate = ovulationDate.plusDays(cycleLength.toLong())
                notificationDateTime = LocalDateTime.of(
                    nextOvulationDate.minusDays(settings.ovulationNotificationDaysBefore.toLong()),
                    settings.notificationTime
                )
            }

            if (notificationDateTime.isAfter(now)) {
                val message = if (settings.privacyModeEnabled) {
                    context.getString(com.example.periodvibe.R.string.notif_privacy_message)
                } else {
                    context.getString(com.example.periodvibe.R.string.notif_ovulation_message)
                }
                alarmScheduler.schedule(
                    NotificationType.OVULATION,
                    notificationDateTime,
                    context.getString(com.example.periodvibe.R.string.notif_ovulation_title),
                    message
                )
            } else {
                alarmScheduler.cancel(NotificationType.OVULATION)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}