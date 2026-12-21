package com.clarxxinn.gastoskwela.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.clarxxinn.gastoskwela.AddExpenseActivity
import com.clarxxinn.gastoskwela.MainActivity
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import com.clarxxinn.gastoskwela.utils.FinanceCalculator
import com.clarxxinn.gastoskwela.utils.FinanceSummary
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import com.clarxxinn.gastoskwela.utils.calendarDay
import java.math.BigInteger
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

class HomeFragment : Fragment(R.layout.fragment_home) {

    private val database by lazy {
        GastoskwelaDatabase.getDatabase(requireContext())
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        setupNavigation(view)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                combine(
                    database.allowanceDao().getAllAllowances(),
                    database.expenseDao().getAllExpenses(),
                    requireContext().calendarDay()
                ) { allowances, expenses, today ->
                    val posted = expenses.filter { FinanceCalculator.isPosted(it.date, today) }
                    val date = today.toString()
                    DashboardData(
                        today,
                        FinanceCalculator.calculate(
                            allowances.filter { FinanceCalculator.isPosted(it.date, today) }, posted
                        ),
                        posted.filter { it.date == date }.sumOf { it.amountCentavos.toBigInteger() },
                        posted.take(5)
                    )
                }.flowOn(Dispatchers.Default).collect { data ->
                    updateDashboard(view, data)
                }
            }
        }
    }

    private fun setupNavigation(view: View) {
        view.findViewById<View>(
            R.id.btnHomeExpenses
        ).setOnClickListener {
            startActivity(Intent(requireContext(), AddExpenseActivity::class.java))
        }

        view.findViewById<View>(
            R.id.btnHomeAllowance
        ).setOnClickListener {
            parentFragmentManager.setFragmentResult(AllowanceFragment.ADD_REQUEST, Bundle())
            openTab(R.id.nav_allowance)
        }

        view.findViewById<View>(
            R.id.btnHomeReports
        ).setOnClickListener {
            openTab(R.id.nav_reports)
        }

        view.findViewById<View>(
            R.id.btnSeeAllExpenses
        ).setOnClickListener {
            openTab(R.id.nav_expenses)
        }
    }

    private fun openTab(tabId: Int) {
        (requireActivity() as MainActivity).selectTab(tabId)
    }

    private data class DashboardData(
        val today: LocalDate,
        val summary: FinanceSummary,
        val spentToday: BigInteger,
        val recent: List<Expense>
    )

    private fun updateDashboard(view: View, data: DashboardData) {
        view.findViewById<TextView>(R.id.tvHomeDate).text =
            data.today.format(DateTimeFormatter.ofPattern("'Today,' MMM d, yyyy", Locale.ENGLISH))
        val totalAllowance = data.summary.totalAllowanceCentavos
        val totalExpenses = data.summary.totalSpentCentavos
        val remaining = data.summary.remainingBalanceCentavos

        val balanceView = view.findViewById<TextView>(
            R.id.tvHomeBalance
        )

        balanceView.text = MoneyUtils.format(remaining)

        balanceView.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                android.R.color.white
            )
        )

        view.findViewById<TextView>(
            R.id.tvHomeAllowance
        ).text = MoneyUtils.format(totalAllowance)

        view.findViewById<TextView>(
            R.id.tvHomeExpenses
        ).text = MoneyUtils.format(data.spentToday)

        updateBudgetProgress(
            view = view,
            allowance = totalAllowance,
            spending = totalExpenses
        )

        updateRecentExpenses(
            view = view,
            recent = data.recent,
            today = data.today.toString()
        )
    }

    private fun updateBudgetProgress(
        view: View,
        allowance: BigInteger,
        spending: BigInteger
    ) {
        val percentageView = view.findViewById<TextView>(
            R.id.tvHomeBudgetPercentage
        )

        val insightView = view.findViewById<TextView>(
            R.id.tvHomeBudgetInsight
        )

        val progressBar = view.findViewById<ProgressBar>(
            R.id.progressHomeBudget
        )

        if (allowance <= BigInteger.ZERO) {
            percentageView.text = getString(R.string.zero_percent)
            progressBar.progress = 0

            insightView.text = if (spending > BigInteger.ZERO) {
                "Over Budget! Add allowance to cover your spending."
            } else {
                "Add an allowance to start tracking your budget."
            }

            return
        }

        val remaining = allowance - spending

        val remainingPercent =
            remaining.toDouble() / allowance.toDouble() * 100.0

        val displayPercent = remainingPercent
            .coerceIn(0.0, 100.0)
            .toInt()

        progressBar.progress = displayPercent
        percentageView.text = getString(R.string.percentage, displayPercent)

        insightView.text = when {
            remaining < BigInteger.ZERO ->
                "Over Budget! You've exceeded your allowance."

            remaining == BigInteger.ZERO ->
                "You've used all your available allowance."

            remainingPercent <= 20.0 ->
                "Budget alert! Your allowance is running low."

            remainingPercent == 50.0 ->
                "You’ve used half your allowance."

            remainingPercent < 50.0 ->
                "You've used more than half your allowance."

            else ->
                "You're doing great! Keep tracking your gastos."
        }
    }

    private fun updateRecentExpenses(view: View, recent: List<Expense>, today: String) {
        val container = view.findViewById<LinearLayout>(
            R.id.homeTransactionsContainer
        )

        val emptyView = view.findViewById<TextView>(
            R.id.tvHomeEmptyTransactions
        )

        container.removeAllViews()

        emptyView.visibility =
            if (recent.isEmpty()) View.VISIBLE else View.GONE

        emptyView.text =
            getString(R.string.home_expense_prompt)

        recent.forEach { expense ->
            val itemView = layoutInflater.inflate(
                R.layout.item_home_transaction,
                container,
                false
            )

            val iconView = itemView.findViewById<ImageView>(
                R.id.ivTransactionIcon
            )

            iconView.setImageResource(
                ExpenseCategories.icon(expense.category)
            )

            itemView.findViewById<TextView>(
                R.id.tvTransactionTitle
            ).text = ExpenseCategories.label(expense.category)

            itemView.findViewById<TextView>(
                R.id.tvTransactionDetails
            ).text = if (expense.date == today) {
                "Today"
            } else {
                expense.date
            }

            val amountView = itemView.findViewById<TextView>(
                R.id.tvTransactionAmount
            )

            amountView.text =
                getString(R.string.negative_money, MoneyUtils.format(expense.amountCentavos))

            amountView.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.expense_red
                )
            )

            container.addView(itemView)
        }
    }
}
