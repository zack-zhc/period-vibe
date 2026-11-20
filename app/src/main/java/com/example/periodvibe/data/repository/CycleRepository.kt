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

    /** 数据变更后刷新桌面小组件（内部已容错，不影响主流程） */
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

    /**
     * 开始一次新的经期。
     *
     * 校验（越界时抛 [PeriodEditException]，由 UI 引导到"编辑经期 / 补记经期"）：
     * - 开始日不能在未来；
     * - 开始日必须晚于最近一次经期的开始日（同一天重复开始没有意义，更早则会写坏已有区间）。
     */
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

            // 如果当前活跃周期还没有结束日期，则以新周期开始日期的前一天作为结束日期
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

        // 在新周期创建后，更新上一个周期的 cycleLength 为：新周期开始日 - 上一个周期开始日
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

    /**
     * 结束当前进行中的经期。
     *
     * 结束日会被夹在 **[开始日, 今天]** 之间，且不会早于已记录的最后一天经期日——
     * 否则已记录的经期日会落在区间之外。区间内缺失的日期会被补写为经期日
     * （UI 在确认前会把补写范围与天数写出来）。
     */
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

        // 找到最早的经期日期（如果没有则使用经期开始日期）
        val firstPeriodDate = periodRecords.minByOrNull { it.date }?.date ?: activeCycle.startDate
        val lastPeriodDate = periodRecords.maxByOrNull { it.date }?.date

        // 结束后区间必须仍然覆盖已记录的经期日
        val actualEndDate = if (lastPeriodDate != null && safeEnd.isBefore(lastPeriodDate)) {
            lastPeriodDate
        } else {
            safeEnd
        }

        // 生成从 firstPeriodDate 到 actualEndDate 的所有日期
        val datesToFill = mutableListOf<LocalDate>()
        var currentDate = firstPeriodDate
        while (!currentDate.isAfter(actualEndDate)) {
            datesToFill.add(currentDate)
            currentDate = currentDate.plusDays(1)
        }

        // 为缺失的日期创建经期记录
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

        // 重新获取更新后的记录并计算 periodLength
        val updatedRecords = getDailyRecordsByCycleId(activeCycle.id).first()
        val updatedPeriodRecords = updatedRecords.filter { it.isPeriod }
        val periodLength = updatedPeriodRecords.size.takeIf { it > 0 }
            ?: activeCycle.periodLength

        val completedCycle = activeCycle.complete(actualEndDate)
            .let { if (periodLength != null) it.updatePeriodLength(periodLength) else it }
        updateCycle(completedCycle)
    }

    /**
     * 补记一次已经结束的历史经期（开始日 + 结束日），并按日期重排所有记录归属。
     *
     * @throws PeriodEditException 未来日期 / 起止倒置 / 与已有经期区间重叠
     */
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

    /**
     * 调整一次经期的开始日 / 结束日。
     *
     * - `endDate == null`：这次经期仍在进行中（只允许历史里的最后一条）；
     * - 区间外、属于这次经期的经期日会被删除（UI 在确认前给出提示）；
     * - 区间内缺失的日期会补写为经期日；
     * - 保存后按日期重排所有记录的周期归属。
     *
     * @throws PeriodEditException 未来日期 / 起止倒置 / 与其它经期重叠
     */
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
        // 进行中的经期必须是最后一条：后面还有别的经期时不能保持"未结束"
        val hasLaterCycle = endDate == null && others.any { it.startDate.isAfter(startDate) }
        if (overlaps || hasLaterCycle) {
            throw PeriodEditException(PeriodEditError.OVERLAP)
        }

        // 1) 区间外的经期记录删除：它们与新边界自相矛盾
        getDailyRecordsByCycleId(cycleId).first()
            .filter { record ->
                record.isPeriod && (
                    record.date.isBefore(startDate) ||
                        (endDate != null && record.date.isAfter(endDate))
                    )
            }
            .forEach { deleteDailyRecord(it) }

        // 2) 写回新边界
        val updated = cycle.copy(
            startDate = startDate,
            endDate = endDate,
            isCompleted = endDate != null,
            updatedAt = LocalDateTime.now()
        )
        updateCycle(updated)

        // 3) 补齐区间内的经期日，并重排记录归属
        if (endDate != null) {
            fillPeriodDays(cycleId, startDate, endDate)
        }
        reassignAllRecordsToCycles()

        val periodCount = getDailyRecordsByCycleId(cycleId).first().count { it.isPeriod }
        val finalCycle = updated.copy(periodLength = periodCount.takeIf { it > 0 })
        updateCycle(finalCycle)
        return finalCycle
    }

    /**
     * 按日期把所有每日记录的归属重算一遍（用于补记 / 调整边界后的"重排"）。
     * 找不到归属的记录保留原 cycleId。
     */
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

    /** 把 [startDate, endDate] 内缺失的日期补成经期日（已存在的日期（含其它记录）不覆盖） */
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

    /**
     * 获取覆盖指定日期（start_date <= date <= end_date，未完成周期视为无限延伸）的最新周期
     */
    suspend fun getCycleForDate(date: LocalDate): Cycle? {
        val entity = cycleDao.getCycleForDate(date)
        return entity?.let { cycleMapper.toDomain(it) }
    }

    /**
     * 按日期重新归属记录到对应周期；找不到时保留原 cycleId
     */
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