package com.clarxxinn.gastoskwela.fragments

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.clarxxinn.gastoskwela.AddExpenseActivity
import com.clarxxinn.gastoskwela.MainActivity
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.FinanceCalculator
import com.clarxxinn.gastoskwela.utils.FinanceSummary
import com.clarxxinn.gastoskwela.utils.calendarDay
import com.clarxxinn.gastoskwela.views.CategoryGrid
import com.clarxxinn.gastoskwela.views.dp
import java.math.BigInteger
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

class HomeFragment : Fragment(R.layout.fragment_home) {
    private val editor = RecordEditor(this)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val host = requireActivity() as MainActivity
        val db = GastoskwelaDatabase.getDatabase(host)
        editor.attach(savedInstanceState)
        fun add(category: String? = null) {
            startActivity(Intent(host, AddExpenseActivity::class.java).putExtra(AddExpenseActivity.EXTRA_CATEGORY, category))
        }
        view.findViewById<View>(R.id.btnHomeExpenses).setOnClickListener { add() }
        view.findViewById<CategoryGrid>(R.id.quickAdd).onPick = { add(it) }
        view.findViewById<View>(R.id.btnHomeAllowance).setOnClickListener {
            parentFragmentManager.setFragmentResult(AllowanceFragment.ADD_REQUEST, Bundle())
            host.selectTab(R.id.nav_allowance)
        }
        view.findViewById<View>(R.id.btnHomeReports).setOnClickListener { host.selectTab(R.id.nav_reports) }
        view.findViewById<View>(R.id.btnSeeAllExpenses).setOnClickListener { host.selectTab(R.id.nav_expenses) }
        val recent = view.findViewById<LinearLayout>(R.id.recentList)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(db.allowanceDao().getAllAllowances(), db.expenseDao().getAllExpenses(), host.calendarDay()) {
                    allowances, expenses, today ->
                    val posted = expenses.filter { FinanceCalculator.isPosted(it.date, today) }
                    val summary = FinanceCalculator.calculate(allowances.filter {
                        FinanceCalculator.isPosted(it.date, today)
                    }, posted)
                    val spent = posted.filter { it.date == today.toString() }.sumOf { it.amountCentavos.toBigInteger() }
                    Triple(today, summary, spent) to posted
                }.flowOn(Dispatchers.Default).collect { (data, posted) ->
                    val (today, summary, spent) = data
                    view.findViewById<TextView>(R.id.tvHomeDate).text =
                        today.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
                    fun render() {
                        val hidden = host.amountsHidden
                        view.bindBalance(summary, hidden)
                        view.findViewById<TextView>(R.id.todaySpent).text = money(spent, hidden)
                        recent.removeAllViews()
                        if (posted.isEmpty()) recent.addView(TextView(host).apply {
                            setTextAppearance(R.style.ClubSub)
                            setText(R.string.home_expense_prompt)
                            gravity = Gravity.CENTER
                            setPadding(0, dp(22), 0, dp(22))
                        })
                        posted.take(3).forEachIndexed { index, expense ->
                            if (index > 0) recent.divider()
                            val row = layoutInflater.inflate(R.layout.item_expense, recent, false)
                            row.bindTransaction(TransactionRow.Purchase(expense), hidden)
                            row.setOnClickListener { editor.openExpense(expense) }
                            recent.addView(row)
                        }
                    }
                    render()
                    view.findViewById<View>(R.id.eye).setOnClickListener {
                        host.amountsHidden = !host.amountsHidden
                        render()
                    }
                    editor.restore(posted)
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        editor.save(outState)
        super.onSaveInstanceState(outState)
    }
}

internal fun LinearLayout.divider() {
    addView(View(context).apply { setBackgroundResource(R.color.line) }, LinearLayout.LayoutParams(-1, dp(1)))
}

internal fun View.bindBalance(summary: FinanceSummary, hidden: Boolean) {
    val available = summary.remainingBalanceCentavos
    val received = summary.totalAllowanceCentavos
    val pct = if (received.signum() <= 0) 0 else
        ((available.max(BigInteger.ZERO) * 100.toBigInteger()) / received).toInt().coerceIn(0, 100)
    findViewById<ImageButton>(R.id.eye).apply {
        setImageResource(if (hidden) R.drawable.ic_eye_off else R.drawable.ic_eye)
        contentDescription = context.getString(if (hidden) R.string.show else R.string.hide)
    }
    findViewById<TextView>(R.id.tvHomeBalance).text = money(available, hidden)
    findViewById<ProgressBar>(R.id.budget).progress = pct
    val remaining = if (available.signum() < 0) context.getString(R.string.over_budget)
        else context.getString(R.string.left, pct)
    val total = money(received, hidden).removeSuffix(".00")
    findViewById<TextView>(R.id.balanceFoot).text = context.getString(R.string.balance_foot, remaining, total)
}
