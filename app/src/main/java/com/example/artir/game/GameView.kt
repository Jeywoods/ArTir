package com.example.artir.game

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View

class GameView(context: Context, private val game: Game) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER; setShadowLayer(8f, 0f, 0f, Color.BLACK)
    }
    private val dp = resources.displayMetrics.density

    private fun Canvas.text(s: String, y: Float, size: Float = 22f) {
        paint.color = Color.WHITE; paint.style = Paint.Style.FILL; paint.textSize = size * dp
        drawText(s, width / 2f, y, paint)
    }

    private fun Canvas.crosshair() {
        val mid = height / 2f
        paint.color = Color.GREEN; paint.style = Paint.Style.STROKE; paint.strokeWidth = 3 * dp
        drawCircle(width / 2f, mid, 14 * dp, paint)
        drawCircle(width / 2f, mid, 2 * dp, paint)
    }

    private fun Canvas.arrow(angle: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val s = 26 * dp
        save()
        rotate(Math.toDegrees(angle.toDouble()).toFloat(), cx, cy)
        val path = Path().apply {
            moveTo(cx, cy - s)
            lineTo(cx + s * 0.75f, cy - s * 0.05f)
            lineTo(cx + s * 0.28f, cy - s * 0.05f)
            lineTo(cx + s * 0.28f, cy + s * 0.8f)
            lineTo(cx - s * 0.28f, cy + s * 0.8f)
            lineTo(cx - s * 0.28f, cy - s * 0.05f)
            lineTo(cx - s * 0.75f, cy - s * 0.05f)
            close()
        }
        paint.color = Color.GREEN; paint.style = Paint.Style.FILL
        drawPath(path, paint)
        paint.color = Color.BLACK; paint.style = Paint.Style.STROKE; paint.strokeWidth = 2 * dp
        drawPath(path, paint)
        restore()
    }

    override fun onDraw(c: Canvas) {
        when (game.state) {
            State.SEARCH -> c.text("Наведите камеру на картинку", height / 2f)
            State.PLAY -> {
                val arrow = game.arrowAngle
                if (arrow == null) c.crosshair() else c.arrow(arrow)
                val elapsed = (game.durationSec - game.timeLeft).toInt()
                c.text("Попаданий: ${game.hits}   Время: $elapsed / ${game.durationSec} с", 60 * dp, 20f)
            }
            State.RESULT -> Unit
        }
        if (game.hint.isNotEmpty()) c.text(game.hint, height - 80 * dp)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (game.state != State.PLAY) return false
        if (e.actionMasked != MotionEvent.ACTION_DOWN) return true
        if (game.arrowAngle == null) game.shoot(width / 2f, height / 2f)
        invalidate()
        return true
    }
}
