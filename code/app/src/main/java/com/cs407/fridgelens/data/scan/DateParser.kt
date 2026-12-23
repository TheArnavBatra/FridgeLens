package com.cs407.fridgelens.data.scan

import com.cs407.fridgelens.data.model.DateCandidate
import com.cs407.fridgelens.data.model.DateKind
import java.time.DateTimeException
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth

/**
 * Finds expiration dates in the text read off a food label.
 *
 * Labels are messy: "BEST BY 11/02/26", "Use by: 2 NOV 2026", "EXP 2026-11-02", "BB 11-2026",
 * or the keyword on one line and the date on the next. The parser tries the common US and
 * ISO formats, keeps every plausible date it finds, and tags each one with the keyword that
 * sat closest to it so the Confirm screen can show "Best by · Nov 2, 2026".
 */
object DateParser {

    private val keywordKinds: List<Pair<Regex, DateKind>> = listOf(
        Regex("""\b(best\s*(if\s*used\s*)?(by|before)|bbe?|enjoy\s*by|freshest\s*by)\b""", RegexOption.IGNORE_CASE) to DateKind.BEST_BY,
        Regex("""\b(use\s*(by|before)|exp(iry|ires|iration)?\.?(\s*date)?|expiry)\b""", RegexOption.IGNORE_CASE) to DateKind.USE_BY,
        Regex("""\b(sell\s*by|display\s*until)\b""", RegexOption.IGNORE_CASE) to DateKind.SELL_BY
    )

    private val monthNames = mapOf(
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
        "jul" to 7, "aug" to 8, "sep" to 9, "sept" to 9, "oct" to 10, "nov" to 11, "dec" to 12
    )
    private const val MONTH = """(jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*"""

    // Each pattern pulls out the pieces; the lambda turns them into a date or null.
    private val patterns: List<Pair<Regex, (MatchResult, LocalDate) -> LocalDate?>> = listOf(
        // 2026-11-02, 2026/11/02, 2026.11.02
        Regex("""\b(\d{4})[-/.](\d{1,2})[-/.](\d{1,2})\b""") to { m, _ ->
            date(m.int(1), m.int(2), m.int(3))
        },
        // 11/02/2026, 11-02-26, 11.02.26  (US month first; day first if the first number can't be a month)
        Regex("""\b(\d{1,2})[-/.](\d{1,2})[-/.](\d{2}|\d{4})\b""") to { m, _ ->
            val a = m.int(1); val b = m.int(2); val year = year(m.int(3))
            if (a <= 12) date(year, a, b) ?: date(year, b, a) else date(year, b, a)
        },
        // Nov 2, 2026 / NOV 02 2026 / Nov 2 26
        Regex("""\b$MONTH\.?\s*(\d{1,2})(?:st|nd|rd|th)?,?\s+(\d{2}|\d{4})\b""", RegexOption.IGNORE_CASE) to { m, _ ->
            date(year(m.int(3)), month(m.groupValues[1]), m.int(2))
        },
        // 2 NOV 2026 / 02NOV26 / 2-Nov-2026
        Regex("""\b(\d{1,2})[-\s]*$MONTH\.?[-\s,]*(\d{2}|\d{4})\b""", RegexOption.IGNORE_CASE) to { m, _ ->
            date(year(m.int(3)), month(m.groupValues[2]), m.int(1))
        },
        // NOV 2026 / NOV26 / Nov-2026 (month only: assume the end of that month).
        // A two-digit year must be glued to the month, otherwise "NOV 26" means the 26th.
        Regex("""\b$MONTH\.?(?:[-\s]*(\d{4})|-?(\d{2}))\b""", RegexOption.IGNORE_CASE) to { m, _ ->
            val year = m.groupValues[2].ifEmpty { m.groupValues[3] }.toInt()
            endOfMonth(year(year), month(m.groupValues[1]))
        },
        // 11/2026 (month only, numeric)
        Regex("""\b(\d{1,2})/(\d{4})\b""") to { m, _ ->
            endOfMonth(m.int(2), m.int(1))
        },
        // Nov 2 / NOV 02 with no year: the next time that day comes around
        Regex("""\b$MONTH\.?\s*(\d{1,2})(?:st|nd|rd|th)?\b(?![,\s]*\d)""", RegexOption.IGNORE_CASE) to { m, today ->
            nextOccurrence(month(m.groupValues[1]), m.int(2), today)
        },
        // 11/02 with no year
        Regex("""\b(\d{1,2})/(\d{1,2})\b(?!/)""") to { m, today ->
            nextOccurrence(m.int(1), m.int(2), today)
        },
        // 11022026 / 20261102 / 110226 as one block of digits, only accepted next to a keyword
        Regex("""\b(\d{6}|\d{8})\b""") to { m, _ -> compact(m.groupValues[1]) }
    )

