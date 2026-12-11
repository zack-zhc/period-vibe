package com.example.periodvibe.domain.model

import java.time.LocalDate

enum class PeriodEditError {
    FUTURE_DATE,

    INVALID_RANGE,

    OVERLAP,

    START_NOT_AFTER_LATEST,

    NO_ACTIVE_PERIOD
}

class PeriodEditException(val error: PeriodEditError) : IllegalArgumentException(error.name)

data class ActivePeriod(
    val cycle: com.example.periodvibe.domain.model.Cycle,
    val periodRecords: List<com.example.periodvibe.domain.model.DailyRecord>
) {
    val lastRecordedDate: LocalDate
        get() = periodRecords.lastOrNull()?.date ?: cycle.startDate

    val recordedDates: Set<LocalDate>
        get() = periodRecords.map { it.date }.toSet()
}
