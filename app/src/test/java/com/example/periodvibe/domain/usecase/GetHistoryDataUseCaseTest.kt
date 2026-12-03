package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GetHistoryDataUseCaseTest {

    private lateinit var repository: CycleRepository
    private lateinit var useCase: GetHistoryDataUseCase

    @Before
    fun setUp() {
        repository = mockk()
        useCase = GetHistoryDataUseCase(repository)
    }

    private fun cycle(
        id: Long,
        start: LocalDate,
        end: LocalDate? = null,
        cycleLength: Int? = null,
        periodLength: Int? = null,
        completed: Boolean = end != null
    ) = Cycle(
        id = id,
        startDate = start,
        endDate = end,
        cycleLength = cycleLength,
        periodLength = periodLength,
        isCompleted = completed
    )

    private fun record(
        date: LocalDate,
        cycleId: Long?,
        id: Long = 0,
        isPeriod: Boolean = true,
        flow: FlowLevel? = null,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null
    ) = DailyRecord(
        id = id,
        date = date,
        cycleId = cycleId,
        isPeriod = isPeriod,
        flowLevel = flow,
        symptoms = symptoms,
        mood = mood
    )

    private fun load(cycles: List<Cycle>, records: List<DailyRecord> = emptyList()): HistoryData = runBlocking {
        every { repository.getAllCycles() } returns flowOf(cycles)
        every { repository.getAllDailyRecords() } returns flowOf(records)
        useCase().first()
    }

    @Test
    fun `空数据时 hasData 为 false 且统计为空`() {
        val data = load(emptyList(), emptyList())

        assertFalse(data.hasData)
        assertEquals(0, data.totalCycles)
        assertTrue(data.cycles.isEmpty())
        assertTrue(data.dailyRecords.isEmpty())
        assertNull(data.avgCycleLength)
        assertNull(data.avgPeriodLength)
        assertNull(data.longestCycle)
        assertNull(data.shortestCycle)
    }

    @Test
    fun `周期按开始日倒序 且用相邻周期开始日差计算周期长度`() {
        val jan1 = LocalDate.of(2024, 1, 1)
        val jan29 = LocalDate.of(2024, 1, 29)
        val feb26 = LocalDate.of(2024, 2, 26)
        val data = load(
            listOf(
                cycle(1, jan1, jan1.plusDays(4), completed = true),
                cycle(2, jan29, jan29.plusDays(4), completed = true),
                cycle(3, feb26, null, completed = false)
            )
        )

        assertEquals(listOf(3L, 2L, 1L), data.cycles.map { it.cycle.id })
        assertEquals(listOf(28, 28), data.cycles.mapNotNull { it.calculatedCycleLength })
        assertNull(data.cycles.first().calculatedCycleLength)
    }

    @Test
    fun `最新周期没有后续周期时回退到存量 cycleLength 参与统计`() {
        val jan1 = LocalDate.of(2024, 1, 1)
        val jan29 = LocalDate.of(2024, 1, 29)
        val data = load(
            listOf(
                cycle(1, jan1, jan1.plusDays(4), completed = true),
                cycle(2, jan29, null, cycleLength = 31, completed = false)
            )
        )

        val newest = data.cycles.first()
        assertNull(newest.calculatedCycleLength)
        assertEquals(31, newest.cycleLengthDays)
        assertEquals(28, data.cycles.last().cycleLengthDays)
    }

    @Test
    fun `平均周期 最长 最短按有效长度计算`() {
        val d1 = LocalDate.of(2024, 1, 1)
        val d2 = d1.plusDays(26)
        val d3 = d2.plusDays(30)
        val d4 = d3.plusDays(34)
        val data = load(
            listOf(
                cycle(1, d1, d1.plusDays(4), completed = true),
                cycle(2, d2, d2.plusDays(4), completed = true),
                cycle(3, d3, d3.plusDays(4), completed = true),
                cycle(4, d4, null, cycleLength = 22, completed = false)
            )
        )

        assertEquals(listOf(22, 26, 30, 34), data.cycles.mapNotNull { it.cycleLengthDays }.sorted())
        assertEquals(28, data.avgCycleLength)
        assertEquals(34, data.longestCycle)
        assertEquals(22, data.shortestCycle)
    }

    @Test
    fun `平均经期天数按每条周期内经期记录数计算并取整`() {
        val d1 = LocalDate.of(2024, 1, 1)
        val d2 = d1.plusDays(28)
        val records = listOf(
            record(d1, 1), record(d1.plusDays(1), 1), record(d1.plusDays(2), 1), record(d1.plusDays(3), 1),
            record(d2, 2), record(d2.plusDays(1), 2), record(d2.plusDays(2), 2),
            record(d2.plusDays(3), 2), record(d2.plusDays(4), 2), record(d2.plusDays(5), 2)
        )
        val data = load(
            listOf(
                cycle(1, d1, d1.plusDays(3), completed = true),
                cycle(2, d2, d2.plusDays(5), completed = true)
            ),
            records
        )

        assertEquals(5, data.avgPeriodLength)
        assertEquals(4, data.cycles.last { it.cycle.id == 1L }.periodDaysCount)
        assertEquals(6, data.cycles.first { it.cycle.id == 2L }.periodDaysCount)
    }

    @Test
    fun `每条周期内的记录按日期升序排列`() {
        val d1 = LocalDate.of(2024, 1, 1)
        val records = listOf(
            record(d1.plusDays(2), 1, id = 3),
            record(d1, 1, id = 1),
            record(d1.plusDays(1), 1, id = 2)
        )
        val data = load(listOf(cycle(1, d1, d1.plusDays(2), completed = true)), records)

        assertEquals(listOf(1L, 2L, 3L), data.cycles.first().records.map { it.id })
    }

    @Test
    fun `每日记录扁平列表按日期升序 并包含无周期归属的记录`() {
        val d1 = LocalDate.of(2024, 1, 1)
        val records = listOf(
            record(d1.plusDays(2), null, id = 3),
            record(d1, 1, id = 1),
            record(d1.plusDays(1), 1, id = 2)
        )
        val data = load(listOf(cycle(1, d1, d1.plusDays(1), completed = true)), records)

        assertEquals(listOf(1L, 2L, 3L), data.dailyRecords.map { it.id })
    }

    @Test
    fun `周期平均经量为众数`() {
        val d1 = LocalDate.of(2024, 1, 1)
        val records = listOf(
            record(d1, 1, flow = FlowLevel.LIGHT),
            record(d1.plusDays(1), 1, flow = FlowLevel.MEDIUM),
            record(d1.plusDays(2), 1, flow = FlowLevel.MEDIUM)
        )
        val data = load(listOf(cycle(1, d1, d1.plusDays(2), completed = true)), records)

        assertEquals(FlowLevel.MEDIUM, data.cycles.first().averageFlowLevel)
    }

    @Test
    fun `中文格式 起止跨年时补年份`() {
        val locale = Locale.SIMPLIFIED_CHINESE
        val start = LocalDate.of(2023, 12, 30)
        val end = LocalDate.of(2024, 1, 3)
        val item = CycleWithRecords(
            cycle = cycle(1, start, end, completed = true),
            records = listOf(record(start, 1), record(end, 1))
        )

        assertEquals("12月30日-1月3日，2023年", item.dateRangeFormatted(locale))
        assertEquals("12月30日 - 1月3日（2024年）", item.dateRangeWithoutYear(locale))
    }

    @Test
    fun `英文格式使用月名缩写`() {
        val locale = Locale.US
        val start = LocalDate.of(2024, 11, 1)
        val end = LocalDate.of(2024, 11, 5)
        val item = CycleWithRecords(
            cycle = cycle(1, start, end, completed = true),
            records = listOf(record(start, 1), record(end, 1))
        )

        assertEquals("Nov 1 - Nov 5, 2024", item.dateRangeFormatted(locale))
        assertEquals("Nov 1 - Nov 5", item.dateRangeWithoutYear(locale))
    }

    @Test
    fun `进行中的经期用最后一条经期记录作为结束日展示`() {
        val locale = Locale.SIMPLIFIED_CHINESE
        val start = LocalDate.of(2024, 11, 1)
        val item = CycleWithRecords(
            cycle = cycle(1, start, null, completed = false),
            records = listOf(
                record(start, 1),
                record(start.plusDays(1), 1),
                record(start.plusDays(2), 1)
            )
        )

        assertEquals("11月1日-11月3日，2024年", item.dateRangeFormatted(locale))
    }

    @Test
    fun `单日经期不写成重复区间`() {
        val locale = Locale.SIMPLIFIED_CHINESE
        val day = LocalDate.of(2024, 11, 1)
        val item = CycleWithRecords(
            cycle = cycle(1, day, day, completed = true),
            records = listOf(record(day, 1))
        )

        assertEquals("11月1日", item.dateRangeWithoutYear(locale))
    }

    @Test
    fun `删除经期时按 id 查库后删除 不存在则跳过`() = runTest {
        val target = cycle(5, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5), completed = true)
        coEvery { repository.getCycleById(5) } returns target
        coEvery { repository.deleteCycle(any()) } returns Unit
        coEvery { repository.getCycleById(6) } returns null

        useCase.deleteCycle(5)
        useCase.deleteCycle(6)

        coVerify(exactly = 1) { repository.deleteCycle(target) }
    }

    @Test
    fun `删除每日记录时按 id 查库后删除`() = runTest {
        val target = record(LocalDate.of(2024, 1, 2), 1, id = 9)
        coEvery { repository.getDailyRecordById(9) } returns target
        coEvery { repository.deleteDailyRecord(any()) } returns Unit

        useCase.deleteDailyRecord(9)

        coVerify(exactly = 1) { repository.deleteDailyRecord(target) }
    }

    @Test
    fun `批量删除经期时过滤不存在 id 并一次性删除`() = runTest {
        val first = cycle(1, LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 5), completed = true)
        val second = cycle(2, LocalDate.of(2024, 1, 29), LocalDate.of(2024, 2, 2), completed = true)
        coEvery { repository.getCycleById(1) } returns first
        coEvery { repository.getCycleById(2) } returns second
        coEvery { repository.getCycleById(999) } returns null
        coEvery { repository.deleteCycles(any()) } returns 2

        useCase.deleteCycles(listOf(1, 2, 999))

        coVerify(exactly = 1) { repository.deleteCycles(listOf(first, second)) }
    }

    @Test
    fun `编辑记录先按新日期重新归属周期再更新`() = runTest {
        val record = record(LocalDate.of(2024, 1, 2), 1, id = 7)
        val reassigned = record.copy(cycleId = 2)
        coEvery { repository.reassignCycleForDate(record) } returns reassigned
        coEvery { repository.updateDailyRecord(any()) } returns Unit

        useCase.updateDailyRecord(record)

        coVerify(exactly = 1) { repository.updateDailyRecord(reassigned) }
    }
}
