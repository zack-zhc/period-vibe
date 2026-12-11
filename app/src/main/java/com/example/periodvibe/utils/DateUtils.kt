package com.example.periodvibe.utils

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object DateUtils {

    @JvmStatic
    fun daysBetween(startDate: LocalDate, endDate: LocalDate): Int {
        return ChronoUnit.DAYS.between(startDate, endDate).toInt()
    }
}
