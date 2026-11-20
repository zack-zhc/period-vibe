package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import java.time.LocalDate
import javax.inject.Inject

/**
 * 补记一次历史经期（开始日 + 结束日）。
 *
 * 与"开始新经期"分开的原因：补记的经期已经结束，不能留下一条永远"进行中"的记录；
 * 且必须校验与已有经期的区间不重叠，避免历史数据互相吞并。
 */
class BackfillPeriodUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {
    suspend operator fun invoke(startDate: LocalDate, endDate: LocalDate): Result<Unit> = runCatching {
        cycleRepository.backfillPeriod(startDate, endDate)
        Unit
    }
}
