package com.clarxxinn.gastoskwela.fragments

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import com.clarxxinn.gastoskwela.MainActivity
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.FinanceCalculator
import com.clarxxinn.gastoskwela.utils.calendarDay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class AllowanceFragment : Fragment(R.layout.fragment_allowance) {
    companion object { const val ADD_REQUEST = "add_allowance" }

    private val editor = RecordEditor(this)
    private val picker = PeriodPicker()
    private var history = false
    private var allowances = emptyList<Allowance>()
    private var expenses = emptyList<Expense>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val host = requireActivity() as MainActivity
        val db = GastoskwelaDatabase.getDatabase(host)
        editor.attach(savedInstanceState)
        history = savedInstanceState?.getBoolean("history") ?: false
        val list = view.findViewById<RecyclerView>(R.id.transactionList)
        val header = layoutInflater.inflate(R.layout.header_allowance, list, false)
        val rows = TransactionAdapter(
            edit = {
                when (it) {
                    is TransactionRow.Income -> editor.openAllowance(it.allowance)
                    is TransactionRow.Purchase -> editor.openExpense(it.expense)
                    else -> Unit
                }
            },
            delete = {
                when (it) {
                    is TransactionRow.Income -> editor.delete(it.allowance)
                    is TransactionRow.Purchase -> editor.delete(it.expense)
                    else -> Unit
                }
            }
        )
        rows.attach(list, header)
        val overviewTab = header.findViewById<View>(R.id.tabAllowanceOverview)
        val historyTab = header.findViewById<View>(R.id.tabAllowanceHistory)
        val add = header.findViewById<View>(R.id.btnAddAllowance)
        fun render() {
            val hidden = host.amountsHidden
            rows.hidden = hidden
            val today = picker.today
            overviewTab.isSelected = !history
            historyTab.isSelected = history
            header.findViewById<View>(R.id.overviewContent).isVisible = !history
            header.findViewById<View>(R.id.historyContent).isVisible = history
            add.isVisible = !history
            val received = header.findViewById<TextView>(R.id.received)
            val spent = header.findViewById<TextView>(R.id.spent)
            val records = if (history) {
                picker.update(header)
                val period = FinanceCalculator.period(allowances, expenses, picker.start, picker.end, today)
                header.findViewById<TextView>(R.id.tvHistoryBalance).text = money(period.remaining, hidden)
                header.findViewById<TextView>(R.id.tvOverviewOpening).text =
                    getString(R.string.opening_balance, money(period.opening, hidden))
                received.text = money(period.received, hidden)
                spent.text = money(period.spent, hidden)
                val income = allowances.filter {
                    it.date >= picker.start.toString() && FinanceCalculator.isPosted(it.date, minOf(picker.end, today))
                }
                (period.expenses.map { it.date to TransactionRow.Purchase(it) } +
                    income.map { it.date to TransactionRow.Income(it, false) })
                    .sortedByDescending { it.first }.map { it.second }
            } else {
                val summary = FinanceCalculator.calculateThrough(allowances, expenses, today)
                header.bindBalance(summary, hidden)
                received.text = money(summary.totalAllowanceCentavos, hidden)
                spent.text = money(summary.totalSpentCentavos, hidden)
                allowances.map { TransactionRow.Income(it, it.date > today.toString()) }
            }
            header.findViewById<TextView>(R.id.recordTitle).setText(
                if (history) R.string.transactions else R.string.money_received
            )
            header.findViewById<TextView>(R.id.tvEmptyAllowance).apply {
                isVisible = records.isEmpty()
                setText(if (history) R.string.empty_period else R.string.empty_allowance)
            }
            rows.submitList(records)
        }
        picker.bind(header, savedInstanceState, ::render)
        overviewTab.setOnClickListener { history = false; render() }
        historyTab.setOnClickListener { history = true; render() }
        header.findViewById<View>(R.id.eye).setOnClickListener {
            host.amountsHidden = !host.amountsHidden
            render()
        }
        add.setOnClickListener { editor.openAllowance() }
        parentFragmentManager.setFragmentResultListener(ADD_REQUEST, viewLifecycleOwner) { _, _ ->
            editor.openAllowance()
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(db.allowanceDao().getAllAllowances(), db.expenseDao().getAllExpenses(), host.calendarDay()) {
                    income, purchases, today -> Triple(income, purchases, today)
                }.collect { (income, purchases, today) ->
                    allowances = income
                    expenses = purchases
                    picker.today = today
                    render()
                    editor.restore(expenses, allowances)
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("history", history)
        picker.save(outState)
        editor.save(outState)
        super.onSaveInstanceState(outState)
    }
}
