package com.mosman.wird.ui

import com.mosman.wird.domain.CompanionAction
import com.mosman.wird.data.TafsirRepository
import com.mosman.wird.data.TranslationSource
import com.mosman.wird.data.Translations
import com.mosman.wird.domain.SurahIndex

/*
 * The companion's answer to "explain this ayah", from the bundled translation and tafsir only.
 */

/**
 * Explaining a verse: combines Saheeh International translation with scholarly Tafsir Ibn Kathir.
 *
 * Sacred Rule 2 binds strictly:
 * - Translation is bundled Saheeh International, never generated.
 * - Tafsir is scholarly Ibn Kathir (Abridged), fetched from Quran.com API and cached locally on disk.
 * - No AI hallucination or synthetic religious text is ever produced.
 * - Sourced and attributed explicitly in every single reply.
 */
internal suspend fun explainVerseFor(
    translations: Translations,
    tafsirRepo: TafsirRepository,
    ask: CompanionAction.ExplainVerse,
): String {
    val surah = SurahIndex.byNumber(ask.surah)
        ?: return "I don't know that surah."

    val ayah = ask.ayah
    if (ayah == null) {
        return "${surah.name} (${surah.meaning}) has ${surah.verses} verses.\n\n" +
            "To see the translation and scholarly Tafsir Ibn Kathir for any verse, name it like \"${surah.name} 1\" or \"${surah.number}:1\"."
    }

    if (ayah > surah.verses) {
        return "${surah.name} has ${surah.verses} ayahs, so there is no ${surah.number}:$ayah."
    }

    // 1. Saheeh International English Translation (Bundled offline asset)
    val found = translations.verse(
        surah = surah.number,
        ayah = ayah,
        source = TranslationSource.SAHEEH,
        firstPage = surah.firstPage,
        lastPage = surah.lastPage,
    )
    val translationText = found?.text ?: "[Translation not available in bundled store]"

    // 2. Tafsir Ibn Kathir (Abridged) via Quran.com / cached on disk
    val tafsirText = tafsirRepo.getTafsir(surah.number, ayah)

    val builder = StringBuilder()
    builder.append("${surah.name} ${surah.number}:$ayah\n\n")
    builder.append("\"$translationText\"\n\n")
    builder.append("— Translation: ${TranslationSource.SAHEEH.by}\n\n")

    if (!tafsirText.isNullOrBlank()) {
        builder.append("━━━━━━━━━━━━━━━\n\n")
        builder.append("Tafsir Ibn Kathir (Abridged):\n\n")
        builder.append(tafsirText)
        builder.append("\n\n— Sourced from Quran.com / Dar-us-Salam")
    } else {
        builder.append("━━━━━━━━━━━━━━━\n\n")
        builder.append("Tafsir Ibn Kathir is currently offline. Connect to the internet once to load the scholarly tafsir commentary for this verse (it will be saved to your device for offline reading).")
    }

    return builder.toString()
}
