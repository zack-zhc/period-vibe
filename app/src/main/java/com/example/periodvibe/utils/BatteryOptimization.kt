package com.example.periodvibe.utils

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings

// ============================================================================
// 电池优化状态查询与跳转。
//
// 为什么需要：系统（尤其国产 ROM 的省电/清理策略）对"未加入白名单"的应用会限制后台、
// 清理闹钟甚至强制停止——一旦被强制停止，AlarmManager 里排好的提醒会被系统清空，
// 且应用收不到开机广播，直到用户再次手动打开。提醒类应用受影响最直接，
// 因此在提醒设置页给出状态与一键入口。
//
// 跳转用系统的"电池优化"列表页（[Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS]），
// 而不是直接弹 `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` 授权框：
// 后者需要在清单里声明 REQUEST_IGNORE_BATTERY_OPTIMIZATIONS，且上架审核对该权限有
// "核心功能必须受影响"的额外要求；走系统列表页只多一次点击，没有政策风险。
// ============================================================================

object BatteryOptimization {

    /** 是否已被排除在电池优化之外（true = 允许不受限制地后台活动） */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * 打开系统里"我们"的电池设置入口：
     * 优先用电池优化列表页（`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`，需要用户在其中
     * 切到"所有应用"再把我们设为"不优化"）；个别 ROM 没实现该页时退回应用详情页
     * （应用信息 → 电池 → 不受限制）。
     */
    fun settingsIntent(context: Context): Intent {
        val ignoreList = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (ignoreList.resolveActivity(context.packageManager) != null) {
            return ignoreList
        }
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
        }
    }
}
