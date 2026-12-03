package com.example.periodvibe.data.repository

import com.example.periodvibe.data.local.dao.CycleDao
import com.example.periodvibe.data.local.dao.DailyRecordDao
import com.example.periodvibe.data.local.entity.CycleEntity
import com.example.periodvibe.data.local.entity.DailyRecordEntity
import com.example.periodvibe.data.mapper.CycleMapper
import com.example.periodvibe.data.mapper.DailyRecordMapper
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.PeriodEditError
import com.example.periodvibe.domain.model.PeriodEditException
import com.example.periodvibe.ui.widget.WidgetUpdater
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CycleRepositoryCrudTest {

    private lateinit var cycleDao: CycleDao
    private lateinit var dailyRecordDao: DailyRecordDao
    private lateinit var widgetUpdater: WidgetUpdater
    private lateinit var repository: CycleRepository

    private val now: LocalDateTime = LocalDateTime.of(2024, 3, 1, 10, 0)

    @Before
    fun setUp() {
        cycleDao = mockk()
        dailyRecordDao = mockk()
        widgetUpdater = mockk(relaxed = true)
        repository = CycleRepository(
            cycleDao = cycleDao,
            dailyRecordDao = dailyRecordDao,
            cycleMapper = CycleMapper(),
            dailyRecordMapper = DailyRecordMapper(),
            widgetUpdater = widgetUpdater
        )
    }

    private fun cycle(
        id: Long,
        start: LocalDate,
        end: LocalDate?,
        periodLength: Int? = null,
        completed: Boolean = end != null
    ) = Cycle(
        id = id,
        startDate = start,
        endDate = end,
        cycleLength = null,
        periodLength = periodLength,
        isCompleted = completed,
        createdAt = now,
        updatedAt = now
    )

    private fun cycleEntity(cycle: Cycle) = CycleMapper().toEntity(cycle)

    private fun record(id: Long, date: LocalDate, cycleId: Long?) = DailyRecord(
        id = id,
        date = date,
        cycleId = cycleId,
        isPeriod = true,
        createdAt = now,
        updatedAt = now
    )

    private fun recordEntity(record: DailyRecord) = DailyRecordMapper().toEntity(record)

    private fun periodDays(start: LocalDate, count: Int, cycleId: Long, firstId: Long = 1): List<DailyRecord> =
        (0 until count).map { offset -> record(firstId + offset, start.plusDays(offset.toLong()), cycleId) }

    @Test
    fun `删除单条经期时按映射后的实体调用 DAO`() = runTest {
        val target = cycle(7, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5), periodLength = 5)
        coEvery { cycleDao.deleteCycle(any()) } just runs

        repository.deleteCycle(target)

        coVerify(exactly = 1) { cycleDao.deleteCycle(match { it.id == 7L && it.startDate == target.startDate }) }
    }

    @Test
    fun `批量删除经期返回 DAO 删除条数`() = runTest {
        val first = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        val second = cycle(2, LocalDate.of(2024, 1, 29), LocalDate.of(2024, 2, 2))
        coEvery { cycleDao.deleteCycles(any()) } returns 2

        val count = repository.deleteCycles(listOf(first, second))

        assertEquals(2, count)
        coVerify(exactly = 1) { cycleDao.deleteCycles(match { it.size == 2 }) }
    }

    @Test
    fun `删除每日记录时按映射后的实体调用 DAO`() = runTest {
        val target = record(9, LocalDate.of(2024, 1, 2), 1)
        coEvery { dailyRecordDao.deleteDailyRecord(any()) } just runs

        repository.deleteDailyRecord(target)

        coVerify(exactly = 1) { dailyRecordDao.deleteDailyRecord(match { it.id == 9L && it.date == target.date }) }
    }

    @Test
    fun `调整起止日 删除区间外记录 补齐缺失日期并回写周期`() = runTest {
        val feb1 = LocalDate.of(2024, 2, 1)
        val feb6 = LocalDate.of(2024, 2, 6)
        val original = cycle(1, feb1, feb1.plusDays(4), periodLength = 5)
        val before = periodDays(feb1, 5, cycleId = 1, firstId = 1)
        val kept = before.filter { it.date >= feb1.plusDays(2) }
        val after = kept + record(99, feb6, 1)

        coEvery { cycleDao.getCycleById(1) } returns cycleEntity(original)
        coEvery { cycleDao.getAllCycles() } returns flowOf(listOf(cycleEntity(original)))
        coEvery { dailyRecordDao.getDailyRecordsByCycleId(1) } returnsMany listOf(
            flowOf(before.map(::recordEntity)),
            flowOf(after.map(::recordEntity))
        )
        coEvery { dailyRecordDao.getAllDailyRecords() } returnsMany listOf(
            flowOf(before.map(::recordEntity)),
            flowOf(after.map(::recordEntity))
        )
        coEvery { dailyRecordDao.insertAllDailyRecords(any()) } returns listOf(100L)
        coEvery { dailyRecordDao.deleteDailyRecord(any()) } just runs
        coEvery { dailyRecordDao.updateDailyRecord(any()) } just runs
        coEvery { cycleDao.updateCycle(any()) } just runs

        val result = repository.updatePeriodDates(
            cycleId = 1,
            startDate = feb1.plusDays(2),
            endDate = feb6
        )

        coVerify(exactly = 1) { dailyRecordDao.deleteDailyRecord(match { it.date == feb1 }) }
        coVerify(exactly = 1) { dailyRecordDao.deleteDailyRecord(match { it.date == feb1.plusDays(1) }) }
        coVerify(exactly = 1) {
            dailyRecordDao.insertAllDailyRecords(match { records ->
                records.size == 1 && records.first().date == feb6 && records.first().isPeriod
            })
        }
        coVerify {
            cycleDao.updateCycle(match {
                it.startDate == feb1.plusDays(2) &&
                    it.endDate == feb6 &&
                    it.isCompleted &&
                    it.periodLength == 4
            })
        }
        assertEquals(feb1.plusDays(2), result.startDate)
        assertEquals(feb6, result.endDate)
        assertEquals(4, result.periodLength)
        assertTrue(result.isCompleted)
    }

    @Test
    fun `调整起止日拒绝未来日期`() = runTest {
        val start = LocalDate.now().minusDays(5)
        val original = cycle(1, start, start.plusDays(4))
        coEvery { cycleDao.getCycleById(1) } returns cycleEntity(original)
        coEvery { cycleDao.getAllCycles() } returns flowOf(listOf(cycleEntity(original)))

        val error = runCatching {
            repository.updatePeriodDates(1, LocalDate.now().plusDays(1), null)
        }.exceptionOrNull()

        assertTrue(error is PeriodEditException)
        assertEquals(PeriodEditError.FUTURE_DATE, (error as PeriodEditException).error)
    }

    @Test
    fun `调整起止日拒绝结束日早于开始日`() = runTest {
        val start = LocalDate.now().minusDays(5)
        val original = cycle(1, start, start.plusDays(4))
        coEvery { cycleDao.getCycleById(1) } returns cycleEntity(original)
        coEvery { cycleDao.getAllCycles() } returns flowOf(listOf(cycleEntity(original)))

        val error = runCatching {
            repository.updatePeriodDates(1, start.plusDays(3), start.plusDays(1))
        }.exceptionOrNull()

        assertEquals(PeriodEditError.INVALID_RANGE, (error as PeriodEditException).error)
    }

    @Test
    fun `调整起止日拒绝与其它经期重叠`() = runTest {
        val start = LocalDate.of(2024, 1, 1)
        val original = cycle(1, start, start.plusDays(4))
        val other = cycle(2, start.plusDays(9), start.plusDays(13))
        coEvery { cycleDao.getCycleById(1) } returns cycleEntity(original)
        coEvery { cycleDao.getAllCycles() } returns flowOf(listOf(cycleEntity(original), cycleEntity(other)))

        val error = runCatching {
            repository.updatePeriodDates(1, start.plusDays(3), start.plusDays(11))
        }.exceptionOrNull()

        assertEquals(PeriodEditError.OVERLAP, (error as PeriodEditException).error)
    }

    @Test
    fun `调整起止日拒绝把未结束经期保留在后续经期之前`() = runTest {
        val start = LocalDate.of(2024, 1, 1)
        val original = cycle(1, start, null, completed = false)
        val later = cycle(2, start.plusDays(20), start.plusDays(24))
        coEvery { cycleDao.getCycleById(1) } returns cycleEntity(original)
        coEvery { cycleDao.getAllCycles() } returns flowOf(listOf(cycleEntity(original), cycleEntity(later)))

        val error = runCatching {
            repository.updatePeriodDates(1, start.plusDays(9), null)
        }.exceptionOrNull()

        assertEquals(PeriodEditError.OVERLAP, (error as PeriodEditException).error)
    }

    @Test
    fun `调整起止日时经期不存在返回 INVALID_RANGE`() = runTest {
        coEvery { cycleDao.getCycleById(99) } returns null

        val error = runCatching {
            repository.updatePeriodDates(99, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        }.exceptionOrNull()

        assertEquals(PeriodEditError.INVALID_RANGE, (error as PeriodEditException).error)
    }

    @Test
    fun `补记经期创建已完成周期并补齐区间内每一天`() = runTest {
        val start = LocalDate.of(2024, 1, 10)
        val end = LocalDate.of(2024, 1, 14)
        val created = cycle(7, start, end, periodLength = 5)
        val filled = periodDays(start, 5, cycleId = 7, firstId = 100)

        coEvery { cycleDao.getAllCycles() } returns flowOf(emptyList())
        coEvery { cycleDao.insertCycle(any()) } returns 7L
        coEvery { dailyRecordDao.getAllDailyRecords() } returnsMany listOf(
            flowOf(emptyList()),
            flowOf(filled.map(::recordEntity))
        )
        coEvery { dailyRecordDao.insertAllDailyRecords(any()) } returns filled.map { it.id }
        coEvery { dailyRecordDao.getDailyRecordsByCycleId(7) } returns flowOf(filled.map(::recordEntity))
        coEvery { cycleDao.getCycleById(7) } returns cycleEntity(created)
        coEvery { cycleDao.updateCycle(any()) } just runs

        val result = repository.backfillPeriod(start, end)

        coVerify(exactly = 1) {
            dailyRecordDao.insertAllDailyRecords(match { records ->
                records.size == 5 && records.all { it.isPeriod && it.cycleId == 7L }
            })
        }
        coVerify { cycleDao.updateCycle(match { it.periodLength == 5 && it.isCompleted }) }
        assertEquals(5, result.periodLength)
        assertTrue(result.isCompleted)
    }

    @Test
    fun `补记经期拒绝与已有经期重叠`() = runTest {
        val existing = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5))
        coEvery { cycleDao.getAllCycles() } returns flowOf(listOf(cycleEntity(existing)))

        val error = runCatching {
            repository.backfillPeriod(LocalDate.of(2024, 1, 4), LocalDate.of(2024, 1, 8))
        }.exceptionOrNull()

        assertEquals(PeriodEditError.OVERLAP, (error as PeriodEditException).error)
    }

    @Test
    fun `补记经期拒绝起止倒置与未来日期`() = runTest {
        coEvery { cycleDao.getAllCycles() } returns flowOf(emptyList())

        val invalid = runCatching {
            repository.backfillPeriod(LocalDate.of(2024, 1, 8), LocalDate.of(2024, 1, 4))
        }.exceptionOrNull()
        assertEquals(PeriodEditError.INVALID_RANGE, (invalid as PeriodEditException).error)

        val future = runCatching {
            repository.backfillPeriod(LocalDate.now(), LocalDate.now().plusDays(1))
        }.exceptionOrNull()
        assertEquals(PeriodEditError.FUTURE_DATE, (future as PeriodEditException).error)
    }
}
