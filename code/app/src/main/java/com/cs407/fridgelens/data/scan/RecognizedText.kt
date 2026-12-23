package com.cs407.fridgelens.data.scan

/** One line of text found in a photo, with where it sat so lines can be put back in reading order. */
data class RecognizedLine(
    val text: String,
    val top: Int = 0,
    val left: Int = 0
)

/** Everything the text recognizer found in a label photo. */
data class RecognizedText(val lines: List<RecognizedLine>) {

    val isEmpty: Boolean get() = lines.all { it.text.isBlank() }

    /** Lines joined with newlines, in reading order. Handy for the date parser and for logging. */
    val fullText: String get() = lines.joinToString("\n") { it.text }

    companion object {
        val EMPTY = RecognizedText(emptyList())

        /**
         * ML Kit returns text grouped in blocks, which are not always in the order a
         * person would read them. Sort top to bottom, then left to right, treating lines
         * within [rowTolerance] pixels of each other as the same row.
         */
        fun ordered(lines: List<RecognizedLine>, rowTolerance: Int = 20): RecognizedText {
            val sorted = lines
                .filter { it.text.isNotBlank() }
                .sortedWith(compareBy<RecognizedLine> { it.top }.thenBy { it.left })
            val result = mutableListOf<RecognizedLine>()
            var row = mutableListOf<RecognizedLine>()
            for (line in sorted) {
                if (row.isNotEmpty() && line.top - row.first().top > rowTolerance) {
                    result += row.sortedBy { it.left }
                    row = mutableListOf()
                }
                row += line
            }
            result += row.sortedBy { it.left }
            return RecognizedText(result)
        }
    }
}
