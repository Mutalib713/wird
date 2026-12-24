package com.mosman.wird.nudge

import android.content.Context
import android.util.Log
import com.mosman.wird.data.PlaceSource
import com.mosman.wird.data.Where
import com.mosman.wird.data.WirdStore
import com.mosman.wird.domain.nextTrackReminder
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * What happened when we last tried to set the reminder.
 *
 * A sealed result rather than a boolean because the interesting cases are the awkward
 * ones, and the settings screen has to be able to say which happened. "It didn't work" is
 * the sort of silence that makes people think the app is broken — see the exact-alarm
 * handling this mirrors.
 */
sealed interface Armed {

    /** Set, and for the reason the reader asked for. */
    data class At(
        val time: ZonedDateTime,
        val exact: Boolean,
        /** Null for a clock-time reminder on a phone whose place is unknown: it needs none. */
        val source: PlaceSource?,
    ) : Armed

    /**
     * Set, but not the way they asked.
     *
     * Either we do not know where the phone is, or the chosen prayer has no time at this
     * latitude this week. Either way a fixed hour is used instead, and the screen says so.
     */
    data class AtFallback(val time: ZonedDateTime, val exact: Boolean) : Armed

    /** Switched off by the reader. Nothing pending. */
    data object OffByChoice : Armed
}

/** Whether the reminder follows a guess at where the phone is, or nothing at all. */
fun Armed?.placeIsGuessed(): Boolean = when (this) {
    is Armed.AtFallback -> true
    is Armed.At -> source == PlaceSource.TIMEZONE
    else -> false
}

/**
 * Works out when the next reminder is due and sets it.
 *
 * **This is the piece task 3 never had.** Task 3 proved the alarm plumbing works using a
 * temporary button that fired the nudge fifteen seconds later, and that button was
 * removed during the task 4/5 rewrite. From then until now nothing in the app scheduled
 * anything — the machinery was real and idle. `arm` is what actually makes it a daily
 * reminder.
 *
 * It is called from three places, deliberately overlapping, because a reminder that
 * silently stops is worse than no reminder:
 *  - every time the app opens
 *  - after each nudge fires, to set tomorrow's
 *  - after a reboot, which wipes every alarm the phone had
 */
object NudgeScheduler {

    /**
     * Used when "after Maghrib" cannot be honoured.
     *
     * Eight in the evening: past sunset everywhere in the tropics all year, and a
     * defensible evening hour anywhere else. It is a stand-in, never a silent default —
     * whenever this is used the app says that it is being used.
     */
    val FALLBACK_TIME: LocalTime = LocalTime.of(20, 0)

    fun arm(context: Context, now: ZonedDateTime = ZonedDateTime.now()): Armed {
        val store = WirdStore(context)
        val today = now.toLocalDate()
        val away = store.away?.takeIf { !it.isPast(today) }
        val place = Where.best(context)
        val tracks = store.getReadingTracks().filter { !it.isFrozen }

        // Promises, "Not today", finished days and away days are all weighed in nextTrackReminder.
        val candidates = tracks.mapNotNull { track ->
            nextTrackReminder(
                track = track,
                promise = store.commitmentFor(track.id),
                routine = store.routineFor(track),
                now = now,
                place = place?.coordinates,
                away = away,
                declinedOn = store.declinedOn(track.id),
                fallbackTime = FALLBACK_TIME,
            )?.let { track to it }
        }

        val soonest = candidates.minByOrNull { (_, reminder) -> reminder.time }
        if (soonest == null) {
            Nudge.cancel(context)
            Log.i(NudgeReceiver.TAG, "no upcoming track reminders scheduled")
            return Armed.OffByChoice
        }
        val (firstTrack, earliest) = soonest

        // **Every track due in that same minute rides on this one alarm.** Only one alarm is
        // ever armed, so two tracks reminding at, say, 8 pm used to give one notification: by
        // the time it re-armed, the other's 8 pm was in the past and moved to tomorrow.
        val sameMinute = candidates
            .filter { (_, r) -> java.time.Duration.between(earliest.time, r.time).abs().toMinutes() < 1 }
            .map { (track, _) -> track.id }
            .distinct()
        val exact = Nudge.schedule(
            context = context,
            triggerAtMillis = earliest.time.toInstant().toEpochMilli(),
            trackId = firstTrack.id,
            trackName = firstTrack.name,
            trackIds = sameMinute,
        )
        store.lastArmedFor = earliest.time.toLocalDateTime()

        Log.i(
            NudgeReceiver.TAG,
            "next nudge for track '${firstTrack.name}' at ${earliest.time} (exact=$exact, fallback=${earliest.isFallback})",
        )

        return if (earliest.isFallback) {
            Armed.AtFallback(earliest.time, exact)
        } else {
            Armed.At(earliest.time, exact, place?.source)
        }
    }
}
