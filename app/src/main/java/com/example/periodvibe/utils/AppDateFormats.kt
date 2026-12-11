package com.example.periodvibe.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object AppDateFormats {

    @Composable
    fun appLocale(): Locale = LocalConfiguration.current.locales[0]

    @Composable
    fun rememberMonthDayFormatter(): DateTimeFormatter {
        val locale = appLocale()
        return remember(locale) { monthDayFormatter(locale) }
    }

    fun monthDayFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "M月d日" else "MMM d", locale)

    @Composable
    fun rememberMonthDayTimeFormatter(): DateTimeFormatter {
        val locale = appLocale()
        return remember(locale) { monthDayTimeFormatter(locale) }
    }

    fun monthDayTimeFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "M月d日 HH:mm" else "MMM d, HH:mm", locale)

    @Composable
    fun rememberMonthDayWeekdayFormatter(): DateTimeFormatter {
        val locale = appLocale()
        return remember(locale) { monthDayWeekdayFormatter(locale) }
    }

    fun monthDayWeekdayFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(
            if (isChinese(locale)) "M月d日 · EEEE" else "MMM d · EEEE",
            locale
        )

    @Composable
    fun rememberYearMonthFormatter(): DateTimeFormatter {
        val locale = appLocale()
        return remember(locale) { yearMonthFormatter(locale) }
    }

    fun yearMonthFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "yyyy年M月" else "MMM yyyy", locale)

    fun fullMonthYearFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "yyyy年M月" else "MMMM yyyy", locale)

    fun fullDateFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(
            if (isChinese(locale)) "yyyy年MM月dd日" else "MMM d, yyyy",
            locale
        )

    fun yearFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "yyyy年" else "yyyy", locale)

    fun weekdayFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE", locale)

    fun isChinese(locale: Locale): Boolean =
        locale.language == Locale.CHINESE.language

    fun formatSetupDate(date: LocalDate, locale: Locale = Locale.getDefault()): String {
        val sameYear = date.year == LocalDate.now().year
        val chinese = locale.language == Locale.CHINESE.language
        val pattern = if (chinese) {
            if (sameYear) "M月d日" else "yyyy年M月d日"
        } else {
            if (sameYear) "MMM d" else "MMM d, yyyy"
        }
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}
