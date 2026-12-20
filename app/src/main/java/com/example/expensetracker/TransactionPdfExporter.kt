package com.example.expensetracker

import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a clean multi-page A4 PDF transaction statement using Android's native PdfDocument.
 */
object TransactionPdfExporter {

    data class ExportSummary(
        val count: Int,
        val totalIncome: Long,
        val totalExpense: Long,
        val netBalance: Long
    )

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val BOTTOM_LIMIT = 795f
    private const val ROW_HEIGHT = 24f

    fun computeSummary(transactions: List<Transaction>): ExportSummary {
        var income = 0L
        var expense = 0L
        for (tx in transactions) {
            if (tx.isIncome) income += tx.amount else expense += tx.amount
        }
        return ExportSummary(
            count = transactions.size,
            totalIncome = income,
            totalExpense = expense,
            netBalance = income - expense
        )
    }

    fun truncateText(text: String, maxChars: Int): String {
        val clean = text.trim().replace('\n', ' ')
        return if (clean.length <= maxChars) clean else clean.take(maxChars - 1).trimEnd() + "…"
    }

    fun exportToFile(
        transactions: List<Transaction>,
        userName: String,
        outFile: File
    ) {
        val summary = computeSummary(transactions)
        val sorted = transactions.sortedByDescending { it.timeMillis }
        val dateFmt = SimpleDateFormat("dd MMM yy, hh:mm a", Locale.US)
        val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10.5f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        val document = PdfDocument()
        try {
            var pageNum = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            var canvas = page.canvas

            // Page 1 header
            fillPaint.color = Color.parseColor("#A3E635")
            canvas.drawRoundRect(RectF(MARGIN_X, 34f, MARGIN_X + 6f, 64f), 3f, 3f, fillPaint)
            canvas.drawText("SpendSnap Statement", MARGIN_X + 14f, 52f, titlePaint)
            val displayOwner = userName.ifBlank { "Guest" }
            canvas.drawText(
                "$displayOwner  ·  Generated $generatedAt  ·  ${summary.count} entries",
                MARGIN_X + 14f,
                67f,
                subtitlePaint
            )

            // Summary strip
            fillPaint.color = Color.parseColor("#F1F5F9")
            canvas.drawRoundRect(RectF(MARGIN_X, 82f, PAGE_WIDTH - MARGIN_X, 134f), 10f, 10f, fillPaint)

            val colWidth = (PAGE_WIDTH - MARGIN_X * 2) / 3f
            canvas.drawText("TOTAL INCOME", MARGIN_X + 14f, 100f, labelPaint)
            valuePaint.color = Color.parseColor("#16A34A")
            canvas.drawText("+${Format.taka(summary.totalIncome)}", MARGIN_X + 14f, 120f, valuePaint)

            canvas.drawText("TOTAL EXPENSE", MARGIN_X + colWidth + 14f, 100f, labelPaint)
            valuePaint.color = Color.parseColor("#E11D48")
            canvas.drawText("-${Format.taka(summary.totalExpense)}", MARGIN_X + colWidth + 14f, 120f, valuePaint)

            canvas.drawText("NET BALANCE", MARGIN_X + colWidth * 2 + 14f, 100f, labelPaint)
            valuePaint.color = Color.parseColor("#0F172A")
            canvas.drawText(Format.taka(summary.netBalance), MARGIN_X + colWidth * 2 + 14f, 120f, valuePaint)

            var y = 154f

            fun drawTableHeader(targetY: Float): Float {
                fillPaint.color = Color.parseColor("#0F172A")
                canvas.drawRoundRect(RectF(MARGIN_X, targetY, PAGE_WIDTH - MARGIN_X, targetY + 24f), 6f, 6f, fillPaint)
                val headerPaint = Paint(labelPaint).apply { color = Color.WHITE }
                val textY = targetY + 15.5f
                canvas.drawText("DATE", MARGIN_X + 10f, textY, headerPaint)
                canvas.drawText("DESCRIPTION", MARGIN_X + 125f, textY, headerPaint)
                canvas.drawText("CATEGORY", MARGIN_X + 345f, textY, headerPaint)
                val amtHdr = Paint(headerPaint).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText("AMOUNT", PAGE_WIDTH - MARGIN_X - 10f, textY, amtHdr)
                return targetY + 28f
            }

            fun drawFooter(pNum: Int) {
                canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 32f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 32f, linePaint)
                canvas.drawText("SpendSnap · Personal Expense Tracker", MARGIN_X, PAGE_HEIGHT - 18f, subtitlePaint)
                val pgPaint = Paint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText("Page $pNum", PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 18f, pgPaint)
            }

            y = drawTableHeader(y)

            sorted.forEachIndexed { index, tx ->
                if (y + ROW_HEIGHT > BOTTOM_LIMIT) {
                    drawFooter(pageNum)
                    document.finishPage(page)
                    pageNum++
                    page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    canvas.drawText("SpendSnap Statement (cont.)", MARGIN_X, 44f, labelPaint)
                    y = drawTableHeader(56f)
                }

                if (index % 2 == 1) {
                    fillPaint.color = Color.parseColor("#F8FAFC")
                    canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + ROW_HEIGHT, fillPaint)
                }

                val textY = y + 15.5f
                canvas.drawText(dateFmt.format(Date(tx.timeMillis)), MARGIN_X + 10f, textY, rowPaint)
                canvas.drawText(truncateText(tx.title, 34), MARGIN_X + 125f, textY, rowPaint)
                canvas.drawText(tx.category.label, MARGIN_X + 345f, textY, rowPaint)

                amountPaint.color = Color.parseColor(if (tx.isIncome) "#16A34A" else "#E11D48")
                val sign = if (tx.isIncome) "+" else "-"
                canvas.drawText("$sign${Format.taka(tx.amount)}", PAGE_WIDTH - MARGIN_X - 10f, textY, amountPaint)

                y += ROW_HEIGHT
                canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
            }

            drawFooter(pageNum)
            document.finishPage(page)

            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
    }
}
