package com.example.periodvibe.ui

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.periodvibe.MainActivity
import com.example.periodvibe.data.local.dao.CycleDao
import com.example.periodvibe.data.local.dao.DailyRecordDao
import com.example.periodvibe.data.local.dao.SettingsDao
import com.example.periodvibe.data.local.entity.CycleEntity
import com.example.periodvibe.data.local.entity.DailyRecordEntity
import com.example.periodvibe.data.mapper.SettingsMapper
import com.example.periodvibe.data.repository.SecurityRepository
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.test.SeedRule
import com.example.periodvibe.test.TestEntryPoint
import com.example.periodvibe.utils.AppLockGuard
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@HiltAndroidTest
abstract class HiltUiTestBase {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val envRule = TestEnvRule()

    @get:Rule(order = 2)
    val seedRule = SeedRule { entryPoint -> seed(entryPoint) }

    @get:Rule(order = 3)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var settingsDao: SettingsDao

    @Inject
    lateinit var cycleDao: CycleDao

    @Inject
    lateinit var recordDao: DailyRecordDao

    @Inject
    lateinit var securityRepository: SecurityRepository

    protected val today: LocalDate
        get() = LocalDate.now()

    @Before
    fun baseSetUp() {
        hiltRule.inject()
        clearSecurityState()
        AppLockGuard.isUnlocked = false
        AppLockGuard.lastUnlockedAt = 0L
        AppLockGuard.isSystemPickerActive = false
    }

    @After
    fun baseTearDown() {
        clearSecurityState()
    }

    protected open fun seed(entryPoint: TestEntryPoint) {
        seedDefaultSettings(entryPoint)
    }

    protected fun seedDefaultSettings(entryPoint: TestEntryPoint, onboardingVersion: Int = 1) {
        runBlocking {
            val mapper = SettingsMapper()
            entryPoint.settingsDao().insertSettings(
                mapper.toEntity(Settings(onboardingVersion = onboardingVersion))
            )
        }
    }

    protected fun seedActiveCycle(
        entryPoint: TestEntryPoint,
        startDate: LocalDate = today,
        flowLevel: String = "MEDIUM",
        symptoms: String? = null,
        mood: String? = null
    ) {
        runBlocking {
            val now = LocalDateTime.now()
            val cycleId = entryPoint.cycleDao().insertCycle(
                CycleEntity(
                    startDate = startDate,
                    endDate = null,
                    cycleLength = null,
                    periodLength = null,
                    averageFlowLevel = null,
                    isCompleted = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
            entryPoint.recordDao().insertDailyRecord(
                DailyRecordEntity(
                    date = startDate,
                    cycleId = cycleId,
                    isPeriod = true,
                    flowLevel = flowLevel,
                    symptoms = symptoms,
                    mood = mood,
                    note = null,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    /**
     * 空态测试用：页面已启动后再插入一条已完成经期，用来验证「空态 → 有数据」的原地切换。
     * 与启动前 seed 不同，这一步走的是运行期 Room Flow 更新。
     */
    protected fun insertCompletedCycleNow() {
        runBlocking {
            val now = LocalDateTime.now()
            val start = today.minusDays(30)
            val end = start.plusDays(4)
            val cycleId = cycleDao.insertCycle(
                CycleEntity(
                    startDate = start,
                    endDate = end,
                    cycleLength = 28,
                    periodLength = 5,
                    averageFlowLevel = "MEDIUM",
                    isCompleted = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
            (0L..4L).forEach { offset ->
                recordDao.insertDailyRecord(
                    DailyRecordEntity(
                        date = start.plusDays(offset),
                        cycleId = cycleId,
                        isPeriod = true,
                        flowLevel = "MEDIUM",
                        symptoms = null,
                        mood = null,
                        note = null,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }

    protected fun seedCompletedCycles(entryPoint: TestEntryPoint, starts: List<LocalDate>) {        runBlocking {
            val now = LocalDateTime.now()
            starts.forEach { start ->
                val end = start.plusDays(4)
                val cycleId = entryPoint.cycleDao().insertCycle(
                    CycleEntity(
                        startDate = start,
                        endDate = end,
                        cycleLength = 28,
                        periodLength = 5,
                        averageFlowLevel = "MEDIUM",
                        isCompleted = true,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                (0L..4L).forEach { offset ->
                    entryPoint.recordDao().insertDailyRecord(
                        DailyRecordEntity(
                            date = start.plusDays(offset),
                            cycleId = cycleId,
                            isPeriod = true,
                            flowLevel = "MEDIUM",
                            symptoms = null,
                            mood = null,
                            note = null,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }
        }
    }

    protected fun seedCompletedCycle(
        entryPoint: TestEntryPoint,
        start: LocalDate,
        end: LocalDate,
        cycleLength: Int? = null,
        periodDays: Int = 5,
        flowLevel: String? = "MEDIUM",
        symptoms: String? = null,
        mood: String? = null
    ) {
        runBlocking {
            val now = LocalDateTime.now()
            val cycleId = entryPoint.cycleDao().insertCycle(
                CycleEntity(
                    startDate = start,
                    endDate = end,
                    cycleLength = cycleLength,
                    periodLength = periodDays,
                    averageFlowLevel = flowLevel,
                    isCompleted = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
            repeat(periodDays) { offset ->
                entryPoint.recordDao().insertDailyRecord(
                    DailyRecordEntity(
                        date = start.plusDays(offset.toLong()),
                        cycleId = cycleId,
                        isPeriod = true,
                        flowLevel = flowLevel,
                        symptoms = symptoms,
                        mood = mood,
                        note = null,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
    }

    private fun clearSecurityState() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences("secure_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("lock_state", Context.MODE_PRIVATE).edit().clear().commit()
    }
}
