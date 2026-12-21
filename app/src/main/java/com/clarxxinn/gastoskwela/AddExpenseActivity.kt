package com.clarxxinn.gastoskwela

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import com.clarxxinn.gastoskwela.views.CategoryGrid
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class AddExpenseActivity : AppCompatActivity() {
    private lateinit var fields: ExpenseFields

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setScreen(R.layout.activity_add_expense)
        fields = ExpenseFields(findViewById(android.R.id.content), null, savedInstanceState,
            intent.getStringExtra(EXTRA_CATEGORY))
        findViewById<View>(R.id.btnAddExpenseBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnSaveAddExpense).setOnClickListener { save ->
            if (!save.isEnabled) return@setOnClickListener
            val expense = fields.read() ?: return@setOnClickListener
            save.isEnabled = false
            lifecycleScope.launch {
                try {
                    GastoskwelaDatabase.getDatabase(this@AddExpenseActivity).expenseDao().insertExpense(expense)
                    setResult(RESULT_OK)
                    finish()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    save.isEnabled = true
                    Toast.makeText(this@AddExpenseActivity, "Unable to save expense.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        fields.save(outState)
        super.onSaveInstanceState(outState)
    }

    companion object { const val EXTRA_CATEGORY = "category" }
}

internal fun TextView.bindDate(initial: LocalDate, onChange: (LocalDate) -> Unit) {
    var date = initial
    val format = DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.US)
    text = date.format(format)
    setOnClickListener {
        DatePickerDialog(context, { _, y, m, d ->
            date = LocalDate.of(y, m + 1, d)
            text = date.format(format)
            onChange(date)
        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
    }
}

internal fun EditText.positiveAmount(): Long? = MoneyUtils.parseCentavos(text.toString()).also {
    error = if (it == null) "Enter a valid positive amount" else null
}

/** A single form for both entry points. Android restores text fields; save the picker state separately. */
internal class ExpenseFields(root: View, private val original: Expense?, state: Bundle?, initial: String? = null) {
    private val amount = root.findViewById<EditText>(R.id.etAddExpenseAmount)
    private val grid = root.findViewById<CategoryGrid>(R.id.categories)
    private val description = root.findViewById<EditText>(R.id.etAddExpenseDescription)
    private val notes = root.findViewById<EditText>(R.id.etNotes)
    private val payment = root.findViewById<AutoCompleteTextView>(R.id.etAddExpensePaymentMethod)
    private val methods = listOf("Cash", "GCash", "Maya", "Bank Transfer", "Other")
    private var date = runCatching { LocalDate.parse(state?.getString("date") ?: original?.date) }
        .getOrDefault(LocalDate.now())

    init {
        root.findViewById<TextView>(R.id.btnAddExpenseDate).bindDate(date) { date = it }
        grid.category = state?.getString("category") ?: original?.category
            ?: initial?.takeIf { it in ExpenseCategories.choices } ?: ExpenseCategories.choices.first()
        grid.onPick = { description.error = null }
        payment.keyListener = null
        payment.setAdapter(ArrayAdapter(root.context, android.R.layout.simple_dropdown_item_1line, methods))
        payment.setText(state?.getString("method") ?: original?.paymentMethod ?: methods.first(), false)
        payment.setOnClickListener { payment.showDropDown() }
        if (original != null) {
            amount.setText(BigDecimal.valueOf(original.amountCentavos, 2).toPlainString())
            description.setText(original.description)
            notes.setText(original.notes)
        }
    }

    fun save(state: Bundle) {
        state.putString("date", date.toString())
        state.putString("category", grid.category)
        state.putString("method", payment.text.toString())
    }

    fun read(): Expense? {
        val cents = amount.positiveAmount() ?: return null
        val title = description.text.toString().trim()
        if (grid.category == "Others" && title.isEmpty()) {
            description.error = "Description is required for Others"
            description.requestFocus()
            return null
        }
        val method = payment.text.toString().trim()
        if (method !in methods && method != original?.paymentMethod) {
            payment.error = "Select a valid payment method"
            return null
        }
        return Expense(original?.id ?: 0, cents, ExpenseCategories.key(grid.category), title,
            date.toString(), notes.text.toString().trim(), method)
    }
}
