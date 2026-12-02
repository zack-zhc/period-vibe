package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.data.repository.SettingsRepository
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.domain.prediction.CyclePredictionEngine
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * 首页取数用例的接线测试：相位天数、时钟、可信度阈值都必须在逻辑层算好，
 * 且"环 / 时间线"共用同一份经期与黄体期口径。
 */
class GetHomeDataUseCaseTest {

    private lateinit var cycleRepository: CycleRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var useCase: GetHomeDataUseCase
    private val predictionEngine = CyclePredictionEngine()

    @Before
    fun setup() {
        cycleRepository = mockk()
        settingsRepository = mockk()
        useCase = GetHomeDataUseCase(cycleRepository, settingsRepository, predictionEngine)
        every { cycleRepository.getAllDailyRecords() } returns flowOf(emptyList())
    }

    private fun stub(cycles: List<Cycle>, settings: Settings) {
        every { cycleRepository.getAllCycles() } returns flowOf(cycles)
        every { settingsRepository.getSettings() } returns flowOf(settings)
    }

    private fun activeCycle(startDate: LocalDate) = Cycle(
        id = 2,
        startDate = startDate,
        endDate = null,
        cycleLength = null,
        periodLength = null,
        isCompleted = false
    )

    private fun fixedSettings(
        periodLength: Int = 5,
        lutealPhase: Int = 14
    ) = Settings(
        autoCalculateCycle = false,
        cycleLengthDefault = 28,
        periodLengthDefault = periodLength,
        lutealPhaseDefault = lutealPhase
    )

    @Test
    fun `进行中经期按预测经期长度切相位，环与时间线同源`() = runTest {
        val today = LocalDate.now()
        // 周期第 6 天；predicted periodLength = 7（旧实现按"存储值 ?: 5"会错标成卵泡期）
        stub(listOf(activeCycle(today.minusDays(5))), fixedSettings(periodLength = 7))

        val data = useCase().first()

        assertEquals(today, data.today)
        assertEquals(7, data.periodLength)
        assertEquals(CyclePhase.MENSTRATION, data.cycleInfo?.phase)
        assertEquals(1, data.phaseStartDay)
        assertEquals(7, data.phaseEndDay)
    }

    @Test
    fun `相位窗口随设置里的黄体期移动`() = runTest {
        val today = LocalDate.now()
        val start = today.minusDays(17) // 周期第 18 天

        stub(listOf(activeCycle(start)), fixedSettings(lutealPhase = 12))
        val luteal12 = useCase().first()

        assertEquals(CyclePhase.OVULATION, luteal12.cycleInfo?.phase)
        assertEquals(14, luteal12.phaseStartDay)
        assertEquals(19, luteal12.phaseEndDay)

        stub(listOf(activeCycle(start)), fixedSettings(lutealPhase = 14))
        val luteal14 = useCase().first()

        assertEquals(CyclePhase.LUTEAL, luteal14.cycleInfo?.phase)
        assertEquals(18, luteal14.phaseStartDay)
        assertEquals(28, luteal14.phaseEndDay)
    }

    @Test
    fun `可信度在样本不足两个周期时为 null`() = runTest {
        val today = LocalDate.now()
        val previous = Cycle(
            id = 1,
            startDate = today.minusDays(33),
            endDate = today.minusDays(29),
            cycleLength = null,
            periodLength = 5,
            isCompleted = true
        )
        stub(listOf(previous, activeCycle(today.minusDays(5))), fixedSettings())

        val data = useCase().first()

        assertEquals(1, data.confidenceSampleCount)
        assertNull(data.confidence)
    }

    @Test
    fun `可信度在样本达到两个周期后给出`() = runTest {
        val today = LocalDate.now()
        val cycles = listOf(
            Cycle(
                id = 1,
                startDate = today.minusDays(61),
                endDate = today.minusDays(57),
                cycleLength = null,
                periodLength = 5,
                isCompleted = true
            ),
            Cycle(
                id = 2,
                startDate = today.minusDays(33),
                endDate = today.minusDays(29),
                cycleLength = null,
                periodLength = 5,
                isCompleted = true
            ),
            activeCycle(today.minusDays(5))
        )
        stub(cycles, fixedSettings())

        val data = useCase().first()

        assertEquals(2, data.confidenceSampleCount)
        assertNotNull(data.confidence)
    }

