package com.clarxxinn.gastoskwela.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.app.ActivityOptionsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import com.clarxxinn.gastoskwela.AddExpenseActivity
import com.clarxxinn.gastoskwela.MainActivity
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.calendarDay
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

class ExpensesFragment : Fragment(R.layout.fragment_expenses) {

    private val editor = RecordEditor(this)

    private val database by lazy {
        GastoskwelaDatabase.getDatabase(requireContext())
    }

    private val expenseDao by lazy {
        database.expenseDao()
    }

    private val search = MutableStateFlow(ExpenseSearch())

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)
        editor.attach(savedInstanceState)

        val list = view.findViewById<RecyclerView>(R.id.transactionList)
        val header = layoutInflater.inflate(R.layout.header_expenses, list, false)
        header.findViewById<View>(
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

        val adapter = TransactionAdapter(
            edit = { editor.openExpense((it as TransactionRow.Purchase).expense) },
            delete = { editor.delete((it as TransactionRow.Purchase).expense) }
        )
        adapter.hidden = (requireActivity() as MainActivity).amountsHidden
        adapter.attach(list, header)

        val input = header.findViewById<EditText>(R.id.etSearchExpenses)
        val chips = header.findViewById<ChipGroup>(R.id.expenseFilterGroup)
        val filters = mapOf(
            R.id.chipSchool to "School Supplies",
            R.id.chipProjects to "Projects",
            R.id.chipFood to "Food",
            R.id.chipTransportation to "Transportation",
            R.id.chipSubscriptions to "Subscriptions",
            R.id.chipGroceries to "Groceries",
            R.id.chipLoadData to "Load/Internet",
            R.id.chipOthers to "Others"
        )
        input.setText(savedInstanceState?.getString("search") ?: search.value.text)
        val selected = if (savedInstanceState == null) arguments?.getString("category")
            else savedInstanceState.getString("filter")
        chips.check(filters.entries.find { it.value == selected }?.key ?: R.id.chipAllExpenses)
        fun updateSearch() {
            search.value = ExpenseSearch(input.text.toString().trim(), filters[chips.checkedChipId])
        }
        updateSearch()
        input.doAfterTextChanged { updateSearch() }
        chips.setOnCheckedStateChangeListener { _, _ -> updateSearch() }

        val empty = header.findViewById<TextView>(R.id.tvEmptyExpenses)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(expenseDao.getAllExpenses(), search, requireContext().calendarDay()) {
                    expenses, query, today ->
                    expenses to query.results(expenses, today)
                }.flowOn(Dispatchers.Default).conflate().collect { (expenses, results) ->
                    empty.visibility = if (results.count == 0) View.VISIBLE else View.GONE
                    empty.setText(if (results.noRecords) R.string.expense_prompt else R.string.no_expense_matches)
                    adapter.submitList(results.rows)
                    editor.restore(expenses)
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
}
