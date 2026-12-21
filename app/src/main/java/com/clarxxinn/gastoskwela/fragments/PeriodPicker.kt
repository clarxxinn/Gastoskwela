package com.clarxxinn.gastoskwela.fragments

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.clarxxinn.gastoskwela.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The same inclusive ranges drive history, spending totals, comparisons and bars. */
internal class PeriodPicker {
    private val options = mapOf(R.id.btnReportPeriod to 1, R.id.week to 7, R.id.btnReportMonth to 30, R.id.year to 365)
    var days = 7
        private set
    var today: LocalDate = LocalDate.now()
    private var anchor: LocalDate? = null
    val end: LocalDate get() {
        val date = minOf(anchor ?: today, today)
        return if (days == 365) date.withMonth(12).withDayOfMonth(31) else date
    }
    val start: LocalDate get() = if (days == 365) end.withDayOfYear(1) else end.minusDays(days - 1L)
    val previousStart: LocalDate get() = if (days == 365) start.minusYears(1) else start.minusDays(days.toLong())

    fun save(state: Bundle) {
        state.putInt("days", days)
        state.putString("anchor", anchor?.toString())
    }

    fun bind(view: View, state: Bundle?, render: () -> Unit) {
        days = state?.getInt("days")?.takeIf { it in options.values } ?: 7
        anchor = state?.getString("anchor")?.let(LocalDate::parse)
        options.forEach { (id, value) ->
            view.findViewById<View>(id).setOnClickListener {
                days = value
                anchor = null
                render()
            }
        }
        view.findViewById<View>(R.id.periodPrev).setOnClickListener {
            anchor = start.minusDays(1)
            render()
        }
        view.findViewById<View>(R.id.periodNext).setOnClickListener {
            val next = if (days == 365) end.plusYears(1) else end.plusDays(days.toLong())
            anchor = next.takeIf { it < today }
            render()
        }
        view.findViewById<View>(R.id.btnOverviewDate).setOnClickListener {
            val date = minOf(end, today)
            DatePickerDialog(view.context, { _, y, m, d ->
                anchor = LocalDate.of(y, m + 1, d).takeIf { it < today }
                render()
            }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                datePicker.maxDate = System.currentTimeMillis()
            }.show()
        }
    }

    fun update(view: View) {
        options.forEach { (id, value) -> view.findViewById<View>(id).isSelected = days == value }
        val format = DateTimeFormatter.ofPattern(
            if (start.year == today.year) "MMM d" else "MMM d, yyyy", Locale.ENGLISH
        )
        view.findViewById<TextView>(R.id.btnOverviewDate).text = when (days) {
            365 -> start.year.toString()
            1 -> end.format(format)
            else -> start.format(format) + " – " + end.format(format)
        }
        view.findViewById<View>(R.id.periodNext).apply {
            isEnabled = end < today
            alpha = if (isEnabled) 1f else .27f
        }
    }
}
