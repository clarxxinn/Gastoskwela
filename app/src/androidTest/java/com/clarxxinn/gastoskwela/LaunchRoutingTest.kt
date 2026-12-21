package com.clarxxinn.gastoskwela

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.ContextThemeWrapper
import androidx.core.content.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchRoutingTest {
    @Test
    fun launchArtworkFitsInsideSplashMask() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val theme = ContextThemeWrapper(context, R.style.Theme_Gastoskwela_Starting)
        val attrs = theme.obtainStyledAttributes(
            intArrayOf(androidx.core.splashscreen.R.attr.windowSplashScreenAnimatedIcon)
        )
        val icon = try {
            requireNotNull(attrs.getDrawable(0))
        } finally {
            attrs.recycle()
        }

        // A splash icon without a background uses a 192 dp safe circle on a 288 dp canvas.
        val bitmap = Bitmap.createBitmap(288, 288, Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, bitmap.width, bitmap.height)
        icon.draw(Canvas(bitmap))
        var visible = false
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (Color.alpha(bitmap.getPixel(x, y)) == 0) continue
                visible = true
                val dx = x + 0.5f - 144
                val dy = y + 0.5f - 144
                assertTrue("Clipped launch artwork at ($x, $y)", dx * dx + dy * dy <= 96 * 96)
            }
        }
        assertTrue("Launch icon is empty", visible)
    }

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
