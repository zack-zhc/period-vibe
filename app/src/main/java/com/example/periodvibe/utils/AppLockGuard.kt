package com.example.periodvibe.utils

import com.example.periodvibe.navigation.Screen

/**
 * 应用锁豁免守卫：
 * 系统文件选择器（SAF）打开期间不触发自动锁定，返回后停留在原页面，无需重新输入 PIN。
 * 语言切换导致 Activity 重建时也跳过锁定，避免重建后弹出 PIN 码页面。
 *
 * 标记仅用于豁免"选择器打开导致的 ON_STOP"和"语言切换重建"，进程被杀后自动重置为 false，无安全残留。
 */
object AppLockGuard {

    @Volatile
    var isSystemPickerActive: Boolean = false

    /** 语言切换导致 Activity 重建，跳过下一次锁屏检查（重建后自动清除） */
    @Volatile
    var skipNextLockDueToLanguageChange: Boolean = false

    /** Activity 销毁前保存的导航栈，语言切换 / 重建后用于恢复原页面 */
    @Volatile
    var latestBackStack: List<Screen>? = null

    /**
     * 判断 ON_STOP 时是否需要立即锁定。
     * 文件选择器打开期间（isSystemPickerActive == true）跳过锁定，
     * 避免从文件管理返回时要求重新解锁。
     */
    fun shouldLockOnStop(isUnlocked: Boolean, appLockEnabled: Boolean): Boolean {
        return isUnlocked && appLockEnabled && !isSystemPickerActive
    }

    /**
     * 判断进入锁屏页时是否应自动弹出生物识别。
     * 需同时满足：用户在设置中开启了生物识别、设备支持生物识别、
     * 已设置 PIN（应用锁开启前提）、且当前未处于失败锁定倒计时。
     * 锁定期间不自动弹（倒计时结束由用户点击指纹按钮或输 PIN），
     * 手动点击指纹按钮不受此函数限制。
     */
    fun shouldPromptBiometric(
        biometricEnabled: Boolean,
        biometricAvailable: Boolean,
        hasPin: Boolean,
        lockoutActive: Boolean
    ): Boolean {
        return biometricEnabled && biometricAvailable && hasPin && !lockoutActive
    }
}
