package com.mosman.wird.domain

/*
 * The one rule for when two Arabic letters count as the same letter.
 *
 * ⚠ Search and the recitation check each had their own copy, and they disagreed: search read ئ as
 * ي and ؤ as و, the check did not. So a word recited correctly could be marked as different just
 * because the speech model spelled its hamza another way.
 *
 * For comparing only. Nothing here touches the text on screen (Sacred Rule 2).
 */

/** Stands for "leave this character out". */
internal const val DROPPED_LETTER = '\u0000'

/** Vowel marks, the small Qur'anic signs and the tatweel stretch: they change no letter. */
internal fun isArabicMark(c: Char): Boolean =
    c in 'ً'..'ٟ' || c == 'ٰ' || c in 'ۖ'..'ۭ' || c == 'ـ'

/** [ch] as its plain letter: one alif, ة as ه, ى and ئ as ي, ؤ as و. Spaces stay spaces. */
internal fun foldArabicLetter(ch: Char): Char = when {
    isArabicMark(ch) -> DROPPED_LETTER
    ch == 'آ' || ch == 'أ' || ch == 'إ' || ch == 'ٱ' -> 'ا'
    ch == 'ة' -> 'ه'
    ch == 'ى' || ch == 'ئ' -> 'ي'
    ch == 'ؤ' -> 'و'
    ch.isWhitespace() -> ' '
    ch.isLetter() -> ch
    else -> DROPPED_LETTER
}
