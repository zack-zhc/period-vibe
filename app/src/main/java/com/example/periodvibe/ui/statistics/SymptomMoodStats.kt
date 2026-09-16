package com.example.periodvibe.ui.statistics

import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import java.time.LocalDate

/** 症状频率统计：ratio = 出现天数 / 范围内记录总天数 */
data class SymptomStat(
    val symptom: Symptom,
    val count: Int,
    val ratio: Float
)

/** 情绪分布统计：ratio = 该情绪天数 / 有情绪记录的天数，五档合计 = 1 */
data class MoodStat(
    val mood: Mood,
    val count: Int,
    val ratio: Float
)

/**
 * 每日记录 → 症状频率列表（出现次数降序，同频按枚举自然序，保证顺序确定）。
 * 每条记录的多选症状展开计数；无任何症状时返回空列表。
 */
fun List<DailyRecord>.toSymptomStats(): List<SymptomStat> {
    if (isEmpty()) return emptyList()
    val counts = flatMap { it.symptoms }.groupingBy { it }.eachCount()
    return counts
        .map { (symptom, count) ->
            SymptomStat(symptom = symptom, count = count, ratio = count.toFloat() / size)
        }
        .sortedWith(compareByDescending<SymptomStat> { it.count }.thenBy { it.symptom.ordinal })
}

/**
 * 每日记录 → 情绪分布列表（占比降序，同占比按枚举自然序）。
 * 未记录情绪（mood == null）的天数不计入分母。
 */
fun List<DailyRecord>.toMoodStats(): List<MoodStat> {
    val moodCounts = mapNotNull { it.mood }.groupingBy { it }.eachCount()
    val total = moodCounts.values.sum()
    if (total == 0) return emptyList()
    return moodCounts
        .map { (mood, count) ->
            MoodStat(mood = mood, count = count, ratio = count.toFloat() / total)
        }
        .sortedWith(compareByDescending<MoodStat> { it.count }.thenBy { it.mood.ordinal })
}

/**
 * 趋势点序列（按 startDate 升序）→ 症状/情绪统计的日期下限。
 * "全部" 或点数不足 N 个时无下限（null，等同全部）；
 * 否则取第 N 新周期的起始日：最后 N 个趋势点中最早的那个的 startDate。
 */
fun List<CycleTrendPoint>.symptomRangeStartDate(range: TrendRange): LocalDate? {
    val count = range.count ?: return null
    if (size < count) return null
    return this[size - count].startDate
}
