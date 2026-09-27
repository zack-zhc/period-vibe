package com.example.periodvibe.ui.setup.components

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ============================================================================
// 设置页日期展示格式：同年省略年份（9月12日 / Sep 12），跨年补年份。
// ============================================================================

internal fun formatSetupDate(date: LocalDate, locale: Locale = Locale.getDefault()): String {
    val sameYear = date.year == LocalDate.now().year
    val pattern = if (locale.language == Locale.CHINESE.language) {
        if (sameYear) "M月d日" else "yyyy年M月d日"
    } else {
        if (sameYear) "MMM d" else "MMM d, yyyy"
    }
    return date.format(DateTimeFormatter.ofPattern(pattern, locale))
}
