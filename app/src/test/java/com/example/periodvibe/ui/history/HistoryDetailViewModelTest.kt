package com.example.periodvibe.ui.history

import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.domain.usecase.GetHistoryDataUseCase
import com.example.periodvibe.domain.usecase.HistoryData
import com.example.periodvibe.domain.usecase.UpdatePeriodDatesUseCase
import com.example.periodvibe.utils.NotificationScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * 详情页状态映射的回归测试：
 * - 按 id 从历史数据流取对应经期（不信任传入的整对象）；找不到时落 NotFound；
 * - 调整起止日的占用区间排除自己；
 * - 删除成功置 deleted、失败把原因留在框内。
 */
class HistoryDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var getHistoryDataUseCase: GetHistoryDataUseCase
    private lateinit var updatePeriodDatesUseCase: UpdatePeriodDatesUseCase
    private lateinit var notificationScheduler: NotificationScheduler

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        getHistoryDataUseCase = mockk(relaxed = true)
        updatePeriodDatesUseCase = mockk(relaxed = true)
        notificationScheduler = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun cycle(
        id: Long,
        start: LocalDate,
        end: LocalDate?,
        completed: Boolean
    ): CycleWithRecords = CycleWithRecords(
        cycle = Cycle(
            id = id,
            startDate = start,
            endDate = end,
            cycleLength = null,
            periodLength = 5,
            averageFlowLevel = FlowLevel.MEDIUM,
            isCompleted = completed
        ),
        records = emptyList(),
        calculatedCycleLength = if (completed) 28 else null
    )

    private fun historyData(cycles: List<CycleWithRecords>): HistoryData = HistoryData(
        cycles = cycles,
        totalCycles = cycles.size,
        hasData = cycles.isNotEmpty()
    )

    private fun viewModel(): HistoryDetailViewModel =
        HistoryDetailViewModel(getHistoryDataUseCase, updatePeriodDatesUseCase, notificationScheduler)

    private fun collectUiState(scope: TestScope, viewModel: HistoryDetailViewModel) {
        scope.backgroundScope.launch(UnconfinedTestDispatcher(scope.testScheduler)) {
            viewModel.uiState.collect()
        }
    }

    @Test
    fun `bind 已有经期返回成功 且占用区间排除自己`() = runTest(dispatcher) {
        val first = cycle(1, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5), true)
        val second = cycle(2, LocalDate.of(2026, 11, 1), null, false)
        every { getHistoryDataUseCase() } returns flowOf(historyData(listOf(second, first)))

        val vm = viewModel()
        collectUiState(this, vm)
        vm.bind(2)
        advanceUntilIdle()

        val state = vm.uiState.value as HistoryDetailUiState.Success
        assertEquals(2L, state.cycle.cycle.id)
        assertEquals(1, state.occupiedRanges.size)
        assertEquals(LocalDate.of(2026, 10, 1), state.occupiedRanges.first().start)
    }

    @Test
    fun `bind 不存在的经期返回未找到`() = runTest(dispatcher) {
        val only = cycle(1, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5), true)
        every { getHistoryDataUseCase() } returns flowOf(historyData(listOf(only)))

        val vm = viewModel()
        collectUiState(this, vm)
        vm.bind(99)
        advanceUntilIdle()

        assertTrue(vm.uiState.value is HistoryDetailUiState.NotFound)
    }

    @Test
    fun `删除成功置 isDeleted`() = runTest(dispatcher) {
        val only = cycle(1, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5), true)
        every { getHistoryDataUseCase() } returns flowOf(historyData(listOf(only)))
        coEvery { getHistoryDataUseCase.deleteCycle(1) } returns Unit

        val vm = viewModel()
        collectUiState(this, vm)
        vm.bind(1)
        advanceUntilIdle()
        vm.confirmDeleteCycle()
        advanceUntilIdle()

        assertTrue(vm.screenState.value.isDeleted)
        coVerify(exactly = 1) { getHistoryDataUseCase.deleteCycle(1) }
    }

    @Test
    fun `删除失败留在详情页并把原因写进弹窗`() = runTest(dispatcher) {
        val only = cycle(1, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 5), true)
        every { getHistoryDataUseCase() } returns flowOf(historyData(listOf(only)))
        coEvery { getHistoryDataUseCase.deleteCycle(1) } throws IllegalStateException("boom")

        val vm = viewModel()
        collectUiState(this, vm)
        vm.bind(1)
        advanceUntilIdle()
        vm.confirmDeleteCycle()
        advanceUntilIdle()

        assertFalse(vm.screenState.value.isDeleted)
        assertEquals(R.string.error_delete_failed, vm.deleteError.value)
        assertFalse(vm.screenState.value.isDeleting)
    }
}
