package com.example.periodvibe.ui.setup

import java.time.LocalDate

object SetupLimits {
    const val DEFAULT_CYCLE = 28
    const val DEFAULT_PERIOD = 5
    val CYCLE_RANGE = 21..35
    val PERIOD_RANGE = 3..7
}

data class InitialSetupData(
    val lastPeriodStartDate: LocalDate? = null,
    val cycleLength: Int? = null,
    val periodLength: Int? = null
) {
    fun isValid(): Boolean {
        val cycleValid = cycleLength == null || cycleLength in SetupLimits.CYCLE_RANGE
        val periodValid = periodLength == null || periodLength in SetupLimits.PERIOD_RANGE
        return cycleValid && periodValid
    }

    fun hasCycleOrPeriodData(): Boolean {
        return cycleLength != null || periodLength != null
    }
}
