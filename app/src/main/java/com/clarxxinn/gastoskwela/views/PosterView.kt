package com.clarxxinn.gastoskwela.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.withSave
import com.clarxxinn.gastoskwela.R
import kotlin.math.min

class PosterView(context: Context, attrs: AttributeSet) : View(context, attrs) {
    private val bounds = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paper = intArrayOf(R.color.sun, R.color.poster_lavender, R.color.poster_mint)
    private val faces = intArrayOf(R.drawable.ic_buddy, R.drawable.ic_buddy_smile, R.drawable.ic_buddy_wink)
    private val stickers = intArrayOf(R.drawable.ic_nav_expenses, R.drawable.ic_nav_allowance, R.drawable.ic_chart_column)
    private var face = AppCompatResources.getDrawable(context, faces[0])!!
    private var sticker = AppCompatResources.getDrawable(context, stickers[0])!!
    var page = 0
        set(value) {
            field = value
            face = AppCompatResources.getDrawable(context, faces[value])!!
            sticker = AppCompatResources.getDrawable(context, stickers[value])!!.mutate()
            sticker.setTint(context.getColor(R.color.hero_ink))
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val ink = context.getColor(R.color.hero_ink)
        val pad = dp(1).toFloat()
        fun box(rect: RectF, radius: Int, fill: Int) {
            paint.style = Paint.Style.FILL
            paint.color = fill
            val r = dp(radius).toFloat()
            canvas.drawRoundRect(rect, r, r, paint)
            paint.style = Paint.Style.STROKE
            paint.color = ink
            paint.strokeWidth = dp(2).toFloat()
            canvas.drawRoundRect(rect, r, r, paint)
        }
        bounds.set(pad, pad, w - pad, h - pad)
        box(bounds, 33, context.getColor(paper[page]))
        paint.style = Paint.Style.FILL
        paint.color = 0x172d1943
        for (x in dp(20) until width - dp(10) step dp(20)) {
            for (y in dp(20) until height - dp(10) step dp(20)) canvas.drawCircle(x.toFloat(), y.toFloat(), 1.4f * pad, paint)
        }
        canvas.withSave {
            if (page == 1) canvas.scale(-1f, 1f, w / 2, h / 2)
            val size = min(w * .92f, h * .76f).toInt()
            val x = (w.toInt() - size) / 2
            val y = h.toInt() - dp(2)
            face.setBounds(x, y - size, x + size, y)
            face.draw(canvas)
        }
        canvas.withSave {
            val side = min(dp(85).toFloat(), h * .24f)
            canvas.translate(if (page == 1) w * .88f - side else w * .12f, min(w * .14f, h * .08f))
            canvas.rotate(if (page == 1) 10f else -12f, side / 2, side / 2)
            bounds.set(0f, 0f, side, side)
            box(bounds, 24, Color.WHITE)
            val inset = (side * .22f).toInt()
            sticker.setBounds(inset, inset, side.toInt() - inset, side.toInt() - inset)
            sticker.draw(canvas)
        }
    }
}
