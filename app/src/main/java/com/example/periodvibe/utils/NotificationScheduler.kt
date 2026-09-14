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
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val cycleRepository: CycleRepository,
    private val predictionEngine: CyclePredictionEngine
) {
    /** 便于测试替换；生产环境默认使用真实 AlarmScheduler */
    internal var alarmScheduler: AlarmScheduler = AlarmScheduler(context)

    suspend fun rescheduleAllNotifications() {
        withContext(Dispatchers.IO) {
            try {
                val settings = settingsRepository.getSettingsSync()
                if (settings != null && settings.notificationEnabled) {
                    val cycles = cycleRepository.getAllCyclesOnce()
                    // 每日记录提醒不依赖周期数据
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
        prediction: Prediction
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

    private suspend fun scheduleOvulationNotification(settings: Settings, prediction: Prediction) {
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

    /** 换卫生用品提醒：经期窗口内每天重复提醒。 */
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

    /** 每日记录提醒：每天固定时间提醒记录身体状态（不依赖周期）。 */
    private suspend fun scheduleMissedLog(settings: Settings) {
        if (!settings.missedLogNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.MISSED_LOG)
            return
        }
        try {
            val now = LocalDateTime.now()
            // 从今天起每天滚动提醒（若今天时间已过则从明天开始）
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

    /** 经期结束提醒：预计经期最后一天早上提醒记录结束。 */
    private suspend fun schedulePeriodEnd(settings: Settings, cycles: List<Cycle>, prediction: Prediction) {
        if (!settings.periodEndNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.PERIOD_END)
            return
        }
        try {
            val window = realPeriodWindow(cycles, prediction) ?: return
            val endDateTime = LocalDateTime.of(window.second, settings.notificationTime)
            scheduleOnceInFuture(
                NotificationType.PERIOD_END,
                endDateTime,
                context.getString(com.example.periodvibe.R.string.notif_period_end_title),
                if (settings.privacyModeEnabled) {
                    context.getString(com.example.periodvibe.R.string.notif_privacy_message)
                } else {
                    context.getString(com.example.periodvibe.R.string.notif_period_end_message)
                }
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** 预测来经期当天提醒：在预测的经期开始日早上提醒记录。 */
    private suspend fun schedulePeriodDue(settings: Settings, prediction: Prediction) {
        if (!settings.periodDueNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.PERIOD_DUE)
            return
        }
        try {
            val dueDateTime = LocalDateTime.of(prediction.nextPeriodStart, settings.notificationTime)
            scheduleOnceInFuture(
                NotificationType.PERIOD_DUE,
                dueDateTime,
                context.getString(com.example.periodvibe.R.string.notif_period_due_title),
                if (settings.privacyModeEnabled) {
                    context.getString(com.example.periodvibe.R.string.notif_privacy_message)
                } else {
                    context.getString(com.example.periodvibe.R.string.notif_period_due_message)
                }
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** 易孕窗口开始提醒：在预测易孕窗口首日提醒。 */
    private suspend fun scheduleFertileStart(settings: Settings, prediction: Prediction) {
        if (!settings.fertileStartNotificationEnabled) {
            alarmScheduler.cancel(NotificationType.FERTILE_START)
            return
        }
        try {
            val startDateTime = LocalDateTime.of(prediction.fertileWindow.start, settings.notificationTime)
            scheduleOnceInFuture(
                NotificationType.FERTILE_START,
                startDateTime,
                context.getString(com.example.periodvibe.R.string.notif_fertile_start_title),
                if (settings.privacyModeEnabled) {
                    context.getString(com.example.periodvibe.R.string.notif_privacy_message)
                } else {
                    context.getString(com.example.periodvibe.R.string.notif_fertile_start_message)
                }
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** 单次提醒：仅当时间在未来才调度，否则取消（避免历史过期闹钟）。 */
    private fun scheduleOnceInFuture(
        type: NotificationType,
        dateTime: LocalDateTime,
        title: String,
        message: String
    ) {
        if (dateTime.isAfter(LocalDateTime.now())) {
            alarmScheduler.schedule(type, dateTime, title, message)
        } else {
            alarmScheduler.cancel(type)
        }
    }

    /**
     * 确定"真实经期窗口"[start, end]：
     * - 有进行中周期：从 startDate 起预测经期长度天（真实经期优先于预测窗口）；
     * - 否则：预测窗口 [nextPeriodStart, nextPeriodEnd]。
     */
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
}