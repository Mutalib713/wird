package com.mosman.wird.domain

import java.time.LocalDate
import kotlin.math.ceil

/*
 * Portions and tracks in words, the same way on every screen.
 */

/**
 * "Al-Fatihah 1–7", or "Al-Falaq 1 – An-Nas 6" when the portion crosses into another sūrah.
 *
 * ⚠ Home used to put the first sūrah's name on the last sūrah's number: "Al-Ikhlas 1–6", which has
 * only four verses. [startVerse] is where a page portion begins when it starts partway down.
 */
fun Assignment.title(startVerse: Pair<Int, Int>? = null): String {
    val keys = portionKeys(startVerse)
    val (firstSurah, firstAyah) = keys.firstOrNull()?.split(':') ?: return "Page $startPage"
    val (lastSurah, lastAyah) = keys.last().split(':')
    val firstName = SurahIndex.byNumber(firstSurah.toInt())?.name ?: return "Page $startPage"
    return when {
        keys.size == 1 -> "$firstName $firstAyah"
        firstSurah == lastSurah -> "$firstName $firstAyah–$lastAyah"
        else -> "$firstName $firstAyah – ${SurahIndex.byNumber(lastSurah.toInt())?.name} $lastAyah"
    }
}

/** How much this portion is: "Half a page", "2 pages", or "10 verses" when it counts verses. */
fun Assignment.amountLabel(): String =
    verses?.let { versesLabel(it.size) } ?: unitsLabel(units).replaceFirstChar(Char::uppercase)

/**
 * About how long it takes, from the share of each page it covers.
 *
 * Four minutes a page is a rough guess, not a measurement (open question Q3 in the design brief).
 */
fun Assignment.estimatedMinutes(startVerse: Pair<Int, Int>? = null): Int {
    val keys = portionKeys(startVerse).toSet()
    val pagesRead = pages.sumOf { page ->
        val onPage = VerseIndex.versesOn(page).map { "${it.first}:${it.second}" }
        if (onPage.isEmpty()) 0.0 else onPage.count { it in keys } / onPage.size.toDouble()
    }
    return ceil(pagesRead * MINUTES_A_PAGE).toInt().coerceAtLeast(1)
}

private const val MINUTES_A_PAGE = 4

/** This track's daily amount: "10 verses" or "one page". */
fun ReadingTrack.amountLabel(): String = verseTarget?.let(::versesLabel) ?: unitsLabel(dailyUnits)

/** "Every day", or the days it is set to, like "Mon–Thu". */
fun ReadingTrack.daysLabel(): String =
    if (activeDays.isEmpty() || activeDays.size == 7) "Every day" else scheduleLabel()

/** "1 of 2 tracks done today". */
fun doneTodayLabel(done: Int, due: Int): String = when (due) {
    0 -> "Nothing due today"
    1 -> "$done of 1 track done today"
    else -> "$done of $due tracks done today"
}

/** What the reminder says. The reminder settings show the same words as a preview. */
fun ReadingTrack.reminderText(today: LocalDate): String {
    val portion = assignmentOn(today)
    val start = startVerseSurah?.let { s -> startVerseAyah?.let { a -> s to a } }
    val pages = if (portion.startPage == portion.endPage) {
        "Page ${portion.startPage}"
    } else {
        "Pages ${portion.startPage}–${portion.endPage}"
    }
    return "Time to recite ${portion.title(start)} · $pages"
}

private fun versesLabel(count: Int) = if (count == 1) "1 verse" else "$count verses"
