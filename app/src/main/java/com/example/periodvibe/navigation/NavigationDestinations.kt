package com.example.periodvibe.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface Screen : NavKey, java.io.Serializable {
    @Serializable
    data object Loading : Screen

    @Serializable
    data object AppLock : Screen

    @Serializable
    data object Onboarding : Screen

    @Serializable
    data object InitialSetup : Screen

    @Serializable
    data object Home : Screen

    @Serializable
    data object Calendar : Screen

    @Serializable
    data object Statistics : Screen

    @Serializable
    data object History : Screen

    @Serializable
    data class HistoryDetail(val cycleId: Long) : Screen

    @Serializable
    data object Settings : Screen

    @Serializable
    data object DeveloperOptions : Screen

    @Serializable
    data object CycleParameters : Screen

    @Serializable
    data object Reminders : Screen

    @Serializable
    data object Privacy : Screen

    @Serializable
    data object DataManagement : Screen
}

val TopLevelScreens = listOf(
    Screen.Home,
    Screen.Calendar,
    Screen.Statistics
)

val ChromeHiddenScreens = setOf(
    Screen.Loading,
    Screen.Onboarding,
    Screen.InitialSetup,
    Screen.AppLock
)

val BottomBarHiddenScreens = setOf(
    Screen.Settings,
    Screen.CycleParameters,
    Screen.Reminders,
    Screen.Privacy,
    Screen.DataManagement,
    Screen.DeveloperOptions
)
