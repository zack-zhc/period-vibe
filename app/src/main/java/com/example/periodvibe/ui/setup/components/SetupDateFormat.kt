package com.example.periodvibe.ui.setup.components

import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate
import java.util.Locale

// ============================================================================
// 设置页日期展示格式：同年省略年份（9月12日 / Sep 12），跨年补年份。
// 实现统一在 utils/AppDateFormats.formatSetupDate（全应用中文判定与 pattern
// 的唯一权威），本文件只保留包内调用入口。
// ============================================================================

internal fun formatSetupDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    AppDateFormats.formatSetupDate(date, locale)
