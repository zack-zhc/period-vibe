package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import java.time.LocalDate
import javax.inject.Inject

class BackfillPeriodUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {
    suspend operator fun invoke(startDate: LocalDate, endDate: LocalDate): Result<Unit> = runCatching {
        cycleRepository.backfillPeriod(startDate, endDate)
        Unit
    }
}
