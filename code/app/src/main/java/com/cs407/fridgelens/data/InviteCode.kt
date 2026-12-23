package com.cs407.fridgelens.data

import kotlin.random.Random

/**
 * Household invite codes: 6 characters from an alphabet without the look-alike
 * pairs 0/O and 1/I, so a code is easy to read aloud or type from a screenshot.
 */
object InviteCode {
    const val LENGTH = 6
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generate(random: Random = Random.Default): String =
        String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })

    /** Uppercases and drops anything that is not a valid code character. */
    fun normalize(input: String): String =
        input.uppercase().filter { it in ALPHABET }.take(LENGTH)

    fun isValid(code: String): Boolean =
        code.length == LENGTH && code.all { it in ALPHABET }
}
