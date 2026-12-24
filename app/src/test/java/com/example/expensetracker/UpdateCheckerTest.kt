package com.example.expensetracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun isNewerVersion_comparesSemanticVersionsCorrectly() {
        assertTrue(UpdateChecker.isNewerVersion("v1.1", "1.0"))
        assertTrue(UpdateChecker.isNewerVersion("v1.0.1", "1.0"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.0", "v1.9.9"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0", "1.0"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0.0", "1.0"))
        assertFalse(UpdateChecker.isNewerVersion("v0.9", "1.0"))
        assertFalse(UpdateChecker.isNewerVersion("invalid", "1.0"))
    }

    @Test
    fun formatReleaseNotes_cleansMarkdownBulletsAndCapsAtFour() {
        val raw = """
            # Release v1.2
            - Auto-detect bKash & Nagad SMS
            * Export PDF statements
            • Banglish AI icons
            - Smooth animations
            - Extra 5th line
        """.trimIndent()

        val notes = UpdateChecker.formatReleaseNotes(raw)
        assertEquals(4, notes.size)
        assertEquals("Auto-detect bKash & Nagad SMS", notes[0])
        assertEquals("Export PDF statements", notes[1])
        assertEquals("Banglish AI icons", notes[2])
        assertEquals("Smooth animations", notes[3])
    }

    @Test
    fun formatReleaseNotes_fallsBackWhenEmpty() {
        val notes = UpdateChecker.formatReleaseNotes("   ")
        assertEquals(listOf("Bug fixes and performance improvements"), notes)
    }
}
