package com.mosman.wird.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.mosman.wird.audio.AudioState
import com.mosman.wird.domain.Progress
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.Scale

/** Under the sūrah's name: the page, the streak, and what is playing. */
@Composable
internal fun PlaceDetails(
    page: Int,
    juz: Int,
    offToday: Boolean,
    isWirdSession: Boolean,
    progress: Progress?,
    audio: AudioState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalWirdColors.current
    // \u00A0 is a space that a line can't break at.
    val place = if (juz > 0) "Page\u00A0$page, Juz'\u00A0$juz" else "Page\u00A0$page"

    Column(modifier = modifier) {
        Text(
            text = if (isWirdSession && !offToday) "Today's Wird · $place" else place,
            color = colors.onSurfaceRaised.copy(alpha = 0.75f),
            style = TextStyle(fontSize = 12.sp),
        )
        listOfNotNull(
            progress?.takeIf { isWirdSession && it.totalDaysRead > 0 }?.let(::streakLine),
            audioLine(audio),
        ).forEach {
            Text(text = it, color = colors.onSurfaceRaised, style = TextStyle(fontSize = Scale.caption))
        }
    }
}

/** Streak, total days, and aloud ratio synchronized with the home screen stats. */
private fun streakLine(p: Progress): String {
    val streak = if (p.currentStreak == 1) "1-day streak" else "${p.currentStreak} in a row"
    val total = if (p.totalDaysRead == 1) "1 day read" else "${p.totalDaysRead} days read"
    val aloudRatio = if (p.totalDaysRead > 0) (p.recitedDays * 100) / p.totalDaysRead else 0
    return "$streak · $total · $aloudRatio% recited aloud"
}

/**
 * What the recitation is doing, or null when it is doing nothing.
 *
 * The download says how far along it is because on Ghanaian mobile data a page of audio
 * is a couple of megabytes and a silent wait reads as a hang. Playback names the ayah,
 * which is the one thing that makes a list of MP3s feel like a recitation.
 */
private fun audioLine(audio: AudioState): String? = when (audio) {
    is AudioState.Idle -> null
    // The bar names the ayah and says which of how many, so a second line saying the same
    // thing under the page would be the same fact twice in two shapes.
    is AudioState.Paused -> null
    is AudioState.Fetching -> null
    is AudioState.Playing -> {
        // "Ya-Sin 28", not "36:28". The reader knows the surah by name — that is the
        // question setup asks them, and it is how the header names the portion.
        val surah = audio.verseKey.substringBefore(':').toIntOrNull()
            ?.let { SurahIndex.byNumber(it)?.name }
        val ayah = audio.verseKey.substringAfter(':')
        val where = if (surah != null) "$surah $ayah" else audio.verseKey
        "Playing $where · ${audio.index + 1} of ${audio.total}"
    }
    is AudioState.Failed -> audio.reason
}
