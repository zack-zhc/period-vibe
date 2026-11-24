package com.example.periodvibe.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ============================================================================
// 应用统一日期格式化（中文区别于拉丁语系的"月日/年月"写法集中在此）：
// 此前 16 处散落 `locale.language == Locale.CHINESE.language` + 相同三元
// pattern 组合，收敛为这组助手；新 UI 一律走 remember* 族（随 appLocale 刷新），
// 非组合场景（UseCase/domain/Widget）传 locale 调 *Formatter 族。
//
// app UI 语言（含用户设置的语言）由 LocalizedContext 包装注入 Configuration；
// Locale.getDefault() 是系统语言，会与 app 内语言设置分叉——UI 层必须从
// LocalConfiguration.current.locales[0] 取。
// ============================================================================

object AppDateFormats {

    /** 当前界面 locale（LocalizedContext 注入的应用语言），供 remember* 族使用 */
    @Composable
    fun appLocale(): Locale = LocalConfiguration.current.locales[0]

    @Composable
    fun rememberMonthDayFormatter(): DateTimeFormatter {
        val locale = appLocale()
        return remember(locale) { monthDayFormatter(locale) }
    }

    /** 3月5日 / Mar 5 */
    fun monthDayFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "M月d日" else "MMM d", locale)

    @Composable
    fun rememberMonthDayTimeFormatter(): DateTimeFormatter {
        val locale = appLocale()
        return remember(locale) { monthDayTimeFormatter(locale) }
    }

    /** 3月5日 09:00 / Mar 5, 09:00（提醒设置页"下次提醒"） */
    fun monthDayTimeFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "M月d日 HH:mm" else "MMM d, HH:mm", locale)

    @Composable
    fun rememberMonthDayWeekdayFormatter(): DateTimeFormatter {
        val locale = appLocale()
        return remember(locale) { monthDayWeekdayFormatter(locale) }
    }

    /** 3月5日 · 周三 / Mar 5 · Wednesday */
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

    /** 2026年3月 / Mar 2026 */
    fun yearMonthFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "yyyy年M月" else "MMM yyyy", locale)

    /** 2026年3月 / March 2026（设置日期 sheet 的月份转轮标题，英文取完整月名） */
    fun fullMonthYearFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "yyyy年M月" else "MMMM yyyy", locale)

    /** 2026年3月5日 / Mar 5, 2026（历史页周期起止行） */
    fun fullDateFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(
            if (isChinese(locale)) "yyyy年MM月dd日" else "MMM d, yyyy",
            locale
        )

    /** 2026年 / 2026（历史页周期范围后缀年份带"年"字） */
    fun yearFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern(if (isChinese(locale)) "yyyy年" else "yyyy", locale)

    /** 星期一 / Monday（读屏的完整日期 = fullDateFormatter + 本格式） */
    fun weekdayFormatter(locale: Locale): DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE", locale)

    /** 中文界面判定（AppDateFormats pattern 串与其共用的语言族判定） */
    fun isChinese(locale: Locale): Boolean =
        locale.language == Locale.CHINESE.language

    /** 设置页日期展示：同年省略年份（3月5日 / Mar 12），跨年补年份 */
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
