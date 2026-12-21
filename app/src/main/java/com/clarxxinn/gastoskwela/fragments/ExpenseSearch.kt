package com.clarxxinn.gastoskwela.fragments

import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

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
        var month: String? = null
        var count = 0
        for (expense in expenses) {
            if (!matches(expense)) continue
            val key = expense.date.take(7)
            if (key != month) {
                month = key
                val title = runCatching { YearMonth.parse(key).format(monthFormat) }.getOrDefault(key)
                rows.add(TransactionRow.Heading(title))
            }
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
