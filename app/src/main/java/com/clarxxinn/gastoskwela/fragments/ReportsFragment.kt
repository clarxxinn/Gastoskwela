package com.clarxxinn.gastoskwela.fragments

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.clarxxinn.gastoskwela.MainActivity
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import com.clarxxinn.gastoskwela.utils.FinanceCalculator
import com.clarxxinn.gastoskwela.utils.calendarDay
import com.clarxxinn.gastoskwela.views.ReportsChartView
import com.clarxxinn.gastoskwela.views.badge
import com.clarxxinn.gastoskwela.views.categoryColor
import com.clarxxinn.gastoskwela.views.dp
import java.math.BigInteger
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ReportsFragment : Fragment(R.layout.fragment_reports) {
    private val picker = PeriodPicker()
    private var expenses = emptyList<Expense>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        picker.bind(view, savedInstanceState) { render(view) }
        val dao = GastoskwelaDatabase.getDatabase(requireContext()).expenseDao()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(dao.getAllExpenses(), requireContext().calendarDay()) { records, day -> records to day }
                    .collect { (records, day) ->
                        picker.today = day
                        expenses = records
                        render(view)
                    }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        picker.save(outState)
        super.onSaveInstanceState(outState)
    }

    private fun List<Expense>.total() = sumOf { it.amountCentavos.toBigInteger() }

    private fun render(view: View) {
        val host = requireActivity() as MainActivity
        val hidden = host.amountsHidden
        picker.update(view)
        val posted = FinanceCalculator.postedExpenses(expenses, picker.start, picker.end, picker.today)
        val sum = posted.total()
        val previous = FinanceCalculator.postedExpenses(
            expenses, picker.previousStart, picker.start.minusDays(1), picker.today
        ).total()
        view.findViewById<TextView>(R.id.tvReportTotalExpenses).text = money(sum, hidden)
        view.findViewById<TextView>(R.id.comparison).text = when {
            previous.signum() == 0 -> getString(R.string.no_previous_data)
            hidden -> getString(R.string.masked)
            previous == sum -> "Same as the previous period"
            else -> {
                val change = percentage((sum - previous).abs(), previous)
                val direction = if (sum > previous) "more" else "less"
                "$change% $direction than the previous period"
            }
        }
        val chart = view.findViewById<ReportsChartView>(R.id.trend)
        chart.isVisible = picker.days > 1
        view.findViewById<View>(R.id.fiveDays).isVisible = picker.days == 30
        if (chart.isVisible) {
            val data = bars(posted)
            chart.setBars(data)
            chart.contentDescription = data.joinToString { (label, amount) -> "$label ${money(amount, hidden)}" }
        }

        view.findViewById<View>(R.id.reportBreakdown).isVisible = sum.signum() > 0
        view.findViewById<View>(R.id.emptyReport).isVisible = sum.signum() == 0
        val legend = view.findViewById<LinearLayout>(R.id.categoryLegendContainer)
        val strip = view.findViewById<LinearLayout>(R.id.categoryStrip)
        legend.removeAllViews()
        strip.removeAllViews()
        if (sum.signum() <= 0) return
        posted.groupBy { ExpenseCategories.key(it.category) }.mapValues { it.value.total() }
            .entries.sortedByDescending { it.value }.forEachIndexed { index, (key, amount) ->
                val section = View(host).apply { setBackgroundColor(host.categoryColor(key)) }
                strip.addView(section, LinearLayout.LayoutParams(0, -1, (amount.toDouble() / sum.toDouble()).toFloat())
                    .apply { if (index > 0) marginStart = strip.dp(2) })
                val row = layoutInflater.inflate(R.layout.item_category, legend, false)
                row.findViewById<ImageView>(R.id.ivExpenseIcon).apply {
                    setImageResource(ExpenseCategories.icon(key))
                    badge(key)
                }
                row.findViewById<TextView>(R.id.tvExpenseCategory).text = ExpenseCategories.shortLabel(key)
                row.findViewById<TextView>(R.id.tvExpenseDate).text =
                    getString(R.string.percent_spending, percentage(amount, sum))
                row.findViewById<TextView>(R.id.tvExpenseAmount).text = money(amount, hidden)
                row.setOnClickListener { host.openExpenses(key) }
                if (index > 0) legend.divider()
                legend.addView(row)
            }
    }

    private fun percentage(value: BigInteger, total: BigInteger) =
        (value.toDouble() * 100 / total.toDouble()).roundToInt()

    private fun bars(records: List<Expense>): List<Pair<String, BigInteger>> {
        val daily = records.groupBy { LocalDate.parse(it.date) }.mapValues { it.value.total() }
        val count = when (picker.days) { 365 -> 4; 30 -> 6; else -> 7 }
        val format = DateTimeFormatter.ofPattern(if (count == 7) "EEE" else "d MMM", Locale.ENGLISH)
        return List(count) { i ->
            val step = if (count == 6) 5L else 1L
            val start = if (count == 4) picker.start.plusMonths(i * 3L) else picker.start.plusDays(step * i)
            val end = if (count == 4) start.plusMonths(3) else start.plusDays(step)
            val label = if (count == 4) "Q${i + 1}" else end.minusDays(1).format(format)
            label to daily.filterKeys { it >= start && it < end }.values.fold(BigInteger.ZERO, BigInteger::add)
        }
    }
}