    /** Dates found anywhere in [text], best guesses first. */
    fun parse(text: RecognizedText, today: LocalDate = LocalDate.now()): List<DateCandidate> =
        parse(text.lines.map { it.text }, today)

    fun parse(lines: List<String>, today: LocalDate = LocalDate.now()): List<DateCandidate> {
        val found = mutableListOf<Scored>()
        var pendingKind: DateKind? = null // keyword on the previous line, date expected on this one

        for (line in lines) {
            val kindHere = kindOf(line)
            val kind = kindHere ?: pendingKind
            var matchedAny = false

            for ((regex, build) in patterns) {
                for (match in regex.findAll(line)) {
                    val isCompact = regex === patterns.last().first
                    if (isCompact && kind == null) continue
                    val date = runCatching { build(match, today) }.getOrNull() ?: continue
                    if (!plausible(date, today)) continue
                    matchedAny = true
                    found += Scored(
                        DateCandidate(date, kind ?: DateKind.UNKNOWN, match.value.trim()),
                        score = (if (kindHere != null) 2 else if (kind != null) 1 else 0) + (if (isCompact) 0 else 1)
                    )
                }
                if (matchedAny) break // first format that fits a line wins, avoids "11/02/2026" also matching "11/02"
            }

            pendingKind = if (kindHere != null && !matchedAny) kindHere else null
        }

        return found
            .sortedByDescending { it.score }
            .map { it.candidate }
            .distinctBy { it.date to it.kind }
    }

    /** The keyword kind on this line, if any. */
    fun kindOf(line: String): DateKind? =
        keywordKinds.firstOrNull { (regex, _) -> regex.containsMatchIn(line) }?.second

    private data class Scored(val candidate: DateCandidate, val score: Int)

    private fun MatchResult.int(group: Int) = groupValues[group].toInt()

    private fun year(value: Int): Int = if (value < 100) 2000 + value else value

    private fun month(name: String): Int = monthNames.getValue(name.lowercase().take(4).let {
        if (it == "sept") it else it.take(3)
    })

    private fun date(year: Int, month: Int, day: Int): LocalDate? = try {
        LocalDate.of(year, month, day)
    } catch (e: DateTimeException) {
        null
    }

    private fun endOfMonth(year: Int, month: Int): LocalDate? = try {
        YearMonth.of(year, Month.of(month)).atEndOfMonth()
    } catch (e: DateTimeException) {
        null
    }

    private fun nextOccurrence(month: Int, day: Int, today: LocalDate): LocalDate? {
        val thisYear = date(today.year, month, day) ?: return null
        // Allow a little slack so a label that passed yesterday still reads as this year.
        return if (thisYear.isBefore(today.minusDays(30))) thisYear.plusYears(1) else thisYear
    }

    private fun compact(digits: String): LocalDate? = when (digits.length) {
        8 -> date(digits.substring(0, 4).toInt(), digits.substring(4, 6).toInt(), digits.substring(6).toInt())
            ?: date(digits.substring(4).toInt(), digits.substring(0, 2).toInt(), digits.substring(2, 4).toInt())
        6 -> date(year(digits.substring(4).toInt()), digits.substring(0, 2).toInt(), digits.substring(2, 4).toInt())
        else -> null
    }

    /** Expiration dates are never years in the past or a decade away; anything else is probably a lot number. */
    private fun plausible(date: LocalDate, today: LocalDate): Boolean =
        !date.isBefore(today.minusYears(2)) && !date.isAfter(today.plusYears(10))
}
