package com.sifat.appgate

import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import java.security.SecureRandom
import java.util.Locale

object ChallengeEngine {
    const val ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789"
    const val CHALLENGE_GROUPS = 10
    const val GROUP_LEN = 5
    const val LINE_BREAK_INDEX = (GROUP_LEN + 1) * 5 - 1 // Index 29: space between group 5 and 6
    const val TOTAL_LENGTH = CHALLENGE_GROUPS * GROUP_LEN + (CHALLENGE_GROUPS - 1) // 59

    const val MIN_DURATION_MINUTES = 5
    const val MAX_DURATION_MINUTES = 120
    const val DURATION_STEP_MINUTES = 5
    const val DEFAULT_DURATION_MINUTES = 15
    const val MAX_DURATION_STEPS = (MAX_DURATION_MINUTES - MIN_DURATION_MINUTES) / DURATION_STEP_MINUTES // 23

    private val random = SecureRandom()

    fun durationMinutesForStep(step: Int): Int {
        return MIN_DURATION_MINUTES + step.coerceIn(0, MAX_DURATION_STEPS) * DURATION_STEP_MINUTES
    }

    fun stepForDurationMinutes(minutes: Int): Int {
        return ((minutes - MIN_DURATION_MINUTES) / DURATION_STEP_MINUTES).coerceIn(0, MAX_DURATION_STEPS)
    }

    fun formatCountdown(remainingSeconds: Int): String {
        val clamped = remainingSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    data class MatchState(
        val matchedPrefixLen: Int,
        val hasTypo: Boolean,
        val isExactMatch: Boolean,
    )

    fun generateChallenge(): String {
        val sb = StringBuilder(TOTAL_LENGTH)
        for (g in 0 until CHALLENGE_GROUPS) {
            if (g > 0) sb.append(' ')
            for (c in 0 until GROUP_LEN) {
                sb.append(ALPHABET[random.nextInt(ALPHABET.length)])
            }
        }
        return sb.toString()
    }

    fun formatTwoLines(challenge: String): String {
        if (challenge.length <= LINE_BREAK_INDEX) return challenge
        return challenge.substring(0, LINE_BREAK_INDEX) + "\n" + challenge.substring(LINE_BREAK_INDEX + 1)
    }

    fun evaluate(challenge: String, typed: String): MatchState {
        var matched = 0
        val limit = minOf(typed.length, challenge.length)
        while (matched < limit && typed[matched] == challenge[matched]) {
            matched++
        }
        val hasTypo = typed.length > matched
        val isExact = typed == challenge
        return MatchState(matchedPrefixLen = matched, hasTypo = hasTypo, isExactMatch = isExact)
    }

    fun buildHighlightedText(challenge: String, typed: String): SpannableStringBuilder {
        val state = evaluate(challenge, typed)
        val matched = state.matchedPrefixLen
        val display = formatTwoLines(challenge)
        val sb = SpannableStringBuilder(display)

        val matchedColor = Color.WHITE
        val untypedColor = Color.argb(108, 255, 255, 255)
        val typoBg = Color.WHITE
        val typoFg = Color.rgb(11, 15, 20)

        if (matched > 0) {
            sb.setSpan(
                ForegroundColorSpan(matchedColor),
                0,
                matched,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }

        if (matched < display.length) {
            if (state.hasTypo) {
                sb.setSpan(
                    BackgroundColorSpan(typoBg),
                    matched,
                    matched + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                sb.setSpan(
                    ForegroundColorSpan(typoFg),
                    matched,
                    matched + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                sb.setSpan(
                    StyleSpan(Typeface.BOLD),
                    matched,
                    matched + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            } else {
                sb.setSpan(
                    ForegroundColorSpan(matchedColor),
                    matched,
                    matched + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                sb.setSpan(
                    UnderlineSpan(),
                    matched,
                    matched + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
                sb.setSpan(
                    StyleSpan(Typeface.BOLD),
                    matched,
                    matched + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }

            if (matched + 1 < display.length) {
                sb.setSpan(
                    ForegroundColorSpan(untypedColor),
                    matched + 1,
                    display.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }

        return sb
    }
}
