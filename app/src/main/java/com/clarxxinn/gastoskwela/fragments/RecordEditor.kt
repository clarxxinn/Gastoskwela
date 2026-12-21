package com.clarxxinn.gastoskwela.fragments

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialog
import androidx.core.view.WindowCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.clarxxinn.gastoskwela.ExpenseFields
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.applyScreenInsets
import com.clarxxinn.gastoskwela.bindDate
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.positiveAmount
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Restore an edit only after Room supplies the original record. */
internal class RecordEditor(private val fragment: Fragment) : DefaultLifecycleObserver {
    private val db get() = GastoskwelaDatabase.getDatabase(fragment.requireContext())
    private var draft: Bundle? = null
    private var dialog: AppCompatDialog? = null
    private var snapshot: (() -> Bundle)? = null

    fun attach(state: Bundle?) {
        fragment.viewLifecycleOwner.lifecycle.addObserver(this)
        draft = state?.getBundle("editor")
    }

    fun restore(expenses: List<Expense>, allowances: List<Allowance> = emptyList()) {
        val state = draft ?: return
        draft = null
        val id = state.getInt("id")
        if (state.getBoolean("income")) {
            if (id == 0) openAllowance(state = state)
            else allowances.find { it.id == id }?.let { openAllowance(it, state) }
        } else expenses.find { it.id == id }?.let { openExpense(it, state) }
    }

    fun save(state: Bundle) {
        state.putBundle("editor", snapshot?.invoke() ?: draft)
    }

    fun openExpense(existing: Expense, state: Bundle? = null) {
        val view = fragment.layoutInflater.inflate(R.layout.activity_add_expense, fragment.view as? ViewGroup, false)
        val fields = ExpenseFields(view, existing, state)
        show(view, existing.id, false, state, fields::save, { delete(existing) }) {
            val updated = fields.read() ?: return@show null
            suspend { db.expenseDao().updateExpense(updated) }
        }
    }

    fun openAllowance(existing: Allowance? = null, state: Bundle? = null) {
        val view = fragment.layoutInflater.inflate(R.layout.dialog_allowance, fragment.view as? ViewGroup, false)
        val amount = view.findViewById<EditText>(R.id.etAmount)
        val source = view.findViewById<EditText>(R.id.etSource)
        val notes = view.findViewById<EditText>(R.id.etNotes)
        if (existing != null) {
            amount.setText(BigDecimal.valueOf(existing.amountCentavos, 2).toPlainString())
            source.setText(existing.source)
            notes.setText(existing.notes)
        }
        var date = runCatching { LocalDate.parse(state?.getString("date") ?: existing?.date) }
            .getOrDefault(LocalDate.now())
        view.findViewById<TextView>(R.id.btnAllowanceDate).bindDate(date) { date = it }
        show(view, existing?.id ?: 0, true, state, { it.putString("date", date.toString()) },
            { existing?.let { delete(it) } }) {
            val cents = amount.positiveAmount() ?: return@show null
            val name = source.text.toString().trim()
            if (name.isBlank()) {
                source.error = "Allowance source is required"
                source.requestFocus()
                return@show null
            }
            val record = Allowance(existing?.id ?: 0, cents, name, date.toString(), notes.text.toString().trim())
            suspend {
                if (existing == null) db.allowanceDao().insertAllowance(record)
                else db.allowanceDao().updateAllowance(record)
            }
        }
    }

    private fun show(
        view: View, id: Int, income: Boolean, state: Bundle?, savePickers: (Bundle) -> Unit,
        delete: () -> Unit, validate: () -> (suspend () -> Unit)?
    ) {
        if (dialog != null) return
        val form = AppCompatDialog(fragment.requireContext(), R.style.ClubEditor)
        dialog = form
        form.setContentView(view)
        val window = requireNotNull(form.window)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        view.applyScreenInsets()
        val save = view.findViewById<TextView>(if (income) R.id.saveAllowance else R.id.btnSaveAddExpense)
        if (id != 0) {
            view.findViewById<TextView>(R.id.editorTitle).setText(if (income) R.string.edit_allowance else R.string.edit_expense)
            save.setText(R.string.save_changes)
        }
        view.findViewById<View>(R.id.btnAddExpenseBack).setOnClickListener { form.dismiss() }
        view.findViewById<View>(R.id.deleteRecord).apply {
            isVisible = id != 0
            setOnClickListener { delete() }
        }
        save.setOnClickListener {
            val operation = validate() ?: return@setOnClickListener
            save.isEnabled = false
            runOperation(operation) { save.isEnabled = true }
        }
        form.setOnDismissListener {
            if (dialog === form) {
                dialog = null
                snapshot = null
            }
        }
        form.show()
        state?.getBundle("fields")?.let(form::onRestoreInstanceState)
        snapshot = {
            Bundle().apply {
                if (save.isEnabled) {
                    putInt("id", id)
                    putBoolean("income", income)
                    putBundle("fields", form.onSaveInstanceState())
                    savePickers(this)
                }
            }
        }
    }

    fun delete(record: Expense) = confirm("expense") { db.expenseDao().deleteExpense(record) }
    fun delete(record: Allowance) = confirm("allowance") { db.allowanceDao().deleteAllowance(record) }

    private fun confirm(type: String, operation: suspend () -> Unit) {
        AlertDialog.Builder(fragment.requireContext())
            .setTitle("Delete this $type?")
            .setMessage("This record will be removed from your ledger.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ -> runOperation(operation) }
            .show()
    }

    private fun runOperation(operation: suspend () -> Unit, retry: () -> Unit = {}) {
        val active = dialog
        fragment.viewLifecycleOwner.lifecycleScope.launch {
            try {
                operation()
                active?.dismiss()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                retry()
                Toast.makeText(fragment.requireContext(), "Could not update the ledger. Try again.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        dialog?.dismiss()
        dialog = null
        snapshot = null
    }
}
