package com.mosman.wird.domain

/*
 * Working out which verse a question is about: "what does 2:255 mean", "explain verse 1 of
 * Fatiha", "tafsir". The answer itself is always fetched and attributed, never written here
 * (Sacred Rule 2).
 */

/** Words that can only be asking for a translation or a tafsir. */
private val ASKS_FOR_TAFSIR = listOf("tafsir", "tafseer", "translat", "explain")

/**
 * Words that might be. Alone they are not enough: "what is" and "reflect" used to turn any
 * sentence into a tafsir, so "What does the Qur'an say about patience?" got today's first verse.
 */
private val ASKS_FOR_MEANING = listOf("what does", "what is", "meaning", "means", "reflect")

/** Words that say the question is about the verse in front of the reader. */
private val POINTS_AT_VERSE =
    Regex("\\b(?:verses?|ayahs?|aya|ayat|passage|portion)\\b|\\b(?:this|it|that)\\s+means?\\b")

private val NUMBERED_VERSE = Regex("\\b(?:verse|ayah|aya|ayat)\\s*(\\d{1,3})\\b")
private val ORDINAL_VERSE = Regex("(\\d{1,3})(?:st|nd|rd|th)?\\s+(?:verse|ayah)")
private val AYAT_AL_KURSI = Regex("kurs(?:iy?|y|ee)\\b")
private val VERSE_KEY = Regex("\\b(\\d{1,3}):(\\d{1,3})\\b")
private val SURAH_AND_VERSE =
    Regex("\\b(?:surah|sura|chapter)\\s+(\\d{1,3})\\s*(?:verse|ayah|aya|ayat|:)\\s*(\\d{1,3})\\b")
private val CLOCK_TIME =
    Regex("\\b(?:at|by|in|around)\\s+\\d{1,2}:\\d{2}|\\d{1,2}:\\d{2}\\s*(?:am|pm)\\b")

/**
 * The verse [t] asks about, or null when it asks about none. [t] is lower case.
 *
 * [defaultSurah] and [defaultAyah] are the verse on the reader's page. They are used only when the
 * sentence points at it ("explain this ayah") or plainly asks for a tafsir.
 */
internal fun verseQuestion(t: String, defaultSurah: Int?, defaultAyah: Int?): CompanionAction.ExplainVerse? {
    val asksForTafsir = ASKS_FOR_TAFSIR.any { it in t } || NUMBERED_VERSE.containsMatchIn(t)
    val asking = asksForTafsir || ASKS_FOR_MEANING.any { it in t }

    // "2:255", unless it is a time, like "at 9:30 pm".
    VERSE_KEY.find(t)?.let { m ->
        if (!CLOCK_TIME.containsMatchIn(t) && (asking || t == m.value)) verseOrNull(m)?.let { return it }
    }
    SURAH_AND_VERSE.find(t)?.let { m -> verseOrNull(m)?.let { return it } }

    if (!asking) return null
    // Before the sūrah names and the reader's page: "ayat al-kursi" says "ayat", which used to be
    // taken as pointing at whatever verse was open.
    if (AYAT_AL_KURSI.containsMatchIn(t)) return CompanionAction.ExplainVerse(2, 255)
    val ayah = (NUMBERED_VERSE.find(t) ?: ORDINAL_VERSE.find(t))?.groupValues?.get(1)?.toIntOrNull()

    surahNamedIn(t)?.let { surah ->
        val anyNumber = Regex("\\b\\d{1,3}\\b").findAll(t).map { it.value.toInt() }.firstOrNull { it in 1..surah.verses }
        return CompanionAction.ExplainVerse(surah.number, ayah ?: anyNumber)
    }

    if (defaultSurah == null || !(asksForTafsir || POINTS_AT_VERSE.containsMatchIn(t))) return null
    return CompanionAction.ExplainVerse(defaultSurah, ayah ?: defaultAyah ?: 1)
}

private fun verseOrNull(m: MatchResult): CompanionAction.ExplainVerse? {
    val (surah, ayah) = m.destructured
    val verses = SurahIndex.byNumber(surah.toInt())?.verses ?: return null
    return CompanionAction.ExplainVerse(surah.toInt(), ayah.toInt()).takeIf { ayah.toInt() in 1..verses }
}

/** The verse an answer is about, read from its first line ("Al-Kahf 18:10"). Null for other replies. */
fun verseAnswered(answer: String): Pair<Int, Int>? =
    VERSE_KEY.find(answer.lineSequence().first())?.let(::verseOrNull)?.let { v -> v.ayah?.let { v.surah to it } }
