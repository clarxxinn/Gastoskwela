package com.clarxxinn.gastoskwela.views

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import android.widget.Space
import androidx.core.view.children

/** Stack weighted cards and filters when a column is too narrow for its text. */
class AdaptiveRow(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {

    private val horizontalParams = mutableListOf<LayoutParams>()

    private val stackedParams = mutableListOf<LayoutParams>()

    override fun onFinishInflate() {
        super.onFinishInflate()
        children.forEachIndexed { index, child ->
            val original = child.layoutParams as LayoutParams
            horizontalParams.add(original)
            stackedParams.add(LayoutParams(LayoutParams.MATCH_PARENT, original.height).apply {
                if (index > 0) topMargin = (10 * resources.displayMetrics.density).toInt()
            })
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        val stack = width < 320 * resources.displayMetrics.density * resources.configuration.fontScale
        if (stack != (orientation == VERTICAL)) {
            orientation = if (stack) VERTICAL else HORIZONTAL
            children.forEachIndexed { index, child ->
                val original = horizontalParams[index]
                if (child is Space) {
                    child.visibility = if (stack) View.GONE else View.INVISIBLE
                } else {
                    child.layoutParams = if (stack) stackedParams[index] else original
                }
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
