package com.clarxxinn.gastoskwela

import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.fragments.ExpenseSearch
import com.clarxxinn.gastoskwela.fragments.TransactionRow
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import com.clarxxinn.gastoskwela.utils.FinanceCalculator
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import java.math.BigInteger
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerRegressionTest {
    private val today = LocalDate.of(2028, 2, 28)
    private val start = today.withDayOfMonth(1)
    private val end = today.plusDays(1)
    private val income = Allowance(amountCentavos = 100000, source = "Family", date = today.toString())
    private val lunch = Expense(
        id = 1, amountCentavos = 20000, category = "Food", description = "Lunch",
        date = today.toString(), notes = "With friends", paymentMethod = "GCash"
    )

    @Test
    fun historyAndReportsExcludeScheduledRowsUntilTheirDate() {
        val allowances = listOf(income, income.copy(date = end.toString()))
        val expenses = listOf(lunch, lunch.copy(id = 2, amountCentavos = 30000, date = end.toString()))
        val period = FinanceCalculator.period(allowances, expenses, start, end, today)
        assertEquals(80000.toBigInteger(), period.remaining)
        assertEquals(20000.toBigInteger(), period.spent)
        assertEquals(listOf(lunch), FinanceCalculator.postedExpenses(expenses, start, end, today))
        assertEquals(150000.toBigInteger(), FinanceCalculator.period(allowances, expenses, start, end, end).remaining)
        assertEquals(expenses, FinanceCalculator.postedExpenses(expenses, start, end, end))
    }

    @Test
    fun historyCarriesOpeningBalanceThroughEmptyAndFuturePeriods() {
        val allowances = listOf(income.copy(date = start.minusDays(1).toString()))
        val expenses = listOf(lunch, lunch.copy(date = "invalid"), lunch.copy(date = end.toString()))
        val current = FinanceCalculator.period(allowances, expenses, start, end, today)
        assertEquals(100000.toBigInteger(), current.opening)
        val future = FinanceCalculator.period(allowances, expenses, end, end.plusDays(1), today)
        assertEquals(current.remaining, future.opening)
        assertEquals(future.opening, future.remaining)
        assertTrue(future.expenses.isEmpty())
    }

    @Test
    fun totalsRemainExactAcrossSignedLongBoundaries() {
        val max = Long.MAX_VALUE
        val aboveMax = max.toBigInteger() + BigInteger.ONE
        val allowances = listOf(income.copy(amountCentavos = max), income.copy(amountCentavos = 1))
        val expenses = listOf(lunch.copy(amountCentavos = max), lunch.copy(amountCentavos = 2))
        val result = FinanceCalculator.calculate(allowances, expenses)
        assertEquals(aboveMax, result.totalAllowanceCentavos)
        assertEquals(aboveMax + BigInteger.ONE, result.totalSpentCentavos)
        assertEquals((-1).toBigInteger(), result.remainingBalanceCentavos)
        assertEquals(-aboveMax - BigInteger.ONE,
            FinanceCalculator.calculate(emptyList(), expenses).remainingBalanceCentavos)
        assertTrue(MoneyUtils.format(aboveMax).endsWith("92,233,720,368,547,758.08"))
        assertEquals(max, MoneyUtils.parseCentavos("92233720368547758.07"))
        assertNull(MoneyUtils.parseCentavos("1E99999999"))
    }

    @Test
    fun filtersAndReportsUseTheSameLabelsForLegacyRecords() {
        val aliases = mapOf(
            "Food" to "Pagkain", "Transportation" to "Pamasahe", "Load/Internet" to "Load/Data",
            "Miscellaneous" to "Others", "School" to "School Supplies"
        )
        aliases.forEach { (legacy, label) ->
            val record = lunch.copy(category = " $legacy ")
            val search = ExpenseSearch(label.lowercase(), ExpenseCategories.key(label))
            assertTrue(search.matches(record))
            assertEquals(label, ExpenseCategories.label(record.category))
            assertEquals(ExpenseCategories.icon(legacy), ExpenseCategories.icon(label))
        }
        assertFalse(ExpenseSearch("Lunch", "Others").matches(lunch))
        for (query in listOf("PAGKAIN", "Food", "friends", "Lunch", "2028-02", "cash")) {
            assertTrue(query, ExpenseSearch(query).matches(lunch))
        }
    }

    @Test
    fun searchKeepsMonthOrderAndScheduledBadgesWithoutReorderingTies() {
        val rows = listOf(
            lunch.copy(id = 3, date = end.toString()), lunch.copy(id = 2), lunch,
            lunch.copy(id = 4, date = start.minusDays(1).toString())
        )
        val results = ExpenseSearch().results(rows, today)
        assertEquals(4, results.count)
        val purchases = results.rows.filterIsInstance<TransactionRow.Purchase>()
        assertEquals(rows, purchases.map { it.expense })
        assertEquals(listOf(true, false, false, false), purchases.map { it.scheduled })
        assertEquals(listOf("February 2028", "January 2028"),
            results.rows.filterIsInstance<TransactionRow.Heading>().map { it.title })
        assertTrue(ExpenseSearch("not present").results(rows, today).rows.isEmpty())
    }
}