    @Test
    fun `柱状图窗口内记录随首页数据一起下发`() = runTest {
        val today = LocalDate.now()
        val inside = DailyRecord(
            date = today.minusDays(1),
            cycleId = 2,
            isPeriod = true,
            flowLevel = FlowLevel.MEDIUM
        )
        val outside = DailyRecord(
            date = today.minusDays(120),
            cycleId = 2,
            isPeriod = true,
            flowLevel = FlowLevel.HEAVY
        )
        every { cycleRepository.getAllDailyRecords() } returns flowOf(listOf(inside, outside))
        stub(listOf(activeCycle(today.minusDays(5))), fixedSettings())

        val data = useCase().first()

        assertEquals(90 + 45 + 1, data.weekBars.size)
        assertEquals(today.minusDays(90), data.weekBars.first().date)
        assertEquals(today.plusDays(45), data.weekBars.last().date)
        assertEquals(FlowLevel.MEDIUM, data.weekRecords[today.minusDays(1)]?.flowLevel)
        assertNull(data.weekRecords[today.minusDays(120)])
    }

    @Test
    fun `没有任何周期时输出 today 且无 cycleInfo`() = runTest {
        val today = LocalDate.now()
        stub(emptyList(), fixedSettings())

        val data = useCase().first()

        assertNull(data.cycleInfo)
        assertEquals(today, data.today)
    }

    // ---------------- 预测模式（无进行中周期）----------------

    private fun completedCycle(startDate: LocalDate) = Cycle(
        id = 1,
        startDate = startDate,
        endDate = startDate.plusDays(4),
        cycleLength = null,
        periodLength = 5,
        isCompleted = true
    )

    @Test
    fun `预测模式排卵窗口内给出排卵期与排卵窗口天数`() = runTest {
        val today = LocalDate.now()
        // 上一周期 13 天前开始 → 下次经期预计 15 天后：今天落在排卵窗口（周期第 12~18 天）
        stub(listOf(completedCycle(today.minusDays(13))), fixedSettings())

        val data = useCase().first()
        val cycleInfo = data.cycleInfo!!

        assertFalse(cycleInfo.cycle.isCurrentCycle)
        assertEquals(CyclePhase.OVULATION, cycleInfo.phase)
        assertEquals(12, data.phaseStartDay)
        assertEquals(18, data.phaseEndDay)
    }

    @Test
    fun `预测模式易孕窗口非排卵日给出易孕期与易孕窗口天数`() = runTest {
        val today = LocalDate.now()
        // 今天 = 周期第 10 天：易孕窗口 10..20、排卵窗口 12..18
        stub(listOf(completedCycle(today.minusDays(9))), fixedSettings())

        val data = useCase().first()

        assertEquals(CyclePhase.FERTILE, data.cycleInfo?.phase)
        assertEquals(10, data.phaseStartDay)
        assertEquals(20, data.phaseEndDay)
    }

    @Test
    fun `预测模式预计经期当天按下一周期坐标给出第1天`() = runTest {
        val today = LocalDate.now()
        // 上一周期恰好 28 天前开始 → 今天就是预计经期第 1 天
        stub(listOf(completedCycle(today.minusDays(28))), fixedSettings())

        val data = useCase().first()

        assertEquals(CyclePhase.MENSTRATION, data.cycleInfo?.phase)
        assertEquals(29, data.phaseStartDay)
        assertEquals(33, data.phaseEndDay)
        // UI 公式：phaseDayIndex = cycleDay(29) - phaseStartDay(29) + 1 = 1
        assertEquals(29, data.cycleInfo?.dayInCycle)
    }
}
