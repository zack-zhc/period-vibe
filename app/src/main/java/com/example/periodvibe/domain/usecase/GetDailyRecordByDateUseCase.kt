package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.DailyRecord
import java.time.LocalDate
import javax.inject.Inject

class GetDailyRecordByDateUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {
    suspend operator fun invoke(date: LocalDate): DailyRecord? =
        cycleRepository.getDailyRecordByDate(date)
}
