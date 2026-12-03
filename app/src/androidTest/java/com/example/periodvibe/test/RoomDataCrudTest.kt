package com.example.periodvibe.test

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.periodvibe.data.local.AppDatabase
import com.example.periodvibe.data.local.entity.CycleEntity
import com.example.periodvibe.data.local.entity.DailyRecordEntity
import com.example.periodvibe.data.mapper.SettingsMapper
import com.example.periodvibe.domain.model.Settings
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomDataCrudTest {

    private lateinit var database: AppDatabase
    private val now: LocalDateTime = LocalDateTime.of(2024, 3, 1, 10, 0)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun cycle(start: LocalDate, end: LocalDate?, completed: Boolean = end != null) = CycleEntity(
        startDate = start,
        endDate = end,
        cycleLength = null,
        periodLength = null,
        averageFlowLevel = null,
        isCompleted = completed,
        createdAt = now,
        updatedAt = now
    )

    private fun record(
        date: LocalDate,
        cycleId: Long?,
        isPeriod: Boolean = true,
        flowLevel: String? = "MEDIUM"
    ) = DailyRecordEntity(
        date = date,
        cycleId = cycleId,
        isPeriod = isPeriod,
        flowLevel = flowLevel,
        symptoms = null,
        mood = null,
        note = null,
        createdAt = now,
        updatedAt = now
    )

    @Test
    fun dailyRecordDateIsUniqueAndReplaceKeepsOneRow() = runBlocking {
        val date = LocalDate.of(2024, 1, 1)
        database.dailyRecordDao().insertDailyRecord(record(date, null, flowLevel = "LIGHT"))
        database.dailyRecordDao().insertDailyRecord(record(date, null, flowLevel = "HEAVY"))

        val records = database.dailyRecordDao().getAllDailyRecords().first()
        assertEquals(1, records.size)
        assertEquals("HEAVY", records.first().flowLevel)
        assertEquals(date, database.dailyRecordDao().getDailyRecordByDate(date)?.date)
    }

    @Test
    fun deletingCycleCascadesItsDailyRecords() = runBlocking {
        val start = LocalDate.of(2024, 1, 1)
        val cycleId = database.cycleDao().insertCycle(cycle(start, start.plusDays(4)))
        database.dailyRecordDao().insertDailyRecord(record(start, cycleId))
        database.dailyRecordDao().insertDailyRecord(record(start.plusDays(1), cycleId))
        database.dailyRecordDao().insertDailyRecord(record(start.plusDays(2), cycleId, isPeriod = false))

        database.cycleDao().deleteCycle(database.cycleDao().getCycleById(cycleId)!!)

        assertTrue(database.dailyRecordDao().getAllDailyRecords().first().isEmpty())
        assertNull(database.cycleDao().getCycleById(cycleId))
    }

    @Test
    fun cyclesAndRecordsQueriesAreSortedDescending() = runBlocking {
        val jan = LocalDate.of(2024, 1, 1)
        val feb = LocalDate.of(2024, 2, 1)
        val mar = LocalDate.of(2024, 3, 1)
        val janId = database.cycleDao().insertCycle(cycle(jan, jan.plusDays(4)))
        database.cycleDao().insertCycle(cycle(feb, feb.plusDays(4)))
        database.cycleDao().insertCycle(cycle(mar, mar.plusDays(4)))
        database.dailyRecordDao().insertDailyRecord(record(jan, janId))
        database.dailyRecordDao().insertDailyRecord(record(feb, null))

        val cycles = database.cycleDao().getAllCycles().first()
        assertEquals(listOf(mar, feb, jan), cycles.map { it.startDate })
        val records = database.dailyRecordDao().getAllDailyRecords().first()
        assertEquals(listOf(feb, jan), records.map { it.date })
    }

    @Test
    fun settingsUpsertKeepsSingleRowWithLatestValues() = runBlocking {
        val mapper = SettingsMapper()
        database.settingsDao().insertSettings(mapper.toEntity(Settings(onboardingVersion = 0)))
        database.settingsDao().insertSettings(mapper.toEntity(Settings(onboardingVersion = 1)))

        val settings = database.settingsDao().getSettingsSync()
        assertNotNull(settings)
        assertEquals(1, settings!!.onboardingVersion)
        assertEquals(1, database.settingsDao().getSettings().first()?.id)
        assertEquals(1, database.settingsDao().getSettings().first()?.onboardingVersion)
    }

    @Test
    fun coveringCycleQueriesRespectCompletedAndOpenRanges() = runBlocking {
        val closedStart = LocalDate.of(2024, 1, 1)
        val closedEnd = LocalDate.of(2024, 1, 5)
        val openStart = LocalDate.of(2024, 2, 1)
        val closedId = database.cycleDao().insertCycle(cycle(closedStart, closedEnd))
        val openId = database.cycleDao().insertCycle(cycle(openStart, null, completed = false))

        assertEquals(closedId, database.cycleDao().getCycleForDate(closedStart.plusDays(2))?.id)
        assertNull(database.cycleDao().getCycleForDate(closedEnd.plusDays(1)))
        assertEquals(openId, database.cycleDao().getCycleForDate(openStart.plusDays(10))?.id)
        assertEquals(openId, database.cycleDao().getActiveCycle()?.id)
        assertEquals(openId, database.cycleDao().getLatestCycle()?.id)
    }

    @Test
    fun periodRecordQueryOnlyReturnsPeriodDays() = runBlocking {
        val start = LocalDate.of(2024, 1, 1)
        val cycleId = database.cycleDao().insertCycle(cycle(start, start.plusDays(4)))
        database.dailyRecordDao().insertDailyRecord(record(start, cycleId))
        database.dailyRecordDao().insertDailyRecord(record(start.plusDays(1), cycleId, isPeriod = false))

        val periodRecords = database.dailyRecordDao().getPeriodRecords().first()
        assertEquals(1, periodRecords.size)
        assertEquals(start, periodRecords.first().date)
    }
}
