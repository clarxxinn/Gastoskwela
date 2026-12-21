package com.clarxxinn.gastoskwela

import android.graphics.Color
import android.view.ViewGroup
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** Keep the background edge-to-edge and apply each inset only once, including on the bottom nav. */
internal fun AppCompatActivity.setScreen(@LayoutRes layout: Int) {
    val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
    enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    setContentView(layout)

    val root = findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
    root.applyScreenInsets()
}

internal fun android.view.View.applyScreenInsets() {
    val config = resources.configuration
    val gutter = ((config.screenWidthDp - 720).coerceAtLeast(0) * resources.displayMetrics.density / 2).toInt()
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val safe = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime()
        )
        view.setPadding(safe.left + gutter, safe.top, safe.right + gutter, safe.bottom)
        WindowInsetsCompat.CONSUMED
    }
}
