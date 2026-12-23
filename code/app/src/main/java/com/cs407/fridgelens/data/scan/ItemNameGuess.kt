package com.cs407.fridgelens.data.scan

import com.cs407.fridgelens.data.model.DateCandidate

/** Picks a starting item name from a scanned label. The user can always change it. */
object ItemNameGuess {

    /**
     * The first line, top to bottom, that has letters and is not one of the printed dates.
     * Empty when nothing looks like a name.
     */
    fun from(recognized: RecognizedText, dates: List<DateCandidate>): String {
        val dateTexts = dates.map { it.rawText.trim() }
        return recognized.lines
            .map { it.text.trim() }
            .firstOrNull { line -> line.any(Char::isLetter) && line !in dateTexts }
            .orEmpty()
    }
}
