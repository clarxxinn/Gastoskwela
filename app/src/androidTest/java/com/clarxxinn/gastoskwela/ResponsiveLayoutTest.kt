package com.clarxxinn.gastoskwela

import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.clarxxinn.gastoskwela.fragments.TransactionAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResponsiveLayoutTest {
    @Test
    fun compactPhoneWithLargeText() = checkLayout(320, 480, 1.5f, LinearLayout.VERTICAL)

    @Test
    fun shortLandscapeWindow() = checkLayout(640, 280, 1.2f, LinearLayout.HORIZONTAL)

    @Test
    fun tabletWindow() = checkLayout(800, 1120, 1f, LinearLayout.HORIZONTAL)

    private fun checkLayout(width: Int, height: Int, scale: Float, expectedRow: Int) = runBlocking<Unit>(Dispatchers.Main.immediate) {
        val app = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(app.resources.configuration).apply {
            fontScale = scale
            screenWidthDp = width
            screenHeightDp = height
            orientation = if (width > height) Configuration.ORIENTATION_LANDSCAPE
                else Configuration.ORIENTATION_PORTRAIT
        }
        val context = ContextThemeWrapper(app.createConfigurationContext(config), R.style.Theme_Gastoskwela)
        val density = context.resources.displayMetrics.density

        fun layout(id: Int, header: Int? = null): View {
            val root = FrameLayout(context)
            LayoutInflater.from(context).inflate(id, root)
            if (header != null) {
                val list = root.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.transactionList)
                val controls = LayoutInflater.from(context).inflate(header, list, false)
                TransactionAdapter(edit = {}, delete = {}).attach(list, controls)
            }
            root.measure(
                MeasureSpec.makeMeasureSpec((width * density).toInt(), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec((height * density).toInt(), MeasureSpec.EXACTLY)
            )
            root.layout(0, 0, root.measuredWidth, root.measuredHeight)
            return root
        }

        fun View.checkText(id: Int) {
            val label = findViewById<TextView>(id)
            val textHeight = label.height - label.compoundPaddingTop - label.compoundPaddingBottom
            assertTrue(resources.getResourceEntryName(id), label.width > 0 && label.layout.height <= textHeight)
        }

        layout(R.layout.activity_onboarding).apply {
            checkText(R.id.tvOnboardingTitle)
            checkText(R.id.btnOnboardingNext)
        }
        layout(R.layout.activity_allowance_setup).apply {
            checkText(R.id.btnSetupNext)
            assertTrue(findViewById<View>(R.id.setupScroll).height > 0)
        }
        layout(R.layout.activity_add_expense).checkText(R.id.btnSaveAddExpense)
        layout(R.layout.fragment_home).apply {
            val row = findViewById<View>(R.id.btnHomeExpenses).parent as LinearLayout
            assertEquals(expectedRow, row.orientation)
            checkText(R.id.tvHomeBalance)
        }
        layout(R.layout.fragment_allowance, R.layout.header_allowance).checkText(R.id.btnAddAllowance)
        layout(R.layout.fragment_expenses, R.layout.header_expenses).checkText(R.id.etSearchExpenses)
        layout(R.layout.fragment_reports).apply {
            val row = findViewById<View>(R.id.btnReportPeriod).parent as LinearLayout
            assertEquals(expectedRow, row.orientation)
            checkText(R.id.btnReportMonth)
            assertTrue(findViewById<View>(R.id.categoryStrip).width > 0)
        }
    }
}
