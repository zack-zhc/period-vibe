package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.PeriodEditError
import com.example.periodvibe.domain.model.PeriodEditException
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.model.Symptom
import java.time.LocalDate
import javax.inject.Inject

class SaveRecordUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {
    suspend operator fun invoke(
        date: LocalDate,
        mode: RecordMode,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null,
        existingRecord: DailyRecord? = null
    ): Result<Unit> {
        if (date.isAfter(LocalDate.now())) {
            return Result.failure(PeriodEditException(PeriodEditError.FUTURE_DATE))
        }
        return try {
            when (mode) {
                RecordMode.EDIT -> {
                    val record = existingRecord ?: cycleRepository.getDailyRecordByDate(date)
                        ?: throw IllegalArgumentException("EDIT mode requires existing record for date $date")
                    val updated = cycleRepository.reassignCycleForDate(
                        record.copy(date = date, flowLevel = flowLevel, symptoms = symptoms, mood = mood, note = note)
                    )
                    cycleRepository.updateDailyRecord(updated)
                }

                RecordMode.NEW_CYCLE -> {
                    val newCycle = cycleRepository.startNewCycle(date)
                    val existing = cycleRepository.getDailyRecordByDate(date)
                    if (existing != null) {
                        val updated = cycleRepository.reassignCycleForDate(
                            existing.copy(flowLevel = flowLevel, symptoms = symptoms, mood = mood, note = note)
                        )
                        cycleRepository.updateDailyRecord(updated)
                    } else {
                        cycleRepository.saveDailyRecord(
                            DailyRecord(
                                date = date,
                                cycleId = newCycle.id,
                                isPeriod = true,
                                flowLevel = flowLevel,
                                symptoms = symptoms,
                                mood = mood,
                                note = note
                            )
                        )
                    }
                }

                RecordMode.AUTO -> {
                    val existing = cycleRepository.getDailyRecordByDate(date)
                    if (existing != null) {
                        val updated = cycleRepository.reassignCycleForDate(
                            existing.copy(flowLevel = flowLevel, symptoms = symptoms, mood = mood, note = note)
                        )
                        cycleRepository.updateDailyRecord(updated)
                    } else {
                        val targetCycle = cycleRepository.getCycleForDate(date)
                            ?: cycleRepository.getActiveCycle()
                            ?: cycleRepository.startNewCycle(date)
                        cycleRepository.saveDailyRecord(
                            DailyRecord(
                                date = date,
                                cycleId = targetCycle?.id,
                                isPeriod = true,
                                flowLevel = flowLevel,
                                symptoms = symptoms,
                                mood = mood,
                                note = note
                            )
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
