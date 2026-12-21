package com.clarxxinn.gastoskwela.fragments

import android.graphics.Canvas
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.children
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import com.clarxxinn.gastoskwela.views.badge
import com.clarxxinn.gastoskwela.views.dp
import java.math.BigInteger
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal sealed interface TransactionRow {
    data class Heading(val title: String, val total: BigInteger = BigInteger.ZERO) : TransactionRow
    data class Income(val allowance: Allowance, val scheduled: Boolean) : TransactionRow
    data class Purchase(
        val expense: Expense,
        val scheduled: Boolean = false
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
    var hidden = false
        set(value) {
            if (value == field) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

    fun attach(list: RecyclerView, header: View) {
        list.adapter = ConcatAdapter(HeaderAdapter(header), this)
        list.addItemDecoration(GroupPanels(list))
    }

    override fun getItemViewType(position: Int) =
        if (getItem(position) is TransactionRow.Heading) R.layout.item_transaction_heading else R.layout.item_expense

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(viewType, parent, false)
        if (viewType == R.layout.item_expense) {
            view.setPadding(view.dp(13), view.paddingTop, view.dp(13), view.paddingBottom)
        }
        return object : RecyclerView.ViewHolder(view) {}
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val row = getItem(position)
        val view = holder.itemView
        if (row is TransactionRow.Heading) {
            view.findViewById<TextView>(R.id.headingDate).text = row.title
            view.findViewById<TextView>(R.id.headingTotal).text = money(row.total, hidden)
        } else {
            view.bindTransaction(row, hidden)
            view.setOnClickListener { edit(row) }
            view.setOnLongClickListener { delete(row); true }
        }
    }

    // Draw one continuous card per visible group, without nesting lists or inflating offscreen rows.
    private class GroupPanels(list: RecyclerView) : RecyclerView.ItemDecoration() {
        private val panel = requireNotNull(AppCompatResources.getDrawable(list.context, R.drawable.bg_panel))
        private val line = Paint().apply { color = list.context.getColor(R.color.line) }

        override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
            val left = parent.paddingLeft
            val right = parent.width - parent.paddingRight
            val inset = parent.dp(13)
            var groupStart: Int? = null
            var bottom = 0
            fun finish() {
                val top = groupStart ?: return
                panel.setBounds(left, top, right, bottom + parent.dp(3))
                panel.draw(canvas)
                groupStart = null
            }
            for (child in parent.children) {
                if (child.id != R.id.expenseRow) finish()
                else {
                    if (groupStart == null) groupStart = child.top
                    bottom = child.bottom
                }
            }
            finish()
            var lastWasRecord = false
            for (child in parent.children) {
                val record = child.id == R.id.expenseRow
                if (record && lastWasRecord) {
                    canvas.drawRect((left + inset).toFloat(), child.top.toFloat(), (right - inset).toFloat(),
                        (child.top + parent.dp(1)).toFloat(), line)
                }
                lastWasRecord = record
            }
        }
    }
}

internal fun dayLabel(value: String, today: LocalDate): String {
    val date = runCatching { LocalDate.parse(value) }.getOrElse { return value }
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern(if (date.year == today.year) "MMM d" else "MMM d, yyyy", Locale.ENGLISH))
    }
}

internal fun money(value: BigInteger, hidden: Boolean) = if (hidden) "₱••••" else MoneyUtils.format(value)

internal fun View.bindTransaction(row: TransactionRow, hidden: Boolean) {
    val icon = findViewById<ImageView>(R.id.ivExpenseIcon)
    val title = findViewById<TextView>(R.id.tvExpenseCategory)
    val amount = findViewById<TextView>(R.id.tvExpenseAmount)
    val detail = findViewById<TextView>(R.id.tvExpenseDate)
    fun subtitle(date: String, scheduled: Boolean, method: String) {
        val day = dayLabel(date, LocalDate.now())
        val label = if (scheduled) context.getString(R.string.scheduled_date, day) else day
        detail.text = if (method.isBlank() || method == "Unspecified") label else "$label · $method"
    }
    when (row) {
        is TransactionRow.Income -> with(row.allowance) {
            icon.setImageResource(R.drawable.ic_allowance_record)
            icon.badge("Allowance")
            title.text = source
            amount.text = context.getString(R.string.positive_money, money(amountCentavos.toBigInteger(), hidden))
            amount.setTextColor(context.getColor(R.color.income_green))
            subtitle(date, row.scheduled, "Baon")
        }
        is TransactionRow.Purchase -> with(row.expense) {
            icon.setImageResource(ExpenseCategories.icon(category))
            icon.badge(category)
            title.text = description.ifBlank { ExpenseCategories.shortLabel(category) }
            amount.text = context.getString(R.string.negative_money, money(amountCentavos.toBigInteger(), hidden))
            amount.setTextColor(context.getColor(R.color.text_primary))
            subtitle(date, row.scheduled, paymentMethod)
        }
        is TransactionRow.Heading -> error("Headings use their own layout")
    }
}
