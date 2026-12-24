package com.mosman.wird.domain

import java.text.Normalizer

/*
 * Finding the sūrah someone named, however they spelled it: "fatiha", "Al-Fātiḥah", "ya sin".
 *
 * ⚠ Whole words only. The sentence used to be squashed into one string and searched for the name,
 * so "it's a disaster" contained "sad" and opened Ṣād.
 */

/** The sūrah named in [sentence], or null. The longest name wins when two fit. */
fun surahNamedIn(sentence: String): Surah? {
    val words = plainWords(sentence)
    var best: String? = null
    for (start in words.indices) {
        for (count in 1..LONGEST_NAME_IN_WORDS) {
            if (start + count > words.size) break
            val spoken = withoutLastH(words.subList(start, start + count).joinToString(""))
            if (spoken in byName && spoken.length > (best?.length ?: 0)) best = spoken
        }
    }
    return best?.let(byName::get)
}

/** "Ali 'Imran" is two words, and "al mu minun" is three. */
private const val LONGEST_NAME_IN_WORDS = 3

/** "al" and the forms it takes before some letters: An-Nas, Ash-Shams, Adh-Dhariyat. */
private val ARTICLES = setOf("al", "an", "ar", "as", "ash", "at", "az", "ad", "adh")

/** Every spelling accepted, with and without the article, to its sūrah. */
private val byName: Map<String, Surah> by lazy {
    buildMap {
        SurahIndex.all.forEach { surah ->
            val words = plainWords(surah.name)
            put(withoutLastH(words.joinToString("")), surah)
            if (words.size > 1 && words.first() in ARTICLES) {
                put(withoutLastH(words.drop(1).joinToString("")), surah)
            }
        }
    }
}

/** Lower case, accents and apostrophes gone, split where the words split. */
private fun plainWords(text: String): List<String> =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("[\\p{M}'’‘`ʿʾ]"), "")
        .split(Regex("[^a-z0-9]+"))
        .filter { it.isNotEmpty() }

/** "Al-Fatihah" and "fatiha" are the same name. Short ones keep it: "Nuh" is not "nu". */
private fun withoutLastH(name: String) = if (name.length >= 5) name.removeSuffix("h") else name
