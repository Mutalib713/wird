package com.mosman.wird

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/** The notification group every download shares, so the reader can silence them in one place. */
const val DOWNLOAD_CHANNEL = "wird_downloads"

fun createDownloadChannel(context: Context) {
    // Low: a download is something to glance at, never something to interrupt for.
    // The daily nudge is the only thing in this app allowed to be loud.
    val channel = NotificationChannel(DOWNLOAD_CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW)
    channel.description = "Progress while something you asked for is being fetched"
    context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
}
