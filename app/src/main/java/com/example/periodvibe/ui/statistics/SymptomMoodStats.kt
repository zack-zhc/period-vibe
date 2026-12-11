package com.example.periodvibe.ui.statistics

import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import java.time.LocalDate

data class SymptomStat(
    val symptom: Symptom,
    val count: Int,
    val ratio: Float
)

data class MoodStat(
    val mood: Mood,
    val count: Int,
    val ratio: Float
)

fun List<DailyRecord>.toSymptomStats(): List<SymptomStat> {
    if (isEmpty()) return emptyList()
    val counts = flatMap { it.symptoms }.groupingBy { it }.eachCount()
    return counts
        .map { (symptom, count) ->
            SymptomStat(symptom = symptom, count = count, ratio = count.toFloat() / size)
        }
        .sortedWith(compareByDescending<SymptomStat> { it.count }.thenBy { it.symptom.ordinal })
}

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

fun List<CycleTrendPoint>.symptomRangeStartDate(range: TrendRange): LocalDate? {
    val count = range.count ?: return null
    if (size < count) return null
    return this[size - count].startDate
}
