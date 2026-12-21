package com.clarxxinn.gastoskwela.fragments

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.RecyclerView
import com.clarxxinn.gastoskwela.MainActivity
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.data.Allowance
import com.clarxxinn.gastoskwela.data.Expense
import com.clarxxinn.gastoskwela.data.GastoskwelaDatabase
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import com.clarxxinn.gastoskwela.utils.FinanceCalculator
import com.clarxxinn.gastoskwela.utils.MoneyUtils
import com.clarxxinn.gastoskwela.utils.calendarDay
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class AllowanceFragment : Fragment(R.layout.fragment_allowance) {

    companion object {
        const val ADD_REQUEST = "add_allowance"
    }

    private val editor = RecordEditor()

    private val database by lazy {
        GastoskwelaDatabase.getDatabase(requireContext())
    }

    private val allowanceDao by lazy {
        database.allowanceDao()
    }

    private val expenseDao by lazy {
        database.expenseDao()
    }

    private var selectedTab = 0
    private var selectedPeriod = "Daily"
    private var today = LocalDate.now()
    private var selectedDate = today
    private var followToday = true
    private var rows: TransactionAdapter? = null

    private var allowances = emptyList<Allowance>()
    private var expenses = emptyList<Expense>()

    private val periods = arrayOf(
        "Daily",
        "Weekly",
        "Monthly",
        "Yearly"
    )

    private val purple = Color.rgb(101, 71, 237)
    private val green = Color.rgb(22, 163, 74)
    private val red = Color.rgb(220, 38, 38)
    private val dark = Color.rgb(31, 41, 55)
    private val muted = Color.rgb(146, 154, 178)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)
        editor.attach(viewLifecycleOwner, savedInstanceState)

        selectedTab = savedInstanceState
            ?.getInt("selectedTab", 0) ?: 0

        selectedPeriod = savedInstanceState
            ?.getString("selectedPeriod")
            ?.takeIf { it in periods }
            ?: "Daily"

        selectedDate = savedInstanceState
            ?.getString("selectedDate")
            ?.let {
                runCatching {
                    LocalDate.parse(it)
                }.getOrNull()
            }
            ?: LocalDate.now()

        followToday = savedInstanceState?.getBoolean("followToday", true) ?: true
        val list = view.findViewById<RecyclerView>(R.id.transactionList)
        val header = layoutInflater.inflate(R.layout.header_allowance, list, false)
        rows = TransactionAdapter(
            edit = { showAllowanceDialog((it as TransactionRow.Income).allowance) },
            delete = { confirmDelete((it as TransactionRow.Income).allowance) }
        ).also { it.attach(list, header) }
        setupTabs(view, header)
        setupHistoryControls(header)
        parentFragmentManager.setFragmentResultListener(ADD_REQUEST, viewLifecycleOwner) { _, _ ->
            showAllowanceDialog()
        }

        view.findViewById<View>(
            R.id.btnAllowanceBack
        ).setOnClickListener {
            (requireActivity() as MainActivity)
                .selectTab(R.id.nav_home)
        }

        header.findViewById<View>(
            R.id.btnAddAllowance
        ).setOnClickListener {
            showAllowanceDialog()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                combine(
                    allowanceDao.getAllAllowances(),
                    expenseDao.getAllExpenses(),
                    requireContext().calendarDay()
                ) { allowanceList, expenseList, date ->
                    Triple(allowanceList, expenseList, date)
                }.collect { (allowanceList, expenseList, date) ->
                    allowances = allowanceList
                    expenses = expenseList
                    today = date
                    if (followToday) selectedDate = today
                    renderTab(header)
                    editor.restore { id ->
                        if (id == 0) showAllowanceDialog()
                        else allowances.find { it.id == id }?.let { showAllowanceDialog(it) }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        rows = null
        super.onDestroyView()
    }

    private fun renderTab(header: View) {
        if (selectedTab == 0) {
            renderBalance(header)
            renderQuickSummary(header)
            renderAllowanceRecords(header)
        } else {
            renderHistory(header)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("followToday", followToday)
        editor.save(outState)
        outState.putInt("selectedTab", selectedTab)
        outState.putString("selectedPeriod", selectedPeriod)
        outState.putString(
            "selectedDate",
            selectedDate.toString()
        )

        super.onSaveInstanceState(outState)
    }

    // =====================================================
    // OVERVIEW / HISTORY TABS
    // =====================================================

    private fun setupTabs(view: View, header: View) {

        view.findViewById<View>(
            R.id.tabAllowanceOverview
        ).setOnClickListener {
            switchTab(view, header, 0)
        }

        view.findViewById<View>(
            R.id.tabAllowanceHistory
        ).setOnClickListener {
            switchTab(view, header, 1)
        }

        switchTab(view, header, selectedTab, false)
    }

    private fun switchTab(
        view: View,
        header: View,
        tab: Int,
        animate: Boolean = true
    ) {
        if (tab == selectedTab && animate) return

        selectedTab = tab

        val overview = header.findViewById<View>(
            R.id.allowanceOverviewSection
        )

        val history = header.findViewById<View>(
            R.id.allowanceHistorySection
        )

        overview.visibility =
            if (tab == 0) View.VISIBLE else View.GONE

        history.visibility =
            if (tab == 1) View.VISIBLE else View.GONE

        view.findViewById<View>(
            R.id.indicatorAllowanceOverview
        ).visibility =
            if (tab == 0) View.VISIBLE else View.INVISIBLE

        view.findViewById<View>(
            R.id.indicatorAllowanceHistory
        ).visibility =
            if (tab == 1) View.VISIBLE else View.INVISIBLE

        view.findViewById<TextView>(
            R.id.tvAllowanceOverviewTab
        ).setTextColor(
            if (tab == 0) purple else muted
        )

        view.findViewById<TextView>(
            R.id.tvAllowanceHistoryTab
        ).setTextColor(
            if (tab == 1) purple else muted
        )

        if (animate) {
            renderTab(header)
            view.findViewById<RecyclerView>(R.id.transactionList).scrollToPosition(0)
            val active = if (tab == 0) {
                overview
            } else {
                history
            }

            active.alpha = 0f
            active.translationY = dp(8).toFloat()

            active.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(180)
                .start()
        }
    }

    // =====================================================
    // CURRENT BALANCE / TOTAL RECEIVED / TOTAL SPENT
    // =====================================================

    private fun renderBalance(view: View) {

        val summary = FinanceCalculator.calculateThrough(allowances, expenses, today)
        val received = summary.totalAllowanceCentavos
        val spent = summary.totalSpentCentavos
        val balance = summary.remainingBalanceCentavos

        view.findViewById<TextView>(
            R.id.tvAllowanceBalance
        ).text = MoneyUtils.format(balance)

        view.findViewById<TextView>(
            R.id.tvTotalAllowance
        ).text = MoneyUtils.format(received)

        view.findViewById<TextView>(
            R.id.tvAllowanceSpent
        ).text = MoneyUtils.format(spent)
    }

    // =====================================================
    // FINANCIAL SUMMARY - 2 X 2 GRID
    // =====================================================

    private fun renderQuickSummary(view: View) {
        val currentMonday = today.with(
            TemporalAdjusters.previousOrSame(
                DayOfWeek.MONDAY
            )
        )

        val previousMonth = YearMonth
            .from(today)
            .minusMonths(1)

        val previousYear = today.year - 1

        val ranges = listOf(
            Triple("Today", today, today),
            Triple(
                "Last Week",
                currentMonday.minusWeeks(1),
                currentMonday.minusDays(1)
            ),
            Triple(
                "Last Month",
                previousMonth.atDay(1),
                previousMonth.atEndOfMonth()
            ),
            Triple(
                "Last Year",
                LocalDate.of(previousYear, 1, 1),
                LocalDate.of(previousYear, 12, 31)
            )
        )

        val container = view.findViewById<GridLayout>(
            R.id.allowanceQuickSummary
        )

        container.removeAllViews()
        container.columnCount = if (resources.configuration.screenWidthDp < 360 ||
            resources.configuration.fontScale > 1.3f
        ) 1 else 2
        container.orientation = GridLayout.HORIZONTAL

        ranges.forEach { (title, start, end) ->

            val received = allowances
                .filter {
                    inRange(it.date, start, end)
                }
                .sumOf {
                    it.amountCentavos.toBigInteger()
                }

            val spent = expenses
                .filter {
                    inRange(it.date, start, end)
                }
                .sumOf {
                    it.amountCentavos.toBigInteger()
                }

            val card = LinearLayout(
                requireContext()
            ).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    dp(12), dp(12), dp(12), dp(12)
                )
                background = rounded(
                    Color.WHITE, 14, "#E9EDF5"
                )
                minimumHeight = dp(100)
            }

            card.addView(
                label(title, 12f, dark, true)
            )

            val receivedRow = LinearLayout(
                requireContext()
            ).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            receivedRow.addView(
                iconView(
                    R.drawable.ic_allowance_income, 18
                )
            )

            receivedRow.addView(
                label(
                    MoneyUtils.format(received),
                    12f, green, true
                )
            )

            val spentRow = LinearLayout(
                requireContext()
            ).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            spentRow.addView(
                iconView(
                    R.drawable.ic_allowance_spent, 18
                )
            )

            spentRow.addView(
                label(
                    MoneyUtils.format(spent),
                    12f, red, true
                )
            )

            card.addView(
                receivedRow,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(7)
                }
            )

            card.addView(
                spentRow,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(4)
                }
            )

            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(
                    GridLayout.UNDEFINED, 1, 1f
                )
                setMargins(
                    dp(4), dp(4), dp(4), dp(4)
                )
            }

            container.addView(card, params)
        }
    }

    // =====================================================
    // HISTORY CONTROLS
    // =====================================================

    private fun setupHistoryControls(view: View) {

        view.findViewById<TextView>(
            R.id.btnOverviewPeriod
        ).setOnClickListener {

            AlertDialog.Builder(requireContext())
                .setTitle("Select Period")
                .setSingleChoiceItems(
                    periods,
                    periods.indexOf(selectedPeriod)
                ) { dialog, index ->
                    selectedPeriod = periods[index]
                    renderHistory(view)
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        view.findViewById<View>(
            R.id.btnOverviewPrevious
        ).setOnClickListener {
            selectedDate = shiftDate(-1)
            followToday = selectedDate == today
            renderHistory(view)
        }

        view.findViewById<View>(
            R.id.btnOverviewNext
        ).setOnClickListener {
            selectedDate = shiftDate(1)
            followToday = selectedDate == today
            renderHistory(view)
        }

        view.findViewById<View>(
            R.id.btnOverviewDate
        ).setOnClickListener {
            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    selectedDate = LocalDate.of(
                        year, month + 1, day
                    )
                    followToday = selectedDate == today
                    renderHistory(view)
                },
                selectedDate.year,
                selectedDate.monthValue - 1,
                selectedDate.dayOfMonth
            ).show()
        }
    }

    private fun shiftDate(direction: Long): LocalDate {
        return when (selectedPeriod) {
            "Weekly" -> selectedDate.plusWeeks(direction)
            "Monthly" -> selectedDate.plusMonths(direction)
            "Yearly" -> selectedDate.plusYears(direction)
            else -> selectedDate.plusDays(direction)
        }
    }

    private fun historyRange(): Pair<LocalDate, LocalDate> {
        return when (selectedPeriod) {
            "Weekly" -> {
                val monday = selectedDate.with(
                    TemporalAdjusters.previousOrSame(
                        DayOfWeek.MONDAY
                    )
                )
                monday to monday.plusDays(6)
            }

            "Monthly" -> {
                val month = YearMonth.from(selectedDate)
                month.atDay(1) to month.atEndOfMonth()
            }

            "Yearly" -> {
                LocalDate.of(selectedDate.year, 1, 1) to
                        LocalDate.of(selectedDate.year, 12, 31)
            }

            else -> selectedDate to selectedDate
        }
    }

    // =====================================================
    // FINANCIAL HISTORY
    // =====================================================

    private fun renderHistory(view: View) {

        val (start, end) = historyRange()

        val dateFormatter = DateTimeFormatter.ofPattern(
            "MMM d, yyyy",
            Locale.ENGLISH
        )

        val dateText = when (selectedPeriod) {
            "Weekly" -> {
                "${start.format(dateFormatter)} - " +
                        end.format(dateFormatter)
            }

            "Monthly" -> {
                start.format(
                    DateTimeFormatter.ofPattern(
                        "MMMM yyyy", Locale.ENGLISH
                    )
                )
            }

            "Yearly" -> start.year.toString()

            else -> start.format(dateFormatter)
        }

        view.findViewById<TextView>(
            R.id.btnOverviewPeriod
        ).text = getString(R.string.selector, selectedPeriod)

        view.findViewById<TextView>(
            R.id.btnOverviewDate
        ).text = dateText

        val period = FinanceCalculator.period(allowances, expenses, start, end, today)
        view.findViewById<TextView>(R.id.tvHistoryBalance).text = MoneyUtils.format(period.remaining)
        view.findViewById<TextView>(R.id.tvOverviewOpening).text =
            getString(R.string.opening_balance, MoneyUtils.format(period.opening))
        view.findViewById<TextView>(R.id.tvHistoryReceived).text = MoneyUtils.format(period.received)
        view.findViewById<TextView>(R.id.tvHistorySpent).text = MoneyUtils.format(period.spent)
        view.findViewById<TextView>(R.id.tvOverviewEmpty).visibility =
            if (period.expenses.isEmpty()) View.VISIBLE else View.GONE

        rows?.submitList(buildList {
            period.expenses.groupBy { ExpenseCategories.label(it.category) }.forEach { (name, items) ->
                add(TransactionRow.Heading(name, items.sumOf { it.amountCentavos.toBigInteger() }))
                items.forEach { add(TransactionRow.Purchase(it, history = true)) }
            }
        })
    }

    private fun renderAllowanceRecords(view: View) {
        view.findViewById<TextView>(R.id.tvAllowanceCount).text =
            resources.getQuantityString(R.plurals.record_count, allowances.size, allowances.size)
        view.findViewById<TextView>(R.id.tvEmptyAllowance).visibility =
            if (allowances.isEmpty()) View.VISIBLE else View.GONE
        val date = today.toString()
        rows?.submitList(allowances.map { TransactionRow.Income(it, it.date > date) })
    }

    private fun showAllowanceDialog(
        existing: Allowance? = null
    ) {

        val dialogView = LayoutInflater.from(
            requireContext()
        ).inflate(
            R.layout.dialog_allowance,
            null
        )

        val amountInput =
            dialogView.findViewById<TextInputEditText>(
                R.id.etAmount
            )

        val sourceInput =
            dialogView.findViewById<TextInputEditText>(
                R.id.etSource
            )

        val notesInput =
            dialogView.findViewById<TextInputEditText>(
                R.id.etNotes
            )

        val amountLayout =
            dialogView.findViewById<TextInputLayout>(
                R.id.layoutAmount
            )

        val sourceLayout =
            dialogView.findViewById<TextInputLayout>(
                R.id.layoutSource
            )

        val dateButton =
            dialogView.findViewById<TextView>(
                R.id.btnSelectDate
            )

        var allowanceDate =
            editor.restoredDate ?: existing?.date ?: LocalDate.now().toString()

        dateButton.text = allowanceDate

        existing?.let {
            amountInput.setText(
                BigDecimal.valueOf(
                    it.amountCentavos, 2
                ).toPlainString()
            )
            sourceInput.setText(it.source)
            notesInput.setText(it.notes)
        }

        dateButton.setOnClickListener {
            val date = runCatching { LocalDate.parse(allowanceDate) }.getOrDefault(LocalDate.now())

            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    allowanceDate = LocalDate.of(
                        year, month + 1, day
                    ).toString()
                    dateButton.text = allowanceDate
                },
                date.year,
                date.monthValue - 1,
                date.dayOfMonth
            ).show()
        }

        val dialog = AlertDialog.Builder(
            requireContext()
        )
            .setTitle(
                if (existing == null) {
                    "Add Allowance"
                } else {
                    "Edit Allowance"
                }
            )
            .setView(dialogView)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(
                if (existing == null) "Save" else "Update",
                null
            )
            .create()

        dialog.setOnShowListener {
            dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener {
                amountLayout.error = null
                sourceLayout.error = null

                val amount = MoneyUtils.parseCentavos(
                    amountInput.text?.toString().orEmpty()
                )

                val source = sourceInput.text
                    ?.toString()?.trim().orEmpty()

                val notes = notesInput.text
                    ?.toString()?.trim().orEmpty()

                var valid = true

                if (amount == null || amount <= 0L) {
                    amountLayout.error =
                        "Enter a valid positive amount"
                    valid = false
                }

                if (source.isBlank()) {
                    sourceLayout.error = "Source is required"
                    valid = false
                }

                if (!valid) return@setOnClickListener

                val save = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                save.isEnabled = false
                val record = Allowance(
                    id = existing?.id ?: 0,
                    amountCentavos = amount!!,
                    source = source,
                    date = allowanceDate,
                    notes = notes
                )

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        if (existing == null) {
                            allowanceDao.insertAllowance(record)
                        } else {
                            allowanceDao.updateAllowance(record)
                        }
                        dialog.dismiss()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        save.isEnabled = true
                        Toast.makeText(
                            requireContext(),
                            "Unable to save allowance",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        editor.show(dialog, existing?.id ?: 0) { allowanceDate }
    }

    // =====================================================
    // DELETE ALLOWANCE
    // =====================================================

    private fun confirmDelete(allowance: Allowance) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Allowance?")
            .setMessage("Delete this allowance record?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        allowanceDao.deleteAllowance(allowance)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Toast.makeText(
                            requireContext(),
                            "Unable to delete allowance",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .show()
    }

    // =====================================================
    // UI HELPERS - POPPINS FONT
    // =====================================================

    private fun label(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView {
        return TextView(requireContext()).apply {
            text = value
            textSize = size
            setTextColor(color)

            typeface = ResourcesCompat.getFont(
                requireContext(),
                if (bold) {
                    R.font.poppins_semibold
                } else {
                    R.font.poppins_regular
                }
            )

            setPadding(
                dp(3), dp(3), dp(3), dp(3)
            )
        }
    }

    private fun iconView(
        drawableId: Int,
        size: Int
    ): ImageView {
        return ImageView(requireContext()).apply {
            setImageResource(drawableId)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(
                dp(3), dp(3), dp(3), dp(3)
            )
            layoutParams = LinearLayout.LayoutParams(
                dp(size), dp(size)
            )
        }
    }

    private fun rounded(
        color: Int,
        radius: Int,
        stroke: String
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(
                dp(1),
                stroke.toColorInt()
            )
        }
    }

    // =====================================================
    // DATE HELPERS
    // =====================================================

    private fun inRange(
        date: String,
        start: LocalDate,
        end: LocalDate
    ): Boolean {
        return runCatching {
            val parsed = LocalDate.parse(date)
            !parsed.isBefore(start) &&
                    !parsed.isAfter(end)
        }.getOrDefault(false)
    }

    private fun dp(value: Int): Int {
        return (
                value * resources.displayMetrics.density
                ).toInt()
    }
}
