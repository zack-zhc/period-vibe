package com.example.periodvibe.utils

import android.content.Context
import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.NotificationType
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.domain.prediction.CyclePredictionEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val cycleRepository: CycleRepository,
    private val predictionEngine: CyclePredictionEngine
) {
    internal var alarmScheduler: AlarmScheduler = AlarmScheduler(context)

    suspend fun rescheduleAllNotifications() {
        withContext(Dispatchers.IO) {
            try {
                val settings = settingsRepository.getSettingsSync()
                if (settings != null && settings.notificationEnabled) {
                    val cycles = cycleRepository.getAllCyclesOnce()
                    scheduleMissedLog(settings)
                    if (cycles.isNotEmpty()) {
                        val records = cycleRepository.getAllDailyRecordsOnce()
                        val prediction = predictionEngine.predict(cycles, records, settings)
                        if (prediction != null) {
                            schedulePeriodNotification(settings, prediction)
                            scheduleOvulationNotification(settings, prediction)
                            schedulePadChange(settings, cycles, prediction)
                            schedulePeriodEnd(settings, cycles, prediction)
                            schedulePeriodDue(settings, prediction)
                            scheduleFertileStart(settings, prediction)
                        } else {
                            alarmScheduler.cancelPredictionReminders()
                        }
                    } else {
                        alarmScheduler.cancelPredictionReminders()
                    }
                    alarmScheduler.scheduleDailyReschedule()
                } else {
                    alarmScheduler.cancelAll()
                    alarmScheduler.cancelDailyReschedule()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private suspend fun schedulePeriodNotification(
        settings: Settings,
        prediction: Prediction
    ) {
        if (!settings.periodNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.PERIOD_START)
            return
        }

        try {
            val nextPeriodDate = prediction.nextPeriodStart
            val cycleLength = prediction.predictedCycleLength.coerceAtLeast(1)

            val notificationDateTime = rollForwardToFuture(
                seedDate = nextPeriodDate.minusDays(settings.notificationDaysBefore.toLong()),
                time = settings.notificationTime,
                cycleLength = cycleLength
            )

            if (notificationDateTime != null) {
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

    private suspend fun scheduleOvulationNotification(settings: Settings, prediction: Prediction) {
        if (!settings.ovulationNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.OVULATION)
            return
        }

        try {
            val cycleLength = prediction.predictedCycleLength.coerceAtLeast(1)
            val notificationDateTime = rollForwardToFuture(
                seedDate = prediction.ovulationDate
                    .minusDays(settings.ovulationNotificationDaysBefore.toLong()),
                time = settings.notificationTime,
                cycleLength = cycleLength
            )

            if (notificationDateTime != null) {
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

    private suspend fun schedulePadChange(settings: Settings, cycles: List<Cycle>, prediction: Prediction) {
        if (!settings.padChangeNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.PAD_CHANGE)
            return
        }
        try {
            val window = realPeriodWindow(cycles, prediction) ?: return
            val start = window.first.max(LocalDate.now())
            if (start.isAfter(window.second)) {
                alarmScheduler.cancel(NotificationType.PAD_CHANGE)
                return
            }
            val startDateTime = LocalDateTime.of(start, settings.notificationTime)
            val title = context.getString(com.example.periodvibe.R.string.notif_pad_change_title)
            val message = if (settings.privacyModeEnabled) {
                context.getString(com.example.periodvibe.R.string.notif_privacy_message)
            } else {
                context.getString(com.example.periodvibe.R.string.notif_pad_change_message)
            }
            alarmScheduler.scheduleDaily(NotificationType.PAD_CHANGE, startDateTime, title, message)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun scheduleMissedLog(settings: Settings) {
        if (!settings.missedLogNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.MISSED_LOG)
            return
        }
        try {
            val now = LocalDateTime.now()
            val startDateTime = LocalDateTime.of(LocalDate.now(), settings.notificationTime)
                .let { if (it.isAfter(now)) it else it.plusDays(1) }
            val title = context.getString(com.example.periodvibe.R.string.notif_missed_log_title)
            val message = if (settings.privacyModeEnabled) {
                context.getString(com.example.periodvibe.R.string.notif_privacy_message)
            } else {
                context.getString(com.example.periodvibe.R.string.notif_missed_log_message)
            }
            alarmScheduler.scheduleDaily(NotificationType.MISSED_LOG, startDateTime, title, message)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun schedulePeriodEnd(settings: Settings, cycles: List<Cycle>, prediction: Prediction) {
        if (!settings.periodEndNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.PERIOD_END)
            return
        }
        try {
            val window = realPeriodWindow(cycles, prediction) ?: return
            scheduleRollingOnce(
                NotificationType.PERIOD_END,
                seedDate = window.second,
                settings = settings,
                prediction = prediction,
                title = context.getString(com.example.periodvibe.R.string.notif_period_end_title),
                message = if (settings.privacyModeEnabled) {
                    context.getString(com.example.periodvibe.R.string.notif_privacy_message)
                } else {
                    context.getString(com.example.periodvibe.R.string.notif_period_end_message)
                }
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun schedulePeriodDue(settings: Settings, prediction: Prediction) {
        if (!settings.periodDueNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.PERIOD_DUE)
            return
        }
        try {
            scheduleRollingOnce(
                NotificationType.PERIOD_DUE,
                seedDate = prediction.nextPeriodStart,
                settings = settings,
                prediction = prediction,
                title = context.getString(com.example.periodvibe.R.string.notif_period_due_title),
                message = if (settings.privacyModeEnabled) {
                    context.getString(com.example.periodvibe.R.string.notif_privacy_message)
                } else {
                    context.getString(com.example.periodvibe.R.string.notif_period_due_message)
                }
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun scheduleFertileStart(settings: Settings, prediction: Prediction) {
        if (!settings.fertileStartNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.FERTILE_START)
            return
        }
        try {
            scheduleRollingOnce(
                NotificationType.FERTILE_START,
                seedDate = prediction.fertileWindow.start,
                settings = settings,
                prediction = prediction,
                title = context.getString(com.example.periodvibe.R.string.notif_fertile_start_title),
                message = if (settings.privacyModeEnabled) {
                    context.getString(com.example.periodvibe.R.string.notif_privacy_message)
                } else {
                    context.getString(com.example.periodvibe.R.string.notif_fertile_start_message)
                }
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun scheduleRollingOnce(
        type: NotificationType,
        seedDate: LocalDate,
        settings: Settings,
        prediction: Prediction,
        title: String,
        message: String
    ) {
        val at = rollForwardToFuture(
            seedDate = seedDate,
            time = settings.notificationTime,
            cycleLength = prediction.predictedCycleLength.coerceAtLeast(1)
        )
        if (at != null) {
            alarmScheduler.schedule(type, at, title, message)
        } else {
            alarmScheduler.cancel(type)
        }
    }

    private fun rollForwardToFuture(
        seedDate: LocalDate,
        time: LocalTime,
        cycleLength: Int,
        now: LocalDateTime = LocalDateTime.now(),
        maxRolls: Int = MAX_ROLL_FORWARD_CYCLES
    ): LocalDateTime? {
        var candidate = LocalDateTime.of(seedDate, time)
        var rolls = 0
        while (!candidate.isAfter(now) && rolls < maxRolls) {
            candidate = candidate.plusDays(cycleLength.toLong())
            rolls++
        }
        return candidate.takeIf { it.isAfter(now) }
    }

    private fun realPeriodWindow(
        cycles: List<Cycle>,
        prediction: Prediction
    ): Pair<LocalDate, LocalDate>? {
        val active = cycles.firstOrNull { it.isCurrentCycle }
        if (active != null) {
            val periodLength = prediction.predictedPeriodLength
            val start = active.startDate
            val end = start.plusDays((periodLength - 1).toLong())
            return start to end
        }
        return prediction.nextPeriodStart to prediction.nextPeriodEnd
    }

    private fun LocalDate.max(other: LocalDate): LocalDate =
        if (this.isAfter(other)) this else other

    private companion object {
        const val MAX_ROLL_FORWARD_CYCLES = 24
    }
}