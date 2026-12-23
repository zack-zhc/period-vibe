package com.example.periodvibe.ui.home

import com.example.periodvibe.domain.model.HomeWeekBar

internal fun guideBarFor(
    weekBars: List<HomeWeekBar>,
    epochDay: Long?
): HomeWeekBar? = epochDay?.let { day ->
    weekBars.firstOrNull { it.date.toEpochDay() == day }
}
