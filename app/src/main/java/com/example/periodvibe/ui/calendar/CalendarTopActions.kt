package com.example.periodvibe.ui.calendar

import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.usecase.CalendarDay
import java.time.LocalDate

enum class CalendarTopAction {
    NEW_CYCLE,

    RECORD,

    EDIT,

    STOP,

    BACKFILL
}

fun calendarTopActions(
    day: CalendarDay.Data?,
    activeCycle: Cycle?,
    latestCycleStart: LocalDate? = null,
    today: LocalDate = LocalDate.now(),
    coveredByPeriod: Boolean = false
): Set<CalendarTopAction> {
    if (day == null) return emptySet()
    if (day.date.isAfter(today)) return emptySet()

    val record = day.record
    val inActiveCycle = activeCycle?.isCurrentCycle == true &&
        !day.date.isBefore(activeCycle.startDate)

    if (record != null) {
        return buildSet {
            add(CalendarTopAction.EDIT)
            if (inActiveCycle) add(CalendarTopAction.STOP)
        }
    }

    if (activeCycle?.isCurrentCycle == true) {
        return if (inActiveCycle) {
            setOf(CalendarTopAction.RECORD, CalendarTopAction.STOP)
        } else {
            setOf(CalendarTopAction.BACKFILL)
        }
    }

    if (coveredByPeriod) {
        return setOf(CalendarTopAction.RECORD)
    }

    if (latestCycleStart != null && !day.date.isAfter(latestCycleStart)) {
        return setOf(CalendarTopAction.BACKFILL)
    }
    return setOf(CalendarTopAction.NEW_CYCLE)
}
