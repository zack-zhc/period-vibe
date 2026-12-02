package com.example.periodvibe.ui.statistics

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.ui.theme.extendedColors

/**
 * 情绪五档的统计用色：堆叠比例条与图例共用，浅色/深色由主题的 ExtendedColors 提供。
 * 只用于图形，不承载正文语义（图例行同时有文字与 emoji）。
 */
@Composable
internal fun Mood.statsColor(): Color = when (this) {
    Mood.HAPPY -> extendedColors.moodHappy
    Mood.CALM -> extendedColors.moodCalm
    Mood.IRRITABLE -> extendedColors.moodIrritable
    Mood.ANXIOUS -> extendedColors.moodAnxious
    Mood.SAD -> extendedColors.moodSad
}
