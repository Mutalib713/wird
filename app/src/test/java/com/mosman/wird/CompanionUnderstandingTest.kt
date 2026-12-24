package com.mosman.wird

import com.mosman.wird.domain.CompanionAction
import com.mosman.wird.domain.CompanionBrain
import com.mosman.wird.domain.NudgeSchedule
import com.mosman.wird.domain.Prayer
import com.mosman.wird.domain.ReadingTrack
import com.mosman.wird.domain.notInPages
import com.mosman.wird.domain.replyForAll
import com.mosman.wird.domain.surahNamedIn
import com.mosman.wird.domain.verseAnswered
import com.mosman.wird.domain.withPlanChanges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

/** What the Companion makes of real sentences, with a verse open on the page. */
class CompanionUnderstandingTest {

    private val afternoon = LocalTime.of(15, 0)

    /** As the app calls it: today's page starts at Al-Kahf 10. */
    private fun said(sentence: String) =
        CompanionBrain.understand(sentence, afternoon, defaultSurah = 18, defaultAyah = 10)

    // ---- sūrah names ----

    @Test
    fun a_short_name_is_not_found_inside_another_word() {
        assertNull(surahNamedIn("it's a disaster"))
        assertNull(surahNamedIn("i was satisfied and happy"))
        assertEquals("Sad", surahNamedIn("open sad")?.name)
    }

    @Test
    fun names_are_found_however_they_are_spelled() {
        val spellings = mapOf(
            "open fatiha" to 1, "Al-Fātiḥah" to 1, "go to al fatihah" to 1,
            "ali imran" to 3, "al maidah" to 5, "open ya sin" to 36, "yaseen or yasin" to 36,
            "open Ṣād" to 38, "nuh" to 71, "al-mu'minun" to 23, "open nas" to 114, "an-nas" to 114,
            "ash shams" to 91,
        )
        spellings.forEach { (typed, number) -> assertEquals(typed, number, surahNamedIn(typed)?.number) }
    }

    @Test
    fun every_surah_is_found_by_its_own_name() {
        com.mosman.wird.domain.SurahIndex.all.forEach { assertEquals(it, surahNamedIn("open ${it.name}")) }
    }

    // ---- times before tafsir ----

    @Test
    fun a_time_wins_over_a_tafsir_word() {
        assertEquals(NudgeSchedule.AtClockTime(LocalTime.of(21, 0)), (said("I want to reflect at 9 pm") as CompanionAction.CommitTo).schedule)
        assertEquals(NudgeSchedule.AfterPrayer(Prayer.ISHA, 30), (said("what is good is to read after isha") as CompanionAction.CommitTo).schedule)
        assertTrue(said("remind me to reflect in 2 hours") is CompanionAction.CommitTo)
    }

    @Test
    fun a_prayer_name_inside_a_surah_name_is_not_a_time() {
        assertEquals(CompanionAction.ExplainVerse(110, null), said("what does an-nasr mean"))
        assertEquals(CompanionAction.ExplainVerse(89, null), said("what does al-fajr mean"))
        assertTrue(said("an-nasr") is CompanionAction.NotUnderstood)
    }

    @Test
    fun a_question_about_something_else_is_not_answered_with_todays_verse() {
        listOf(
            "What does the Qur'an say about patience?",
            "What does the Qur'an say about Jesus?",
            "what is the weather",
            "I want to reflect more",
        ).forEach { assertTrue(it, said(it) is CompanionAction.NotUnderstood) }
        val reply = replyForAll(listOf(said("What does the Qur'an say about patience?")), null, "")
        assertTrue(reply, reply.startsWith("I can't answer open questions yet"))
    }

    @Test
    fun a_question_about_the_app_is_not_called_an_open_question() {
        val reply = replyForAll(listOf(said("Can you move my reminder?")), null, "")
        assertTrue(reply, reply.startsWith("I didn't catch that"))
    }

    @Test
    fun wanting_more_changes_the_plan_only_when_it_is_about_reading() {
        listOf("I want to read more", "I want more", "I'd like it a bit longer", "make it longer")
            .forEach { assertEquals(it, CompanionAction.ChangePlan(4), said(it)) }
        listOf("I want to know more", "I want to read more about patience", "I want more information")
            .forEach { assertTrue(it, said(it) is CompanionAction.NotUnderstood) }
    }

    @Test
    fun a_question_about_the_open_verse_still_is() {
        listOf("Explain this ayah", "Tafsir & Translation", "what does this verse mean", "what does it mean")
            .forEach { assertEquals(it, CompanionAction.ExplainVerse(18, 10), said(it)) }
        assertEquals(CompanionAction.ExplainVerse(2, 255), said("what does 2:255 mean"))
        // The first-time screens show this question, and "ayat" used to mean the verse on the open page.
        assertEquals(CompanionAction.ExplainVerse(2, 255), said("What does Ayat al-Kursi mean?"))
        assertEquals(CompanionAction.ExplainVerse(2, 255), said("explain ayatul kursiy"))
        assertEquals(CompanionAction.ExplainVerse(18, 5), said("verse 5"))
    }

    @Test
    fun the_verse_in_an_answer_can_be_opened() {
        assertEquals(18 to 10, verseAnswered("Al-Kahf 18:10\n\n\"…\"\n\n— Translation: Saheeh International"))
        assertNull(verseAnswered("Alright. I'll ask again at 21:00."))
        assertNull(verseAnswered("Al-Kahf (The Cave) has 110 verses."))
    }

    // ---- plan changes on a track that counts verses ----

    private val tenVerses = ReadingTrack(id = "v", name = "Verses", customTargetVerses = 10)

    @Test
    fun pages_do_not_quietly_fail_on_a_verse_track() {
        val asked = listOf(said("two pages a day"))
        assertEquals("nothing changes until they say switch", tenVerses, tenVerses.withPlanChanges(asked))
        val reply = replyForAll(asked, null, "", notInPages = tenVerses.notInPages)
        assertTrue(reply, reply.contains("10 a day") && reply.contains("switch to 2 pages a day"))
        assertFalse(reply, reply.contains("from now on"))
    }

    @Test
    fun saying_switch_moves_it_to_pages() {
        val asked = CompanionBrain.understandAll("switch to 2 pages a day, half on fridays", afternoon)
        val changed = tenVerses.withPlanChanges(asked)
        assertNull(changed.customTargetVerses)
        assertEquals(4, changed.dailyUnits)
        assertEquals(mapOf(DayOfWeek.FRIDAY to 1), changed.weekdayUnits)
        assertEquals("2 pages a day from now on. Fridays are half a page now.", replyForAll(asked, null, "", notInPages = tenVerses.notInPages))
    }

    @Test
    fun a_page_track_changes_as_before() {
        val pages = ReadingTrack(id = "p", name = "Pages", weekdayUnits = mapOf(DayOfWeek.FRIDAY to 1))
        val changed = pages.withPlanChanges(
            listOf(CompanionAction.ChangePlan(4), CompanionAction.ChangeDayPlan(DayOfWeek.FRIDAY, null)),
        )
        assertEquals(4, changed.dailyUnits)
        assertTrue(changed.weekdayUnits.isEmpty())
    }
}
