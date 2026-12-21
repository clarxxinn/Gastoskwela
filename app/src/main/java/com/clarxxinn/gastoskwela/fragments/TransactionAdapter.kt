package com.clarxxinn.gastoskwela.fragments

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import java.math.BigInteger
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal sealed interface TransactionRow {
    data class Heading(val title: String, val total: BigInteger? = null) : TransactionRow
    data class Income(val allowance: Allowance, val scheduled: Boolean) : TransactionRow
    data class Purchase(
        val expense: Expense,
        val scheduled: Boolean = false,
        val history: Boolean = false
    ) : TransactionRow
}

private object RowDiff : DiffUtil.ItemCallback<TransactionRow>() {
    override fun areItemsTheSame(oldItem: TransactionRow, newItem: TransactionRow) = when {
        oldItem is TransactionRow.Heading && newItem is TransactionRow.Heading ->
            oldItem.title == newItem.title
        oldItem is TransactionRow.Income && newItem is TransactionRow.Income ->
            oldItem.allowance.id == newItem.allowance.id
        oldItem is TransactionRow.Purchase && newItem is TransactionRow.Purchase ->
            oldItem.expense.id == newItem.expense.id
        else -> false
    }

    override fun areContentsTheSame(oldItem: TransactionRow, newItem: TransactionRow) =
        oldItem == newItem
}

// Keep controls scrollable even in short landscape windows, independently of row diffs.
private class HeaderAdapter(private val header: View) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    override fun getItemCount() = 1
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        object : RecyclerView.ViewHolder(header) {}
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
}

internal class TransactionAdapter(
    private val edit: (TransactionRow) -> Unit,
    private val delete: (TransactionRow) -> Unit
) : ListAdapter<TransactionRow, RecyclerView.ViewHolder>(RowDiff) {
    private val dateFormat = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

    fun attach(list: RecyclerView, header: View) {
        list.adapter = ConcatAdapter(HeaderAdapter(header), this)
    }

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is TransactionRow.Heading -> R.layout.item_transaction_heading
        else -> R.layout.item_expense
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(viewType, parent, false)
        return if (view is TextView) HeadingHolder(view) else RecordHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is TransactionRow.Heading -> (holder as HeadingHolder).bind(row)
            is TransactionRow.Income -> (holder as RecordHolder).bind(row)
            is TransactionRow.Purchase -> (holder as RecordHolder).bind(row)
        }
    }

    private class HeadingHolder(val title: TextView) : RecyclerView.ViewHolder(title) {
        fun bind(row: TransactionRow.Heading) {
            title.text = row.total?.let {
                title.context.getString(R.string.category_total, row.title, MoneyUtils.format(it))
            } ?: row.title
        }
    }

    private inner class RecordHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val icon = view.findViewById<ImageView>(R.id.ivExpenseIcon)
        private val title = view.findViewById<TextView>(R.id.tvExpenseCategory)
        private val date = view.findViewById<TextView>(R.id.tvExpenseDate)
        private val amount = view.findViewById<TextView>(R.id.tvExpenseAmount)
        private val notes = view.findViewById<TextView>(R.id.tvExpenseNotes)
        private val container = view.findViewById<View>(R.id.expenseRow)
        private val context = view.context

        fun bind(row: TransactionRow.Income) {
            val record = row.allowance
            icon.setImageResource(R.drawable.ic_allowance_record)
            title.text = record.source
            amount.text = context.getString(R.string.positive_money, MoneyUtils.format(record.amountCentavos))
            amount.setTextColor(context.getColor(R.color.income_green))
            notes.visibility = View.GONE
            bindDate(record.date, row.scheduled)
            bindActions(row)
        }

        fun bind(row: TransactionRow.Purchase) {
            val record = row.expense
            icon.setImageResource(ExpenseCategories.icon(record.category))
            title.text = if (row.history && record.description.isNotBlank()) record.description
                else ExpenseCategories.label(record.category)
            amount.text = context.getString(R.string.negative_money, MoneyUtils.format(record.amountCentavos))
            amount.setTextColor(context.getColor(R.color.expense_red))
            notes.text = listOf(record.paymentMethod.takeUnless { it == "Unspecified" }, record.notes)
                .filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")
            notes.visibility = if (row.history || notes.text.isEmpty()) View.GONE else View.VISIBLE
            bindDate(record.date, row.scheduled)
            bindActions(if (row.history) null else row)
        }

        private fun bindDate(value: String, scheduled: Boolean) {
            val formatted = runCatching { LocalDate.parse(value).format(dateFormat) }.getOrDefault(value)
            date.text = if (scheduled) context.getString(R.string.scheduled_date, formatted) else formatted
        }

        private fun bindActions(row: TransactionRow?) {
            container.setOnClickListener(row?.let { View.OnClickListener { edit(row) } })
            container.setOnLongClickListener(row?.let { View.OnLongClickListener { delete(row); true } })
            container.isClickable = row != null
            container.isLongClickable = row != null
            container.isFocusable = row != null
        }
    }
}
