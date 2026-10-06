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
    /** 便于测试替换；生产环境默认使用真实 AlarmScheduler */
    internal var alarmScheduler: AlarmScheduler = AlarmScheduler(context)

    suspend fun rescheduleAllNotifications() {
        withContext(Dispatchers.IO) {
            try {
                val settings = settingsRepository.getSettingsSync()
                if (settings != null && settings.notificationEnabled) {
                    val cycles = cycleRepository.getAllCyclesOnce()
                    // 每日记录提醒不依赖周期数据，先安排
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
                            // 只撤依赖预测的类型：cancelAll 会把上面刚安排好的每日记录提醒也撤掉
                            alarmScheduler.cancelPredictionReminders()
                        }
                    } else {
                        // 无周期数据（新装 / 清空数据）：同上，保留每日记录提醒
                        alarmScheduler.cancelPredictionReminders()
                    }
                    // 每日维护闹钟：一次性提醒触发后不会自己续排，靠它每天重排一次，
                    // 用户几周不开应用也能收到下一个周期的提醒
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

            // 预测时刻已过（用户没记录新周期 / 数据较旧）时按周期长度向后滚动到未来：
            // 只顺延一次是不够的——长期不开应用会一路过期，"下个周期自动提醒"就断在这里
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

    /** 经期结束提醒：预计经期最后一天早上提醒记录结束（已过则滚到下一个周期的经期末）。 */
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

    /** 预测来经期当天提醒：在预测的经期开始日早上提醒记录。 */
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

    /** 易孕窗口开始提醒：在预测易孕窗口首日提醒。 */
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

    /**
     * 一次性提醒：把该周期的触发时刻按周期长度向后滚动到未来后调度；
     * 滚不到（极端配置）则取消。
     */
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

    /**
     * 把"某一周期的提醒时刻"按周期长度逐周期向后滚动，直到落在未来（最多 [maxRolls] 个周期）。
     *
     * 为什么不能只顺延一次：预测的下次经期基于最后一次记录的周期起点，用户长期不记录
     * （几周~几个月不开应用）时它会一直停在过去；只顺延一次仍然过期，提醒就此断掉。
     * 这里一路滚到未来，配合每日维护闹钟（[AlarmScheduler.scheduleDailyReschedule]）
     * 就得到"下个周期自动提醒"。
     */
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

    private companion object {
        /**
         * 向后滚动的最多周期数（24 个周期 ≈ 2 年）：防止异常数据（周期长度极小/预测日期
         * 极旧）下无限循环，滚不到未来就放弃并取消该提醒。
         */
        const val MAX_ROLL_FORWARD_CYCLES = 24
    }
}