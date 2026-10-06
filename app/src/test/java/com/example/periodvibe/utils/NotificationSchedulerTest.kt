package com.example.periodvibe.utils

import android.content.Context
import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.NotificationType
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.domain.prediction.CyclePredictionEngine
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class NotificationSchedulerTest {

    private lateinit var context: Context
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var cycleRepository: CycleRepository
    private lateinit var predictionEngine: CyclePredictionEngine
    private lateinit var alarmScheduler: AlarmScheduler
    private lateinit var scheduler: NotificationScheduler

    private var today = LocalDate.now()

    @Before
    fun setup() {
        context = mockk(relaxed = true)
        // 让 AlarmScheduler 构造时的 getSystemService 返回一个 mock AlarmManager，避免空强转崩溃
        val alarmManager = mockk<android.app.AlarmManager>(relaxed = true)
        io.mockk.every { context.getSystemService(any()) } returns alarmManager
        settingsRepository = mockk(relaxed = true)
        cycleRepository = mockk(relaxed = true)
        predictionEngine = mockk(relaxed = true)
        alarmScheduler = mockk(relaxed = true)
        scheduler = NotificationScheduler(context, settingsRepository, cycleRepository, predictionEngine)
        scheduler.alarmScheduler = alarmScheduler
    }

    private fun settings(
        notificationEnabled: Boolean = true,
        padChange: Boolean = false,
        missedLog: Boolean = false,
        periodEnd: Boolean = false,
        periodDue: Boolean = false,
        fertileStart: Boolean = false
    ): Settings {
        return Settings(
            notificationEnabled = notificationEnabled,
            notificationTime = java.time.LocalTime.of(9, 0),
            padChangeNotificationEnabled = padChange,
            missedLogNotificationEnabled = missedLog,
            periodEndNotificationEnabled = periodEnd,
            periodDueNotificationEnabled = periodDue,
            fertileStartNotificationEnabled = fertileStart
        )
    }

    private fun futurePrediction(offsetDays: Long = 30): Prediction {
        val start = today.plusDays(offsetDays)
        return Prediction(
            nextPeriodStart = start,
            nextPeriodEnd = start.plusDays(5),
            ovulationDate = start.minusDays(14),
            ovulationWindow = start.minusDays(17)..start.minusDays(11),
            fertileWindow = start.minusDays(19)..start.minusDays(9),
            confidence = 0.7f,
            predictedCycleLength = 28,
            predictedPeriodLength = 5
        )
    }

    private fun activeCycle(startDate: LocalDate): Cycle {
        return Cycle(
            id = 1,
            startDate = startDate,
            endDate = null,
            cycleLength = null,
            periodLength = null,
            isCompleted = false
        )
    }

    @Test
    fun `total notification disabled cancels all`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(notificationEnabled = false)

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.cancelAll() }
    }

    @Test
    fun `missed log schedules daily when enabled`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(missedLog = true)
        coEvery { cycleRepository.getAllCyclesOnce() } returns emptyList()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.scheduleDaily(NotificationType.MISSED_LOG, any(), any(), any()) }
    }

    @Test
    fun `no cycle data does not cancel the daily reminder it just scheduled`() = runTest {
        // 回归：无周期数据时曾走 cancelAll()，把上一行刚安排好的每日记录提醒一起撤掉，
        // 表现为"提醒开关全开但从来不响"
        coEvery { settingsRepository.getSettingsSync() } returns settings(missedLog = true)
        coEvery { cycleRepository.getAllCyclesOnce() } returns emptyList()

        scheduler.rescheduleAllNotifications()

        coVerify(exactly = 0) { alarmScheduler.cancelAll() }
        coVerify(exactly = 0) { alarmScheduler.cancel(NotificationType.MISSED_LOG) }
        coVerify { alarmScheduler.cancelPredictionReminders() }
    }

    @Test
    fun `period reminder is scheduled before the predicted period`() = runTest {
        val cycle = activeCycle(today)
        coEvery { settingsRepository.getSettingsSync() } returns settings()
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(cycle)
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction()

        scheduler.rescheduleAllNotifications()

        // 默认提前 3 天：预测经期日 09:00 之前的提醒必须排上
        coVerify { alarmScheduler.schedule(NotificationType.PERIOD_START, any(), any(), any()) }
        coVerify(exactly = 0) { alarmScheduler.cancel(NotificationType.PERIOD_START) }
    }

    @Test
    fun `missed log is cancelled when disabled`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(missedLog = false)
        coEvery { cycleRepository.getAllCyclesOnce() } returns emptyList()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.cancel(NotificationType.MISSED_LOG) }
    }

    @Test
    fun `pad change schedules daily during active period window`() = runTest {
        val cycle = activeCycle(today)
        coEvery { settingsRepository.getSettingsSync() } returns settings(padChange = true)
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(cycle)
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.scheduleDaily(NotificationType.PAD_CHANGE, any(), any(), any()) }
    }

    @Test
    fun `pad change cancelled when period window already passed`() = runTest {
        // active cycle 起点远早于今天 → 经期窗口已结束 → 不应重复提醒
        val oldCycle = activeCycle(today.minusDays(60))
        coEvery { settingsRepository.getSettingsSync() } returns settings(padChange = true)
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(oldCycle)
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.cancel(NotificationType.PAD_CHANGE) }
    }

    @Test
    fun `period due schedules once at predicted start`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(periodDue = true)
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(activeCycle(today))
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.schedule(NotificationType.PERIOD_DUE, any(), any(), any()) }
    }

    @Test
    fun `fertile start schedules once at window start`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(fertileStart = true)
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(activeCycle(today))
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.schedule(NotificationType.FERTILE_START, any(), any(), any()) }
    }

    @Test
    fun `period end schedules once at window last day`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(periodEnd = true)
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(activeCycle(today))
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.schedule(NotificationType.PERIOD_END, any(), any(), any()) }
    }

    @Test
    fun `each disabled notification type is cancelled`() = runTest {
        clearMocks(alarmScheduler)
        coEvery { settingsRepository.getSettingsSync() } returns settings()
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(activeCycle(today))
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction()

        scheduler.rescheduleAllNotifications()

        // 所有默认关闭的新类型都应被 cancel
        coVerify { alarmScheduler.cancel(NotificationType.PAD_CHANGE) }
        coVerify { alarmScheduler.cancel(NotificationType.PERIOD_END) }
        coVerify { alarmScheduler.cancel(NotificationType.PERIOD_DUE) }
        coVerify { alarmScheduler.cancel(NotificationType.FERTILE_START) }
    }

    @Test
    fun `total disabled still cancels everything including daily reminder`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(notificationEnabled = false)
        coEvery { cycleRepository.getAllCyclesOnce() } returns emptyList()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.cancelAll() }
        coVerify(exactly = 0) { alarmScheduler.scheduleDaily(any(), any(), any(), any()) }
    }

    // ==================== 跨周期自动续排 ====================

    @Test
    fun `daily maintenance alarm is armed whenever reminders are on`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(missedLog = true)
        coEvery { cycleRepository.getAllCyclesOnce() } returns emptyList()

        scheduler.rescheduleAllNotifications()

        // 没有周期数据也要排：数据补齐后仍需每天重排
        coVerify { alarmScheduler.scheduleDailyReschedule() }
        coVerify(exactly = 0) { alarmScheduler.cancelDailyReschedule() }
    }

    @Test
    fun `daily maintenance alarm is cancelled when notifications are off`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(notificationEnabled = false)
        coEvery { cycleRepository.getAllCyclesOnce() } returns emptyList()

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.cancelDailyReschedule() }
    }

    @Test
    fun `stale prediction rolls the reminder forward to a future cycle`() = runTest {
        // 用户三个月没开应用：预测经期日停在 90 天前，只顺延一个周期仍然过期——
        // 提醒必须一路滚到未来，否则"下个周期自动提醒"断掉
        coEvery { settingsRepository.getSettingsSync() } returns settings()
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(activeCycle(today.minusDays(120)))
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction(offsetDays = -90)

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.schedule(NotificationType.PERIOD_START, any(), any(), any()) }
        coVerify(exactly = 0) { alarmScheduler.cancel(NotificationType.PERIOD_START) }
    }

    @Test
    fun `stale prediction rolls period due and fertile start forward too`() = runTest {
        coEvery { settingsRepository.getSettingsSync() } returns settings(
            periodDue = true,
            fertileStart = true
        )
        coEvery { cycleRepository.getAllCyclesOnce() } returns listOf(activeCycle(today.minusDays(120)))
        coEvery { cycleRepository.getAllDailyRecordsOnce() } returns emptyList()
        coEvery { predictionEngine.predict(any(), any(), any()) } returns futurePrediction(offsetDays = -90)

        scheduler.rescheduleAllNotifications()

        coVerify { alarmScheduler.schedule(NotificationType.PERIOD_DUE, any(), any(), any()) }
        coVerify { alarmScheduler.schedule(NotificationType.FERTILE_START, any(), any(), any()) }
    }
}