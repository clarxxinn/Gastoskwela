package com.clarxxinn.gastoskwela

import android.content.ComponentName
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppIdentityTest {
    @Test
    fun existingLauncherShortcutsStillOpenTheApp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val appId = "com.clarxxinn.gastoskwela"
        assertEquals(appId, context.packageName)

        // Shortcuts created before the splash screen migration use this component.
        val shortcut = ComponentName(appId, "$appId.SplashActivity")
        val launcher = context.packageManager.getLaunchIntentForPackage(appId)
        assertEquals(shortcut, launcher?.component)
        val alias = context.packageManager.getActivityInfo(shortcut, 0)
        assertEquals(MainActivity::class.java.name, alias.targetActivity)
    }
}
