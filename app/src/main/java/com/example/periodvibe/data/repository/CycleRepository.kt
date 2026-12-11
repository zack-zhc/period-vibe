package com.example.periodvibe.data.repository

import com.example.periodvibe.data.local.dao.CycleDao
import com.example.periodvibe.data.local.dao.DailyRecordDao
import com.example.periodvibe.data.mapper.CycleMapper
import com.example.periodvibe.data.mapper.DailyRecordMapper
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.PeriodEditError
import com.example.periodvibe.domain.model.PeriodEditException
import com.example.periodvibe.ui.widget.WidgetUpdater
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CycleRepository @Inject constructor(
    private val cycleDao: CycleDao,
    private val dailyRecordDao: DailyRecordDao,
    private val cycleMapper: CycleMapper,
    private val dailyRecordMapper: DailyRecordMapper,
    private val widgetUpdater: WidgetUpdater
) {

    private suspend fun notifyWidgetChanged(op: String) {
        Log.d(TAG, "notifyWidgetChanged: op=$op")
        widgetUpdater.refresh()
    }

    fun getAllCycles(): Flow<List<Cycle>> {
        return cycleDao.getAllCycles().map { entities ->
            entities.map { cycleMapper.toDomain(it) }
        }
    }

    suspend fun getLatestCycle(): Cycle? {
        val entity = cycleDao.getLatestCycle()
        return entity?.let { cycleMapper.toDomain(it) }
    }

    suspend fun getActiveCycle(): Cycle? {
        val entity = cycleDao.getActiveCycle()
        return entity?.let { cycleMapper.toDomain(it) }
    }

    suspend fun getCycleById(id: Long): Cycle? {
        val entity = cycleDao.getCycleById(id)
        return entity?.let { cycleMapper.toDomain(it) }
    }

    suspend fun insertCycle(cycle: Cycle): Long {
        val entity = cycleMapper.toEntity(cycle)
        val id = cycleDao.insertCycle(entity)
        Log.d(TAG, "insertCycle: id=$id startDate=${cycle.startDate} isCompleted=${cycle.isCompleted}")
        notifyWidgetChanged("insertCycle")
        return id
    }

    suspend fun updateCycle(cycle: Cycle) {
        val entity = cycleMapper.toEntity(cycle)
        cycleDao.updateCycle(entity)
        Log.d(TAG, "updateCycle: id=${cycle.id} startDate=${cycle.startDate} endDate=${cycle.endDate} cycleLength=${cycle.cycleLength}")
        notifyWidgetChanged("updateCycle")
    }

    suspend fun deleteCycle(cycle: Cycle) {
        val entity = cycleMapper.toEntity(cycle)
        cycleDao.deleteCycle(entity)
        Log.d(TAG, "deleteCycle: id=${cycle.id}")
        notifyWidgetChanged("deleteCycle")
    }

    suspend fun deleteAllCycles() {
        cycleDao.deleteAllCycles()
        Log.d(TAG, "deleteAllCycles")
        notifyWidgetChanged("deleteAllCycles")
    }

    suspend fun getAllCyclesOnce(): List<Cycle> {
        return cycleDao.getAllCycles().first().map { cycleMapper.toDomain(it) }
    }

    suspend fun insertAllCycles(cycles: List<Cycle>): List<Long> {
        val entities = cycleMapper.toEntityList(cycles)
        val ids = cycleDao.insertAllCycles(entities)
        Log.d(TAG, "insertAllCycles: count=${cycles.size}")
        notifyWidgetChanged("insertAllCycles")
        return ids
    }

    suspend fun createInitialCycle(
        startDate: LocalDate,
        cycleLength: Int? = null,
        periodLength: Int? = null
    ): Cycle {
        val cycle = Cycle(
            startDate = startDate,
            endDate = null,
            cycleLength = cycleLength,
            periodLength = periodLength,
            isCompleted = false
        )
        val cycleId = insertCycle(cycle)
        return cycle.copy(id = cycleId)
    }

    suspend fun startNewCycle(startDate: LocalDate): Cycle {
        val today = LocalDate.now()
        if (startDate.isAfter(today)) {
            throw PeriodEditException(PeriodEditError.FUTURE_DATE)
        }
        val latestStart = getAllCyclesOnce().maxOfOrNull { it.startDate }
        if (latestStart != null && !startDate.isAfter(latestStart)) {
            throw PeriodEditException(PeriodEditError.START_NOT_AFTER_LATEST)
        }

        val activeCycle = getActiveCycle()

        if (activeCycle != null) {
            val records = getDailyRecordsByCycleId(activeCycle.id).first()
            val periodRecords = records.filter { it.isPeriod }
            val periodLength = if (periodRecords.isNotEmpty()) {
                periodRecords.size
            } else {
                null
            }

            val cycleToComplete = if (activeCycle.endDate == null) {
                activeCycle.complete(startDate.minusDays(1))
            } else {
                activeCycle
            }

            val updatedCycle = cycleToComplete
                .updatePeriodLength(periodLength ?: activeCycle.periodLength ?: 0)

            updateCycle(updatedCycle)
        }

        val newCycle = Cycle(
            startDate = startDate,
            endDate = null,
            cycleLength = null,
            periodLength = null,
            isCompleted = false
        )
        val cycleId = insertCycle(newCycle)

        if (activeCycle != null) {
            val allCyclesAfterNew = getAllCyclesOnce()
            val updatedPreviousCycle = allCyclesAfterNew.find { it.id == activeCycle.id }
            if (updatedPreviousCycle != null) {
                val cycleLength = Period.between(activeCycle.startDate, startDate).days
                val finalCycle = updatedPreviousCycle.copy(cycleLength = cycleLength)
                updateCycle(finalCycle)
            }
        }

        return newCycle.copy(id = cycleId)
    }

    suspend fun endCurrentCycle(endDate: LocalDate) {
        val today = LocalDate.now()
        val activeCycle = getActiveCycleBeforeDate(endDate) ?: getActiveCycle() ?: return

        val safeEnd = when {
            endDate.isAfter(today) -> today
            endDate.isBefore(activeCycle.startDate) -> activeCycle.startDate
            else -> endDate
        }

        val records = getDailyRecordsByCycleId(activeCycle.id).first()
        val periodRecords = records.filter { it.isPeriod }

        val firstPeriodDate = periodRecords.minByOrNull { it.date }?.date ?: activeCycle.startDate
        val lastPeriodDate = periodRecords.maxByOrNull { it.date }?.date

        val actualEndDate = if (lastPeriodDate != null && safeEnd.isBefore(lastPeriodDate)) {
            lastPeriodDate
        } else {
            safeEnd
        }

        val datesToFill = mutableListOf<LocalDate>()
        var currentDate = firstPeriodDate
        while (!currentDate.isAfter(actualEndDate)) {
            datesToFill.add(currentDate)
            currentDate = currentDate.plusDays(1)
        }

        val existingDates = periodRecords.map { it.date }.toSet()
        datesToFill.forEach { date ->
            if (!existingDates.contains(date)) {
                val newRecord = DailyRecord(
                    date = date,
                    cycleId = activeCycle.id,
                    isPeriod = true,
                    flowLevel = null
                )
                saveDailyRecord(newRecord)
            }
        }

        val updatedRecords = getDailyRecordsByCycleId(activeCycle.id).first()
        val updatedPeriodRecords = updatedRecords.filter { it.isPeriod }
        val periodLength = updatedPeriodRecords.size.takeIf { it > 0 }
            ?: activeCycle.periodLength

        val completedCycle = activeCycle.complete(actualEndDate)
            .let { if (periodLength != null) it.updatePeriodLength(periodLength) else it }
        updateCycle(completedCycle)
    }

    suspend fun backfillPeriod(startDate: LocalDate, endDate: LocalDate): Cycle {
        val today = LocalDate.now()
        if (startDate.isAfter(today) || endDate.isAfter(today)) {
            throw PeriodEditException(PeriodEditError.FUTURE_DATE)
        }
        if (startDate.isAfter(endDate)) {
            throw PeriodEditException(PeriodEditError.INVALID_RANGE)
        }
        val existingCycles = getAllCyclesOnce()
        val overlaps = existingCycles.any { cycle ->
            rangesOverlap(startDate, endDate, cycle.startDate, cycle.endDate ?: today)
        }
        if (overlaps) {
            throw PeriodEditException(PeriodEditError.OVERLAP)
        }

        val days = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
        val cycleId = insertCycle(
            Cycle(
                startDate = startDate,
                endDate = endDate,
                cycleLength = null,
                periodLength = days,
                isCompleted = true
            )
        )
        fillPeriodDays(cycleId, startDate, endDate)
        reassignAllRecordsToCycles()

        val periodCount = getDailyRecordsByCycleId(cycleId).first().count { it.isPeriod }
        val stored = getCycleById(cycleId) ?: return Cycle(
            id = cycleId,
            startDate = startDate,
            endDate = endDate,
            cycleLength = null,
            periodLength = days,
            isCompleted = true
        )
        val updated = stored.copy(periodLength = periodCount.takeIf { it > 0 } ?: days)
        updateCycle(updated)
        return updated
    }

    suspend fun updatePeriodDates(cycleId: Long, startDate: LocalDate, endDate: LocalDate?): Cycle {
        val today = LocalDate.now()
        val cycle = getCycleById(cycleId)
            ?: throw PeriodEditException(PeriodEditError.INVALID_RANGE)

        if (startDate.isAfter(today) || (endDate != null && endDate.isAfter(today))) {
            throw PeriodEditException(PeriodEditError.FUTURE_DATE)
        }
        if (endDate != null && startDate.isAfter(endDate)) {
            throw PeriodEditException(PeriodEditError.INVALID_RANGE)
        }

        val others = getAllCyclesOnce().filter { it.id != cycleId }
        val effectiveEnd = endDate ?: today
        val overlaps = others.any { other ->
            rangesOverlap(startDate, effectiveEnd, other.startDate, other.endDate ?: today)
        }
        val hasLaterCycle = endDate == null && others.any { it.startDate.isAfter(startDate) }
        if (overlaps || hasLaterCycle) {
            throw PeriodEditException(PeriodEditError.OVERLAP)
        }

        getDailyRecordsByCycleId(cycleId).first()
            .filter { record ->
                record.isPeriod && (
                    record.date.isBefore(startDate) ||
                        (endDate != null && record.date.isAfter(endDate))
                    )
            }
            .forEach { deleteDailyRecord(it) }

        val updated = cycle.copy(
            startDate = startDate,
            endDate = endDate,
            isCompleted = endDate != null,
            updatedAt = LocalDateTime.now()
        )
        updateCycle(updated)

        if (endDate != null) {
            fillPeriodDays(cycleId, startDate, endDate)
        }
        reassignAllRecordsToCycles()

        val periodCount = getDailyRecordsByCycleId(cycleId).first().count { it.isPeriod }
        val finalCycle = updated.copy(periodLength = periodCount.takeIf { it > 0 })
        updateCycle(finalCycle)
        return finalCycle
    }

    suspend fun reassignAllRecordsToCycles() {
        val cycles = getAllCyclesOnce().sortedByDescending { it.startDate }
        if (cycles.isEmpty()) return
        getAllDailyRecordsOnce().forEach { record ->
            val target = cycles.firstOrNull { cycle ->
                !record.date.isBefore(cycle.startDate) &&
                    (cycle.endDate == null || !record.date.isAfter(cycle.endDate))
            }
            if (target != null && target.id != record.cycleId) {
                updateDailyRecord(record.copy(cycleId = target.id))
            }
        }
    }

    private suspend fun fillPeriodDays(cycleId: Long, startDate: LocalDate, endDate: LocalDate) {
        val existingDates = getAllDailyRecordsOnce().map { it.date }.toSet()
        val missing = buildList {
            var date = startDate
            while (!date.isAfter(endDate)) {
                if (date !in existingDates) add(date)
                date = date.plusDays(1)
            }
        }
        if (missing.isEmpty()) return
        insertAllDailyRecords(
            missing.map { date ->
                DailyRecord(date = date, cycleId = cycleId, isPeriod = true)
            }
        )
    }

    private fun rangesOverlap(
        startA: LocalDate,
        endA: LocalDate,
        startB: LocalDate,
        endB: LocalDate
    ): Boolean = !endA.isBefore(startB) && !startA.isAfter(endB)

    suspend fun getActiveCycleBeforeDate(endDate: LocalDate): Cycle? {
        val entity = cycleDao.getActiveCycleBeforeDate(endDate)
        return entity?.let { cycleMapper.toDomain(it) }
    }

    suspend fun getCycleForDate(date: LocalDate): Cycle? {
        val entity = cycleDao.getCycleForDate(date)
        return entity?.let { cycleMapper.toDomain(it) }
    }

    suspend fun reassignCycleForDate(record: com.example.periodvibe.domain.model.DailyRecord): com.example.periodvibe.domain.model.DailyRecord {
        val newCycleId = getAllCyclesOnce()
            .firstOrNull { cycle ->
                !record.date.isBefore(cycle.startDate) &&
                    (cycle.endDate == null || !record.date.isAfter(cycle.endDate))
            }
            ?.id
            ?: record.cycleId
        return record.copy(cycleId = newCycleId)
    }

    fun getAllDailyRecords(): Flow<List<com.example.periodvibe.domain.model.DailyRecord>> {
        return dailyRecordDao.getAllDailyRecords().map { entities ->
            entities.map { dailyRecordMapper.toDomain(it) }
        }
    }

    suspend fun getDailyRecordByDate(date: java.time.LocalDate): com.example.periodvibe.domain.model.DailyRecord? {
        val entity = dailyRecordDao.getDailyRecordByDate(date)
        return entity?.let { dailyRecordMapper.toDomain(it) }
    }

    suspend fun getDailyRecordById(id: Long): com.example.periodvibe.domain.model.DailyRecord? {
        val entity = dailyRecordDao.getDailyRecordById(id)
        return entity?.let { dailyRecordMapper.toDomain(it) }
    }

    fun getDailyRecordsByCycleId(cycleId: Long): Flow<List<com.example.periodvibe.domain.model.DailyRecord>> {
        return dailyRecordDao.getDailyRecordsByCycleId(cycleId).map { entities ->
            entities.map { dailyRecordMapper.toDomain(it) }
        }
    }

    suspend fun saveDailyRecord(record: com.example.periodvibe.domain.model.DailyRecord): Long {
        val entity = dailyRecordMapper.toEntity(record)
        val id = dailyRecordDao.insertDailyRecord(entity)
        Log.d(TAG, "saveDailyRecord: id=$id date=${record.date} isPeriod=${record.isPeriod} flow=${record.flowLevel} cycleId=${record.cycleId}")
        notifyWidgetChanged("saveDailyRecord")
        return id
    }

    suspend fun updateDailyRecord(record: com.example.periodvibe.domain.model.DailyRecord) {
        val entity = dailyRecordMapper.toEntity(record.copy(updatedAt = LocalDateTime.now()))
        dailyRecordDao.updateDailyRecord(entity)
        Log.d(TAG, "updateDailyRecord: id=${record.id} date=${record.date} isPeriod=${record.isPeriod} flow=${record.flowLevel} cycleId=${record.cycleId}")
        notifyWidgetChanged("updateDailyRecord")
    }

    suspend fun deleteDailyRecord(record: com.example.periodvibe.domain.model.DailyRecord) {
        val entity = dailyRecordMapper.toEntity(record)
        dailyRecordDao.deleteDailyRecord(entity)
        Log.d(TAG, "deleteDailyRecord: id=${record.id} date=${record.date}")
        notifyWidgetChanged("deleteDailyRecord")
    }

    suspend fun deleteCycles(cycles: List<Cycle>): Int {
        val entities = cycles.map { cycleMapper.toEntity(it) }
        val count = cycleDao.deleteCycles(entities)
        Log.d(TAG, "deleteCycles: count=${cycles.size} ids=${cycles.map { it.id }}")
        notifyWidgetChanged("deleteCycles")
        return count
    }

    suspend fun deleteAllDailyRecords() {
        dailyRecordDao.deleteAllDailyRecords()
        Log.d(TAG, "deleteAllDailyRecords")
        notifyWidgetChanged("deleteAllDailyRecords")
    }

    suspend fun getAllDailyRecordsOnce(): List<com.example.periodvibe.domain.model.DailyRecord> {
        return dailyRecordDao.getAllDailyRecords().first().map { dailyRecordMapper.toDomain(it) }
    }

    suspend fun insertAllDailyRecords(records: List<com.example.periodvibe.domain.model.DailyRecord>): List<Long> {
        val entities = dailyRecordMapper.toEntityList(records)
        val ids = dailyRecordDao.insertAllDailyRecords(entities)
        Log.d(TAG, "insertAllDailyRecords: count=${records.size}")
        notifyWidgetChanged("insertAllDailyRecords")
        return ids
    }

    suspend fun getPreviousDayRecord(date: java.time.LocalDate): com.example.periodvibe.domain.model.DailyRecord? {
        val previousDate = date.minusDays(1)
        return getDailyRecordByDate(previousDate)
    }

    private companion object {
        const val TAG = "PV-LOG"
    }
}