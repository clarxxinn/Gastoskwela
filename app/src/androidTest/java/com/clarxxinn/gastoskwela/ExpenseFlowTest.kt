package com.clarxxinn.gastoskwela

import android.content.Intent
import android.view.View
import android.widget.AutoCompleteTextView
import android.widget.EditText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpenseFlowTest {
    private fun launchDashboard(): ActivityScenario<MainActivity> =
        ActivityScenario.launch(Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java))

    @Test
    fun paymentMethodSurvivesSavingAndEditing() {
        val dao = GastoskwelaDatabase.getDatabase(ApplicationProvider.getApplicationContext()).expenseDao()
        val marker = UUID.randomUUID().toString()
        try {
            ActivityScenario.launch(AddExpenseActivity::class.java).use { scenario ->
                scenario.onActivity {
                    it.findViewById<EditText>(R.id.etAddExpenseAmount).setText("12.34")
                    it.findViewById<EditText>(R.id.etAddExpenseDescription).setText(marker)
                    it.findViewById<AutoCompleteTextView>(R.id.etAddExpensePaymentMethod)
                        .setText("GCash", false)
                    it.findViewById<View>(R.id.btnSaveAddExpense).performClick()
                }
                val saved = runBlocking {
                    withTimeout(5000) {
                        dao.getAllExpenses().first { rows -> rows.any { it.description == marker } }
                            .single { it.description == marker }
                    }
                }
                assertEquals("GCash", saved.paymentMethod)
                assertEquals(1234L, saved.amountCentavos)
            }

            launchDashboard().use { scenario ->
                onView(withId(R.id.nav_expenses)).perform(click())
                onView(withId(R.id.etSearchExpenses)).perform(replaceText(marker))
                onView(withId(R.id.expenseRow))
                    .perform(click())
                onView(withId(R.id.etAddExpenseAmount)).perform(replaceText("25.50"))
                scenario.recreate()
                onView(withId(R.id.etAddExpenseAmount)).inRoot(isDialog()).check(matches(withText("25.50")))
                onView(withId(R.id.btnSaveAddExpense)).inRoot(isDialog()).perform(scrollTo(), click())
                val updated = runBlocking {
                    withTimeout(5000) {
                        dao.getAllExpenses().first { rows ->
                            rows.any { it.description == marker && it.amountCentavos == 2550L }
                        }.single { it.description == marker }
                    }
                }
                assertEquals("GCash", updated.paymentMethod)
            }
        } finally {
            runBlocking {
                dao.getAllExpenses().first().filter { it.description == marker }.forEach {
                    dao.deleteExpense(it)
                }
            }
        }
    }

    @Test
    fun homeShortcutsOpenFormsAndReportsSurvivesRecreation() {
        launchDashboard().use { scenario ->
            onView(withId(R.id.btnHomeExpenses)).perform(scrollTo(), click())
            onView(withId(R.id.etAddExpenseAmount)).check(matches(isDisplayed()))
            pressBack()
            onView(withId(R.id.btnHomeAllowance)).perform(scrollTo(), click())
            onView(withId(R.id.etAmount)).perform(replaceText("75.00"))
            scenario.recreate()
            onView(withId(R.id.etAmount)).inRoot(isDialog()).check(matches(withText("75.00")))
            pressBack()
            onView(withId(R.id.tabAllowanceHistory)).perform(click())
            onView(withId(R.id.btnOverviewDate)).check(matches(isDisplayed()))
            onView(withId(R.id.nav_reports)).perform(click())
            scenario.recreate()
            onView(withId(R.id.btnReportPeriod)).check(matches(isDisplayed()))
        }
    }
}
