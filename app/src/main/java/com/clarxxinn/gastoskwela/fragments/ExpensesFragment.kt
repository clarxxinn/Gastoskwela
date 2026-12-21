package com.clarxxinn.gastoskwela.fragments

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityOptionsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import com.clarxxinn.gastoskwela.AddExpenseActivity
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import com.clarxxinn.gastoskwela.utils.calendarDay
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

class ExpensesFragment : Fragment(R.layout.fragment_expenses) {

    private val editor = RecordEditor()

    private val database by lazy {
        GastoskwelaDatabase.getDatabase(requireContext())
    }

    private val expenseDao by lazy {
        database.expenseDao()
    }

    private val categories = ExpenseCategories.choices
    private val search = MutableStateFlow(ExpenseSearch())

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)
        editor.attach(viewLifecycleOwner, savedInstanceState)

        view.findViewById<View>(
            R.id.btnAddExpense
        ).setOnClickListener {

            val intent = Intent(
                requireContext(),
                AddExpenseActivity::class.java
            )

            val options = ActivityOptionsCompat.makeCustomAnimation(
                requireContext(),
                android.R.anim.slide_in_left,
                android.R.anim.fade_out
            )

            startActivity(intent, options.toBundle())
        }

        val list = view.findViewById<RecyclerView>(R.id.transactionList)
        val header = layoutInflater.inflate(R.layout.header_expenses, list, false)
        val adapter = TransactionAdapter(
            edit = { showExpenseDialog((it as TransactionRow.Purchase).expense) },
            delete = { confirmDelete((it as TransactionRow.Purchase).expense) }
        )
        adapter.attach(list, header)

        val input = header.findViewById<TextInputEditText>(R.id.etSearchExpenses)
        val chips = header.findViewById<ChipGroup>(R.id.expenseFilterGroup)
        val filters = mapOf(
            R.id.chipFood to "Food",
            R.id.chipTransportation to "Transportation",
            R.id.chipSubscriptions to "Subscriptions",
            R.id.chipGroceries to "Groceries",
            R.id.chipLoadData to "Load/Internet",
            R.id.chipOthers to "Others"
        )
        input.setText(savedInstanceState?.getString("search") ?: search.value.text)
        val selected = savedInstanceState?.getString("filter") ?: search.value.category
        chips.check(filters.entries.find { it.value == selected }?.key ?: R.id.chipAllExpenses)
        fun updateSearch() {
            search.value = ExpenseSearch(input.text.toString().trim(), filters[chips.checkedChipId])
        }
        updateSearch()
        input.doAfterTextChanged { updateSearch() }
        chips.setOnCheckedStateChangeListener { _, _ -> updateSearch() }

        val count = header.findViewById<TextView>(R.id.tvExpenseCount)
        val empty = header.findViewById<TextView>(R.id.tvEmptyExpenses)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(expenseDao.getAllExpenses(), search, requireContext().calendarDay()) {
                    expenses, query, today ->
                    expenses to query.results(expenses, today)
                }.flowOn(Dispatchers.Default).conflate().collect { (expenses, results) ->
                    count.text = resources.getQuantityString(
                        R.plurals.record_count, results.count, results.count
                    )
                    empty.visibility = if (results.count == 0) View.VISIBLE else View.GONE
                    empty.setText(if (results.noRecords) R.string.expense_prompt else R.string.no_expense_matches)
                    adapter.submitList(results.rows)
                    editor.restore { id ->
                        expenses.find { it.id == id }?.let { showExpenseDialog(it) }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        editor.save(outState)
        outState.putString("search", search.value.text)
        outState.putString("filter", search.value.category)
        super.onSaveInstanceState(outState)
    }

    private fun showExpenseDialog(existing: Expense) {

        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_expense, null)

        val amountInput = dialogView.findViewById<TextInputEditText>(
            R.id.etExpenseAmount
        )

        val categoryInput = dialogView.findViewById<AutoCompleteTextView>(
            R.id.etExpenseCategory
        )

        val descriptionInput = dialogView.findViewById<TextInputEditText>(
            R.id.etExpenseDescription
        )

        val notesInput = dialogView.findViewById<TextInputEditText>(
            R.id.etExpenseNotes
        )

        val amountLayout = dialogView.findViewById<TextInputLayout>(
            R.id.layoutExpenseAmount
        )

        val categoryLayout = dialogView.findViewById<TextInputLayout>(
            R.id.layoutExpenseCategory
        )

        val descriptionLayout = dialogView.findViewById<TextInputLayout>(
            R.id.layoutExpenseDescription
        )

        val dateButton = dialogView.findViewById<TextView>(
            R.id.btnExpenseDate
        )

        categoryInput.setAdapter(
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                categories
            )
        )

        categoryInput.setOnClickListener {
            categoryInput.showDropDown()
        }

        var selectedDate = editor.restoredDate ?: existing.date

        dateButton.text = selectedDate

        amountInput.setText(BigDecimal.valueOf(existing.amountCentavos, 2).toPlainString())
        categoryInput.setText(ExpenseCategories.label(existing.category), false)
        descriptionInput.setText(existing.description)
        notesInput.setText(existing.notes)

        dateButton.setOnClickListener {

            val date = runCatching { LocalDate.parse(selectedDate) }.getOrDefault(LocalDate.now())

            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->

                    selectedDate = LocalDate.of(
                        year,
                        month + 1,
                        day
                    ).toString()

                    dateButton.text = selectedDate
                },
                date.year,
                date.monthValue - 1,
                date.dayOfMonth
            ).show()
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Edit Expense")
            .setView(dialogView)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Update", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {

                amountLayout.error = null
                categoryLayout.error = null
                descriptionLayout.error = null

                val amountText = amountInput.text
                    ?.toString()?.trim().orEmpty()

                val category = categoryInput.text
                    ?.toString()?.trim().orEmpty()

                val description = descriptionInput.text
                    ?.toString()?.trim().orEmpty()

                val notes = notesInput.text
                    ?.toString()?.trim().orEmpty()

                val centavos = MoneyUtils.parseCentavos(
                    amountText
                )

                var valid = true

                if (centavos == null || centavos <= 0L) {
                    amountLayout.error =
                        "Enter a valid positive amount"

                    valid = false
                }

                if (category !in categories && category != ExpenseCategories.label(existing.category)) {
                    categoryLayout.error =
                        "Select a valid category"

                    valid = false
                }

                if (
                    category == "Others" &&
                    description.isBlank()
                ) {
                    descriptionLayout.error =
                        "Description is required"

                    valid = false
                }

                if (!valid) return@setOnClickListener

                val expense = existing.copy(
                    amountCentavos = centavos!!,
                    category = ExpenseCategories.key(category),
                    description = description,
                    date = selectedDate,
                    notes = notes
                )

                val save = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                save.isEnabled = false
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        expenseDao.updateExpense(expense)
                        dialog.dismiss()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        save.isEnabled = true
                        Toast.makeText(
                            requireContext(),
                            "Unable to save expense.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        editor.show(dialog, existing.id) { selectedDate }
    }

    private fun confirmDelete(expense: Expense) {

        AlertDialog.Builder(requireContext())
            .setTitle("Delete Expense?")
            .setMessage(
                "Are you sure you want to delete this expense record?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->

                viewLifecycleOwner.lifecycleScope.launch {

                    try {
                        expenseDao.deleteExpense(expense)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {

                        Toast.makeText(
                            requireContext(),
                            "Unable to delete expense.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .show()
    }
}
