package com.mosman.wird.ui

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mosman.wird.audio.AudioQuality
import com.mosman.wird.audio.AudioState
import com.mosman.wird.audio.ListenPress
import com.mosman.wird.audio.PortionAudio
import com.mosman.wird.audio.costsData
import com.mosman.wird.audio.listenPress
import com.mosman.wird.data.WirdStore
import com.mosman.wird.domain.JuzIndex
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.domain.buildListenQueue
import com.mosman.wird.mushaf.MushafPage
import com.mosman.wird.mushaf.MushafRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch

/*
 * Listening to a reciter from the reading page: what is playing, and what each press does.
 *
 * PROFILE.md § 4 calls this "the lazy-day escape hatch, so the ask can drop to *just listen*".
 *
 * **Listening deliberately marks nothing.** Sacred Rule 6 says the app never lets you believe you did
 * more than you did, and there is no LISTENED method in the day log. Adding a third category is
 * Mutalib's call, not a side effect of building playback.
 */

/** Ayahs waiting for a yes, because fetching them would use mobile data. */
internal class WaitingForData(val verses: List<String>, val begin: Int, val quality: AudioQuality, val megabytes: Float)

@Stable
internal class PageListening(
    private val context: Context,
    private val store: WirdStore,
    private val scope: CoroutineScope,
) {
    private val player = PortionAudio(context)

    /** The listen in progress. Cancelled by the next one, so an old download can't change the bar. */
    private var request: Job? = null

    var audio by mutableStateOf<AudioState>(AudioState.Idle)
        private set
    var reciter by mutableStateOf(store.selectedReciter)
        private set

    // The repeat counts live here rather than in the player, because the bar has to draw them
    // and Compose only redraws what it can see change.
    var repeatEach by mutableIntStateOf(1)
        private set
    var repeatRange by mutableIntStateOf(1)
        private set

    /** What is loaded right now, so tapping a second ayah can jump rather than refetch. */
    var loaded by mutableStateOf<List<String>>(emptyList())
        private set
    var waiting by mutableStateOf<WaitingForData?>(null)
        private set

    val isGoing get() = audio is AudioState.Playing || audio is AudioState.Paused

    fun stop() {
        request?.cancel()
        player.stop()
        audio = AudioState.Idle
    }

    fun release() {
        request?.cancel()
        player.release()
    }

    fun previous() = player.previous()
    fun next() = player.next()

    fun playPause() {
        when (val now = audio) {
            is AudioState.Playing -> {
                player.pause()
                audio = AudioState.Paused(now.verseKey, now.index, now.total, now.rangeCycle, now.totalCycles)
            }
            is AudioState.Paused -> {
                player.resume()
                audio = AudioState.Playing(now.verseKey, now.index, now.total, false, now.rangeCycle, now.totalCycles)
            }
            else -> Unit
        }
    }

    fun cycleRepeatEach() = useRepeatEach(nextRepeat(repeatEach))

    fun cycleRepeatRange() {
        repeatRange = nextRangeRepeat(repeatRange)
        player.repeatRange = repeatRange
    }

    private fun useRepeatEach(times: Int) {
        repeatEach = times
        player.repeatEach = times
    }

    fun chooseReciter(name: String) {
        reciter = name
        store.selectedReciter = name
        if (isGoing) stop()
    }

    /** Play exactly [verses], [times] times over, each ayah [each] times. */
    fun playRange(verses: List<String>, times: Int, each: Int, quality: AudioQuality) {
        useRepeatEach(each)
        listen(quality, startAt = verses.firstOrNull(), range = verses, times = times) { verses }
    }

    /**
     * Start listening, optionally **at a particular ayah**.
     *
     * ⚠ **[startAt] exists because tapping Play on an ayah started the whole portion from the
     * top** — his report, 2026-08-19, and he is right that it is the opposite of what tapping
     * *that* ayah means. An ayah already loaded is jumped to, with no network and no delay; one
     * outside [versesToHear] plays alone, because the ayahs around it were never asked for.
     */
    fun listen(
        quality: AudioQuality,
        startAt: String? = null,
        range: List<String>? = null,
        times: Int = 1,
        versesToHear: suspend () -> List<String>,
    ) {
        when (listenPress(audio, loaded, startAt, range)) {
            ListenPress.NOTHING -> return
            ListenPress.STOP -> return stop()
            ListenPress.JUMP -> return player.goTo(loaded.indexOf(startAt))
            ListenPress.START -> stop()
        }
        request = scope.launch {
            val verses = versesToHear()
            if (verses.isEmpty()) {
                audio = AudioState.Failed("Couldn't work out which ayahs to play.")
                return@launch
            }
            val (list, begin) = buildListenQueue(verses, startAt, range)
            loaded = list
            repeatRange = times
            val needsData = !store.streamingAudio && !player.isCached(list, quality, reciter) && costsData(context)
            if (needsData) {
                val bytes = player.uncachedBytesEstimate(list, quality, reciter)
                waiting = WaitingForData(list, begin, quality, (bytes / (1024f * 1024f)).coerceAtLeast(0.5f))
            } else {
                fetchAndPlay(list, begin, quality)
            }
        }
    }

    /** The answer to [waiting]. */
    fun answerDataQuestion(download: Boolean) {
        val asked = waiting ?: return
        waiting = null
        if (download) request = scope.launch { fetchAndPlay(asked.verses, asked.begin, asked.quality) }
    }

    private suspend fun fetchAndPlay(list: List<String>, begin: Int, quality: AudioQuality) {
        val times = repeatRange
        fun playing(i: Int) = AudioState.Playing(list[i], i, list.size, false, player.currentCycle, times)
        player.repeatEach = repeatEach

        if (store.streamingAudio) {
            audio = playing(begin).copy(isBuffering = true, rangeCycle = 1)
            player.playStream(
                verses = list,
                quality = quality,
                reciter = reciter,
                startIndex = begin,
                repeatRange = times,
                onVerse = { audio = playing(it) },
                onFinished = { audio = AudioState.Idle },
                onBuffering = { buffering ->
                    (audio as? AudioState.Playing)?.let { audio = it.copy(isBuffering = buffering) }
                },
            )
            return
        }

        audio = AudioState.Fetching(0, list.size, 0L, player.uncachedBytesEstimate(list, quality, reciter))
        val mine = currentCoroutineContext()[Job]
        val files = player.ensureCached(list, quality, reciter) { done, total, bytes, totalBytes ->
            // Reported from the download's own thread, so one last report can arrive after stop.
            scope.launch {
                if (mine?.isActive == true && audio is AudioState.Fetching) {
                    audio = AudioState.Fetching(done, total, bytes, totalBytes)
                }
            }
        }
        if (files == null) {
            audio = AudioState.Failed("Couldn't get the recitation. Check your connection.")
            return
        }
        player.play(
            files = files,
            verses = list,
            onVerse = { audio = playing(it) },
            onFinished = { audio = AudioState.Idle },
            startIndex = begin,
            repeatRange = times,
        )
    }
}

