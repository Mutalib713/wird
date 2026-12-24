package com.mosman.wird.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/*
 * When one track should next remind. The scheduler asks this for every track and sets an alarm
 * for the earliest answer.
 */

/** [isFallback] means the chosen prayer could not be worked out, so a fixed hour stands in. */
data class TrackReminder(val time: ZonedDateTime, val isFallback: Boolean)

/**
 * The next reminder for [track], or null when there is none to set.
 *
 * Three things decide it, in this order:
 *  1. **Finished today, or "Not today":** nothing more today. [declinedOn] is the day the reader
 *     said it. Without it a repeating reminder asked again 45 minutes after being told no.
 *  2. **A promise** ("in an hour"): one moment, used once. See [promisedMoment].
 *  3. **The routine:** the track's own reminder, or the default one.
 */
fun nextTrackReminder(
    track: ReadingTrack,
    promise: Commitment?,
    routine: NudgeSchedule,
    now: ZonedDateTime,
    place: Coordinates?,
    away: AwayPeriod?,
    declinedOn: LocalDate?,
    fallbackTime: LocalTime,
): TrackReminder? {
    val today = now.toLocalDate()
    val quietToday = track.isCompletedToday(today) || declinedOn == today

    if (!quietToday) {
        promise?.promisedMoment(now, place, fallbackTime)
            ?.takeIf { it.time.isAfter(now) }
            ?.takeIf { away == null || it.time.toLocalDate() !in away }
            ?.takeIf { track.isDueToday(it.time.toLocalDate()) }
            ?.let { return it }
    }

    if (routine is NudgeSchedule.Off) return null
    val from = if (quietToday) today.plusDays(1).atStartOfDay(now.zone) else now
    nextReminderOnDueDay(track, routine, from, place, away)
        ?.let { return TrackReminder(it, isFallback = false) }
    return nextReminderOnDueDay(track, NudgeSchedule.AtClockTime(fallbackTime), from, null, away)
        ?.let { TrackReminder(it, isFallback = true) }
}

/**
 * The one moment a promise named, worked out from when it was made.
 *
 * ⚠ **It used to be treated as a schedule.** "In an hour" at 3 pm became "every day at 4 pm": once
 * 4 pm had passed, tomorrow's reminder was also set for 4 pm instead of the usual time.
 *
 * Null when the moment falls on another day, such as "after Isha" said near midnight. The routine
 * covers that day. A promise that only crosses midnight ("in an hour" at 23:50) still counts.
 */
private fun Commitment.promisedMoment(
    now: ZonedDateTime,
    place: Coordinates?,
    fallbackTime: LocalTime,
): TrackReminder? {
    val asked = schedule ?: return null
    if (asked is NudgeSchedule.Off) return null
    val made = madeAt.atZone(now.zone)
    val moment = asked.nextAfter(made, place)?.let { TrackReminder(it, isFallback = false) }
        ?: NudgeSchedule.AtClockTime(fallbackTime).nextAfter(made, null)?.let { TrackReminder(it, isFallback = true) }
        ?: return null
    val sameDay = moment.time.toLocalDate() == made.toLocalDate()
    return moment.takeIf { sameDay || Duration.between(made, it.time) <= JUST_PAST_MIDNIGHT }
}

private val JUST_PAST_MIDNIGHT: Duration = Duration.ofHours(3)
