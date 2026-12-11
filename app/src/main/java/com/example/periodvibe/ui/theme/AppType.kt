package com.example.periodvibe.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

object AppType {

    @Composable
    fun ringNumber(size: TextUnit): TextStyle = MaterialTheme.typography.displayMedium.copy(
        fontSize = size,
        lineHeight = size * 1.05f,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.6).sp
    )

    @Composable
    fun ringUnit(size: TextUnit): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = size,
        fontWeight = FontWeight.SemiBold
    )

    @Composable
    fun eyebrow(): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 2.sp
    )

    @Composable
    fun timelineLabel(): TextStyle = MaterialTheme.typography.labelMedium

    @Composable
    fun timelineValue(): TextStyle = MaterialTheme.typography.labelLarge

    @Composable
    fun ringCaption(): TextStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold
    )

    @Composable
    fun statValue(size: TextUnit): TextStyle = MaterialTheme.typography.headlineMedium.copy(
        fontSize = size,
        lineHeight = size * 1.1f,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    )

    @Composable
    fun statLabel(): TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
    )

    @Composable
    fun supporting(): TextStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp)

    @Composable
    fun sectionLabel(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    )

    @Composable
    fun cardTitle(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.SemiBold
    )

    @Composable
    fun cardBody(): TextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 16.sp,
        lineHeight = 23.sp
    )

    @Composable
    fun emptyTitle(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    )

    @Composable
    fun emptyBody(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 15.sp,
        lineHeight = 22.sp
    )

    @Composable
    fun footnote(): TextStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)

    @Composable
    fun calendarWeekday(size: TextUnit): TextStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = size,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp
    )

    @Composable
    fun calendarDayNumber(size: TextUnit, weight: FontWeight): TextStyle =
        MaterialTheme.typography.bodyLarge.copy(
            fontSize = size,
            lineHeight = size * 1.25f,
            letterSpacing = 0.sp,
            fontWeight = weight
        )

    @Composable
    fun calendarLegendLabel(size: TextUnit): TextStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = size,
        fontWeight = FontWeight.Medium
    )

    @Composable
    fun calendarPanelDate(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    )

    @Composable
    fun calendarCellMeta(): TextStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 9.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp
    )

    @Composable
    fun calendarMetricValue(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
        fontWeight = FontWeight.Bold
    )

    @Composable
    fun historyPageTitle(size: TextUnit): TextStyle = MaterialTheme.typography.displaySmall.copy(
        fontSize = size,
        lineHeight = size * 1.12f,
        letterSpacing = (-0.7).sp,
        fontWeight = FontWeight.Bold
    )

    @Composable
    fun statisticsPageTitle(size: TextUnit): TextStyle = MaterialTheme.typography.displaySmall.copy(
        fontSize = size,
        lineHeight = size * 1.12f,
        letterSpacing = (-0.7).sp,
        fontWeight = FontWeight.Bold
    )

    @Composable
    fun historyAverageValue(size: TextUnit): TextStyle =
        MaterialTheme.typography.displayMedium.copy(
            fontSize = size,
            lineHeight = size * 1.08f,
            letterSpacing = (-1).sp,
            fontWeight = FontWeight.Bold
        )

    @Composable
    fun historyCardDateRange(size: TextUnit): TextStyle =
        MaterialTheme.typography.titleLarge.copy(
            fontSize = size,
            lineHeight = size * 1.25f,
            letterSpacing = (-0.2).sp,
            fontWeight = FontWeight.Bold
        )

    @Composable
    fun historyYearHeader(size: TextUnit): TextStyle =
        MaterialTheme.typography.headlineMedium.copy(
            fontSize = size,
            lineHeight = size * 1.16f,
            letterSpacing = (-0.4).sp,
            fontWeight = FontWeight.Bold
        )

    @Composable
    fun historyMetricValue(): TextStyle = MaterialTheme.typography.headlineSmall.copy(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.Bold
    )

    @Composable
    fun historyRowLabel(): TextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    )

    @Composable
    fun historyRowSupporting(): TextStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 14.sp,
        lineHeight = 20.sp
    )

    @Composable
    fun historyRowTrailing(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    )

    @Composable
    fun settingsRowTitle(): TextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium
    )

    @Composable
    fun settingsRowSupporting(): TextStyle = MaterialTheme.typography.bodySmall.copy(
        lineHeight = 18.sp
    )

    @Composable
    fun settingsSliderValue(): TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.SemiBold
    )

    @Composable
    fun settingsHeroValue(size: TextUnit): TextStyle =
        MaterialTheme.typography.displaySmall.copy(
            fontSize = size,
            lineHeight = size * 1.1f,
            letterSpacing = 0.sp
        )

    @Composable
    fun settingsHeroUnit(): TextStyle = MaterialTheme.typography.labelLarge

    @Composable
    fun settingsHeroLabel(): TextStyle = MaterialTheme.typography.labelMedium

    @Composable
    fun onboardingTitle(): TextStyle = MaterialTheme.typography.displaySmall

    @Composable
    fun onboardingBody(): TextStyle = MaterialTheme.typography.bodyLarge

    @Composable
    fun flowCta(): TextStyle = MaterialTheme.typography.titleMedium

    @Composable
    fun setupPageTitle(): TextStyle = MaterialTheme.typography.displaySmall

    @Composable
    fun setupPageSubtitle(): TextStyle = MaterialTheme.typography.bodyLarge

    @Composable
    fun setupHeroKicker(): TextStyle = MaterialTheme.typography.titleSmall

    @Composable
    fun setupHeroDate(compact: Boolean): TextStyle =
        if (compact) {
            MaterialTheme.typography.headlineMedium
        } else {
            MaterialTheme.typography.headlineLarge
        }

    @Composable
    fun setupHeroEmpty(compact: Boolean): TextStyle =
        if (compact) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.headlineSmall
        }

    @Composable
    fun setupHeroNote(): TextStyle = MaterialTheme.typography.bodyMedium

    @Composable
    fun setupFootnote(): TextStyle = MaterialTheme.typography.bodySmall
}
