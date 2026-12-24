package com.mosman.wird

import com.mosman.wird.domain.AwayPeriod
import com.mosman.wird.domain.Commitment
import com.mosman.wird.domain.Coordinates
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.Prayer
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.TrackReminder
import com.mosman.wird.domain.nextTrackReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** When a track next reminds: promises, refusals, finished days and the usual routine. */
class TrackReminderTest {

    private val zone = ZoneId.of("Africa/Accra")
    private val accra = Coordinates(5.6037, -0.1870)
    private val monday = LocalDate.of(2026, 10, 12)
    private val daily = ReadingTrack(id = "daily", name = "Daily Reading")
    private val eightPm = NudgeSchedule.AtClockTime(LocalTime.of(20, 0))

    private fun next(
        now: LocalDateTime,
        track: ReadingTrack = daily,
        promise: Commitment? = null,
        routine: NudgeSchedule = eightPm,
        place: Coordinates? = null,
        away: AwayPeriod? = null,
        declinedOn: LocalDate? = null,
    ): TrackReminder? = nextTrackReminder(
        track, promise, routine, now.atZone(zone), place, away, declinedOn, LocalTime.of(20, 0),
    )

    private fun inAnHour(madeAt: LocalDateTime): Commitment {
        val at = madeAt.plusHours(1).toLocalTime()
        return Commitment("in 1 hour", madeAt, NudgeSchedule.AtClockTime(at))
    }

    @Test
    fun a_promise_is_kept_today() {
        val promise = inAnHour(monday.atTime(15, 0))
        assertEquals(monday.atTime(16, 0), next(monday.atTime(15, 5), promise = promise)?.time?.toLocalDateTime())
    }

    @Test
    fun once_the_promise_has_passed_the_routine_is_back() {
        val promise = inAnHour(monday.atTime(15, 0))
        assertEquals(monday.atTime(20, 0), next(monday.atTime(16, 0), promise = promise)?.time?.toLocalDateTime())
    }

    @Test
    fun a_promise_does_not_move_tomorrows_reminder() {
        // Promised 9 pm, asked at 9 pm. Tomorrow is back to 8 pm, not 9 pm.
        val promise = inAnHour(monday.atTime(20, 0))
        assertEquals(
            monday.plusDays(1).atTime(20, 0),
            next(monday.atTime(21, 0), promise = promise)?.time?.toLocalDateTime(),
        )
    }

    @Test
    fun a_promise_on_a_finished_day_does_not_move_tomorrow_either() {
        val done = daily.copy(lastCompletedDate = monday.toString())
        val promise = inAnHour(monday.atTime(15, 0))
        assertEquals(
            monday.plusDays(1).atTime(20, 0),
            next(monday.atTime(15, 5), track = done, promise = promise)?.time?.toLocalDateTime(),
        )
    }

    @Test
    fun a_promise_made_just_before_midnight_still_arrives() {
        val promise = inAnHour(monday.atTime(23, 50))
        val expected = monday.plusDays(1).atTime(0, 50)
        assertEquals(expected, next(monday.atTime(23, 55), promise = promise)?.time?.toLocalDateTime())
        assertEquals(expected, next(monday.plusDays(1).atTime(0, 10), promise = promise)?.time?.toLocalDateTime())
    }

    @Test
    fun after_isha_said_when_isha_has_gone_leaves_tomorrow_alone() {
        val promise = Commitment("after Isha", monday.atTime(22, 0), NudgeSchedule.AfterPrayer(Prayer.ISHA, 30))
        val routine = NudgeSchedule.AfterPrayer(Prayer.MAGHRIB, 30)
        assertEquals(
            next(monday.atTime(22, 1), routine = routine, place = accra),
            next(monday.atTime(22, 1), promise = promise, routine = routine, place = accra),
        )
    }

    @Test
    fun a_promise_works_even_when_the_routine_is_off() {
        val promise = inAnHour(monday.atTime(15, 0))
        assertEquals(
            monday.atTime(16, 0),
            next(monday.atTime(15, 5), promise = promise, routine = NudgeSchedule.Off)?.time?.toLocalDateTime(),
        )
        assertNull(next(monday.atTime(16, 5), promise = promise, routine = NudgeSchedule.Off))
    }

    @Test
    fun not_today_silences_a_repeating_reminder_until_tomorrow() {
        val every45 = NudgeSchedule.AtClockTime(LocalTime.of(14, 0), repeatIntervalMinutes = 45)
        assertEquals(
            "before saying no it asks again after 45 minutes",
            monday.atTime(14, 45),
            next(monday.atTime(14, 5), routine = every45)?.time?.toLocalDateTime(),
        )
        assertEquals(
            monday.plusDays(1).atTime(14, 0),
            next(monday.atTime(14, 5), routine = every45, declinedOn = monday)?.time?.toLocalDateTime(),
        )
    }

    @Test
    fun yesterdays_not_today_changes_nothing() {
        assertEquals(
            monday.atTime(20, 0),
            next(monday.atTime(9, 0), declinedOn = monday.minusDays(1))?.time?.toLocalDateTime(),
        )
    }

    @Test
    fun a_promise_inside_an_away_stretch_is_dropped() {
        val away = AwayPeriod(monday, monday.plusDays(2))
        val promise = inAnHour(monday.atTime(15, 0))
        assertEquals(
            monday.plusDays(3).atTime(20, 0),
            next(monday.atTime(15, 5), promise = promise, away = away)?.time?.toLocalDateTime(),
        )
    }

    @Test
    fun rest_days_are_still_stepped_over() {
        val monThu = daily.copy(activeDays = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY))
        assertEquals(
            monday.plusDays(3).atTime(20, 0),
            next(monday.atTime(21, 0), track = monThu)?.time?.toLocalDateTime(),
        )
    }

    @Test
    fun a_prayer_without_a_location_uses_the_fixed_hour_and_says_so() {
        val routine = NudgeSchedule.AfterPrayer(Prayer.MAGHRIB, 30)
        val withoutPlace = next(monday.atTime(9, 0), routine = routine)!!
        assertEquals(monday.atTime(20, 0), withoutPlace.time.toLocalDateTime())
        assertTrue(withoutPlace.isFallback)
        assertFalse("a clock time needs no location", next(monday.atTime(9, 0))!!.isFallback)
    }
}
