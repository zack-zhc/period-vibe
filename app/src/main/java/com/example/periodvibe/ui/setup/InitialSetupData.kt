package com.example.periodvibe.ui.setup

import java.time.LocalDate

/**
 * 初始设置的取值边界/默认值（单一来源）。
 *
 * 屏幕层的滑杆范围、ViewModel 的落库校验、[InitialSetupData.isValid] 都必须从这里取，
 * 避免 28/5、21..35、3..7 在三个文件里各写一份（审查报告应改 8）。
 */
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
