package com.clarxxinn.gastoskwela

import android.app.Activity
import android.content.Context
import androidx.core.content.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchRoutingTest {
    @Test
    fun startupRespectsOnboardingAndAllowanceSetup() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val prefs = context.getSharedPreferences("gastoskwela_preferences", Context.MODE_PRIVATE)
        val onboarding = "onboarding_completed"
        val setup = "allowance_setup_completed"
        val original = prefs.all.filterKeys { it == onboarding || it == setup }

        fun checkLaunch(introDone: Boolean, setupDone: Boolean, expected: Class<out Activity>) {
            prefs.edit {
                putBoolean(onboarding, introDone)
                putBoolean(setup, setupDone)
            }
            val monitor = instrumentation.addMonitor(expected.name, null, false)
            try {
                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                context.startActivity(requireNotNull(launch))
                val screen = monitor.waitForActivityWithTimeout(5000)
                assertNotNull("Expected ${expected.simpleName}", screen)
                instrumentation.waitForIdleSync()
                instrumentation.runOnMainSync { screen.finish() }
                instrumentation.waitForIdleSync()
            } finally {
                instrumentation.removeMonitor(monitor)
            }
        }

        try {
            checkLaunch(false, false, OnboardingActivity::class.java)
            checkLaunch(true, false, AllowanceSetupActivity::class.java)
            checkLaunch(true, true, MainActivity::class.java)
        } finally {
            prefs.edit {
                remove(onboarding)
                remove(setup)
                original.forEach { (key, value) -> putBoolean(key, value as Boolean) }
            }
        }
    }
}
