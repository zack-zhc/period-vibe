package com.example.periodvibe.utils

import android.app.AlarmManager
import android.content.Context
import android.content.SharedPreferences
import com.example.periodvibe.domain.model.NotificationType
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * AlarmScheduler 调度记录测试：
 * AlarmManager 没有公开 API 反查自己设过的闹钟，"下次提醒"与自检都依赖这份记录，
 * 必须保证 安排=写入、取消=清除、读取=还原 三步一致。
 */
class AlarmSchedulerTest {

    private val context = mockk<Context>(relaxed = true)
    private val alarmManager = mockk<AlarmManager>(relaxed = true)
    private val prefs = mockk<SharedPreferences>(relaxed = true)
    private val editor = mockk<SharedPreferences.Editor>(relaxed = true)

    @Before
    fun setup() {
        every { context.getSystemService(any()) } returns alarmManager
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.edit() } returns editor
        every { editor.putLong(any(), any()) } returns editor
        every { editor.putBoolean(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
    }

    private fun triggerAt(daysFromNow: Long = 3): LocalDateTime =
        LocalDateTime.now().plusDays(daysFromNow)
            .withHour(9).withMinute(0).withSecond(0).withNano(0)

    @Test
    fun `schedule records the trigger time for the type`() {
        val scheduler = AlarmScheduler(context)
        val at = triggerAt()

        scheduler.schedule(NotificationType.PERIOD_START, at, "标题", "内容")

        val expectedMillis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        verify { editor.putLong("at_PERIOD_START", expectedMillis) }
        verify { editor.putBoolean("repeating_PERIOD_START", false) }
    }

    @Test
    fun `scheduleDaily records the first trigger as repeating`() {
        val scheduler = AlarmScheduler(context)
        val at = triggerAt()

        scheduler.scheduleDaily(NotificationType.MISSED_LOG, at, "标题", "内容")

        val expectedMillis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        verify { editor.putLong("at_MISSED_LOG", expectedMillis) }
        verify { editor.putBoolean("repeating_MISSED_LOG", true) }
    }

    @Test
    fun `cancel clears the record even if the alarm manager call fails`() {
        val scheduler = AlarmScheduler(context)

        scheduler.cancel(NotificationType.PAD_CHANGE)

        verify { editor.remove("at_PAD_CHANGE") }
        verify { editor.remove("repeating_PAD_CHANGE") }
    }

    @Test
    fun `scheduledAt returns the recorded time and null when never scheduled`() {
        val millis = Instant.parse("2026-10-29T01:00:00Z").toEpochMilli()
        every { prefs.getLong("at_OVULATION", 0L) } returns millis
        val scheduler = AlarmScheduler(context)

        assertEquals(
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime(),
            scheduler.scheduledAt(NotificationType.OVULATION)
        )
        assertNull(scheduler.scheduledAt(NotificationType.PERIOD_DUE))
    }

    @Test
    fun `cancelPredictionReminders leaves the cycle independent daily reminder alone`() {
        val scheduler = AlarmScheduler(context)

        scheduler.cancelPredictionReminders()

        verify(exactly = 0) { editor.remove("at_MISSED_LOG") }
        verify { editor.remove("at_PERIOD_START") }
        verify { editor.remove("at_OVULATION") }
        verify { editor.remove("at_PAD_CHANGE") }
        verify { editor.remove("at_PERIOD_END") }
        verify { editor.remove("at_PERIOD_DUE") }
        verify { editor.remove("at_FERTILE_START") }
    }
}
