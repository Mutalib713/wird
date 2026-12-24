package com.mosman.wird.audio

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.mosman.wird.DOWNLOAD_CHANNEL
import com.mosman.wird.MainActivity
import com.mosman.wird.createDownloadChannel
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.mushaf.MushafRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Works through [RecitationDownloads], with a notification, whichever screen the reader is on.
 *
 * A **foreground service** is Android's name for work that keeps going because the user can see it.
 * The loop runs on the main thread and only the fetching leaves it, so "the list is empty, stop" and
 * "here is one more" can't happen at the same moment.
 */
class RecitationDownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var work: Job? = null

    /** Sūrahs finished in this run, for the closing words. */
    private var finished = 0
    private var lastShownAt = 0L
    private var latestStart = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        latestStart = startId
        if (intent?.action == ACTION_STOP) RecitationDownloads.clear()
        createDownloadChannel(this)
        // Every start must show the notification within seconds, or Android ends the app.
        startForeground(NOTIFICATION_ID, progressNotice(RecitationDownloads.progress.value))
        if (RecitationDownloads.waiting.value.isEmpty()) {
            finish(null)
        } else if (work?.isActive != true) {
            work = scope.launch { workThroughTheList() }
        }
        return START_NOT_STICKY
    }

    private suspend fun workThroughTheList() {
        val mushaf = MushafRepository(this)
        val download = SurahDownload(
            saved = SavedRecitations.on(this),
            playedFolder = { PortionAudio.playedFolder(this, it.reciter, it.quality) },
            pageIsHere = mushaf::isCached,
            // Asked again afterwards, because a full phone can show a page it had no room to keep.
            fetchPage = { mushaf.load(it); mushaf.isCached(it) },
            mayUseNetwork = { RecitationDownloads.dataAllowed || !costsData(this) },
            freeBytes = { filesDir.usableSpace },
            fetch = { url, stillWanted -> Mp3Fetch.get(url, stillWanted) },
        )
        var end: DownloadEnd? = null
        while (true) {
            val job = RecitationDownloads.waiting.value.firstOrNull() ?: break
            end = withContext(Dispatchers.IO) {
                download.run(job, stillWanted = { job in RecitationDownloads.waiting.value }) { show(job, it) }
            }
            if (end == DownloadEnd.SAVED) finished++
            // One sūrah that won't come usually means none will: no connection, no room, no Wi-Fi.
            if (end != DownloadEnd.SAVED && end != DownloadEnd.STOPPED) {
                RecitationDownloads.clear()
                break
            }
            RecitationDownloads.remove(job)
        }
        finish(
            when (end) {
                DownloadEnd.NEEDS_WIFI -> "Paused because this connection may use mobile data. What arrived is kept."
                DownloadEnd.PHONE_FULL -> "Stopped because this phone is almost full. What arrived is kept."
                DownloadEnd.FAILED -> "The connection dropped. What arrived is kept, so you can carry on later."
                DownloadEnd.SAVED, DownloadEnd.STOPPED, null -> null
            },
        )
    }

    /** Called from the fetching threads, up to dozens of times a second for very short verses. */
    private fun show(job: SurahJob, done: Int) {
        val progress = SurahProgress(job, done, SurahIndex.byNumber(job.surah)?.verses ?: done)
        RecitationDownloads.progress.value = progress
        // Android drops notification updates that come faster than about five a second.
        val now = SystemClock.elapsedRealtime()
        if (now - lastShownAt < 500) return
        lastShownAt = now
        notice(progressNotice(progress))
    }

    /** [problem] is why it stopped short, in words for the reader, or null if it didn't. */
    private fun finish(problem: String?) {
        if (problem != null) RecitationDownloads.problem.value = problem
        RecitationDownloads.progress.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (problem != null || finished > 0) notice(closingNotice(problem))
        finished = 0
        // Only if nothing was added meanwhile: stopping with a start still on its way ends the app.
        stopSelf(latestStart)
    }

    /** Android gives this kind of work six hours a day, then calls here. Not stopping would end the app. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        RecitationDownloads.clear()
        work?.cancel()
        finish("Android paused this after six hours of downloading. What arrived is kept, so you can carry on.")
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        RecitationDownloads.progress.value = null
    }

    private fun progressNotice(progress: SurahProgress?): Notification {
        val stop = PendingIntent.getService(
            this, 3,
            Intent(this, RecitationDownloadService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val left = (RecitationDownloads.waiting.value.size - 1).coerceAtLeast(0)
        val name = progress?.let { SurahIndex.byNumber(it.job.surah)?.name }
        return notice()
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(if (name != null) "Saving $name" else "Saving recitations")
            .setContentText(
                listOfNotNull(
                    progress?.let { "${it.done} of ${it.total} verses" },
                    if (left > 0) "${surahs(left)} to go after this" else null,
                ).joinToString(" · "),
            )
            .setProgress(progress?.total ?: 0, progress?.done ?: 0, progress == null)
            .setOngoing(true)
            .addAction(0, "Stop", stop)
            .build()
    }

    private fun closingNotice(problem: String?): Notification =
        notice()
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(if (finished > 0) "${surahs(finished)} saved" else "Recitations not saved yet")
            .setContentText(problem ?: "They play without internet now.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(problem ?: "They play without internet now."))
            .setAutoCancel(true)
            .build()

    private fun surahs(count: Int) = if (count == 1) "1 sūrah" else "$count sūrahs"

    private fun notice() = NotificationCompat.Builder(this, DOWNLOAD_CHANNEL)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setContentIntent(
            PendingIntent.getActivity(
                this, 4, Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )

    private fun notice(n: Notification) {
        getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, n)
    }

    companion object {
        private const val NOTIFICATION_ID = 4202
        private const val ACTION_STOP = "com.mosman.wird.STOP_RECITATIONS"

        fun stop(context: Context) {
            context.startService(Intent(context, RecitationDownloadService::class.java).setAction(ACTION_STOP))
        }
    }
}
