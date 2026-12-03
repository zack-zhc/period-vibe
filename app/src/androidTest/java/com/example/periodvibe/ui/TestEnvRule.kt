package com.example.periodvibe.ui

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.io.File
import java.io.FileInputStream

/**
 * 测试环境：固定 zh-CN、预授权通知、关闭系统动画（Compose 动画会拖慢执行并让断言抖动）。
 *
 * 动画缩放是模拟器/设备上的全局设置，测试进程若被强杀（IDE Stop、`am force-stop`、崩溃），
 * `finally` 不会执行，`animator_duration_scale` 会一直停在 0——下次手动看 App 就没有动效了。
 * 因此把"原始值"先落盘成标记文件（Android/media 下，卸载 App 不会被清掉）：下一轮测试
 * 开始前若发现遗留标记，先把原始值恢复回去，再按正常流程关闭/恢复，异常退出只影响当轮。
 */
class TestEnvRule : TestRule {

    override fun apply(base: Statement, description: Description): Statement =
        object : Statement() {
            override fun evaluate() {
                val instrumentation = InstrumentationRegistry.getInstrumentation()
                val packageName = instrumentation.targetContext.packageName
                val marker = markerFile(instrumentation.targetContext)
                restoreStaleScale(marker)
                val originalScale = shell("settings get global animator_duration_scale")
                    .trim()
                    .ifEmpty { "1" }
                try {
                    writeMarker(marker, originalScale)
                    shell("settings put global animator_duration_scale 0")
                    shell("pm grant $packageName android.permission.POST_NOTIFICATIONS")
                    shell("cmd locale set-app-locales $packageName --locales zh-CN")
                    base.evaluate()
                } finally {
                    val restored = runCatching {
                        shell("settings put global animator_duration_scale $originalScale")
                    }.isSuccess
                    if (restored) marker.delete()
                }
            }
        }

    /** 上一轮被强杀时留下的原始值：先恢复再覆盖，避免把残留的 0 误当成用户原始设置。 */
    private fun restoreStaleScale(marker: File) {
        val stale = runCatching {
            marker.takeIf { it.exists() }?.readText()?.trim()?.takeIf { it.isNotEmpty() }
        }.getOrNull() ?: return
        shell("settings put global animator_duration_scale $stale")
        marker.delete()
    }

    private fun writeMarker(marker: File, value: String) {
        runCatching {
            marker.parentFile?.mkdirs()
            marker.writeText(value)
        }
    }

    private fun markerFile(context: Context): File {
        val dir = context.getExternalMediaDirs().firstOrNull() ?: context.filesDir
        return File(dir, MARKER_NAME)
    }

    private fun shell(command: String): String =
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand(command)
            .use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).readBytes().toString(Charsets.UTF_8)
            }

    private companion object {
        const val MARKER_NAME = "animator_duration_scale.original"
    }
}
