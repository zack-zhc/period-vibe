package com.example.periodvibe.domain.usecase

import com.example.periodvibe.data.repository.CycleRepository
import com.example.periodvibe.domain.model.DailyRecord
import java.time.LocalDate
import javax.inject.Inject

/**
 * 读取某一天的日常记录（首页记录弹窗按日期回填用）。
 *
 * 首页 ViewModel 不再直接依赖 [CycleRepository]：数据访问统一收口在 UseCase，
 * 和 GetHomeDataUseCase / SaveRecordUseCase 保持同一分层。
 */
class GetDailyRecordByDateUseCase @Inject constructor(
    private val cycleRepository: CycleRepository
) {
    suspend operator fun invoke(date: LocalDate): DailyRecord? =
        cycleRepository.getDailyRecordByDate(date)
}
