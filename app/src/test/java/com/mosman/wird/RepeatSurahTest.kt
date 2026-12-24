package com.mosman.wird

import com.mosman.wird.data.DayLogStore
import com.mosman.wird.data.TrackDay
import com.mosman.wird.data.WirdStore
import com.mosman.wird.domain.CompanionBrain
import com.mosman.wird.domain.Method
import com.mosman.wird.domain.PickedPosition
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.TrackEditChanges
import com.mosman.wird.domain.amountLabel
import com.mosman.wird.domain.applyTrackEdit
import com.mosman.wird.domain.assignmentOn
import com.mosman.wird.domain.notInPages
import com.mosman.wird.domain.pages
import com.mosman.wird.domain.replyForAll
import com.mosman.wird.domain.title
import com.mosman.wird.domain.withPlanChanges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** A track that reads one sūrah again and again, like Al-Kahf every Friday. */
class RepeatSurahTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val friday = LocalDate.of(2026, 12, 25)
    private val kahf = ReadingTrack(id = "k", name = "Al-Kahf", activeDays = setOf(DayOfWeek.FRIDAY)).repeating(18)

    private fun edit(repeatSurah: Int?, pickedStart: PickedPosition? = null) = TrackEditChanges(
        name = "Al-Kahf",
        type = kahf.type,
        intention = null,
        isCustomTarget = false,
        customTargetVerses = null,
        dailyUnits = 2,
        activeDays = kahf.activeDays,
        direction = ReadingDirection.TOWARDS_FATIHAH,
        pickedStart = pickedStart,
        repeatSurah = repeatSurah,
    )

    @Test
    fun the_portion_is_the_whole_surah_whatever_else_the_track_says() {
        val tracks = listOf(kahf, kahf.copy(direction = ReadingDirection.TOWARDS_FATIHAH, customTargetVerses = 5, dailyUnits = 1))
        tracks.map { it.assignmentOn(friday) }.forEach { portion ->
            assertEquals("Al-Kahf 1–110", portion.title())
            assertEquals((293..304).toList(), portion.pages)
        }
        assertEquals("All of Al-Kahf", kahf.amountLabel())
    }

    @Test
    fun finishing_a_friday_leaves_the_next_one_at_the_beginning() {
        val days = DayLogStore(folder.newFolder())
        val store = WirdStore(FakeSharedPreferences(), days)
        store.addTrack(kahf)
        fun saved() = store.getReadingTracks().first { it.id == "k" }
        val trackDay = TrackDay(store, days)

        trackDay.finish(saved(), saved().assignmentOn(friday), friday, Method.TAPPED, recording = null, startVerse = null)
        assertEquals(18 to 1 to 110, days.coveredVerses(friday, "k"))
        assertEquals("Al-Kahf 1–110", saved().assignmentOn(friday.plusWeeks(1)).title())

        // Changed to Ya-Sin, then the day is taken back: it stays on Ya-Sin.
        val done = saved().assignmentOn(friday)
        store.editTrack("k") { it.repeating(36) }
        trackDay.undo(saved(), done, friday)
        assertNull(days.coveredVerses(friday, "k"))
        assertEquals(36, saved().startVerseSurah)
    }

    @Test
    fun it_is_saved_and_an_older_save_without_it_still_opens() {
        assertEquals(kahf, ReadingTrack.fromJson(kahf.toJson()))
        assertNull(ReadingTrack.fromJson(kahf.toJson().apply { remove("repeatSurah") }).repeatSurah)
    }

    @Test
    fun the_editor_turns_it_on_and_off() {
        val moving = ReadingTrack(id = "m", name = "Reading", positionUnit = 40, startVerseSurah = 2, startVerseAyah = 142)
        val on = applyTrackEdit(moving, edit(repeatSurah = 18, pickedStart = PickedPosition(600, 18 to 60)))
        assertEquals(18 to 1, on.startVerseSurah to on.startVerseAyah)
        assertEquals(293, on.pageNumber)

        val off = applyTrackEdit(on, edit(repeatSurah = null))
        assertNull(off.repeatSurah)
        assertEquals("it carries on from where it was", 293, off.pageNumber)
    }

    @Test
    fun picking_another_place_repeats_the_surah_there() {
        val moved = kahf.movedTo(PickedPosition(unit = 880, verse = 36 to 20))
        assertEquals(36, moved.repeatSurah)
        assertEquals("Ya-Sin 1–83", moved.assignmentOn(friday).title())
    }

    @Test
    fun the_companion_asks_before_turning_it_into_pages() {
        val afternoon = LocalTime.of(14, 0)
        val asked = CompanionBrain.understandAll("two pages a day", afternoon)
        assertEquals(kahf, kahf.withPlanChanges(asked))
        val reply = replyForAll(asked, null, "", notInPages = kahf.notInPages)
        assertTrue(reply, reply.startsWith("This track repeats Al-Kahf, so I left it as it is."))

        val switched = kahf.withPlanChanges(CompanionBrain.understandAll("switch to 2 pages a day", afternoon))
        assertNull(switched.repeatSurah)
        assertEquals(4, switched.dailyUnits)
    }
}
