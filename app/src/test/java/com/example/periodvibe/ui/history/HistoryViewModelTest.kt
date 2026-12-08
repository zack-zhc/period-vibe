package com.example.periodvibe.ui.history

import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.PeriodEditError
import com.example.periodvibe.domain.model.PeriodEditException
import com.example.periodvibe.domain.usecase.BackfillPeriodUseCase
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.domain.usecase.GetHistoryDataUseCase
import com.example.periodvibe.domain.usecase.HistoryData
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.utils.NotificationScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HistoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var getHistoryDataUseCase: GetHistoryDataUseCase
    private lateinit var saveRecordUseCase: SaveRecordUseCase
    private lateinit var backfillPeriodUseCase: BackfillPeriodUseCase
    private lateinit var notificationScheduler: NotificationScheduler

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        getHistoryDataUseCase = mockk()
        saveRecordUseCase = mockk(relaxed = true)
        backfillPeriodUseCase = mockk(relaxed = true)
        notificationScheduler = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun cycleWithRecords(id: Long, start: LocalDate) = CycleWithRecords(
        cycle = Cycle(
            id = id,
            startDate = start,
            endDate = start.plusDays(4),
            cycleLength = 28,
            periodLength = 5,
            averageFlowLevel = FlowLevel.MEDIUM,
            isCompleted = true
        ),
        records = emptyList(),
        calculatedCycleLength = 28
    )

    private fun historyData(vararg starts: LocalDate): HistoryData {
        val cycles = starts.mapIndexed { index, start -> cycleWithRecords(index + 1L, start) }
        return HistoryData(
            cycles = cycles,
            totalCycles = cycles.size,
            hasData = cycles.isNotEmpty(),
            avgCycleLength = if (cycles.isEmpty()) null else 28,
            longestCycle = if (cycles.isEmpty()) null else 28,
            shortestCycle = if (cycles.isEmpty()) null else 28,
            avgPeriodLength = if (cycles.isEmpty()) null else 5
        )
    }

    private fun viewModel() = HistoryViewModel(
        getHistoryDataUseCase = getHistoryDataUseCase,
        saveRecordUseCase = saveRecordUseCase,
        backfillPeriodUseCase = backfillPeriodUseCase,
        notificationScheduler = notificationScheduler
    )

    @Test
    fun `初始加载把历史数据映射为 Success`() {
        val data = historyData(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 29))
        every { getHistoryDataUseCase() } returns flowOf(data)

        val viewModel = viewModel()
        dispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.historyData.value
        assertTrue(state is HistoryUiState.Success)
        state as HistoryUiState.Success
        assertEquals(2, state.totalCycles)
        assertEquals(2, state.cycles.size)
        assertEquals(28, state.avgCycleLength)
        assertEquals(5, state.avgPeriodLength)
        assertTrue(state.hasData)
    }

    @Test
    fun `数据流异常时落到 Error 态而不是卡在 Loading`() {
        every { getHistoryDataUseCase() } returns flow { throw IllegalStateException("db down") }

        val viewModel = viewModel()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(HistoryUiState.Error(R.string.error_load_failed), viewModel.historyData.value)
    }

    @Test
    fun `请求删除经期会带上待删除目标`() {
        every { getHistoryDataUseCase() } returns flowOf(historyData(LocalDate.of(2024, 1, 1)))
        val viewModel = viewModel()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.requestDeleteCycle(2)

        assertEquals(2L, viewModel.pendingDeleteCycleId.value)
        assertNull(viewModel.deleteError.value)
    }

    @Test
    fun `确认删除单次经期成功后关闭确认框`() = runTest {
        every { getHistoryDataUseCase() } returns flowOf(
            historyData(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 29))
        )
        coEvery { getHistoryDataUseCase.deleteCycle(any()) } returns Unit
        val viewModel = viewModel()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.requestDeleteCycle(2)
        viewModel.confirmDeleteCycle()
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { getHistoryDataUseCase.deleteCycle(2L) }
        assertNull(viewModel.pendingDeleteCycleId.value)
        assertNull(viewModel.deleteError.value)
        assertFalse(viewModel.isDeleting.value)
    }

    @Test
    fun `删除单次经期失败时保留确认框 并在框内给出原因`() = runTest {
        every { getHistoryDataUseCase() } returns flowOf(
            historyData(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 29))
        )
        coEvery { getHistoryDataUseCase.deleteCycle(any()) } throws
            IllegalStateException("delete failed")
        val viewModel = viewModel()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.requestDeleteCycle(1)
        viewModel.confirmDeleteCycle()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1L, viewModel.pendingDeleteCycleId.value)
        assertEquals(R.string.error_delete_failed, viewModel.deleteError.value)
        assertFalse(viewModel.isDeleting.value)
    }

    @Test
    fun `取消删除确认会清空待删除目标与错误`() {
        every { getHistoryDataUseCase() } returns flowOf(historyData(LocalDate.of(2024, 1, 1)))
        val viewModel = viewModel()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.requestDeleteCycle(1)
        viewModel.hideDeleteCycleDialog()

        assertNull(viewModel.pendingDeleteCycleId.value)
        assertNull(viewModel.deleteError.value)
    }

    @Test
    fun `补记经期成功后关闭对话框并重排通知`() = runTest {
        every { getHistoryDataUseCase() } returns flowOf(historyData())
        coEvery { backfillPeriodUseCase(any(), any()) } returns Result.success(Unit)
        val viewModel = viewModel()
        dispatcher.scheduler.advanceUntilIdle()

        val start = LocalDate.of(2024, 1, 10)
        viewModel.showBackfillDialog()
        viewModel.backfillPeriod(start, start.plusDays(4))
        dispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { backfillPeriodUseCase(start, start.plusDays(4)) }
        assertFalse(viewModel.showBackfillDialog.value)
        assertNull(viewModel.errorMessage.value)
    }

    @Test
    fun `补记经期失败时保留对话框并映射错误文案`() = runTest {
        every { getHistoryDataUseCase() } returns flowOf(historyData())
        coEvery { backfillPeriodUseCase(any(), any()) } returns
            Result.failure(PeriodEditException(PeriodEditError.OVERLAP))
        val viewModel = viewModel()
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.showBackfillDialog()
        viewModel.backfillPeriod(LocalDate.of(2024, 1, 10), LocalDate.of(2024, 1, 14))
        dispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.showBackfillDialog.value)
        assertEquals(R.string.period_edit_error_overlap, viewModel.errorMessage.value)
    }

    @Test
    fun `补记默认开始日为今天往前 30 天`() {
        every { getHistoryDataUseCase() } returns flowOf(historyData())
        val viewModel = viewModel()

        assertEquals(LocalDate.now().minusDays(30), viewModel.defaultBackfillStartDate())
    }
}
