package com.cs407.fridgelens.data.scan

import com.cs407.fridgelens.data.model.DateCandidate
import com.cs407.fridgelens.data.model.DateKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ItemNameGuessTest {

    private fun text(vararg lines: String) = RecognizedText(lines.map { RecognizedLine(it) })

    private fun date(raw: String) = DateCandidate(LocalDate.of(2026, 11, 20), DateKind.BEST_BY, raw)

    @Test
    fun usesTheFirstLineWithLetters() {
        val name = ItemNameGuess.from(text("Greek Yogurt", "Plain"), emptyList())

        assertEquals("Greek Yogurt", name)
    }

    @Test
    fun skipsPrintedDates() {
        val name = ItemNameGuess.from(
            text("BEST BY 11/20/26", "Whole Milk"),
            listOf(date("BEST BY 11/20/26"))
        )

        assertEquals("Whole Milk", name)
    }

    @Test
    fun skipsLinesWithoutLetters() {
        val name = ItemNameGuess.from(text("0 12345 67890 5", "Hummus"), emptyList())

        assertEquals("Hummus", name)
    }

    @Test
    fun isEmptyWhenNothingLooksLikeAName() {
        assertEquals("", ItemNameGuess.from(text("12345"), emptyList()))
        assertEquals("", ItemNameGuess.from(RecognizedText.EMPTY, emptyList()))
    }
}
