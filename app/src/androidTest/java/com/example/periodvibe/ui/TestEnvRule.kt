package com.example.periodvibe.ui

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.io.FileInputStream

class TestEnvRule : TestRule {

    override fun apply(base: Statement, description: Description): Statement =
        object : Statement() {
            override fun evaluate() {
                val instrumentation = InstrumentationRegistry.getInstrumentation()
                val packageName = instrumentation.targetContext.packageName
                val originalScale = shell("settings get global animator_duration_scale")
                    .trim()
                    .ifEmpty { "1" }
                try {
                    shell("settings put global animator_duration_scale 0")
                    shell("pm grant $packageName android.permission.POST_NOTIFICATIONS")
                    shell("cmd locale set-app-locales $packageName --locales zh-CN")
                    base.evaluate()
                } finally {
                    shell("settings put global animator_duration_scale $originalScale")
                }
            }
        }

    private fun shell(command: String): String =
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand(command)
            .use { descriptor ->
                FileInputStream(descriptor.fileDescriptor).readBytes().toString(Charsets.UTF_8)
            }
}
