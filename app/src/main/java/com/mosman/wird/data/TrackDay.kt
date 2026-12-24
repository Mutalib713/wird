package com.mosman.wird.data

import com.mosman.wird.domain.Assignment
import com.mosman.wird.domain.Method
import com.mosman.wird.domain.ReadingTrack
import java.io.File
import java.time.LocalDate

/**
 * Finishing a track's day, and taking it back. The day log and the reading position change
 * together, whichever screen the button was on.
 *
 * **The position moves here and nowhere else.** Opening the app, swiping or browsing must never
 * advance it; only finishing does. That is the whole reason the portion is stable within a day.
 *
 * The streak and the total are not counted here: they are read from the log. See TrackRecord.kt.
 */
class TrackDay(private val store: WirdStore, private val days: DayLogStore) {

    /** [startVerse] is where a page portion began, when that is not the top of the page. */
    fun finish(
        track: ReadingTrack,
        portion: Assignment,
        date: LocalDate,
        method: Method,
        recording: File?,
        startVerse: Pair<Int, Int>?,
    ) {
        days.markDone(
            date = date,
            method = method,
            audio = recording,
            startUnit = portion.startUnit,
            units = portion.units,
            trackId = track.id,
            trackName = track.name,
            firstVerse = portion.verses?.first() ?: startVerse,
            verseCount = portion.verses?.size,
        )
        store.advanceTrack(track.id, portion.nextStartUnit, portion.nextVerse)
    }

    /** Clears this track's row only, and puts its position back where [portion] started. */
    fun undo(track: ReadingTrack, portion: Assignment, date: LocalDate) {
        // Read before the row goes, or an undone page portion forgets its start ayah (B5).
        val savedFirstVerse = days.firstVerseFor(date, track.id)
        days.clear(date, track.id)
        // A track that repeats never moved on, and it may be set to another sūrah by now.
        if (track.repeatSurah != null) return
        val verses = portion.verses
        if (verses != null) {
            store.rewindTrackToVerse(track.id, verses.first())
        } else {
            store.rewindTrack(track.id, portion.startUnit, savedFirstVerse)
        }
    }
}
