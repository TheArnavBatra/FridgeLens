package com.cs407.fridgelens.data.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecognizedTextTest {

    @Test
    fun ordered_sortsTopToBottomThenLeftToRight() {
        val lines = listOf(
            RecognizedLine("11/02/2026", top = 400, left = 300),
            RecognizedLine("GREEK YOGURT", top = 100, left = 50),
            RecognizedLine("BEST BY", top = 405, left = 40),
            RecognizedLine("Plain", top = 200, left = 60)
        )

        val text = RecognizedText.ordered(lines)

        assertEquals(listOf("GREEK YOGURT", "Plain", "BEST BY", "11/02/2026"), text.lines.map { it.text })
        assertEquals("GREEK YOGURT\nPlain\nBEST BY\n11/02/2026", text.fullText)
    }

    @Test
    fun ordered_dropsBlankLines_andReportsEmpty() {
        val text = RecognizedText.ordered(listOf(RecognizedLine("  "), RecognizedLine("")))

        assertTrue(text.isEmpty)
        assertEquals("", text.fullText)
    }
}
