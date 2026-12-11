package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import java.time.LocalDate
import javax.inject.Inject

class UpdatePeriodDatesUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {
    suspend operator fun invoke(
        cycleId: Long,
        startDate: LocalDate,
        endDate: LocalDate?
    ): Result<Unit> = runCatching {
        cycleRepository.updatePeriodDates(cycleId, startDate, endDate)
        Unit
    }
}
