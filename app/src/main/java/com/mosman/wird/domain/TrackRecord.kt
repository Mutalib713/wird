package com.mosman.wird.domain

import com.mosman.wird.data.decodeSchedule
import java.time.LocalDate

/**
 * A track's record, worked out from the day log and nothing else.
 *
 * **Why this exists (2026-10-03).** Each track used to carry its own `currentStreak`,
 * `totalDaysRead` and `lastCompletedDate` beside the day log, and the two drifted: Home showed
 * a streak that never dropped after a missed day, undo wound the counter back by hand and left
 * the total one too high, and a re-done day restarted the streak at 1. The day log already
 * knew all of it. Now it is the only place any of it lives.
 *
 * Days this track is not scheduled for (its [ReadingTrack.activeDays]) never break its streak:
 * a Mon–Thu madrasa track is not "missed" on a Saturday. Today unfinished never breaks it
 * either, because the day is not over. A finished day the track was not scheduled for still
 * counts; nobody should lose credit for reading on a Sunday.
 *
 * Sacred Rule 4: [Progress.totalDaysRead] never resets, and it is shown next to the streak.
 */
fun trackProgress(logs: Collection<DayLog>, track: ReadingTrack, today: LocalDate): Progress {
    val methodByDate: Map<LocalDate, Method> = logs
        .filter { it.trackId == track.id }
        .groupBy { it.date }
        .mapValues { (_, sameDay) ->
            if (sameDay.any { it.method == Method.RECITED }) Method.RECITED else Method.TAPPED
        }
    val earliest = methodByDate.keys.minOrNull()
        ?: return Progress(currentStreak = 0, totalDaysRead = 0, recitedDays = 0)

    var streak = 0
    var cursor = if (methodByDate.containsKey(today)) today else today.minusDays(1)
    while (!cursor.isBefore(earliest)) {
        when {
            methodByDate.containsKey(cursor) -> streak++
            track.isDueToday(cursor) -> break
            // Not scheduled and not read: a rest day, step over it.
        }
        cursor = cursor.minusDays(1)
    }

    return Progress(
        currentStreak = streak,
        totalDaysRead = methodByDate.size,
        recitedDays = methodByDate.count { it.value == Method.RECITED },
    )
}

/**
 * This track with its derived fields filled in from the log, so every screen that reads
 * `track.currentStreak` or `track.isCompletedToday()` is reading the log, not a stale copy.
 */
fun ReadingTrack.withProgress(logs: Collection<DayLog>, today: LocalDate): ReadingTrack {
    val p = trackProgress(logs, this, today)
    val last = logs.filter { it.trackId == id }.maxOfOrNull { it.date }
    return copy(
        currentStreak = p.currentStreak,
        totalDaysRead = p.totalDaysRead,
        lastCompletedDate = last?.toString(),
    )
}

/** The track's own plan: its daily amount and any weekday exceptions ("half on Fridays"). */
fun ReadingTrack.plan(): ReadingPlan = ReadingPlan(
    defaultUnits = dailyUnits.coerceAtLeast(1),
    weekdayUnits = weekdayUnits.filterValues { it > 0 },
)

/**
 * Today's portion for this track: its position, its plan for that weekday, its direction.
 *
 * The one place a portion is worked out. Home, the reading page, the widget and the
 * notification all call this, so they cannot disagree about what today's portion is — which
 * they did, three ways, before 2026-10-03.
 *
 * A page target in madrasa order is measured out in verses (see [MadrasaOrder]): walking whole
 * pages backwards looped on the pages two sūrahs share, so it is never done that way any more.
 */
fun ReadingTrack.assignmentOn(date: LocalDate): Assignment {
    repeatSurah?.let(SurahIndex::byNumber)?.let { return wholeSurah(it) }
    val verseTarget = customTargetVerses?.takeIf { it > 0 }
    if (verseTarget != null) {
        return verseAssignment(start = startVerseOrPosition(), count = verseTarget, direction = direction)
    }
    if (direction == ReadingDirection.TOWARDS_FATIHAH) {
        val start = startVerseOrPosition()
        val units = plan().unitsOn(date.dayOfWeek)
        return verseAssignment(start = start, count = MadrasaOrder.versesFor(start, units), direction = direction)
    }
    return todaysAssignment(startUnit = positionUnit, plan = plan(), date = date, direction = direction)
}

/**
 * Where a verse portion starts: the track's exact verse if it has one, otherwise the first
 * verse of the half-page its position points at.
 */
fun ReadingTrack.startVerseOrPosition(): Pair<Int, Int> {
    val s = startVerseSurah
    val a = startVerseAyah
    if (s != null && a != null && s in 1..114 && a >= 1 && a <= VerseIndex.versesIn(s)) return s to a
    val page = Mushaf.pageOf(positionUnit)
    val onPage = VerseIndex.versesOn(page)
    val secondHalf = Math.floorMod(positionUnit, Mushaf.UNITS_PER_PAGE) == 1
    return if (secondHalf && onPage.size > 1) onPage[(onPage.size + 1) / 2] else onPage.first()
}

/**
 * Which reminder this track follows on [today].
 *
 * A promise made today wins, for today only: *"in an hour"* means do not ask before then, so
 * it has to beat the track's own reminder as well as the default. Before 2026-10-03 it only
 * beat the default, so on any track with its own reminder "In an hour" did nothing at all.
 * Then the track's own reminder, then the default one.
 */
fun effectiveSchedule(
    track: ReadingTrack,
    commitment: Commitment?,
    fallback: NudgeSchedule,
    today: LocalDate,
): NudgeSchedule =
    commitment?.takeIf { it.appliesOn(today) }?.schedule ?: routineSchedule(track, fallback)

/** The reminder a track follows when nothing was promised: its own, or [fallback], the default. */
fun routineSchedule(track: ReadingTrack, fallback: NudgeSchedule): NudgeSchedule =
    track.reminderScheduleRaw?.let(::decodeSchedule) ?: fallback
