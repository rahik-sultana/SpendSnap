package com.example.expensetracker

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.sin

/**
 * Custom SpendSnap voice visualizer: dual expanding Lime sonar rings +
 * 7-bar rounded equalizer that flows smoothly when idle and reacts to mic RMS.
 */
class VoiceWaveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var phase = 0f
    private var targetRms = 0.15f
    private var smoothedRms = 0.15f

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * resources.displayMetrics.density
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#12200A")
    }
    private val barRect = RectF()
    private val barWeights = floatArrayOf(0.45f, 0.72f, 0.92f, 1.0f, 0.92f, 0.72f, 0.45f)

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1600L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            smoothedRms += (targetRms - smoothedRms) * 0.16f
            // Gently decay back to idle breathing when speech pauses
            targetRms += (0.16f - targetRms) * 0.04f
            invalidate()
        }
    }

    fun setRmsLevel(level: Float) {
        targetRms = level.coerceIn(0.12f, 1f)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.31f
        corePaint.shader = LinearGradient(
            cx - r, cy - r, cx + r, cy + r,
            Color.parseColor("#A3E635"),
            Color.parseColor("#84CC16"),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val cx = w / 2f
        val cy = h / 2f
        val minDim = minOf(w, h)
        val coreR = minDim * 0.31f
        val maxRingR = minDim * 0.48f

        // 2 staggered Lime sonar ripple rings
        for (ringIdx in 0..1) {
            val p = (phase + ringIdx * 0.5f) % 1f
            val eased = 1f - (1f - p) * (1f - p)
            val radius = coreR + (maxRingR - coreR) * eased
            val alpha = ((1f - p) * (0.38f + smoothedRms * 0.28f) * 255).toInt().coerceIn(0, 255)
            ringPaint.color = Color.argb(alpha, 0xA3, 0xE6, 0x35)
            canvas.drawCircle(cx, cy, radius, ringPaint)
        }

        // Core Lime circle
        canvas.drawCircle(cx, cy, coreR, corePaint)

        // 7 rounded equalizer bars
        val d = resources.displayMetrics.density
        val barW = 3.2f * d
        val gap = 3.0f * d
        val totalW = 7 * barW + 6 * gap
        val startX = cx - totalW / 2f
        val maxBarH = coreR * 1.05f
        val minBarH = 6f * d

        for (i in 0 until 7) {
            val wave = 0.5f + 0.5f * sin(phase * 2f * PI.toFloat() * 2f + i * 0.85f)
            val energy = (0.28f + smoothedRms * 0.72f) * barWeights[i]
            val hFrac = (energy * (0.55f + 0.45f * wave)).coerceIn(0.18f, 1f)
            val bh = (minBarH + (maxBarH - minBarH) * hFrac)
            val left = startX + i * (barW + gap)
            barRect.set(left, cy - bh / 2f, left + barW, cy + bh / 2f)
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint)
        }
    }
}
