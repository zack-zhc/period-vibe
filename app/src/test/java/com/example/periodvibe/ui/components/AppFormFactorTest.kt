package com.example.periodvibe.ui.components

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
class AppFormFactorTest {

    private fun factor(widthDp: Int, heightDp: Int): AppFormFactor =
        appFormFactorFor(windowSizeClassFor(DpSize(widthDp.dp, heightDp.dp)))

    @Test
    fun `宽 Compact 一律 Portrait`() {
        assertEquals(AppFormFactor.Portrait, factor(599, 400))
        assertEquals(AppFormFactor.Portrait, factor(599, 1000))
        assertEquals(AppFormFactor.Portrait, factor(400, 400))
    }

    @Test
    fun `高度 Compact 且宽非 Compact 落 WideCompact（480dp 边界）`() {
        assertEquals(AppFormFactor.WideCompact, factor(600, 479))
        assertEquals(AppFormFactor.WideCompact, factor(840, 479))
        assertEquals(AppFormFactor.WideCompact, factor(914, 411))
        assertEquals(AppFormFactor.WideCompact, factor(1200, 450))
    }

    @Test
    fun `宽 Medium 且高度非 Compact 落 Wide（600 840 边界）`() {
        assertEquals(AppFormFactor.Wide, factor(600, 480))
        assertEquals(AppFormFactor.Wide, factor(839, 900))
        assertEquals(AppFormFactor.Wide, factor(773, 841))
    }

    @Test
    fun `宽 Expanded 且高度非 Compact 落 Tablet（840 480 边界）`() {
        assertEquals(AppFormFactor.Tablet, factor(840, 480))
        assertEquals(AppFormFactor.Tablet, factor(900, 500))
        assertEquals(AppFormFactor.Tablet, factor(1280, 800))
    }
}
