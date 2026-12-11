package com.example.periodvibe.ui.home

import java.time.LocalDate

enum class FocusedDayCta {
    EditRecord,

    LogRecord,

    StartCycle,

    BackToToday
}

fun resolveFocusedDayCta(
    focusedDate: LocalDate,
    today: LocalDate,
    hasRecord: Boolean,
    hasCurrentCycle: Boolean,
    canRecord: Boolean
): FocusedDayCta = when {
    focusedDate.isAfter(today) -> FocusedDayCta.BackToToday
    hasRecord -> FocusedDayCta.EditRecord
    focusedDate == today -> if (hasCurrentCycle) FocusedDayCta.LogRecord else FocusedDayCta.StartCycle
    canRecord -> FocusedDayCta.LogRecord
    else -> FocusedDayCta.BackToToday
}
