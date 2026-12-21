package com.clarxxinn.gastoskwela.utils

import com.clarxxinn.gastoskwela.R

/** Use the same stored keys, legacy aliases and labels for editing, filtering and reports. */
object ExpenseCategories {
    private class Category(val key: String, val label: String, val icon: Int, vararg val aliases: String)
    private val active = listOf(
        Category("Food", "Pagkain", R.drawable.ic_expense_food),
        Category("Transportation", "Pamasahe", R.drawable.ic_expense_transport),
        Category("School Supplies", "School Supplies", R.drawable.ic_expense_supplies, "School"),
        Category("Load/Internet", "Load/Data", R.drawable.ic_expense_load, "Load"),
        Category("Groceries", "Groceries", R.drawable.ic_expense_groceries),
        Category("Projects", "Projects", R.drawable.ic_expense_projects),
        Category("Subscriptions", "Subscriptions", R.drawable.ic_expense_subscriptions, "Subs"),
        Category("Others", "Others", R.drawable.ic_expense_misc, "Miscellaneous", "")
    )

    fun shortLabel(value: String) = when (key(value)) {
        "School Supplies" -> "School"
        "Load/Internet" -> "Load"
        "Subscriptions" -> "Subs"
        else -> label(value)
    }

    val choices = active.map { it.label }
    private val lookup = buildMap {
        active.forEach { category ->
            (listOf(category.key, category.label) + category.aliases).forEach {
                put(it.lowercase(), category)
            }
        }
    }

    private fun find(value: String) = lookup[value.trim().lowercase()]
    fun key(value: String) = find(value)?.key ?: value.trim()
    fun label(value: String) = find(value)?.label ?: value.trim()
    fun icon(value: String) = find(value)?.icon ?: R.drawable.ic_expense_misc
    fun matches(value: String, query: String): Boolean {
        val category = find(value) ?: return value.contains(query, ignoreCase = true)
        return category.key.contains(query, true) || category.label.contains(query, true) ||
            category.aliases.any { it.contains(query, true) }
    }
}
