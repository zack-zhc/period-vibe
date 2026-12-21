package com.example.periodvibe.quality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExpressiveMotionConventionsTest {

    private val repoRoot: File = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
        .firstOrNull { File(it, "settings.gradle.kts").isFile && File(it, "app/src/main").isDirectory }
        ?: error("repo root not found from ${System.getProperty("user.dir") ?: "."}")

    private val mainRoot: File = File(repoRoot, "app/src/main/java/com/example/periodvibe")

    private fun mainKotlinFiles(): List<File> =
        mainRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()

    private fun source(relativePath: String): String = File(mainRoot, relativePath).readText()

    private val tweenCall = Regex("""\btween\s*(?:<[^>]+>)?\s*\(""")
    private val springCall = Regex("""\bspring\s*(?:<[^>]+>)?\s*\(""")

    @Test
    fun `theme uses the expressive motion scheme`() {
        assertTrue(source("ui/theme/Theme.kt").contains("motionScheme = MotionScheme.expressive()"))
    }

    @Test
    fun `duration specs and custom springs are limited to non-spring loops oscillator card and page navigation`() {
        val allowedTweenCounts = mapOf(
            "navigation/PeriodVibeNavHost.kt" to 13,
            "ui/calendar/CalendarExpressiveScreen.kt" to 1,
            "ui/components/PredictiveBackCard.kt" to 2,
            "ui/applock/PinKeyboard.kt" to 1,
            "ui/onboarding/OnboardingM3Screen.kt" to 2,
            "ui/home/PhaseBloom.kt" to 1,
        )
        val offenders = mutableListOf<String>()
        mainKotlinFiles().forEach { file ->
            val relativePath = file.relativeTo(mainRoot).invariantSeparatorsPath
            val text = file.readText()
            val springCount = springCall.findAll(text).count()
            if (springCount > 0) offenders += "$relativePath: raw spring() x$springCount"
            val expectedTweens = allowedTweenCounts[relativePath] ?: 0
            val actualTweens = tweenCall.findAll(text).count()
            if (actualTweens != expectedTweens) {
                offenders += "$relativePath: tween() x$actualTweens, expected $expectedTweens"
            }
        }
        assertTrue(
            "expressive motion migration regressed; only documented non-spring exceptions may keep tween and no raw spring is allowed:\n" +
                offenders.joinToString("\n"),
            offenders.isEmpty()
        )
    }

    @Test
    fun `page navigation uses non-elastic timing instead of spatial springs`() {
        val routeNavigation = source("navigation/PeriodVibeNavHost.kt")
        assertTrue(routeNavigation.contains("tween(ANIMATION_DURATION)"))
        assertTrue(!routeNavigation.contains("SpatialSpec"))

        val calendar = source("ui/calendar/CalendarExpressiveScreen.kt")
        assertTrue(calendar.contains("PageScrollAnimationSpec"))
        assertTrue(!calendar.contains("SpatialSpec"))

        val onboarding = source("ui/onboarding/OnboardingM3Screen.kt")
        assertEquals(
            2,
            Regex("""animationSpec = PageScrollAnimationSpec""").findAll(onboarding).count()
        )
        assertTrue(!onboarding.contains("defaultSpatialSpec<Float>"))
    }

    @Test
    fun `expressive spring values come from the theme instead of hardcoded damping ratios`() {
        val offenders = mainKotlinFiles().filter { it.readText().contains("dampingRatio") }
            .map { it.relativeTo(mainRoot).invariantSeparatorsPath }
        assertTrue("use MaterialTheme.motionScheme tokens instead of custom springs: $offenders", offenders.isEmpty())
    }

    @Test
    fun `history swipe settle is interruptible and receives release velocity`() {
        val text = source("ui/history/HistoryComponents.kt")
        assertTrue(text.contains("Animatable("))
        assertTrue(text.contains("initialVelocity"))
        assertTrue(text.contains("defaultSpatialSpec"))
        assertTrue(!text.contains("SwipeSnapSpec"))
    }

    @Test
    fun `spatial motion sites consult the reduced motion preference`() {
        val reducedMotionSites = listOf(
            "navigation/PeriodVibeNavHost.kt",
            "ui/applock/PinKeyboard.kt",
            "ui/applock/PinSetupScreen.kt",
            "ui/calendar/CalendarExpressiveScreen.kt",
            "ui/calendar/CalendarFullPageUi.kt",
            "ui/history/HistoryComponents.kt",
            "ui/history/HistoryExpressiveScreen.kt",
            "ui/home/HomeExpressiveScreen.kt",
            "ui/home/HomeWeekChart.kt",
            "ui/home/PhaseBloom.kt",
            "ui/onboarding/OnboardingM3Screen.kt",
            "ui/statistics/ExpressiveTrendChart.kt",
            "ui/statistics/StatisticsExpressiveScreen.kt",
        )
        val offenders = reducedMotionSites.filterNot { source(it).contains("rememberReducedMotion") }
        assertTrue("spatial motion needs a reduced-motion branch: $offenders", offenders.isEmpty())
    }

    @Test
    fun `reduced motion spatial animations snap instead of keeping legacy durations`() {
        val snapCall = Regex("""\bsnap\s*(?:<[^>]+>)?\s*\(""")
        listOf(
            "ui/home/HomeWeekChart.kt",
            "ui/calendar/CalendarFullPageUi.kt",
            "ui/onboarding/OnboardingM3Screen.kt",
            "ui/statistics/StatisticsExpressiveScreen.kt",
        ).forEach { path ->
            val text = source(path)
            assertTrue("$path should snap reduced-motion spatial values", snapCall.containsMatchIn(text))
        }
    }
}
