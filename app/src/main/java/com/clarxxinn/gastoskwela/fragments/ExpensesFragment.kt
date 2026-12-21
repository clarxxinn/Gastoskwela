package com.clarxxinn.gastoskwela.fragments

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityOptionsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.clarxxinn.gastoskwela.AddExpenseActivity
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class ExpensesFragment : Fragment(R.layout.fragment_expenses) {

    private val editor = RecordEditor()

    private val database by lazy {
        GastoskwelaDatabase.getDatabase(requireContext())
    }

    private val expenseDao by lazy {
        database.expenseDao()
    }

    private val categories = listOf(
        "Food",
        "Transportation",
        "Subscriptions",
        "Groceries",
        "Load/Internet",
        "Others"
    )

    private var allExpenses: List<Expense> = emptyList()
    private var searchQuery = ""
    private var selectedFilter = "All"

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

        val searchInput = view.findViewById<TextInputEditText>(
            R.id.etSearchExpenses
        )

        searchInput.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) = Unit

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                searchQuery = s?.toString()?.trim().orEmpty()
                renderExpenses(view)
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })

        setupCategoryFilters(view)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                expenseDao.getAllExpenses().collect { expenses ->
                    allExpenses = expenses
                    renderExpenses(view)
                    editor.restore { id ->
                        expenses.find { it.id == id }?.let { showExpenseDialog(it) }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        editor.save(outState)
        super.onSaveInstanceState(outState)
    }

    private fun setupCategoryFilters(view: View) {

        val chipGroup = view.findViewById<ChipGroup>(
            R.id.expenseFilterGroup
        )

        // Use the original XML chips and styling.
        chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->

            selectedFilter = when (checkedIds.firstOrNull()) {
                R.id.chipFood -> "Pagkain"
                R.id.chipTransportation -> "Pamasahe"
                R.id.chipSubscriptions -> "Subscriptions"
                R.id.chipGroceries -> "Groceries"
                R.id.chipLoadData -> "Load/Data"
                R.id.chipOthers -> "Others"
                else -> "All"
            }

            renderExpenses(view)
        }
    }

    private fun matchesFilter(expense: Expense): Boolean {

        return when (selectedFilter) {

            "Pagkain" ->
                expense.category in listOf(
                    "Food",
                    "Pagkain"
                )

            "Pamasahe" ->
                expense.category in listOf(
                    "Transportation",
                    "Pamasahe"
                )

            "Subscriptions" ->
                expense.category == "Subscriptions"

            "Groceries" ->
                expense.category == "Groceries"

            "Load/Data" ->
                expense.category in listOf(
                    "Load/Internet",
                    "Load/Data"
                )

            "Others" ->
                expense.category in listOf(
                    "Others",
                    "Miscellaneous"
                )

            else -> true
        }
    }

    private fun displayCategory(category: String): String {

        return when (category) {
            "Food" -> "Pagkain"
            "Transportation" -> "Pamasahe"
            "Load/Internet" -> "Load/Data"
            else -> category
        }
    }

    private fun categoryIcon(category: String): Int {

        return when (category) {

            "Food", "Pagkain" ->
                R.drawable.ic_expense_food

            "Transportation", "Pamasahe" ->
                R.drawable.ic_expense_transport

            "Groceries" ->
                R.drawable.ic_expense_groceries

            "Subscriptions" ->
                R.drawable.ic_expense_subscriptions

            "School Supplies", "School" ->
                R.drawable.ic_expense_supplies

            "Projects" ->
                R.drawable.ic_expense_projects

            "Load/Internet", "Load/Data" ->
                R.drawable.ic_expense_load

            "Others", "Miscellaneous" ->
                R.drawable.ic_expense_misc

            else ->
                R.drawable.ic_expense_misc
        }
    }

    private fun renderExpenses(view: View) {

        val container = view.findViewById<LinearLayout>(
            R.id.expenseListContainer
        )

        val emptyText = view.findViewById<TextView>(
            R.id.tvEmptyExpenses
        )

        val countText = view.findViewById<TextView>(
            R.id.tvExpenseCount
        )

        container.removeAllViews()

        val filtered = allExpenses
            .filter { expense ->

                matchesFilter(expense) &&
                        (
                                expense.description.contains(
                                    searchQuery,
                                    ignoreCase = true
                                ) ||
                                        expense.category.contains(
                                            searchQuery,
                                            ignoreCase = true
                                        ) ||
                                        displayCategory(expense.category).contains(
                                            searchQuery,
                                            ignoreCase = true
                                        ) ||
                                        expense.notes.contains(
                                            searchQuery,
                                            ignoreCase = true
                                        ) ||
                                        expense.paymentMethod.contains(searchQuery, ignoreCase = true) ||
                                        expense.date.contains(
                                            searchQuery,
                                            ignoreCase = true
                                        )
                                )
            }
            .sortedWith(
                compareByDescending<Expense> { it.date }
                    .thenByDescending { it.id }
            )

        countText.text = resources.getQuantityString(
            R.plurals.record_count, filtered.size, filtered.size
        )

        emptyText.visibility =
            if (filtered.isEmpty()) View.VISIBLE else View.GONE

        emptyText.text = if (allExpenses.isEmpty()) {
            getString(R.string.expense_prompt)
        } else {
            getString(R.string.no_expense_matches)
        }

        val monthFormatter = DateTimeFormatter.ofPattern(
            "MMMM yyyy",
            Locale.ENGLISH
        )

        val dateFormatter = DateTimeFormatter.ofPattern(
            "MMM d, yyyy",
            Locale.ENGLISH
        )

        var lastMonth = ""

        filtered.forEach { expense ->

            val monthKey = expense.date.take(7)

            if (monthKey != lastMonth) {
                lastMonth = monthKey

                val heading = TextView(requireContext()).apply {

                    text = try {
                        YearMonth.parse(monthKey)
                            .format(monthFormatter)
                    } catch (_: Exception) {
                        monthKey
                    }

                    textSize = 13f
                    setTextColor(0xFF777C98.toInt())

                    typeface = resources.getFont(
                        R.font.poppins_medium
                    )

                    setPadding(2, dp(15), 0, dp(11))
                }

                container.addView(heading)
            }

            val itemView = layoutInflater.inflate(
                R.layout.item_expense,
                container,
                false
            )

            itemView.findViewById<ImageView>(
                R.id.ivExpenseIcon
            ).setImageResource(
                categoryIcon(expense.category)
            )

            itemView.findViewById<TextView>(
                R.id.tvExpenseCategory
            ).text = displayCategory(expense.category)

            itemView.findViewById<TextView>(
                R.id.tvExpenseDate
            ).text = try {
                LocalDate.parse(expense.date).format(dateFormatter)
            } catch (_: Exception) {
                expense.date
            }

            itemView.findViewById<TextView>(
                R.id.tvExpenseAmount
            ).text = getString(R.string.negative_money, MoneyUtils.format(expense.amountCentavos))

            itemView.findViewById<TextView>(R.id.tvExpenseNotes).apply {
                text = listOf(expense.paymentMethod.takeUnless { it == "Unspecified" }, expense.notes)
                    .filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")
                visibility = if (text.isEmpty()) View.GONE else View.VISIBLE
            }

            // Tap to edit, long-press to delete.
            itemView.findViewById<View>(
                R.id.expenseRow
            ).apply {

                setOnClickListener {
                    showExpenseDialog(expense)
                }

                setOnLongClickListener {
                    confirmDelete(expense)
                    true
                }
            }

            container.addView(itemView)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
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
        categoryInput.setText(existing.category, false)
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

                if (category !in categories && category != existing.category) {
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
                    category = category,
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
