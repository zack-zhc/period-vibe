package com.example.periodvibe.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FocusedDayCtaTest {

    private val today = LocalDate.of(2026, 12, 2)

    private fun resolve(
        focused: LocalDate,
        hasRecord: Boolean = false,
        hasCurrentCycle: Boolean = true,
        canRecord: Boolean = true
    ) = resolveFocusedDayCta(
        focusedDate = focused,
        today = today,
        hasRecord = hasRecord,
        hasCurrentCycle = hasCurrentCycle,
        canRecord = canRecord
    )

    @Test
    fun `future date falls back to back to today`() {
        assertEquals(
            FocusedDayCta.BackToToday,
            resolve(today.plusDays(1), hasRecord = false, canRecord = false)
        )
    }

    @Test
    fun `past day with record offers edit`() {
        assertEquals(FocusedDayCta.EditRecord, resolve(today.minusDays(2), hasRecord = true))
    }

    @Test
    fun `past day without record and recordable offers log`() {
        assertEquals(FocusedDayCta.LogRecord, resolve(today.minusDays(2), canRecord = true))
    }

    @Test
    fun `past day before first cycle falls back to back to today`() {
        assertEquals(FocusedDayCta.BackToToday, resolve(today.minusDays(200), canRecord = false))
    }

    @Test
    fun `today with record offers edit`() {
        assertEquals(FocusedDayCta.EditRecord, resolve(today, hasRecord = true))
    }

    @Test
    fun `today without record and active cycle offers log`() {
        assertEquals(
            FocusedDayCta.LogRecord,
            resolve(today, hasRecord = false, hasCurrentCycle = true)
        )
    }

    @Test
    fun `today without active cycle offers start cycle`() {
        assertEquals(
            FocusedDayCta.StartCycle,
            resolve(today, hasRecord = false, hasCurrentCycle = false)
        )
    }

    @Test
    fun `record wins over start cycle even when no active cycle`() {
        assertEquals(
            FocusedDayCta.EditRecord,
            resolve(today, hasRecord = true, hasCurrentCycle = false)
        )
    }
}
