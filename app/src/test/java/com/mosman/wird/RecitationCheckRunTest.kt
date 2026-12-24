package com.mosman.wird

import com.mosman.wird.audio.AbortableRun
import com.mosman.wird.data.DayLogStore
import com.mosman.wird.domain.Method
import com.mosman.wird.domain.QuranSearch
import com.mosman.wird.domain.checkRecitation
import com.mosman.wird.domain.foldArabic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/** Stopping a recitation check, and where its marks are kept. */
class RecitationCheckRunTest {

    @get:Rule
    val folder = TemporaryFolder()

    /** Stands in for Whisper: blocks its thread, and only the abort flag can stop it. */
    private class FakeWhisper {
        val abort = AtomicBoolean(false)
        val running = AtomicInteger(0)
        var mostAtOnce = 0
        val started = CountDownLatch(1)

        fun listen(maxMillis: Long): String {
            mostAtOnce = maxOf(mostAtOnce, running.incrementAndGet())
            started.countDown()
            val until = System.nanoTime() + maxMillis * 1_000_000
            while (!abort.get() && System.nanoTime() < until) Thread.sleep(2)
            running.decrementAndGet()
            return if (abort.get()) "stopped" else "finished"
        }
    }

    @Test
    fun the_time_limit_really_stops_the_work() = runBlocking {
        val whisper = FakeWhisper()
        val run = AbortableRun(whisper.abort::set)
        val began = System.nanoTime()
        val heard = withTimeoutOrNull(50) {
            run.run { withContext(Dispatchers.Default) { whisper.listen(maxMillis = 10_000) } }
        }
        assertNull(heard)
        assertEquals(0, whisper.running.get())
        assertTrue("gave up in well under the ten seconds it wanted", System.nanoTime() - began < 5_000_000_000)
    }

    @Test
    fun a_new_check_stops_the_old_one_and_runs_alone() = runBlocking {
        val whisper = FakeWhisper()
        val run = AbortableRun(whisper.abort::set)
        val first = launch(Dispatchers.Default) { run.run { whisper.listen(maxMillis = 10_000) } }
        assertTrue(whisper.started.await(5, TimeUnit.SECONDS))
        first.cancelAndJoin()
        val second = run.run { withContext(Dispatchers.Default) { whisper.listen(maxMillis = 20) } }
        assertEquals("the old stop must not carry over", "finished", second)
        assertEquals(1, whisper.mostAtOnce)
    }

    @Test
    fun marks_belong_to_one_track_and_one_day_and_survive_a_restart() {
        val dir = folder.newFolder()
        val day = LocalDate.of(2026, 10, 12)
        val store = DayLogStore(dir)
        store.markDone(day, Method.RECITED, audio = File("a.m4a"), trackId = "one")
        store.markDone(day, Method.TAPPED, trackId = "two")
        store.saveCheck(day, "one", "heard words", setOf("18:10", "18:11"))

        val afterRestart = DayLogStore(dir)
        assertEquals(setOf("18:10", "18:11"), afterRestart.reviewFor(day, "one"))
        assertEquals("heard words", afterRestart.transcriptionFor(day, "one"))
        assertTrue(afterRestart.reviewFor(day, "two").isEmpty())
        assertTrue(afterRestart.reviewFor(day.plusDays(1), "one").isEmpty())
    }

    @Test
    fun a_new_recording_drops_the_old_ones_marks() {
        val day = LocalDate.of(2026, 10, 12)
        val store = DayLogStore(folder.newFolder())
        store.markDone(day, Method.RECITED, audio = File("a.m4a"), trackId = "one")
        store.saveCheck(day, "one", "old words", setOf("18:10"))
        store.markDone(day, Method.TAPPED, trackId = "one")
        assertEquals("tapping again changes nothing", setOf("18:10"), store.reviewFor(day, "one"))
        store.markDone(day, Method.RECITED, audio = File("a.m4a"), trackId = "one")
        assertTrue(store.reviewFor(day, "one").isEmpty())
        assertNull(store.transcriptionFor(day, "one"))
    }

    @Test
    fun hamza_seats_do_not_make_a_word_different() {
        // The page writes يؤمنون and أولئك; a speech model may leave the hamza out.
        assertEquals(foldArabic("يومنون"), foldArabic("يُؤْمِنُونَ"))
        assertEquals(foldArabic("اوليك"), foldArabic("أُولَئِكَ"))
        assertEquals("search and the check agree", QuranSearch.foldArabic("أُولَئِكَ").text, foldArabic("أُولَئِكَ"))
        val page = listOf("2:4" to "وَالَّذِينَ", "2:4" to "يُؤْمِنُونَ", "2:4" to "بِمَا")
        assertTrue(checkRecitation(page, "والذين يومنون بما").problems.isEmpty())
    }
}
