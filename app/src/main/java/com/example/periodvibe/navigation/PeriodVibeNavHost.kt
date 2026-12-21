package com.example.periodvibe.navigation

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.applock.AppLockScreen
import com.example.periodvibe.ui.applock.PinSetupMode
import com.example.periodvibe.ui.applock.PinSetupScreen
import com.example.periodvibe.ui.applock.PinSetupViewModel
import com.example.periodvibe.ui.components.AdaptiveSheet
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.LocalNavRailVisible
import com.example.periodvibe.ui.components.bottomBarContentWindowInsets
import com.example.periodvibe.ui.components.currentWindowSizeClass
import com.example.periodvibe.ui.components.rememberReducedMotion
import com.example.periodvibe.ui.components.supportsListDetailPanes
import com.example.periodvibe.ui.calendar.CalendarExpressiveScreen
import com.example.periodvibe.ui.home.HomeExpressiveScreen
import com.example.periodvibe.ui.home.PeriodBottomNavigation
import com.example.periodvibe.ui.home.PeriodNavigationRail
import com.example.periodvibe.ui.home.RecordSheetHeightFraction
import com.example.periodvibe.ui.components.LocalPredictiveBackCardState
import com.example.periodvibe.ui.components.PredictiveBackCard
import com.example.periodvibe.ui.components.PredictiveBackCardState
import com.example.periodvibe.ui.history.HistoryExpressiveDetailScreen
import com.example.periodvibe.ui.history.HistoryExpressiveScreen
import com.example.periodvibe.ui.onboarding.OnboardingM3Screen
import com.example.periodvibe.ui.settings.CycleParametersM3Screen
import com.example.periodvibe.ui.settings.DataManagementM3Screen
import com.example.periodvibe.ui.settings.DeveloperOptionsM3Screen
import com.example.periodvibe.ui.settings.PrivacyM3Screen
import com.example.periodvibe.ui.settings.RemindersM3Screen
import com.example.periodvibe.ui.settings.SettingsExpressiveScreen
import com.example.periodvibe.ui.settings.SettingsDetailItem
import com.example.periodvibe.ui.settings.SettingsViewModel
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.settings.components.LocalSettingsListDetailPane
import com.example.periodvibe.ui.setup.InitialSetupM3Screen
import com.example.periodvibe.ui.statistics.StatisticsExpressiveScreen
import com.example.periodvibe.ui.viewmodel.MainViewModel
import com.example.periodvibe.utils.AppLockGuard
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

private const val ANIMATION_DURATION = 300
private const val PREDICTIVE_POP_DURATION = 350
private val PREDICTIVE_POP_FADE_OUT_DURATION = (PREDICTIVE_POP_DURATION * 0.35f).toInt()
private val PredictivePopEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

private fun predictivePopTransform(): ContentTransform {
    val scaleSpec = tween<Float>(PREDICTIVE_POP_DURATION, easing = PredictivePopEasing)
    return (
        scaleIn(initialScale = 1.1f, animationSpec = scaleSpec) +
            fadeIn(
                animationSpec = tween(
                    durationMillis = PREDICTIVE_POP_DURATION - PREDICTIVE_POP_FADE_OUT_DURATION,
                    delayMillis = PREDICTIVE_POP_FADE_OUT_DURATION,
                    easing = PredictivePopEasing
                )
            )
        ).togetherWith(
        scaleOut(targetScale = 0.9f, animationSpec = scaleSpec) +
            fadeOut(
                animationSpec = tween(
                    durationMillis = PREDICTIVE_POP_FADE_OUT_DURATION,
                    easing = PredictivePopEasing
                )
            )
    )
}