/**
 * The ayahs the plain play button covers, from the reader's download setting.
 *
 * On a page outside today's portion it is the page being looked at, not today's reading. [litFor]
 * picks today's ayahs out of a page.
 */
internal suspend fun versesToHear(
    pages: MushafRepository,
    amount: String,
    page: Int,
    todaysPages: List<Int>,
    litFor: (MushafPage) -> Set<String>,
): List<String> {
    suspend fun allOn(p: Int) = pages.layoutOnly(p)?.glyphs?.map { it.verseKey }?.distinct().orEmpty()
    suspend fun todaysOn(p: Int) = pages.layoutOnly(p)?.let { litFor(it).toList() }
    val isToday = page in todaysPages
    return when (amount) {
        "Page" -> (if (isToday) todaysOn(page) else null) ?: allOn(page)
        "Surah" -> {
            val number = allOn(page).firstOrNull()?.substringBefore(':')?.toIntOrNull()
                ?: SurahIndex.on(page).firstOrNull()?.number ?: 1
            SurahIndex.byNumber(number)?.let { surah -> (1..surah.verses).map { "$number:$it" } } ?: allOn(page)
        }
        "Juz" -> {
            val number = pages.layoutOnly(page)?.juz ?: JuzIndex.of(page).number
            val first = JuzIndex.all.firstOrNull { it.number == number }?.firstPage ?: page
            val next = JuzIndex.all.getOrNull(number)?.firstPage ?: 605
            (first until next).flatMap { allOn(it) }.distinct()
        }
        else -> if (isToday) todaysPages.flatMap { todaysOn(it).orEmpty() }.distinct() else allOn(page)
    }
}
