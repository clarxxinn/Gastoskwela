package com.clarxxinn.gastoskwela

import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.utils.FinanceCalculator
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BalanceTest {
    @Test
    fun currentBalanceIncludesTodayAndExcludesScheduledRecords() {
        val today = LocalDate.of(2028, 2, 29)
        val income = Allowance(amountCentavos = 5000, source = "Weekly", date = "2028-02-28")
        val expense = Expense(amountCentavos = 1250, category = "Food", description = "", date = "2028-02-29")
        val allowances = listOf(income, income.copy(date = "2028-03-01"))
        val expenses = listOf(expense, expense.copy(date = "2028-03-01"))

        val current = FinanceCalculator.calculateThrough(allowances, expenses, today)
        assertEquals(5000L.toBigInteger(), current.totalAllowanceCentavos)
        assertEquals(1250L.toBigInteger(), current.totalSpentCentavos)
        assertEquals(3750L.toBigInteger(), current.remainingBalanceCentavos)
        val next = FinanceCalculator.calculateThrough(allowances, expenses, today.plusDays(1))
        assertEquals(7500L.toBigInteger(), next.remainingBalanceCentavos)
    }

    @Test
    fun pesosRequireWholeCentavosAndPositiveAmounts() {
        assertEquals(1234L, MoneyUtils.parseCentavos(" 12.34 "))
        assertEquals(0L, MoneyUtils.parseCentavos("0", allowZero = true))
        listOf("", "0", "-0.50", "1.001", "free", "92233720368547758.08").forEach {
            assertNull(it, MoneyUtils.parseCentavos(it))
        }
    }
}
