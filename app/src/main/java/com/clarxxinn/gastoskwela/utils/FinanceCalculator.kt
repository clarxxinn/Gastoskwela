package com.clarxxinn.gastoskwela.utils

import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import java.time.LocalDate

data class FinanceSummary(
    val totalAllowanceCentavos: Long,
    val regularExpensesCentavos: Long,
    val totalSpentCentavos: Long,
    val remainingBalanceCentavos: Long
)

object FinanceCalculator {

    fun isPosted(date: String, through: LocalDate): Boolean =
        runCatching { !LocalDate.parse(date).isAfter(through) }.getOrDefault(false)

    fun calculateThrough(
        allowances: List<Allowance>,
        expenses: List<Expense>,
        through: LocalDate
    ): FinanceSummary = calculate(
        allowances.filter { isPosted(it.date, through) },
        expenses.filter { isPosted(it.date, through) }
    )

    fun calculate(
        allowances: List<Allowance>,
        expenses: List<Expense>
    ): FinanceSummary {

        val totalAllowance = allowances.sumOf {
            it.amountCentavos
        }

        val regularExpenses = expenses.sumOf {
            it.amountCentavos
        }

        val totalSpent = regularExpenses

        val remainingBalance = Math.subtractExact(
            totalAllowance,
            totalSpent
        )

        return FinanceSummary(
            totalAllowanceCentavos = totalAllowance,
            regularExpensesCentavos = regularExpenses,
            totalSpentCentavos = totalSpent,
            remainingBalanceCentavos = remainingBalance
        )
    }
}
