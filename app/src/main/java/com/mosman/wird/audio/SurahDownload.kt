package com.mosman.wird.audio

import com.mosman.wird.data.SafeFile
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.domain.VerseIndex
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/** One sūrah to save, in one voice. */
data class SurahJob(val reciter: String, val surah: Int, val quality: AudioQuality)

/** How a sūrah's download ended. */
enum class DownloadEnd {
    SAVED,

    /** The reader took it off the list. */
    STOPPED,

    /** The connection now costs data, and the reader hadn't said yes to that. */
    NEEDS_WIFI,
    PHONE_FULL,
    FAILED,
}

/**
 * Fetches the verses of a sūrah that aren't on the phone yet, and the pages they are printed on. Without its
 * page a saved verse can't be opened, so there would be nowhere to press play.
 *
 * Stopping or failing keeps every verse that arrived, so carrying on later only fetches the rest.
 * What the phone can do is passed in, so the rules here can be tested without a phone.
 */
class SurahDownload(
    private val saved: SavedRecitations,
    /** Verses that playing already fetched, for this voice and quality. They're moved, not fetched twice. */
    private val playedFolder: (SurahJob) -> File?,
    private val pageIsHere: (page: Int) -> Boolean,
    /** True when the page arrived. */
    private val fetchPage: suspend (page: Int) -> Boolean,
    private val mayUseNetwork: () -> Boolean,
    private val freeBytes: () -> Long,
    private val fetch: (url: String, stillWanted: () -> Boolean) -> ByteArray?,
    private val wait: suspend (Long) -> Unit = { delay(it) },
) {
    /** Verses on the same page are fetched side by side, and only the first of them should fetch the page. */
    private val onePageAtATime = Mutex()

    suspend fun run(job: SurahJob, stillWanted: () -> Boolean, onVerses: (Int) -> Unit): DownloadEnd = coroutineScope {
        val verses = SurahIndex.byNumber(job.surah)?.verses ?: return@coroutineScope DownloadEnd.FAILED
        val folder = saved.folder(job.reciter, job.quality).apply { mkdirs() }
        val missing = (1..verses).filter { saved.find(job.reciter, job.surah, it) == null }
        val done = AtomicInteger(verses - missing.size)
        onVerses(done.get())

        // The first verse to go wrong says why, and the others stop on seeing it.
        val problem = AtomicReference<DownloadEnd?>(null)
        val lanes = Semaphore(AT_ONCE)
        missing.map { ayah ->
            async {
                lanes.withPermit {
                    if (problem.get() == null) {
                        val end = verse(job, ayah, folder) { problem.get() == null && stillWanted() }
                        if (end == DownloadEnd.SAVED) onVerses(done.incrementAndGet()) else problem.compareAndSet(null, end)
                    }
                }
            }
        }.awaitAll()
        problem.get() ?: DownloadEnd.SAVED
    }

    private suspend fun verse(job: SurahJob, ayah: Int, folder: File, stillWanted: () -> Boolean): DownloadEnd {
        // The page first, so a verse that counts as saved can always be opened.
        val pageEnd = page(VerseIndex.pageOf(job.surah to ayah), stillWanted)
        if (pageEnd != DownloadEnd.SAVED) return pageEnd

        val name = ayahFileName(job.surah, ayah)
        val target = File(folder, name)
        val played = playedFolder(job)?.let { File(it, name) }
        if (played != null && played.length() >= MIN_PLAUSIBLE_BYTES && played.renameTo(target)) return DownloadEnd.SAVED

        return keepTrying(stillWanted) {
            val bytes = fetch(job.quality.urlFor(job.reciter, job.surah, ayah), stillWanted)
            bytes != null && stillWanted() && SafeFile.writePart(target, bytes)
        }
    }

    private suspend fun page(page: Int, stillWanted: () -> Boolean): DownloadEnd = onePageAtATime.withLock {
        if (pageIsHere(page)) DownloadEnd.SAVED else keepTrying(stillWanted) { fetchPage(page) }
    }

    /** Wi-Fi drops for a moment all the time, so one bad try is not the end of it. */
    private suspend fun keepTrying(stillWanted: () -> Boolean, get: suspend () -> Boolean): DownloadEnd {
        var end = DownloadEnd.FAILED
        for (pause in PAUSES_MS) {
            if (pause > 0) wait(pause)
            if (!stillWanted()) return DownloadEnd.STOPPED
            if (freeBytes() < KEEP_FREE_BYTES) return DownloadEnd.PHONE_FULL
            if (!mayUseNetwork()) {
                end = DownloadEnd.NEEDS_WIFI
                continue
            }
            if (get()) return DownloadEnd.SAVED
            if (!stillWanted()) return DownloadEnd.STOPPED
            end = DownloadEnd.FAILED
        }
        return end
    }

    companion object {
        /** Room always left on the phone. A full phone breaks more than this app. */
        const val KEEP_FREE_BYTES = 300L * 1024 * 1024

        /** Verses fetched side by side. Polite to a free site, and much quicker than one by one. */
        private const val AT_ONCE = 3
        private val PAUSES_MS = listOf(0L, 2_000L, 8_000L)
    }
}
