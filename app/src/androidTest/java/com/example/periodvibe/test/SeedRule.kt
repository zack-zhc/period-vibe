package com.example.periodvibe.test

import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.EntryPointAccessors
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

class SeedRule(
    private val block: (TestEntryPoint) -> Unit
) : TestRule {

    override fun apply(base: Statement, description: Description): Statement =
        object : Statement() {
            override fun evaluate() {
                val context = InstrumentationRegistry.getInstrumentation().targetContext
                val entryPoint = EntryPointAccessors.fromApplication(context, TestEntryPoint::class.java)
                block(entryPoint)
                base.evaluate()
            }
        }
}
