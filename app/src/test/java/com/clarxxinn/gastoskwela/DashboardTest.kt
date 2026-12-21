package com.clarxxinn.gastoskwela

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.edit
import androidx.recyclerview.widget.RecyclerView
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.fragments.ExpenseSearch
import com.clarxxinn.gastoskwela.fragments.TransactionAdapter
import com.clarxxinn.gastoskwela.fragments.TransactionRow
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import java.time.Duration
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
class DashboardTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val db get() = GastoskwelaDatabase.getDatabase(context)

    @Before
    fun resetTestLedger() {
        runBlocking(kotlinx.coroutines.Dispatchers.IO) { db.clearAllTables() }
    }

    private fun awaitUi(condition: () -> Boolean) {
        val main = shadowOf(Looper.getMainLooper())
        val deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos()
        do {
            main.idleFor(Duration.ofMillis(20))
            if (condition()) return
            Thread.sleep(10)
        } while (System.nanoTime() < deadline)
        throw AssertionError("Timed out waiting for the UI")
    }

    private fun dialog(field: Int): Dialog {
        awaitUi {
            ShadowDialog.getLatestDialog()?.let { it.isShowing && it.findViewById<View>(field) != null } == true
        }
        return ShadowDialog.getLatestDialog()
    }

    @Test
    fun launcherRoutesAndSetupRecoversAfterPreferenceLoss() {
        val prefs = context.getSharedPreferences("gastoskwela_preferences", Context.MODE_PRIVATE)
        fun launch() = Robolectric.buildActivity(
            MainActivity::class.java, Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN)
        )

        launch().create().use {
            assertEquals(OnboardingActivity::class.java.name, shadowOf(it.get()).nextStartedActivity.component?.className)
        }
        prefs.edit { putBoolean("onboarding_completed", true) }
        launch().create().use {
            assertEquals(AllowanceSetupActivity::class.java.name, shadowOf(it.get()).nextStartedActivity.component?.className)
        }
        runBlocking {
            db.allowanceDao().completeSetup(Allowance(amountCentavos = 500, source = "Family",
                date = LocalDate.now().toString()), "Custom")
        }
        Robolectric.buildActivity(AllowanceSetupActivity::class.java).setup().use {
            awaitUi { it.get().isFinishing }
            assertEquals(MainActivity::class.java.name, shadowOf(it.get()).nextStartedActivity.component?.className)
        }
        assertEquals("Custom", prefs.getString("allowance_frequency", null))
        launch().setup().use {
            awaitUi { it.get().findViewById<TextView>(R.id.tvHomeBalance)?.text == MoneyUtils.format(500) }
        }
    }

    @Test
    fun expenseSearchAndEditSurviveRecreationAndPreservePaymentMethod() {
        Robolectric.buildActivity(AddExpenseActivity::class.java).setup().use {
            val add = it.get()
            add.findViewById<EditText>(R.id.etAddExpenseAmount).setText("12.34")
            add.findViewById<EditText>(R.id.etAddExpenseDescription).setText("Lunch")
            add.findViewById<AutoCompleteTextView>(R.id.etAddExpensePaymentMethod).setText("GCash", false)
            add.findViewById<View>(R.id.btnSaveAddExpense).performClick()
            awaitUi { add.isFinishing }
        }
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            activity.selectTab(R.id.nav_expenses)
            awaitUi { activity.findViewById<View>(R.id.expenseRow) != null }
            val search = activity.findViewById<EditText>(R.id.etSearchExpenses)
            search.setText("no match")
            val list = activity.findViewById<RecyclerView>(R.id.transactionList)
            awaitUi { list.adapter?.itemCount == 1 }
            search.setText("gcash")
            awaitUi { list.adapter?.itemCount == 3 && activity.findViewById<View>(R.id.expenseRow) != null }
            activity.findViewById<View>(R.id.expenseRow).performClick()
            val before = dialog(R.id.etExpenseAmount)
            before.findViewById<EditText>(R.id.etExpenseAmount).setText("25.50")
            controller.recreate()
            val restored = dialog(R.id.etExpenseAmount) as AlertDialog
            assertEquals("25.50", restored.findViewById<EditText>(R.id.etExpenseAmount)?.text.toString())
            restored.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            awaitUi { !restored.isShowing }
            val record = runBlocking { withTimeout(5000) { db.expenseDao().getAllExpenses().first().single() } }
            assertEquals("GCash", record.paymentMethod)
            assertEquals(2550L, record.amountCentavos)
            assertEquals("Food", record.category)
        }
    }

    @Test
    fun largeListRecyclesViewsAndBindsTheCorrectRecordAfterScrolling() {
        val theme = ContextThemeWrapper(context, R.style.Theme_Gastoskwela)
        val inflater = LayoutInflater.from(theme)
        val root = inflater.inflate(R.layout.fragment_expenses, android.widget.FrameLayout(theme), false)
        val list = root.findViewById<RecyclerView>(R.id.transactionList)
        var edited: TransactionRow? = null
        val adapter = TransactionAdapter(edit = { edited = it }, delete = {})
        adapter.attach(list, inflater.inflate(R.layout.header_expenses, list, false))
        val today = LocalDate.of(2028, 2, 28)
        val records = (5000 downTo 1).map {
            Expense(it, 100, "Food", "Lunch $it", today.toString())
        }
        adapter.submitList(ExpenseSearch().results(records, today).rows)
        fun layout() {
            root.measure(
                View.MeasureSpec.makeMeasureSpec(390, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(844, View.MeasureSpec.EXACTLY)
            )
            root.layout(0, 0, 390, 844)
        }
        layout()
        assertEquals(5002, list.adapter?.itemCount)
        assertTrue(list.childCount in 1..30)
        list.scrollToPosition(5001)
        layout()
        list.findViewHolderForAdapterPosition(5001)!!.itemView.findViewById<View>(R.id.expenseRow).performClick()
        assertEquals(TransactionRow.Purchase(records.last()), edited)
        list.scrollToPosition(0)
        layout()
        assertTrue(list.findViewById<View>(R.id.etSearchExpenses) != null)
    }

    @Test
    fun shortcutsHistoryAndReportsShowPostedTransactions() {
        val date = LocalDate.now()
        val expense = Expense(amountCentavos = 500, description = "Snack", category = "Food", date = date.toString())
        runBlocking {
            db.allowanceDao().insertAllowance(Allowance(amountCentavos = 2000, source = "Family", date = expense.date))
            db.expenseDao().insertExpense(expense)
            db.expenseDao().insertExpense(expense.copy(category = "Pagkain"))
            db.expenseDao().insertExpense(expense.copy(date = date.plusDays(1).toString()))
        }
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val home = controller.get()
            awaitUi { home.findViewById<TextView>(R.id.tvHomeBalance)?.text == MoneyUtils.format(1000) }
            home.findViewById<View>(R.id.btnHomeExpenses).performClick()
            assertEquals(AddExpenseActivity::class.java.name, shadowOf(home).nextStartedActivity.component?.className)
            home.findViewById<View>(R.id.btnHomeAllowance).performClick()
            dialog(R.id.etAmount).findViewById<EditText>(R.id.etAmount).setText("75.00")
            controller.recreate()
            val draft = dialog(R.id.etAmount)
            assertEquals("75.00", draft.findViewById<EditText>(R.id.etAmount).text.toString())
            draft.dismiss()
            val activity = controller.get()
            activity.findViewById<View>(R.id.tabAllowanceHistory).performClick()
            awaitUi { activity.findViewById<TextView>(R.id.tvHistoryBalance)?.text == MoneyUtils.format(1000) }
            activity.selectTab(R.id.nav_reports)
            awaitUi { activity.findViewById<TextView>(R.id.tvReportTotalExpenses)?.text == MoneyUtils.format(1000) }
            controller.recreate()
            awaitUi { controller.get().findViewById<TextView>(R.id.tvReportTotalExpenses)?.text == MoneyUtils.format(1000) }
            assertTrue(controller.get().findViewById<android.view.ViewGroup>(R.id.categoryLegendContainer).childCount == 1)
        }
    }
}
