package com.example.periodvibe.domain.model

import java.time.LocalDate

/**
 * 经期（一次"开始 → 结束"的记录）编辑时的校验失败原因。
 *
 * 领域层只给出原因，文案由 UI 层映射成资源字符串——不要把异常文本直接露给用户。
 */
enum class PeriodEditError {
    /** 开始日或结束日在未来 */
    FUTURE_DATE,

    /** 开始日晚于结束日 */
    INVALID_RANGE,

    /** 与已有的经期区间重叠 */
    OVERLAP,

    /** 新的经期开始日必须晚于最近一次经期的开始日 */
    START_NOT_AFTER_LATEST,

    /** 当前没有进行中的经期 */
    NO_ACTIVE_PERIOD
}

class PeriodEditException(val error: PeriodEditError) : IllegalArgumentException(error.name)

/**
 * 进行中经期的上下文：结束经期对话框、经期过长提示都用它。
 *
 * @property cycle 进行中的经期
 * @property periodRecords 该经期下已记录的经期日（按日期升序）
 */
data class ActivePeriod(
    val cycle: com.example.periodvibe.domain.model.Cycle,
    val periodRecords: List<com.example.periodvibe.domain.model.DailyRecord>
) {
    /** 已记录的最后一天经期日（没有记录时回退到开始日） */
    val lastRecordedDate: LocalDate
        get() = periodRecords.lastOrNull()?.date ?: cycle.startDate

    /** 已记录的经期日集合 */
    val recordedDates: Set<LocalDate>
        get() = periodRecords.map { it.date }.toSet()
}
