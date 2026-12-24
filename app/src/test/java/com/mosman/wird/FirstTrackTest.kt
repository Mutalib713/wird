package com.mosman.wird

import com.mosman.wird.domain.DailyAmount
import com.mosman.wird.domain.FirstTrack
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.Prayer
import com.mosman.wird.domain.Question
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.RemindBy
import com.mosman.wird.domain.StartBy
import com.mosman.wird.domain.TrackType
import com.mosman.wird.domain.spanLabel
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The answers to the first-time questions: what they mean, and the track they make. */
class FirstTrackTest {

    private val existing = ReadingTrack(id = "keep-me", name = "Old name")
    private val thursday = LocalDate.of(2026, 12, 24)

    @Test
    fun `the defaults are usable as they are`() {
        val answers = FirstTrack()
        Question.entries.forEach { assertNull("$it", answers.problemWith(it)) }

        val track = answers.onto(existing)
        assertEquals("keep-me", track.id)
        assertEquals("Daily Qur'an", track.name)
        assertEquals(2, track.dailyUnits)
        assertEquals(ReadingDirection.TOWARDS_FATIHAH, track.direction)
        assertEquals(604, answers.startPage)
        assertEquals(114 to 1, track.startVerseSurah to track.startVerseAyah)
        assertEquals(NudgeSchedule.AfterPrayer(Prayer.MAGHRIB, 30), answers.reminder())
    }

    @Test
    fun `changing the order suggests a start, but never replaces one that was picked`() {
        val forward = FirstTrack().withDirection(ReadingDirection.TOWARDS_NAS)
        assertEquals(1, forward.surah)
        assertEquals(1, forward.startPage)
        assertEquals(114, forward.withDirection(ReadingDirection.TOWARDS_FATIHAH).surah)

        val picked = FirstTrack(surah = 36, startChosen = true).withDirection(ReadingDirection.TOWARDS_NAS)
        assertEquals(36, picked.surah)
    }

    @Test
    fun `a start can be a surah, a page or one verse`() {
        val alKahf = FirstTrack(surah = 18)
        assertEquals(293, alKahf.startPage)
        assertEquals("Al-Kahf, verse 1", alKahf.startLabel())

        assertEquals(50, FirstTrack(startBy = StartBy.PAGE, page = 50).startPage)

        val kursi = FirstTrack(startBy = StartBy.VERSE, surah = 2, ayah = 255)
        assertEquals(42, kursi.startPage)
        assertEquals("Al-Baqarah, verse 255", kursi.startLabel())
        assertEquals(255, kursi.onto(existing).startVerseAyah)
    }

    @Test
    fun `a page or verse that doesn't exist stops the question instead of crashing it`() {
        listOf(null, 0, 605).forEach { page ->
            val answers = FirstTrack(startBy = StartBy.PAGE, page = page)
            assertNull(answers.start)
            assertEquals("", answers.startLabel())
            assertNotNull(answers.problemWith(Question.START))
            // The line under the progress bar is drawn while someone is still typing.
            answers.saidBefore(Question.REVIEW)
        }
        listOf(null, 0, 8).forEach {
            assertNotNull(FirstTrack(startBy = StartBy.VERSE, surah = 1, ayah = it).problemWith(Question.START))
        }
    }

    @Test
    fun `unfinished answers say what is missing`() {
        assertNotNull(FirstTrack(everyDay = false).problemWith(Question.DAYS))
        assertNotNull(FirstTrack(amount = DailyAmount.VERSES, verses = null).problemWith(Question.AMOUNT))
        assertNotNull(FirstTrack(amount = DailyAmount.VERSES, verses = 0).problemWith(Question.AMOUNT))
        assertNotNull(FirstTrack(intention = " ").problemWith(Question.INTENTION))
        assertNotNull(FirstTrack(prayers = emptySet()).problemWith(Question.REMINDER))
        assertNotNull(FirstTrack(remindBy = RemindBy.CLOCK, repeat = 4).problemWith(Question.REMINDER))
        assertNull(FirstTrack(remindBy = RemindBy.CLOCK, repeat = 0).problemWith(Question.REMINDER))
        // An empty number is only a problem for the amount it belongs to.
        assertNull(FirstTrack(amount = DailyAmount.ONE, verses = null).problemWith(Question.AMOUNT))
    }

    @Test
    fun `the pace counts only the days that were picked`() {
        assertEquals("about 20 months", FirstTrack().paceFor(DailyAmount.ONE))
        val weekend = FirstTrack(everyDay = false, days = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
        assertEquals("about 5 years and 9 months", weekend.paceFor(DailyAmount.ONE))
        assertNull(FirstTrack(everyDay = false).paceFor(DailyAmount.ONE))
        assertNull(FirstTrack(verses = null).paceFor(DailyAmount.VERSES))
    }

    @Test
    fun `a span never says twelve months over`() {
        assertEquals("about 30 days", spanLabel(30.0))
        assertEquals("about 3 years", spanLabel(30.44 * 35.6))
        assertEquals("about 2 years and 1 month", spanLabel(30.44 * 25))
        (1..4000).forEach { assertFalse(spanLabel(it.toDouble()).endsWith(" and 12 months")) }
    }

    @Test
    fun `every kind of reminder becomes the matching schedule`() {
        assertEquals(NudgeSchedule.Off, FirstTrack(remindBy = RemindBy.OFF).reminder())
        val at = LocalTime.of(5, 45)
        assertEquals(NudgeSchedule.AtClockTime(at, 45), FirstTrack(remindBy = RemindBy.CLOCK, time = at, repeat = 45).reminder())
        val two = setOf(Prayer.FAJR, Prayer.ISHA)
        assertEquals(NudgeSchedule.AfterPrayers(two, 10), FirstTrack(prayers = two, minutesAfter = 10).reminder())
    }

    @Test
    fun `the answers end up on the track`() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)
        val track = FirstTrack(
            name = "  Hifz ", type = TrackType.HIFZ, everyDay = false, days = days,
            amount = DailyAmount.VERSES, verses = 5, intention = " For my mother ",
        ).onto(existing)
        assertEquals("Hifz", track.name)
        assertEquals(TrackType.HIFZ, track.type)
        assertEquals(days, track.activeDays)
        assertEquals(5, track.customTargetVerses)
        assertEquals("For my mother", track.intention)
        // Choosing pages again must clear the verse target, or the portion stays in verses.
        assertNull(FirstTrack().onto(track).customTargetVerses)
        // Days left ticked behind "Every day" don't count.
        assertTrue(FirstTrack(everyDay = true, days = days).onto(existing).activeDays.isEmpty())
    }

    @Test
    fun `a track that isn't due today says which day is first`() {
        assertEquals(thursday, FirstTrack().firstDay(thursday))
        val sundays = FirstTrack(everyDay = false, days = setOf(DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 12, 27), sundays.firstDay(thursday))
        assertTrue(sundays.firstPortion(thursday).startsWith("Page 604: "))
    }

    @Test
    fun `the answers survive the phone closing the app in the middle`() {
        val answers = FirstTrack(name = "Hifz", days = setOf(DayOfWeek.FRIDAY), prayers = setOf(Prayer.ASR), page = null)
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).writeObject(answers) }.toByteArray()
        assertEquals(answers, ObjectInputStream(ByteArrayInputStream(bytes)).readObject())
    }
}
