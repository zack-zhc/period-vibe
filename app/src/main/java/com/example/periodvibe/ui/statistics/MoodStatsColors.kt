package com.example.periodvibe.ui.statistics

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.ui.theme.extendedColors

@Composable
internal fun Mood.statsColor(): Color = when (this) {
    Mood.HAPPY -> extendedColors.moodHappy
    Mood.CALM -> extendedColors.moodCalm
    Mood.IRRITABLE -> extendedColors.moodIrritable
    Mood.ANXIOUS -> extendedColors.moodAnxious
    Mood.SAD -> extendedColors.moodSad
}
