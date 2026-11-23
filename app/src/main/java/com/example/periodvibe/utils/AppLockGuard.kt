package com.example.periodvibe.utils

/**
 * 应用锁豁免守卫：
 * 系统文件选择器（SAF）打开期间不触发自动锁定，返回后停留在原页面，无需重新输入 PIN。
 *
 * 同时持有本次进程的解锁会话：Activity 因配置变更（横竖屏、折叠/展开、系统深浅色）重建后，
 * 组合内 `remember` 状态全部归零，解锁状态必须挂在这里才不会重建后重新弹出锁屏页。
 * 这里的所有标记都是进程级而非持久化的——Activity 重建后仍然有效，进程被杀（含系统恢复）
 * 后自动归零，所以冷启动、从多任务恢复都照常要求验证，不存在"解锁态被带到下次启动"的安全残留。
 */
object AppLockGuard {

    @Volatile
    var isSystemPickerActive: Boolean = false

    /**
     * 本次进程内是否已解锁（PIN / 生物识别 / 刚设置完 PIN）。
     * 配置变更重建 Activity 后据此恢复解锁态；进程被杀后归零。
     */
    @Volatile
    var isUnlocked: Boolean = false

    /**
     * 上次解锁时间（elapsedRealtime），用于自动锁定宽限期判断。
     * 放进程级：重建 Activity 后宽限期依然从真正的解锁时刻算起，不会因旋转而失效。
     */
    @Volatile
    var lastUnlockedAt: Long = 0L

    /**
     * 判断 ON_STOP 时是否需要立即锁定。
     * - 文件选择器打开期间（isSystemPickerActive == true）跳过锁定，
     *   避免从文件管理返回时要求重新解锁；
     * - 配置变更（横竖屏 / 折叠展开 / 深浅色）引起的 ON_STOP 不是"切到后台"，
     *   跳过锁定，否则刚输过 PIN 的用户会被要求再验证一次。
     */
    fun shouldLockOnStop(
        isUnlocked: Boolean,
        appLockEnabled: Boolean,
        isChangingConfigurations: Boolean = false
    ): Boolean {
        return isUnlocked && appLockEnabled && !isSystemPickerActive && !isChangingConfigurations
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
