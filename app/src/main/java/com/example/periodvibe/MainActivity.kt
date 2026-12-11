package com.example.periodvibe

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.navigation.PeriodVibeNavHost
import com.example.periodvibe.ui.components.LocalAppFormFactorMetrics
import com.example.periodvibe.ui.components.LocalWindowSizeClass
import com.example.periodvibe.ui.components.SimpleAppFormFactorMetrics
import com.example.periodvibe.ui.components.appFormFactorFor
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.viewmodel.MainViewModel
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var notificationScheduler: NotificationScheduler

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        activityScope.launch {
            notificationScheduler.rescheduleAllNotifications()
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        window.isNavigationBarContrastEnforced = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            activityScope.launch {
                notificationScheduler.rescheduleAllNotifications()
            }
        }

        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()

            val settings by mainViewModel.settings.collectAsStateWithLifecycle()

            LaunchedEffect(settings?.appLockEnabled, settings?.privacyModeEnabled) {
                val secure = settings?.let { it.appLockEnabled || it.privacyModeEnabled } == true
                if (secure) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val darkTheme = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

            PeriodVibeTheme(
                darkTheme = darkTheme,
                dynamicColorEnabled = settings?.dynamicColorEnabled == true
            ) {
                val windowSizeClass = calculateWindowSizeClass(this@MainActivity)
                CompositionLocalProvider(
                    LocalWindowSizeClass provides windowSizeClass,
                    LocalAppFormFactorMetrics provides SimpleAppFormFactorMetrics(
                        appFormFactorFor(windowSizeClass)
                    )
                ) {
                    PeriodVibeNavHost(
                        mainViewModel = mainViewModel,
                        navigationRail =
                            windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
