package com.example.periodvibe.designpreview

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import com.example.periodvibe.ui.theme.PeriodVibeTheme

class StatisticsDesignPreviewActivity : ComponentActivity() {

    private val variantState = mutableStateOf("a")
    private val copyState = mutableStateOf("lean")
    private val darkState = mutableStateOf(false)

    private val controlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            applyIntent(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        applyIntent(intent)
        setContent {
            PeriodVibeTheme(darkTheme = darkState.value) {
                StatisticsEmptyDesignPreview(
                    variant = variantState.value,
                    copyDensity = copyState.value
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            controlReceiver,
            IntentFilter(ACTION_SET),
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    override fun onStop() {
        unregisterReceiver(controlReceiver)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntent(intent)
    }

    private fun applyIntent(intent: Intent) {
        variantState.value = intent.getStringExtra(EXTRA_VARIANT) ?: variantState.value
        copyState.value = intent.getStringExtra(EXTRA_COPY) ?: copyState.value
        darkState.value = intent.getBooleanExtra(EXTRA_DARK, darkState.value)
        Log.d(
            "StatisticsDesignPreview",
            "variant=${variantState.value} copy=${copyState.value} dark=${darkState.value}"
        )
    }

    private companion object {
        const val ACTION_SET = "com.example.periodvibe.statisticspreview.SET"
        const val EXTRA_VARIANT = "variant"
        const val EXTRA_COPY = "copy"
        const val EXTRA_DARK = "dark"
    }
}
