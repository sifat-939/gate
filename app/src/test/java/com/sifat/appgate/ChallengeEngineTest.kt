package com.sifat.appgate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class ChallengeEngineTest {

    @Test
    fun alphabetHasNoUppercaseOrAmbiguousChars() {
        for (c in ChallengeEngine.ALPHABET) {
            assertEquals(c.lowercaseChar(), c)
            assertFalse("Ambiguous char $c found", c in listOf('l', '1', '0', 'o'))
        }
    }

    @Test
    fun generatedChallengeIsTwoLinesOfFiveGroups() {
        repeat(25) {
            val ch = ChallengeEngine.generateChallenge()
            assertEquals(59, ch.length)
            val groups = ch.split(" ")
            assertEquals(10, groups.size)
            assertTrue(groups.all { it.length == 5 })

            val twoLines = ChallengeEngine.formatTwoLines(ch).split("\n")
            assertEquals(2, twoLines.size)
            assertEquals(5, twoLines[0].split(" ").size)
            assertEquals(5, twoLines[1].split(" ").size)
        }
    }

    @Test
    fun evaluateHandlesPrefixTypoAndExactMatch() {
        val ch = ChallengeEngine.generateChallenge()

        val empty = ChallengeEngine.evaluate(ch, "")
        assertEquals(0, empty.matchedPrefixLen)
        assertFalse(empty.hasTypo)
        assertFalse(empty.isExactMatch)

        val partial = ChallengeEngine.evaluate(ch, ch.substring(0, 12))
        assertEquals(12, partial.matchedPrefixLen)
        assertFalse(partial.hasTypo)
        assertFalse(partial.isExactMatch)

        val typo = ChallengeEngine.evaluate(ch, ch.substring(0, 5) + "!")
        assertEquals(5, typo.matchedPrefixLen)
        assertTrue(typo.hasTypo)
        assertFalse(typo.isExactMatch)

        val exact = ChallengeEngine.evaluate(ch, ch)
        assertEquals(59, exact.matchedPrefixLen)
        assertFalse(exact.hasTypo)
        assertTrue(exact.isExactMatch)
    }

    @Test
    fun durationPickerStepsAndCountdownFormatting() {
        assertEquals(5, ChallengeEngine.durationMinutesForStep(0))
        assertEquals(15, ChallengeEngine.durationMinutesForStep(2))
        assertEquals(120, ChallengeEngine.durationMinutesForStep(23))
        assertEquals(120, ChallengeEngine.durationMinutesForStep(99))
        assertEquals(5, ChallengeEngine.durationMinutesForStep(-5))

        assertEquals(0, ChallengeEngine.stepForDurationMinutes(5))
        assertEquals(2, ChallengeEngine.stepForDurationMinutes(15))
        assertEquals(23, ChallengeEngine.stepForDurationMinutes(120))

        assertEquals("00:00", ChallengeEngine.formatCountdown(0))
        assertEquals("03:00", ChallengeEngine.formatCountdown(180))
        assertEquals("15:00", ChallengeEngine.formatCountdown(900))
        assertEquals("120:00", ChallengeEngine.formatCountdown(7200))

        val prevLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale("bn", "BD"))
            assertEquals("03:00", ChallengeEngine.formatCountdown(180))
            assertEquals("15:00", ChallengeEngine.formatCountdown(900))
        } finally {
            Locale.setDefault(prevLocale)
        }
    }
}
