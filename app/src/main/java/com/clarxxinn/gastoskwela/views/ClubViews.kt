package com.clarxxinn.gastoskwela.views

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.clarxxinn.gastoskwela.R
import com.clarxxinn.gastoskwela.utils.ExpenseCategories
import kotlin.math.roundToInt

internal fun View.dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()
internal fun View.dp(value: Int) = dp(value.toFloat())

internal fun Context.categoryColor(name: String) = getColor(when (ExpenseCategories.key(name)) {
    "Food" -> R.color.orange
    "Transportation" -> R.color.purple_light
    "School Supplies" -> R.color.teal
    "Load/Internet" -> R.color.pink
    "Groceries" -> R.color.gold
    "Projects" -> R.color.blue
    "Subscriptions" -> R.color.lilac
    "Others" -> R.color.rust
    else -> R.color.slate
})

internal fun ImageView.badge(name: String, quick: Boolean = false, selected: Boolean = false) {
    badgeTone(context.categoryColor(name), quick, selected)
}

internal fun ImageView.badgeTone(tone: Int, quick: Boolean = false, selected: Boolean = false) {
    val outline = context.getColor(R.color.outline)
    val ink = if (resources.getBoolean(R.bool.light_bars)) Color.rgb(33, 22, 42) else Color.WHITE
    imageTintList = ColorStateList.valueOf(ColorUtils.blendARGB(tone, ink, if (ink == Color.WHITE) .28f else .20f))
    fun shape(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(if (quick) 17 else 30).toFloat()
    }
    val surface = shape(ColorUtils.blendARGB(context.getColor(R.color.tile), tone, .15f)).apply {
        setStroke(dp(1.2f), outline)
    }
    background = when {
        quick -> LayerDrawable(arrayOf(shape(outline), surface)).apply {
            setLayerInset(0, 0, dp(2), 0, 0)
            setLayerInset(1, 0, 0, 0, dp(2))
        }
        selected -> LayerDrawable(arrayOf(shape(Color.TRANSPARENT).apply {
            setStroke(dp(2), context.getColor(R.color.link))
        }, surface)).apply { setLayerInset(1, dp(4), dp(4), dp(4), dp(4)) }
        else -> surface
    }
}

/** The two-row expense picker and Home shortcuts use identical category keys and artwork. */
class CategoryGrid(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {
    var category = ExpenseCategories.choices.first()
        set(value) {
            field = ExpenseCategories.label(value)
            refresh()
        }
    private val quick = id == R.id.quickAdd
    private val choices = ExpenseCategories.choices.take(if (quick) 4 else 8)
    private val cells = mutableListOf<LinearLayout>()
    var onPick: (String) -> Unit = {}

    init {
        orientation = VERTICAL
        val columns = if (resources.configuration.fontScale > 1.25f) 2 else 4
        for ((index, name) in choices.withIndex()) {
            if (index % columns == 0) addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                clipChildren = false
                if (index != 0) setPadding(0, dp(7), 0, 0)
            }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            val cell = LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER
                minimumHeight = dp(67)
                isFocusable = true
                contentDescription = name
                addView(ImageView(context).apply {
                    setImageResource(ExpenseCategories.icon(name))
                    if (quick) rotation = if (index % 2 == 0) -6f else 5f
                    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                })
                addView(TextView(context).apply {
                    setTextAppearance(R.style.ClubLabel)
                    text = ExpenseCategories.shortLabel(name)
                    gravity = Gravity.CENTER
                    textSize = if (quick) 12f else 11f
                    setPadding(0, dp(if (quick) 6 else 1), 0, 0)
                    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                })
                setOnClickListener {
                    if (!quick) category = name
                    onPick(name)
                }
            }
            cells.add(cell)
            (getChildAt(childCount - 1) as LinearLayout).addView(cell, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        }
        refresh()
    }

    private fun refresh() {
        cells.forEachIndexed { index, cell ->
            val active = !quick && category == choices[index]
            cell.isSelected = active
            val icon = cell.getChildAt(0) as ImageView
            val size = dp(if (quick) 49 else if (active) 48 else 40)
            icon.layoutParams = LayoutParams(size, if (quick) size + dp(2) else size).apply {
                if (!quick && !active) setMargins(0, dp(4), 0, dp(4))
            }
            icon.badge(choices[index], quick, active)
            val pad = dp(if (quick) 13 else if (active) 14 else 10)
            icon.setPadding(pad, pad, pad, if (quick) pad + dp(2) else pad)
            (cell.getChildAt(1) as TextView).setTextColor(context.getColor(when {
                active -> R.color.link
                quick -> R.color.text_primary
                else -> R.color.text_secondary
            }))
        }
    }
}
