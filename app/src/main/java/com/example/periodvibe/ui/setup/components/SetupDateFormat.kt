package com.example.periodvibe.ui.setup.components

import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.util.Locale

internal fun formatSetupDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    AppDateFormats.formatSetupDate(date, locale)