private val CardPopMetadata = metadata {
    put(NavDisplay.PredictivePopTransitionKey) {
        ContentTransform(EnterTransition.None, ExitTransition.None)
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalAnimationApi::class,
    ExperimentalMaterial3AdaptiveApi::class
)
@Composable
fun PeriodVibeNavHost(
    mainViewModel: MainViewModel,
    navigationRail: Boolean,
    modifier: Modifier = Modifier
) {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val showOnboarding by mainViewModel.showOnboarding.collectAsStateWithLifecycle()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()

    var showPinSetupSheet by rememberSaveable { mutableStateOf(false) }
    var pinSetupMode by remember { mutableStateOf(PinSetupMode.SETUP) }
    var preLockBackStack by rememberSaveable { mutableStateOf<List<Screen>?>(null) }
    val pinSetupViewModel: PinSetupViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val motionScheme = MaterialTheme.motionScheme
    val slideInFromRightMetadata = remember(reducedMotion, motionScheme) {
        val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
        metadata {
            put(NavDisplay.TransitionKey) {
                if (reducedMotion) {
                    (
                        fadeIn(animationSpec = effectsSpec) togetherWith
                            fadeOut(animationSpec = effectsSpec)
                    ).using(null)
                } else {
                    (
                        slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = tween(ANIMATION_DURATION)
                        ) togetherWith
                            slideOutHorizontally(
                                targetOffsetX = { -it / 3 },
                                animationSpec = tween(ANIMATION_DURATION)
                            )
                    ).using(null)
                }
            }

            put(NavDisplay.PopTransitionKey) {
                if (reducedMotion) {
                    (
                        fadeIn(animationSpec = effectsSpec) togetherWith
                            fadeOut(animationSpec = effectsSpec)
                    ).using(null)
                } else {
                    (
                        slideInHorizontally(
                            initialOffsetX = { -it / 3 },
                            animationSpec = tween(ANIMATION_DURATION)
                        ) togetherWith
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(ANIMATION_DURATION)
                            )
                    ).using(null)
                }
            }

            put(NavDisplay.PredictivePopTransitionKey) {
                if (reducedMotion) {
                    (
                        fadeIn(animationSpec = effectsSpec) togetherWith
                            fadeOut(animationSpec = effectsSpec)
                    ).using(null)
                } else {
                    predictivePopTransform().using(null)
                }
            }
        }
    }
    val lockTransitionMetadata = remember(reducedMotion, motionScheme) {
        val effectsSpec = motionScheme.defaultEffectsSpec<Float>()
        metadata {
            put(NavDisplay.TransitionKey) {
                ContentTransform(EnterTransition.None, ExitTransition.None).using(null)
            }
            put(NavDisplay.PopTransitionKey) {
                if (reducedMotion) {
                    (
                        fadeIn(animationSpec = effectsSpec) togetherWith
                            fadeOut(animationSpec = effectsSpec)
                    ).using(null)
                } else {
                    (
                        fadeIn(animationSpec = tween(ANIMATION_DURATION)) +
                            scaleIn(
                                initialScale = 0.97f,
                                animationSpec = tween(ANIMATION_DURATION)
                            )
                    ).togetherWith(
                        fadeOut(animationSpec = tween(ANIMATION_DURATION)) +
                            scaleOut(
                                targetScale = 1.03f,
                                animationSpec = tween(ANIMATION_DURATION)
                            )
                    ).using(null)
                }
            }

            put(NavDisplay.PredictivePopTransitionKey) {
                if (reducedMotion) {
                    (
                        fadeIn(animationSpec = effectsSpec) togetherWith
                            fadeOut(animationSpec = effectsSpec)
                    ).using(null)
                } else {
                    (
                        fadeIn(animationSpec = tween(ANIMATION_DURATION)) togetherWith
                            fadeOut(animationSpec = tween(ANIMATION_DURATION))
                    ).using(null)
                }
            }
        }
    }
    val bottomBarFadeSpec = remember(motionScheme) {
        motionScheme.fastEffectsSpec<Float>()
    }

    val navState = rememberPeriodVibeNavState()
    val navStateUpdated by androidx.compose.runtime.rememberUpdatedState(navState)
    val showOnboardingUpdated by androidx.compose.runtime.rememberUpdatedState(showOnboarding)
    val settingsUpdated by androidx.compose.runtime.rememberUpdatedState(settings)

    var cardState by remember { mutableStateOf(PredictiveBackCardState()) }
    val navigationEventDispatcher =
        LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(navigationEventDispatcher) {
        navigationEventDispatcher?.transitionState?.collect { transitionState ->
            if (transitionState is NavigationEventTransitionState.InProgress) {
                cardState = cardState.onGestureStarted(transitionState.latestEvent.swipeEdge)
            }
        }
    }

    var isUnlocked by remember { mutableStateOf(AppLockGuard.isUnlocked) }
    fun setUnlocked(unlocked: Boolean) {
        isUnlocked = unlocked
        AppLockGuard.isUnlocked = unlocked
    }
    var lastStoppedAt by remember { mutableLongStateOf(0L) }

    fun markUnlocked() {
        setUnlocked(true)
        AppLockGuard.lastUnlockedAt = SystemClock.elapsedRealtime()
        lastStoppedAt = 0L
    }

    val unlockAndRestore: () -> Unit = {
        markUnlocked()
        cardState = cardState.onReset()
        val restoreStack = preLockBackStack
        preLockBackStack = null
        if (showOnboardingUpdated == true) {
            navState.resetTo(Screen.Onboarding)
        } else {
            navState.restoreCurrentStack(restoreStack ?: listOf(Screen.Home))
        }
    }

    val activity = LocalContext.current as? android.app.Activity
    LifecycleStartEffect(Unit) {
        AppLockGuard.isSystemPickerActive = false

        val delayMinutes = settingsUpdated?.appLockDelayMinutes ?: 0
        val elapsedSinceUnlock = SystemClock.elapsedRealtime() - AppLockGuard.lastUnlockedAt
        if (!isUnlocked && AppLockGuard.lastUnlockedAt > 0L &&
            elapsedSinceUnlock < delayMinutes * 60_000L
        ) {
            unlockAndRestore()
        }
        onStopOrDispose {
            lastStoppedAt = SystemClock.elapsedRealtime()
            val changingConfigurations = activity?.isChangingConfigurations == true
            if (AppLockGuard.shouldLockOnStop(
                    isUnlocked = isUnlocked,
                    appLockEnabled = settingsUpdated?.appLockEnabled == true,
                    isChangingConfigurations = changingConfigurations
                )
            ) {
                setUnlocked(false)
            }
        }
    }

    LaunchedEffect(showOnboarding, settings, isUnlocked, showPinSetupSheet) {
        val currentSettings = settingsUpdated ?: return@LaunchedEffect
        if (showOnboardingUpdated != null) {
            val currentDest = navStateUpdated.currentDestination
            cardState = cardState.onReset()

            val needsAppLock = currentSettings.appLockEnabled && !isUnlocked && !showPinSetupSheet

            val targetDestination = when {
                needsAppLock -> Screen.AppLock
                showOnboardingUpdated == true -> Screen.Onboarding
                else -> Screen.Home
            }

            when {
                currentDest == Screen.Loading -> {
                    navStateUpdated.replaceWith(targetDestination)
                }
                needsAppLock && currentDest != Screen.AppLock -> {
                    preLockBackStack = navStateUpdated.getCurrentStack()
                    navStateUpdated.replaceWith(Screen.AppLock)
                }
                !needsAppLock && currentDest == Screen.AppLock -> {
                    navStateUpdated.restoreCurrentStack(preLockBackStack ?: listOf(Screen.Home))
                }
            }
        }
    }

    val navigateToDetail: (Screen) -> Unit = { screen ->
        cardState = cardState.onReset()
        navState.navigateToDetail(screen)
    }

    val openHistoryDetail: (Long) -> Unit = { cycleId ->
        cardState = cardState.onReset()
        if (navState.currentDestination is Screen.HistoryDetail) {
            navState.goBack()
        }
        navState.navigateToDetail(Screen.HistoryDetail(cycleId))
    }

    val navigateToTopLevel: (Screen) -> Unit = { screen ->
        cardState = cardState.onReset()
        navState.navigateToTopLevel(screen)
    }

    val goBack: () -> Unit = {
        cardState = if (navigationEventDispatcher?.transitionState?.value
                is NavigationEventTransitionState.InProgress
        ) {
            cardState.onGestureCommitted()
        } else {
            cardState.onRegularBack()
        }
        navState.goBack()
    }

    val resetTo: (Screen) -> Unit = { screen ->
        cardState = cardState.onReset()
        navState.resetTo(screen)
    }

    val listDetailPanes = supportsListDetailPanes(currentWindowSizeClass())
    val listDetailStrategy = rememberListDetailSceneStrategy<Screen>(
        backNavigationBehavior = BackNavigationBehavior.PopUntilContentChange
    )
    val sceneStrategies: List<SceneStrategy<Screen>> =
        if (listDetailPanes) listOf(listDetailStrategy) else emptyList()

    val entryProvider = entryProvider<Screen> {
        entry<Screen.Loading> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            )
        }

        entry<Screen.AppLock>(metadata = lockTransitionMetadata) {
            AppLockScreen(
                biometricEnabled = settings?.appLockBiometricEnabled == true,
                onUnlock = unlockAndRestore,
                onForgotPin = {
                    scope.launch {
                        settingsViewModel.resetAppLock()
                        settingsViewModel.clearAllData()
                        markUnlocked()
                        preLockBackStack = null
                        resetTo(Screen.Onboarding)
                    }
                }
            )
        }

        entry<Screen.Onboarding> {
            OnboardingM3Screen(
                onComplete = {
                    mainViewModel.markOnboardingCompleted()
                    resetTo(Screen.InitialSetup)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        entry<Screen.InitialSetup> {
            InitialSetupM3Screen(
                onComplete = {
                    resetTo(Screen.Home)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        entry<Screen.Home> {
            HomeExpressiveScreen(
                onSettingsClick = { navigateToDetail(Screen.Settings) },
                onOpenCalendar = { navigateToTopLevel(Screen.Calendar) },
                isCurrent = navState.currentDestination == Screen.Home,
                modifier = Modifier.fillMaxSize()
            )
        }

        entry<Screen.Calendar> {
            CalendarExpressiveScreen(
                onNavigateToHistory = { navigateToDetail(Screen.History) },
                onNavigateToSettings = { navigateToDetail(Screen.Settings) },
                onDateClick = {},
                modifier = Modifier.fillMaxSize()
            )
        }

        entry<Screen.Settings>(
            metadata = SettingsListDetailMetadata.ListPane +
                slideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentWindowInsets = bottomBarContentWindowInsets()
                ) { paddingValues ->
                    CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                        SettingsExpressiveScreen(
                            onNavigateToCycleParameters = {
                                navigateToDetail(Screen.CycleParameters)
                            },
                            onNavigateToReminders = { navigateToDetail(Screen.Reminders) },
                            onNavigateToPrivacy = { navigateToDetail(Screen.Privacy) },
                            onNavigateToDataManagement = {
                                navigateToDetail(Screen.DataManagement)
                            },
                            onNavigateToDeveloperOptions = {
                                navigateToDetail(Screen.DeveloperOptions)
                            },
                            selectedItem = when (navState.backStack.lastOrNull()) {
                                Screen.CycleParameters -> SettingsDetailItem.CycleParameters
                                Screen.Reminders -> SettingsDetailItem.Reminders
                                Screen.Privacy -> SettingsDetailItem.Privacy
                                Screen.DataManagement -> SettingsDetailItem.DataManagement
                                else -> null
                            },
                            onNavigateBack = goBack,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = paddingValues
                        )
                    }
                }
            }
        }

        entry<Screen.History>(
            metadata = HistoryListDetailMetadata.ListPane +
                slideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                HistoryExpressiveScreen(
                    onNavigateBack = goBack,
                    onCycleClick = openHistoryDetail,
                    onRequestExitDetail = {
                        if (navState.currentDestination is Screen.HistoryDetail) goBack()
                    },
                    listDetailPane = listDetailPanes,
                    selectedCycleId = (navState.backStack.lastOrNull() as? Screen.HistoryDetail)?.cycleId
                )
            }
        }

        entry<Screen.HistoryDetail>(
            metadata = HistoryListDetailMetadata.DetailPane +
                slideInFromRightMetadata +
                CardPopMetadata
        ) { key ->
            PredictiveBackCard {
                HistoryExpressiveDetailScreen(
                    cycleId = key.cycleId,
                    listDetailPane = listDetailPanes,
                    onNavigateBack = goBack,
                    onDeleted = goBack,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        entry<Screen.Statistics> {
            StatisticsExpressiveScreen(
                onNavigateToSettings = { navigateToDetail(Screen.Settings) }
            )
        }

        entry<Screen.DeveloperOptions>(metadata = slideInFromRightMetadata + CardPopMetadata) {
            PredictiveBackCard {
                DeveloperOptionsM3Screen(
                    modifier = Modifier.fillMaxSize(),
                    onNavigateBack = goBack,
                    onResetOnboarding = {
                        mainViewModel.resetOnboarding {
                            resetTo(Screen.Onboarding)
                        }
                    }
                )
            }
        }

        entry<Screen.CycleParameters>(
            metadata = SettingsListDetailMetadata.DetailPane +
                slideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                    CycleParametersM3Screen(
                        onNavigateBack = goBack
                    )
                }
            }
        }

        entry<Screen.Reminders>(
            metadata = SettingsListDetailMetadata.DetailPane +
                slideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                    RemindersM3Screen(
                        onNavigateBack = goBack
                    )
                }
            }
        }

        entry<Screen.Privacy>(
            metadata = SettingsListDetailMetadata.DetailPane +
                slideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                    PrivacyM3Screen(
                        onNavigateBack = goBack,
                        onNavigateToPinSetup = { mode ->
                            pinSetupViewModel.resetPin()
                            pinSetupMode = mode
                            showPinSetupSheet = true
                        }
                    )
                }
            }
        }

        entry<Screen.DataManagement>(
            metadata = SettingsListDetailMetadata.DetailPane +
                slideInFromRightMetadata +
                CardPopMetadata
        ) {
            PredictiveBackCard {
                CompositionLocalProvider(LocalSettingsListDetailPane provides listDetailPanes) {
                    DataManagementM3Screen(
                        onNavigateBack = goBack
                    )
                }
            }
        }
    }

    val currentDest = navState.backStack.lastOrNull()
    val chromeVisible = currentDest !in ChromeHiddenScreens &&
        currentDest !in BottomBarHiddenScreens
    val showRail = navigationRail && chromeVisible
    val showBottomBar = !navigationRail && chromeVisible

    Row(modifier = modifier.fillMaxSize()) {
        if (showRail) {
            PeriodNavigationRail(
                currentTopLevel = navState.topLevelKey,
                onNavigate = navigateToTopLevel,
                modifier = Modifier.fillMaxHeight()
            )
        }
        Scaffold(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(
                    if (showRail) {
                        Modifier.consumeWindowInsets(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                        )
                    } else {
                        Modifier
                    }
                ),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            bottomBar = {
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = fadeIn(animationSpec = bottomBarFadeSpec),
                    exit = fadeOut(animationSpec = bottomBarFadeSpec)
                ) {
                    PeriodBottomNavigation(
                        currentTopLevel = navState.topLevelKey,
                        onNavigate = navigateToTopLevel
                    )
                }
            }
        ) { bottomBarPadding ->
            CompositionLocalProvider(
                LocalBottomBarInset provides bottomBarPadding.calculateBottomPadding(),
                LocalNavRailVisible provides showRail,
                LocalPredictiveBackCardState provides cardState
            ) {
                NavDisplay(
                    backStack = navState.backStack,
                    entryProvider = entryProvider,
                    onBack = goBack,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator()
                    ),
                    sceneStrategies = sceneStrategies,
                    transitionSpec = {
                        ContentTransform(EnterTransition.None, ExitTransition.None).using(null)
                    },
                    popTransitionSpec = {
                        ContentTransform(EnterTransition.None, ExitTransition.None).using(null)
                    },
                    predictivePopTransitionSpec = {
                        ContentTransform(EnterTransition.None, ExitTransition.None).using(null)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                )
            }
        }
    }

    if (showPinSetupSheet) {
        val pinWindowClass = currentWindowSizeClass()
        val pinMetrics = remember(pinWindowClass) {
            SettingsMetrics.forWindowSizeClass(pinWindowClass)
        }
        val dismissSheet: () -> Unit = {
            pinSetupViewModel.resetPin()
            showPinSetupSheet = false
        }
        val onPinSet: () -> Unit = {
            markUnlocked()
        }
        AdaptiveSheet(
            onDismissRequest = dismissSheet,
            metrics = pinMetrics,
            phoneHeightFraction = RecordSheetHeightFraction
        ) { sheetScope ->
            PinSetupScreen(
                onPinSet = {
                    onPinSet()
                    sheetScope.dismissAfterAnimation { showPinSetupSheet = false }
                },
                viewModel = pinSetupViewModel,
                mode = pinSetupMode,
                metrics = pinMetrics,
                onCancel = { sheetScope.dismissAfterAnimation { dismissSheet() } }
            )
        }
    }
}
