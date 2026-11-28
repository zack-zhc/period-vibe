package com.example.periodvibe.ui.history

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.CycleWithRecords
import java.time.LocalDate
import kotlin.math.roundToInt

// ============================================================================
// 历史页 / 详情页预览共用的假数据（只在 @Preview 里用，不进运行路径）
// ============================================================================

internal fun previewRecord(
    id: Long,
    date: LocalDate,
    cycleId: Long,
    isPeriod: Boolean,
    flow: FlowLevel?,
    symptoms: Set<Symptom>,
    mood: Mood?,
    note: String? = null
): DailyRecord = DailyRecord(
    id = id,
    date = date,
    cycleId = cycleId,
    isPeriod = isPeriod,
    flowLevel = flow,
    symptoms = symptoms,
    mood = mood,
    note = note
)

internal fun previewCycles(): List<CycleWithRecords> {
    val lengths = listOf(29, 30, 26, 33, 28, 25, 27)
    val starts = mutableListOf(LocalDate.of(2026, 3, 12))
    lengths.dropLast(1).forEach { length ->
        starts.add(starts.last().plusDays(length.toLong()))
    }
    var recordId = 0L
    val moods = Mood.entries
    return starts.mapIndexed { index, start ->
        val cycleId = index + 1L
        val isLast = index == starts.lastIndex
        val records = (0 until if (isLast) 8 else lengths[index]).map { day ->
            val date = start.plusDays(day.toLong())
            val isPeriod = day < 5
            recordId += 1
            previewRecord(
                id = recordId,
                date = date,
                cycleId = cycleId,
                isPeriod = isPeriod,
                flow = if (isPeriod) {
                    when (day) {
                        0, 1 -> FlowLevel.MEDIUM
                        2 -> FlowLevel.HEAVY
                        else -> FlowLevel.LIGHT
                    }
                } else {
                    null
                },
                symptoms = if (day == 0 || day == 8 || day == 14) {
                    setOf(Symptom.CRAMPS, Symptom.FATIGUE)
                } else if (day == 2) {
                    setOf(Symptom.HEADACHE)
                } else {
                    emptySet()
                },
                mood = if (day % 3 == 0) moods[day % moods.size] else null,
                note = if (day == 1) "今天感觉还不错" else null
            )
        }
        CycleWithRecords(
            cycle = Cycle(
                id = cycleId,
                startDate = start,
                endDate = start.plusDays(4),
                cycleLength = null,
                periodLength = 5,
                averageFlowLevel = FlowLevel.MEDIUM,
                isCompleted = !isLast
            ),
            records = records,
            calculatedCycleLength = if (isLast) null else lengths[index]
        )
    }.reversed()
}

internal fun previewHistoryState(): HistoryUiState.Success {
    val cycles = previewCycles()
    val lengths = cycles.mapNotNull { it.cycleLengthDays }
    return HistoryUiState.Success(
        cycles = cycles,
        totalCycles = cycles.size,
        hasData = true,
        avgCycleLength = lengths.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
        longestCycle = lengths.maxOrNull(),
        shortestCycle = lengths.minOrNull(),
        avgPeriodLength = 5
    )
}

internal fun previewDetailState(): HistoryDetailUiState.Success {
    val history = previewHistoryState()
    return HistoryDetailUiState.Success(
        cycle = history.cycles.first(),
        occupiedRanges = emptyList(),
        totalCycles = history.totalCycles
    )
}
