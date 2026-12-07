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
// 设计预览宿主（仅 debug 源集，不进正式包）
//
// 用途：不修改任何产品代码的前提下，把「历史页空态」候选方案直接跑在模拟器/真机上，
// 全屏、带真实顶栏与底栏、可截屏。正式方案确认后再回填到 HistoryExpressiveScreen。
//
// 打开方式（debug 包）：
//   adb shell am start -n com.example.periodvibe/.designpreview.DesignPreviewActivity \
//     --es variant a --ez dark false
//   variant = a（时间轴）/ b（记录册卡叠）/ c（周期环）
//   dark    = 深色主题
//
// 运行中免重启切换（截图脚本用，也方便真机上对比）：
//   adb shell am broadcast -a com.example.periodvibe.designpreview.SET \
//     --es variant b --ez dark false
// ============================================================================

class DesignPreviewActivity : ComponentActivity() {

    private val variantState = mutableStateOf("a")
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
                HistoryEmptyDesignPreview(variant = variantState.value)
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
        variantState.value = intent.getStringExtra(EXTRA_VARIANT) ?: "a"
        darkState.value = intent.getBooleanExtra(EXTRA_DARK, false)
        Log.d("DesignPreview", "variant=${variantState.value} dark=${darkState.value}")
    }

    private companion object {
        const val ACTION_SET = "com.example.periodvibe.designpreview.SET"
        const val EXTRA_VARIANT = "variant"
        const val EXTRA_DARK = "dark"
    }
}
