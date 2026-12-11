package com.example.periodvibe.ui.statistics

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.DailyRecord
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StatisticsViewModelAggregationTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var getHistoryDataUseCase: GetHistoryDataUseCase
    private lateinit var saveRecordUseCase: SaveRecordUseCase
    private lateinit var notificationScheduler: NotificationScheduler

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        getHistoryDataUseCase = mockk()
        saveRecordUseCase = mockk(relaxed = true)
        notificationScheduler = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun periodRecords(start: LocalDate, count: Int): List<DailyRecord> =
        (0 until count).map { offset ->
            DailyRecord(
                id = offset.toLong(),
                date = start.plusDays(offset.toLong()),
                cycleId = 1,
                isPeriod = true
            )
        }

    private fun cycleWithRecords(
        id: Long,
        start: LocalDate,
        calculatedLength: Int?,
        storedLength: Int?,
        periodDays: Int
    ): CycleWithRecords = CycleWithRecords(
        cycle = Cycle(
            id = id,
            startDate = start,
            endDate = start.plusDays(4),
            cycleLength = storedLength,
            periodLength = periodDays,
            isCompleted = true
        ),
        records = periodRecords(start, periodDays),
        calculatedCycleLength = calculatedLength
    )

    @Test
    fun `统计状态把趋势点 均值 最值与症状记录原样汇总`() = runTest(dispatcher) {
        val d1 = LocalDate.of(2024, 1, 1)
        val d2 = d1.plusDays(26)
        val d3 = d2.plusDays(30)
        val d4 = d3.plusDays(34)
        val cycles = listOf(
            cycleWithRecords(1, d1, calculatedLength = 26, storedLength = null, periodDays = 4),
            cycleWithRecords(2, d2, calculatedLength = 30, storedLength = null, periodDays = 5),
            cycleWithRecords(3, d3, calculatedLength = 34, storedLength = null, periodDays = 6),
            cycleWithRecords(4, d4, calculatedLength = null, storedLength = 22, periodDays = 5)
        )
        val allRecords = cycles.flatMap { it.records }
        every { getHistoryDataUseCase() } returns flowOf(
            HistoryData(
                cycles = cycles,
                totalCycles = 4,
                hasData = true,
                avgCycleLength = 28,
                longestCycle = 34,
                shortestCycle = 22,
                avgPeriodLength = 5,
                dailyRecords = allRecords
            )
        )

        val viewModel = StatisticsViewModel(getHistoryDataUseCase, saveRecordUseCase, notificationScheduler)
        backgroundScope.launch { viewModel.statisticsData.collect {} }
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.statisticsData.value
        assertTrue(state is StatisticsUiState.Success)
        state as StatisticsUiState.Success
        assertEquals(4, state.validCycleCount)
        assertEquals(4, state.totalCycles)
        assertEquals(listOf(26, 30, 34, 22), state.trendPoints.map { it.cycleLength })
        assertEquals(listOf(d1, d2, d3, d4), state.trendPoints.map { it.startDate })
        assertEquals(28, state.avgCycleLength)
        assertEquals(34, state.longestCycle)
        assertEquals(22, state.shortestCycle)
        assertEquals(5, state.avgPeriodLength)
        assertEquals(allRecords, state.dailyRecords)
        assertEquals(28.0, state.statistics.averageCycleLength, 0.001)
        assertEquals(5.0, state.statistics.averagePeriodLength, 0.001)
        assertEquals(CycleStatistics.RegularityScore.REGULAR, state.statistics.regularityScore)
    }

    @Test
    fun `规律性依据趋势点变异系数 数据不足时趋势为空`() = runTest(dispatcher) {
        val d1 = LocalDate.of(2024, 1, 1)
        val d2 = d1.plusDays(28)
        every { getHistoryDataUseCase() } returns flowOf(
            HistoryData(
                cycles = listOf(
                    cycleWithRecords(1, d1, calculatedLength = 28, storedLength = null, periodDays = 5),
                    cycleWithRecords(2, d2, calculatedLength = null, storedLength = 30, periodDays = 5)
                ),
                totalCycles = 2,
                hasData = true
            )
        )

        val viewModel = StatisticsViewModel(getHistoryDataUseCase, saveRecordUseCase, notificationScheduler)
        backgroundScope.launch { viewModel.statisticsData.collect {} }
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.statisticsData.value as StatisticsUiState.Success
        assertEquals(2, state.validCycleCount)
        assertEquals(2, state.trendPoints.size)
        assertEquals(29.0, state.statistics.averageCycleLength, 0.001)
        assertEquals(
            CycleStatistics.RegularityScore.VERY_REGULAR,
            state.statistics.regularityScore
        )
    }

    @Test
    fun `只有一条周期时趋势点不足且规律性按单点处理`() = runTest(dispatcher) {
        every { getHistoryDataUseCase() } returns flowOf(
            HistoryData(
                cycles = listOf(
                    cycleWithRecords(
                        1,
                        LocalDate.of(2024, 1, 1),
                        calculatedLength = null,
                        storedLength = 28,
                        periodDays = 5
                    )
                ),
                totalCycles = 1,
                hasData = true
            )
        )

        val viewModel = StatisticsViewModel(getHistoryDataUseCase, saveRecordUseCase, notificationScheduler)
        backgroundScope.launch { viewModel.statisticsData.collect {} }
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.statisticsData.value as StatisticsUiState.Success
        assertEquals(1, state.validCycleCount)
        assertEquals(1, state.trendPoints.size)
        assertEquals(CycleStatistics.RegularityScore.VERY_REGULAR, state.statistics.regularityScore)
    }
}
