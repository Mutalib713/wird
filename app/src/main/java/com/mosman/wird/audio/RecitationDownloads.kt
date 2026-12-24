package com.mosman.wird.audio

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Verses in, out of all of them, for the sūrah being fetched now. */
data class SurahProgress(val job: SurahJob, val done: Int, val total: Int)

/**
 * The list of sūrahs waiting to be saved, and how the current one is going.
 *
 * The screen changes the list, and [RecitationDownloadService] works through it. It lasts as long as
 * the app is running: after that, what's on disk ([SavedRecitations]) says how far each sūrah got.
 */
object RecitationDownloads {

    private val list = MutableStateFlow<List<SurahJob>>(emptyList())
    val waiting: StateFlow<List<SurahJob>> = list.asStateFlow()

    /** Null when nothing is running. */
    val progress = MutableStateFlow<SurahProgress?>(null)

    /** Why the last run stopped short, in words for the reader. Null when it finished. */
    val problem = MutableStateFlow<String?>(null)

    /** Whether the reader agreed to spend data on what's in the list. */
    @Volatile
    var dataAllowed = false
        private set

    fun add(context: Context, jobs: List<SurahJob>, useData: Boolean) {
        problem.value = null
        // With a list already running, the stricter of the two answers wins.
        dataAllowed = if (list.value.isEmpty()) useData else dataAllowed && useData
        list.update { (it + jobs).distinct() }
        context.startForegroundService(Intent(context, RecitationDownloadService::class.java))
    }

    fun remove(job: SurahJob) = list.update { it - job }

    fun clear() {
        list.value = emptyList()
    }
}
