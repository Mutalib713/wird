package com.mosman.wird.ui

import android.provider.Settings
import androidx.compose.foundation.layout.size
import com.mosman.wird.audio.AudioQuality
import com.mosman.wird.audio.RecitationSizes
import com.mosman.wird.data.DataOnDevice
import com.mosman.wird.data.ReadingMode
import com.mosman.wird.data.ThemeMode
import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.SurahIndex

/*
 * Settings values in words.
 */

internal fun themeLabel(theme: ThemeMode): String = when (theme) {
    ThemeMode.LIGHT -> "Warm Cream"
    ThemeMode.DARK -> "Night Dark"
    ThemeMode.SYSTEM -> "Match phone"
}

internal fun modeLabel(mode: ReadingMode): String = when (mode) {
    ReadingMode.READING -> "Read (Tilāwah)"
    ReadingMode.MEMORISING -> "Memorize (Ḥifẓ)"
}

internal fun directionLabel(direction: ReadingDirection): String = when (direction) {
    ReadingDirection.TOWARDS_FATIHAH -> "From An-Nās → Al-Fātiḥah"
    ReadingDirection.TOWARDS_NAS -> "From Al-Fātiḥah → An-Nās"
}

internal fun megabytes(bytes: Long): String =
    if (bytes < 1024L * 1024L) "${bytes / 1024} KB"
    else if (bytes < 1024L * 1024L * 1024L) String.format(java.util.Locale.getDefault(), "%.1f MB", bytes / 1024.0 / 1024.0)
    else String.format(java.util.Locale.getDefault(), "%.1f GB", bytes / 1024.0 / 1024.0 / 1024.0)

/** What an average page of recitation costs to fetch. The voices differ a lot. */
internal fun pageSize(reciter: String, quality: AudioQuality): String =
    "about ${megabytes(RecitationSizes.wholeQuran(reciter, quality) / Mushaf.PAGES)} a page"

internal fun dataLabel(d: DataOnDevice?): String {
    if (d == null) return "Checking…"
    if (d.days == 0 && d.recordings == 0) return "Nothing recorded yet"
    val days = if (d.days == 1) "1 day" else "${d.days} days"
    if (d.recordings == 0) return days
    val mb = d.recordingBytes / 1024.0 / 1024.0
    val size = if (mb < 1) "${d.recordingBytes / 1024} KB" else String.format(java.util.Locale.getDefault(), "%.1f MB", mb)
    val recs = if (d.recordings == 1) "1 recording" else "${d.recordings} recordings"
    return "$days · $recs · $size"
}

fun positionLabelFor(startVerse: Pair<Int, Int>?, page: Int): String {
    val surah = startVerse?.let { SurahIndex.byNumber(it.first) }
        ?: SurahIndex.on(page).firstOrNull()
    val name = surah?.name ?: "Page $page"
    return when {
        startVerse != null && surah != null -> "$name ${startVerse.second}, page $page"
        else -> "$name, page $page"
    }
}

fun clampPage(page: Int): Int = page.coerceIn(1, Mushaf.PAGES)
