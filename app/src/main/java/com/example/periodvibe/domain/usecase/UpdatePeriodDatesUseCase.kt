package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import java.time.LocalDate
import javax.inject.Inject

/**
 * 调整一次已记录经期的开始日 / 结束日。
 *
 * @param endDate null = 这次经期仍在进行中（仅历史里最后一条允许保持进行中）
 */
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
