package com.clarxxinn.gastoskwela.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.clarxxinn.gastoskwela.R
import java.math.BigInteger

class ReportsChartView(context: Context, attrs: AttributeSet) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private var bars = emptyList<Pair<String, BigInteger>>()
    private var peak = 1.0

    fun setBars(data: List<Pair<String, BigInteger>>) {
        bars = data
        peak = (data.maxOfOrNull { it.second } ?: BigInteger.ONE).toDouble().coerceAtLeast(1.0)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (bars.isEmpty()) return
        val step = width.toFloat() / bars.size
        val radius = dp(5).toFloat()
        val floor = height - dp(20).toFloat()
        bars.forEachIndexed { index, (label, value) ->
            val active = index == bars.lastIndex
            val center = step * (index + .5f)
            val top = floor * (1 - (value.toDouble() / peak).toFloat())
            paint.color = context.getColor(if (active) R.color.purple_primary else R.color.bars)
            canvas.drawRoundRect(center - step * .30f, top, center + step * .30f, floor, radius, radius, paint)
            paint.color = context.getColor(if (active) R.color.link else R.color.text_secondary)
            paint.typeface = resources.getFont(if (active) R.font.nunito_800 else R.font.nunito_500)
            paint.textSize = dp(11).toFloat()
            paint.textSize *= minOf(1f, (step - dp(2)) / paint.measureText(label))
            canvas.drawText(label, center, height - dp(3).toFloat(), paint)
        }
    }
}
