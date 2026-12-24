package com.mosman.wird

import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.ReadingDirection
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.amountLabel
import com.mosman.wird.domain.assignPortion
import com.mosman.wird.domain.daysLabel
import com.mosman.wird.domain.doneTodayLabel
import com.mosman.wird.domain.estimatedMinutes
import com.mosman.wird.domain.reminderText
import com.mosman.wird.domain.title
import com.mosman.wird.domain.verseAssignment
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

/** How a portion and a track are described on Home, the track cards and the reminder. */
class PortionLabelsTest {

    private fun pages(from: Int, units: Int) = assignPortion((from - 1) * Mushaf.UNITS_PER_PAGE, units)

    @Test
    fun one_surah_is_a_plain_range() {
        assertEquals("Al-Fatihah 1–7", pages(1, 2).title())
        assertEquals("Al-Kahf 10", verseAssignment(18 to 10, 1, ReadingDirection.TOWARDS_NAS).title())
    }

    @Test
    fun a_portion_across_surahs_names_both() {
        // Al-Ikhlas has 4 ayahs, Al-Falaq 5, An-Nas 6. This used to read "Al-Ikhlas 1–6".
        assertEquals("Al-Ikhlas 1 – An-Nas 6", pages(604, 2).title())
        assertEquals("Al-Ikhlas 1 – Al-Falaq 5", verseAssignment(112 to 1, 9, ReadingDirection.TOWARDS_NAS).title())
    }

    @Test
    fun madrasa_order_reads_from_the_later_surah_to_the_earlier() {
        assertEquals("An-Nas 1 – Al-Falaq 5", verseAssignment(114 to 1, 11, ReadingDirection.TOWARDS_FATIHAH).title())
    }

    @Test
    fun the_starting_ayah_is_respected() {
        // Ya-Sin begins partway down page 440.
        assertEquals("Ya-Sin 1", pages(440, 2).title(startVerse = 36 to 1).substringBefore('–'))
    }

    @Test
    fun the_last_page_can_run_into_the_first() {
        assertEquals("Al-Ikhlas 1 – Al-Fatihah 7", pages(604, 4).title())
    }

    @Test
    fun amounts_say_what_is_really_read() {
        assertEquals("Half a page", pages(50, 1).amountLabel())
        assertEquals("One page", pages(50, 2).amountLabel())
        assertEquals("3 pages", pages(604, 6).amountLabel())
        assertEquals("1 verse", verseAssignment(18 to 1, 1, ReadingDirection.TOWARDS_NAS).amountLabel())
    }

    @Test
    fun minutes_follow_the_amount() {
        assertEquals(4, pages(50, 2).estimatedMinutes())
        assertEquals(12, pages(604, 6).estimatedMinutes())
        assertEquals("a few short ayahs is not two whole pages", 1, verseAssignment(112 to 1, 3, ReadingDirection.TOWARDS_NAS).estimatedMinutes())
    }

    @Test
    fun a_track_card_shows_its_own_days_and_target() {
        val track = ReadingTrack(id = "t", name = "T")
        assertEquals("one page" to "Every day", track.amountLabel() to track.daysLabel())
        val weekend = track.copy(
            customTargetVerses = 10,
            activeDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
        )
        assertEquals("10 verses" to "Sat–Sun", weekend.amountLabel() to weekend.daysLabel())
    }

    @Test
    fun the_reminder_names_the_whole_portion() {
        val twoPages = ReadingTrack(id = "t", name = "T", positionUnit = 603 * Mushaf.UNITS_PER_PAGE, dailyUnits = 2)
        val day = LocalDate.of(2026, 10, 12)
        assertEquals("Time to recite Al-Ikhlas 1 – An-Nas 6 · Page 604", twoPages.reminderText(day))
        assertEquals(
            "Time to recite Al-Kahf 10–12 · Page 294",
            twoPages.copy(customTargetVerses = 3, startVerseSurah = 18, startVerseAyah = 10).reminderText(day),
        )
    }

    @Test
    fun the_done_line_counts_only_due_tracks() {
        assertEquals("Nothing due today", doneTodayLabel(0, 0))
        assertEquals("0 of 1 track done today", doneTodayLabel(0, 1))
        assertEquals("1 of 2 tracks done today", doneTodayLabel(1, 2))
    }
}
