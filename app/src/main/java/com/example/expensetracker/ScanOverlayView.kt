package com.example.expensetracker

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * Draws SpendSnap's Obsidian scrim, Lime 4-corner viewfinder brackets, and smooth scan line.
 */
class ScanOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val frameRect = RectF()
    private val scrimPath = Path().apply { fillType = Path.FillType.EVEN_ODD }
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8C0B120F")
    }
    private val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 3.5f * resources.displayMetrics.density
        color = Color.parseColor("#A3E635")
    }
    private val scanLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 2f * resources.displayMetrics.density
    }

    private var scanProgress = 0f
    private val scanAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1900L
        repeatMode = ValueAnimator.REVERSE
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            scanProgress = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        scanAnimator.start()
    }

    override fun onDetachedFromWindow() {
        scanAnimator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val boxSize = minOf(w * 0.74f, h * 0.44f)
        val left = (w - boxSize) / 2f
        val top = (h - boxSize) / 2f - h * 0.04f
        frameRect.set(left, top, left + boxSize, top + boxSize)

        scanLinePaint.shader = LinearGradient(
            frameRect.left, 0f, frameRect.right, 0f,
            intArrayOf(0x00A3E635, 0xCCA3E635.toInt(), 0x00A3E635),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (frameRect.isEmpty) return

        val cornerR = 24f * resources.displayMetrics.density
        scrimPath.reset()
        scrimPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
        scrimPath.addRoundRect(frameRect, cornerR, cornerR, Path.Direction.CW)
        canvas.drawPath(scrimPath, scrimPaint)

        val len = 28f * resources.displayMetrics.density
        val l = frameRect.left
        val t = frameRect.top
        val r = frameRect.right
        val b = frameRect.bottom

        // Top-left
        canvas.drawLine(l, t + len, l, t + cornerR * 0.4f, cornerPaint)
        canvas.drawLine(l + cornerR * 0.4f, t, l + len, t, cornerPaint)
        // Top-right
        canvas.drawLine(r - len, t, r - cornerR * 0.4f, t, cornerPaint)
        canvas.drawLine(r, t + cornerR * 0.4f, r, t + len, cornerPaint)
        // Bottom-left
        canvas.drawLine(l, b - len, l, b - cornerR * 0.4f, cornerPaint)
        canvas.drawLine(l + cornerR * 0.4f, b, l + len, b, cornerPaint)
        // Bottom-right
        canvas.drawLine(r - len, b, r - cornerR * 0.4f, b, cornerPaint)
        canvas.drawLine(r, b - cornerR * 0.4f, r, b - len, cornerPaint)

        val scanY = frameRect.top + 16f + (frameRect.height() - 32f) * scanProgress
        canvas.drawLine(frameRect.left + 14f, scanY, frameRect.right - 14f, scanY, scanLinePaint)
    }
}
