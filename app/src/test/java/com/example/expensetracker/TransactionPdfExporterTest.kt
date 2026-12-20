package com.example.expensetracker

import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionPdfExporterTest {

    @Test
    fun computeSummary_calculatesIncomeExpenseAndNetBalance() {
        val list = listOf(
            Transaction(1L, "Salary", Category.OTHER, 30000L, isIncome = true, timeMillis = 1000L),
            Transaction(2L, "Lunch", Category.FOOD, 450L, isIncome = false, timeMillis = 2000L),
            Transaction(3L, "Bus", Category.TRANSPORT, 150L, isIncome = false, timeMillis = 3000L)
        )

        val summary = TransactionPdfExporter.computeSummary(list)

        assertEquals(3, summary.count)
        assertEquals(30000L, summary.totalIncome)
        assertEquals(600L, summary.totalExpense)
        assertEquals(29400L, summary.netBalance)
    }

    @Test
    fun computeSummary_handlesEmptyList() {
        val summary = TransactionPdfExporter.computeSummary(emptyList())

        assertEquals(0, summary.count)
        assertEquals(0L, summary.totalIncome)
        assertEquals(0L, summary.totalExpense)
        assertEquals(0L, summary.netBalance)
    }

    @Test
    fun truncateText_truncatesLongTitlesAndNormalizesNewlines() {
        val longTitle = "bKash Cash Out\nfrom Agent 01711000000 with fee"
        val shortTitle = "Coffee"

        val truncated = TransactionPdfExporter.truncateText(longTitle, 20)
        assertEquals(20, truncated.length)
        assertEquals("…", truncated.last().toString())
        assertEquals("Coffee", TransactionPdfExporter.truncateText(shortTitle, 20))
    }
}
