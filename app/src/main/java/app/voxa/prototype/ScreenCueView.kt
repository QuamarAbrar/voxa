package app.voxa.prototype

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

/** Non-touchable marker: a sample position in guide previews, or the real element a task step is about to tap. */
class ScreenCueView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = width * 0.23f
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(45, 90, 189, 255)
        canvas.drawCircle(cx, cy, r * 1.6f, paint)
        paint.color = Color.argb(80, 32, 134, 232)
        canvas.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = resources.displayMetrics.density * 3f
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(cx, cy, r * 0.18f, paint)
    }
}
