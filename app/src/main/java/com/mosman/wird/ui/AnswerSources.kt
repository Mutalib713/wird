package com.mosman.wird.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.data.ArabicText
import com.mosman.wird.data.TranslationSource
import com.mosman.wird.data.Translations
import com.mosman.wird.domain.Sources
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.domain.VerseIndex
import com.mosman.wird.ui.theme.LocalWirdColors

/**
 * Under an answer from Gemini: the verses it points to, in the app's own Arabic and translation (Sacred
 * Rule 2), and links to any hadith.
 */
@Composable
internal fun AnswerSources(sources: Sources, onOpenVerse: (Pair<Int, Int>) -> Unit) {
    val colors = LocalWirdColors.current
    val browser = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        sources.verses.forEach { VerseCard(it, onOpen = { onOpenVerse(it) }) }
        sources.hadith.forEach { hadith ->
            QuietButton("${hadith.name}, on sunnah.com", onClick = { browser.openUri(hadith.url) }, Modifier.fillMaxWidth())
        }
        Text(
            text = if (sources.hadith.isEmpty()) {
                "From Gemini. It can be wrong, so check the verses."
            } else {
                "From Gemini. It can be wrong, so check the verses, and open each hadith to see that it says this."
            },
            color = colors.ink2,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun VerseCard(verse: Pair<Int, Int>, onOpen: () -> Unit) {
    val colors = LocalWirdColors.current
    val context = LocalContext.current
    val (number, ayah) = verse
    val words by produceState("" to "", verse) {
        val page = VerseIndex.pageOf(verse)
        val arabic = ArabicText(context).wordsOn(page).filter { it.first == "$number:$ayah" }.joinToString(" ") { it.second }
        value = arabic to Translations(context).verse(number, ayah, TranslationSource.SAHEEH, page, page)?.text.orEmpty()
    }
    Column(Modifier.fillMaxWidth().hairlineCard().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${SurahIndex.byNumber(number)?.name} $number:$ayah", color = colors.ink2, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(
            text = words.first,
            style = TextStyle(fontSize = 20.sp, lineHeight = 38.sp, textAlign = TextAlign.Right, textDirection = TextDirection.Rtl),
            color = colors.ink,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(words.second, color = colors.ink, fontSize = 14.sp, lineHeight = 21.sp)
        Text("Translation: ${TranslationSource.SAHEEH.by}", color = colors.ink2, fontSize = 12.sp)
        QuietButton("Open in Qur'an", onOpen)
    }
}
