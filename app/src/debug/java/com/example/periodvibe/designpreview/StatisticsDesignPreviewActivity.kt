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

// ============================================================================
// 分析页空态设计预览宿主（仅 debug 源集，不进正式包）
//
// 打开方式：
//   adb shell am start -n com.example.periodvibe/.designpreview.StatisticsDesignPreviewActivity \
//     --es variant a --es copy full --ez dark false
//
// 运行中免重启切换（截图脚本用）：
//   adb shell am broadcast -a com.example.periodvibe.statisticspreview.SET \
//     --es variant b --es copy lean --ez dark true
//
// variant = before（现状对照）/ a（生长线）/ b（解锁阶梯）/ c（数据瓦片）
// copy    = full / lean / headline
// ============================================================================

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
