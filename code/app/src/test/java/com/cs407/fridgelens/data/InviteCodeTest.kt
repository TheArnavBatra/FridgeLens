package com.cs407.fridgelens.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class InviteCodeTest {

    @Test
    fun generate_returnsSixCharacters() {
        repeat(200) {
            assertEquals(InviteCode.LENGTH, InviteCode.generate().length)
        }
    }

    @Test
    fun generate_usesOnlyAlphabetCharacters() {
        repeat(200) {
            assertTrue(InviteCode.generate().all { it in InviteCode.ALPHABET })
        }
    }

    @Test
    fun generate_neverUsesAmbiguousCharacters() {
        val ambiguous = "0O1I"
        repeat(500) {
            assertTrue(InviteCode.generate().none { it in ambiguous })
        }
    }

    @Test
    fun generate_isDeterministicForASeededRandom() {
        assertEquals(
            InviteCode.generate(Random(42)),
            InviteCode.generate(Random(42))
        )
    }

    @Test
    fun alphabet_hasNoDuplicatesOrAmbiguousCharacters() {
        assertEquals(InviteCode.ALPHABET.length, InviteCode.ALPHABET.toSet().size)
        assertFalse(InviteCode.ALPHABET.any { it in "0O1I" })
    }

    @Test
    fun normalize_uppercasesAndStripsInvalidCharacters() {
        assertEquals("KX742P", InviteCode.normalize("kx7 42p"))
        assertEquals("KX742P", InviteCode.normalize("KX742P99"))
        assertEquals("ABC", InviteCode.normalize("a0b1c"))
    }

    @Test
    fun isValid_requiresSixAlphabetCharacters() {
        assertTrue(InviteCode.isValid("KX742P"))
        assertFalse(InviteCode.isValid("KX742"))
        assertFalse(InviteCode.isValid("KX742PQ"))
        assertFalse(InviteCode.isValid("KX742O"))
    }
}
