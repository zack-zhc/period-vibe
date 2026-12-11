package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.ActivePeriod
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class GetActivePeriodUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {
    suspend operator fun invoke(): ActivePeriod? {
        val cycle = cycleRepository.getActiveCycle() ?: return null
        val periodRecords = cycleRepository.getDailyRecordsByCycleId(cycle.id)
            .first()
            .filter { it.isPeriod }
            .sortedBy { it.date }
        return ActivePeriod(cycle = cycle, periodRecords = periodRecords)
    }
}
