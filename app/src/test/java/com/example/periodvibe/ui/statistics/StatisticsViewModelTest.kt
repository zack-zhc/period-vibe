package com.example.periodvibe.ui.statistics

import app.cash.turbine.test
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.domain.usecase.GetHistoryDataUseCase
import com.example.periodvibe.domain.usecase.HistoryData
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.utils.NotificationScheduler
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StatisticsViewModelTest {

    private lateinit var getHistoryDataUseCase: GetHistoryDataUseCase
    // 空态"去记录"抽屉新增的两条依赖：本测试只验统计状态机，保存路径不打桩
    private lateinit var saveRecordUseCase: SaveRecordUseCase
    private lateinit var notificationScheduler: NotificationScheduler
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        getHistoryDataUseCase = mockk()
        saveRecordUseCase = mockk(relaxed = true)
        notificationScheduler = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun cycleWithLength(
        id: Long,
        startDate: LocalDate,
        length: Int?
    ) = CycleWithRecords(
        cycle = Cycle(
            id = id,
            startDate = startDate,
            endDate = null,
            cycleLength = null,
            periodLength = 5
        ),
        records = emptyList(),
        calculatedCycleLength = length
    )

    @Test
    fun `有数据时映射为 Success 且趋势点升序、剔除进行中周期`() = runTest {
        val base = LocalDate.of(2026, 3, 1)
        val dailyRecords = listOf(
            DailyRecord(
                date = base,
                cycleId = 1,
                isPeriod = true,
                symptoms = setOf(Symptom.CRAMPS),
                mood = Mood.HAPPY
            ),
            DailyRecord(date = base.plusDays(1), cycleId = 1, isPeriod = true)
        )
        every { getHistoryDataUseCase() } returns flowOf(
            HistoryData(
                cycles = listOf(
                    cycleWithLength(3, base.plusDays(58), null),   // 进行中，无长度
                    cycleWithLength(2, base.plusDays(30), 28),
                    cycleWithLength(1, base, 30)
                ),
                totalCycles = 3,
                hasData = true,
                avgCycleLength = 29,
                longestCycle = 30,
                shortestCycle = 28,
                avgPeriodLength = 5,
                dailyRecords = dailyRecords
            )
        )

        StatisticsViewModel(getHistoryDataUseCase, saveRecordUseCase, notificationScheduler).statisticsData.test {
            // StateFlow 首个发射是初始 Loading 态，先消费再推进协程
            assertEquals(StatisticsUiState.Loading, awaitItem())
            dispatcher.scheduler.advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is StatisticsUiState.Success)
            state as StatisticsUiState.Success
            assertEquals(2, state.trendPoints.size)
            assertEquals(base, state.trendPoints[0].startDate)
            assertEquals(base.plusDays(30), state.trendPoints[1].startDate)
            assertEquals(2, state.validCycleCount)
            assertEquals(3, state.totalCycles)
            assertTrue(state.hasData)
            // 均值按趋势点口径计算：(30 + 28) / 2 = 29.0
            assertEquals(29.0, state.statistics.averageCycleLength, 0.001)
            // 症状/情绪统计所需的扁平记录列表原样透传
            assertEquals(dailyRecords, state.dailyRecords)
        }
    }

    @Test
    fun `空数据时 hasData 为 false`() = runTest {
        every { getHistoryDataUseCase() } returns flowOf(
            HistoryData(
                cycles = emptyList(),
                totalCycles = 0,
                hasData = false
            )
        )

        StatisticsViewModel(getHistoryDataUseCase, saveRecordUseCase, notificationScheduler).statisticsData.test {
            assertEquals(StatisticsUiState.Loading, awaitItem())
            dispatcher.scheduler.advanceUntilIdle()
            val state = awaitItem()
            assertTrue(state is StatisticsUiState.Success)
            state as StatisticsUiState.Success
            assertFalse(state.hasData)
            assertEquals(0, state.trendPoints.size)
            assertEquals(0, state.statistics.totalCycles)
        }
    }
}
