package com.example.periodvibe.ui

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.io.File
import java.io.FileInputStream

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
