package com.clarxxinn.gastoskwela.utils

import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import java.math.BigInteger
import java.time.LocalDate

// Individual records fit in a SQLite INTEGER. Their sum can exceed Long in either direction.
data class FinanceSummary(
    val totalAllowanceCentavos: BigInteger,
    val regularExpensesCentavos: BigInteger
) {
    val totalSpentCentavos get() = regularExpensesCentavos
    val remainingBalanceCentavos get() = totalAllowanceCentavos - totalSpentCentavos
}

data class PeriodSummary(
    val opening: BigInteger,
    val received: BigInteger,
    val spent: BigInteger,
    val expenses: List<Expense>
) {
    val remaining get() = opening + received - spent
}

object FinanceCalculator {
    private fun parse(date: String) = runCatching { LocalDate.parse(date) }.getOrNull()

    fun isPosted(date: String, through: LocalDate): Boolean =
        parse(date)?.let { it <= through } == true

    fun postedExpenses(
        expenses: List<Expense>, start: LocalDate, end: LocalDate, today: LocalDate
    ): List<Expense> {
        val through = minOf(end, today)
        return expenses.filter { expense ->
            parse(expense.date)?.let { it >= start && it <= through } == true
        }
    }

    fun period(
        allowances: List<Allowance>, expenses: List<Expense>,
        start: LocalDate, end: LocalDate, today: LocalDate
    ): PeriodSummary {
        val through = minOf(end, today)
        val posted = postedExpenses(expenses, start, end, today)
        val received = allowances.sumOf { allowance ->
            val date = parse(allowance.date)
            if (date != null && date >= start && date <= through) allowance.amountCentavos.toBigInteger()
            else BigInteger.ZERO
        }
        val opening = calculateThrough(allowances, expenses, minOf(start.minusDays(1), today))
        return PeriodSummary(
            opening.remainingBalanceCentavos, received, posted.sumOf { it.amountCentavos.toBigInteger() }, posted
        )
    }

    fun calculateThrough(
        allowances: List<Allowance>,
        expenses: List<Expense>,
        through: LocalDate
    ): FinanceSummary = calculate(
        allowances.filter { isPosted(it.date, through) },
        expenses.filter { isPosted(it.date, through) }
    )

    fun calculate(allowances: List<Allowance>, expenses: List<Expense>) = FinanceSummary(
        allowances.sumOf { it.amountCentavos.toBigInteger() },
        expenses.sumOf { it.amountCentavos.toBigInteger() }
    )
}
