package com.cs407.fridgelens.data.scan

import com.cs407.fridgelens.data.model.DateKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateParserTest {

    private val today = LocalDate.of(2026, 10, 23)

    private fun first(vararg lines: String) = DateParser.parse(lines.toList(), today).first()

    @Test
    fun usSlashDate_withBestBy() {
        val c = first("BEST BY 11/02/2026")
        assertEquals(LocalDate.of(2026, 11, 2), c.date)
        assertEquals(DateKind.BEST_BY, c.kind)
        assertEquals("11/02/2026", c.rawText)
    }

    @Test
    fun twoDigitYear_andDashes() {
        assertEquals(LocalDate.of(2026, 11, 2), first("BB 11-02-26").date)
        assertEquals(LocalDate.of(2026, 11, 2), first("11.02.26").date)
    }

    @Test
    fun isoDate_withExp() {
        val c = first("EXP 2026-11-02")
        assertEquals(LocalDate.of(2026, 11, 2), c.date)
        assertEquals(DateKind.USE_BY, c.kind)
    }

    @Test
    fun dayFirst_whenFirstNumberCannotBeMonth() {
        assertEquals(LocalDate.of(2026, 11, 25), first("25/11/2026").date)
    }

    @Test
    fun monthName_variants() {
        assertEquals(LocalDate.of(2026, 11, 2), first("Best before Nov 2, 2026").date)
        assertEquals(LocalDate.of(2026, 11, 2), first("USE BY 02 NOV 2026").date)
        assertEquals(LocalDate.of(2026, 11, 2), first("02NOV26").date)
        assertEquals(LocalDate.of(2026, 9, 5), first("5 Sept 2026").date)
    }

    @Test
    fun monthOnly_becomesEndOfMonth() {
        assertEquals(LocalDate.of(2026, 11, 30), first("BEST BY NOV 2026").date)
        assertEquals(LocalDate.of(2027, 2, 28), first("Best by 02/2027").date)
    }

    @Test
    fun monthAndTwoDigits_withSpace_isADay_notAYear() {
        assertEquals(LocalDate.of(2026, 11, 26), first("BB NOV 26").date)
        assertEquals(LocalDate.of(2026, 11, 30), first("BB NOV26").date)
    }

    @Test
    fun noYear_rollsToNextOccurrence() {
        assertEquals(LocalDate.of(2026, 11, 2), first("Use by NOV 02").date)
        assertEquals(LocalDate.of(2027, 1, 15), first("Sell by 01/15").date)
    }

    @Test
    fun keywordOnPreviousLine_tagsNextLine() {
        val c = first("BEST IF USED BY", "11/02/2026")
        assertEquals(DateKind.BEST_BY, c.kind)
        assertEquals(LocalDate.of(2026, 11, 2), c.date)
    }

    @Test
    fun sellBy_kind() {
        assertEquals(DateKind.SELL_BY, first("SELL BY 10/30/26").kind)
    }

    @Test
    fun dateWithoutKeyword_isUnknownKind() {
        val c = first("GREEK YOGURT", "11/02/2026")
        assertEquals(DateKind.UNKNOWN, c.kind)
    }

    @Test
    fun keywordLine_rankedAboveBareDate() {
        val all = DateParser.parse(listOf("PACKED 10/01/2026", "USE BY 11/02/2026"), today)
        assertEquals(LocalDate.of(2026, 11, 2), all[0].date)
        assertEquals(DateKind.USE_BY, all[0].kind)
        assertEquals(2, all.size)
    }

    @Test
    fun compactDigits_onlyNextToKeyword() {
        assertEquals(LocalDate.of(2026, 11, 2), first("EXP 110226").date)
        assertEquals(LocalDate.of(2026, 11, 2), first("BEST BY 20261102").date)
        assertTrue(DateParser.parse(listOf("LOT 110226"), today).isEmpty())
    }

    @Test
    fun impossibleOrFarAwayDates_areDropped() {
        assertTrue(DateParser.parse(listOf("13/45/2026"), today).isEmpty())
        assertTrue(DateParser.parse(listOf("BEST BY 11/02/2050"), today).isEmpty())
        assertTrue(DateParser.parse(listOf("EXP 01/01/2015"), today).isEmpty())
    }

    @Test
    fun duplicateDates_collapse() {
        val all = DateParser.parse(listOf("BEST BY 11/02/2026", "Best by 11/02/2026"), today)
        assertEquals(1, all.size)
    }

    @Test
    fun ocrNoiseLines_areIgnored() {
        val all = DateParser.parse(listOf("NET WT 32 OZ (907g)", "KEEP REFRIGERATED", "BEST BY 11/02/26", "LOT 3G44"), today)
        assertEquals(1, all.size)
        assertEquals(LocalDate.of(2026, 11, 2), all[0].date)
    }
}
