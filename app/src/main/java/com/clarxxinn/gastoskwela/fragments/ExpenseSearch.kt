package com.clarxxinn.gastoskwela.fragments

import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import java.time.LocalDate

internal data class ExpenseSearch(val text: String = "", val category: String? = null) {
    fun matches(expense: Expense): Boolean {
        if (category != null && ExpenseCategories.key(expense.category) != category) return false
        return text.isEmpty() || expense.description.contains(text, true) ||
            ExpenseCategories.matches(expense.category, text) || expense.notes.contains(text, true) ||
            expense.paymentMethod.contains(text, true) || expense.date.contains(text, true)
    }

    // Room supplies descending date/id order. Add headings in a single pass.
    fun results(expenses: List<Expense>, today: LocalDate): ExpenseResults {
        val rows = mutableListOf<TransactionRow>()
        val date = today.toString()
        var group = -1
        var day = ""
        var count = 0
        for (expense in expenses) {
            if (!matches(expense)) continue
            if (day != expense.date || group < 0) {
                day = expense.date
                group = rows.size
                rows.add(TransactionRow.Heading(dayLabel(day, today)))
            }
            val heading = rows[group] as TransactionRow.Heading
            rows[group] = heading.copy(total = heading.total + expense.amountCentavos.toBigInteger())
            rows.add(TransactionRow.Purchase(expense, expense.date > date))
            count++
        }
        return ExpenseResults(rows, count, expenses.isEmpty())
    }
}

internal data class ExpenseResults(
    val rows: List<TransactionRow>,
    val count: Int,
    val noRecords: Boolean
)
