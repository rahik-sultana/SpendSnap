package com.example.expensetracker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.max

/**
 * Interactive circular photo cropper supporting single-finger pan and pinch-to-zoom,
 * styled with a dimmed scrim and lime guide ring matching SpendSnap's UI.
 */
class CircleCropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var source: Bitmap? = null
    private val matrix = Matrix()
    private val matrixValues = FloatArray(9)

    private var circleCx = 0f
    private var circleCy = 0f
    private var circleRadius = 0f
    private var minScale = 1f

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    private val scrimPath = Path().apply { fillType = Path.FillType.EVEN_ODD }
    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B30B120F")
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * resources.displayMetrics.density
        color = Color.parseColor("#A3E635")
    }
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val bmp = source ?: return false
                val currentScale = currentScale()
                val targetScale = (currentScale * detector.scaleFactor).coerceIn(minScale, minScale * 4f)
                val factor = targetScale / currentScale
                matrix.postScale(factor, factor, detector.focusX, detector.focusY)
                clampMatrix(bmp)
                invalidate()
                return true
            }
        }
    )

    fun setImageBitmap(bitmap: Bitmap) {
        source = bitmap
        resetTransform()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        circleCx = w / 2f
        circleCy = h / 2f
        circleRadius = (minOf(w, h) * 0.40f).coerceAtLeast(1f)
        resetTransform()
    }

    private fun resetTransform() {
        val bmp = source ?: return
        if (width == 0 || height == 0 || circleRadius <= 0f) return
        val diameter = circleRadius * 2f
        minScale = max(diameter / bmp.width.toFloat(), diameter / bmp.height.toFloat())
        matrix.reset()
        matrix.postScale(minScale, minScale)
        val dx = circleCx - (bmp.width * minScale) / 2f
        val dy = circleCy - (bmp.height * minScale) / 2f
        matrix.postTranslate(dx, dy)
    }

    private fun currentScale(): Float {
        matrix.getValues(matrixValues)
        return matrixValues[Matrix.MSCALE_X]
    }

    private fun clampMatrix(bmp: Bitmap) {
        matrix.getValues(matrixValues)
        val scale = matrixValues[Matrix.MSCALE_X]
        val scaledW = bmp.width * scale
        val scaledH = bmp.height * scale
        val leftBound = circleCx - circleRadius
        val rightBound = circleCx + circleRadius
        val topBound = circleCy - circleRadius
        val bottomBound = circleCy + circleRadius

        var tx = matrixValues[Matrix.MTRANS_X]
        var ty = matrixValues[Matrix.MTRANS_Y]

        if (tx > leftBound) tx = leftBound
        if (tx + scaledW < rightBound) tx = rightBound - scaledW
        if (ty > topBound) ty = topBound
        if (ty + scaledH < bottomBound) ty = bottomBound - scaledH

        matrixValues[Matrix.MTRANS_X] = tx
        matrixValues[Matrix.MTRANS_Y] = ty
        matrix.setValues(matrixValues)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val bmp = source ?: return false
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && isDragging) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    matrix.postTranslate(dx, dy)
                    clampMatrix(bmp)
                    lastTouchX = event.x
                    lastTouchY = event.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bmp = source ?: return
        canvas.drawBitmap(bmp, matrix, bmpPaint)

        scrimPath.reset()
        scrimPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
        scrimPath.addCircle(circleCx, circleCy, circleRadius, Path.Direction.CW)
        canvas.drawPath(scrimPath, scrimPaint)
        canvas.drawCircle(circleCx, circleCy, circleRadius, ringPaint)
    }

    fun cropSquare(outputSize: Int = 512): Bitmap? {
        val bmp = source ?: return null
        if (circleRadius <= 0f) return bmp
        val out = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val diameter = circleRadius * 2f
        val exportMatrix = Matrix(matrix).apply {
            postTranslate(-(circleCx - circleRadius), -(circleCy - circleRadius))
            val ratio = outputSize / diameter
            postScale(ratio, ratio)
        }
        canvas.drawBitmap(bmp, exportMatrix, bmpPaint)
        return out
    }
}
