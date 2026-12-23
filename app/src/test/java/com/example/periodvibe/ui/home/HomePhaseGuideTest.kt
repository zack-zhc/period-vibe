package com.example.periodvibe.ui.home

import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.HomeWeekBar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class HomePhaseGuideTest {

    private val today = LocalDate.of(2026, 12, 23)

    @Test
    fun `phase guide resolves the bar for the requested past day`() {
        val past = HomeWeekBar(
            date = today.minusDays(5),
            phase = CyclePhase.FOLLICULAR,
            phaseDayIndex = 4,
            phaseLength = 8
        )
        val current = HomeWeekBar(
            date = today,
            phase = CyclePhase.MENSTRATION,
            isToday = true,
            phaseDayIndex = 1,
            phaseLength = 5
        )
        val bars = listOf(past, current)

        assertEquals(past, guideBarFor(bars, past.date.toEpochDay()))
        assertEquals(current, guideBarFor(bars, today.toEpochDay()))
    }

    @Test
    fun `phase guide has no target without a selected day or matching bar`() {
        val bars = listOf(HomeWeekBar(date = today, phase = CyclePhase.LUTEAL))

        assertNull(guideBarFor(bars, null))
        assertNull(guideBarFor(bars, today.plusDays(1).toEpochDay()))
        assertNull(guideBarFor(emptyList(), today.toEpochDay()))
    }
}
