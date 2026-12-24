package com.mosman.wird.audio

import android.util.Log
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** Gets one verse of recitation, and only hands it over if it is all there and really audio. */
object Mp3Fetch {

    /**
     * The whole file, or null. [stillWanted] is asked as the bytes arrive, so a stopped download
     * stops in the middle of a verse. [onChunk] hears how many bytes each piece held.
     */
    fun get(url: String, stillWanted: () -> Boolean = { true }, onChunk: (Int) -> Unit = {}): ByteArray? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Wird/0.1 (Android)")
            }
            if (connection.responseCode !in 200..299) {
                Log.w(TAG, "HTTP ${connection.responseCode} for $url")
                return null
            }
            val expected = connection.contentLength
            val out = ByteArrayOutputStream(maxOf(expected, BUFFER))
            // Closing the stream, not the connection: Android then reuses it for the next verse,
            // which matters when a sūrah is 286 small files.
            connection.inputStream.use { input ->
                val buffer = ByteArray(BUFFER)
                while (true) {
                    if (!stillWanted()) return null
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    onChunk(read)
                }
            }
            out.toByteArray().takeIf { bytes ->
                val good = (expected < 0 || bytes.size == expected) && looksLikeMp3(bytes)
                if (!good) Log.w(TAG, "$url gave ${bytes.size} of $expected bytes, or not audio")
                good
            }
        } catch (e: Exception) {
            Log.w(TAG, "could not fetch $url", e)
            connection?.disconnect()
            null
        }
    }

    private const val BUFFER = 16 * 1024
    private const val TAG = "WirdRecital"
}

/** The shortest verse in any voice is 12 KB; the error pages these sites send are under 1 KB. */
const val MIN_PLAUSIBLE_BYTES = 4_000L

/**
 * An MP3 starts with an "ID3" tag or with eleven 1-bits.
 *
 * ⚠ These sites can send an error page with a "200 OK", so the status alone proves nothing.
 */
fun looksLikeMp3(bytes: ByteArray): Boolean {
    if (bytes.size < MIN_PLAUSIBLE_BYTES) return false
    val tagged = bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()
    val frame = bytes[0] == 0xFF.toByte() && (bytes[1].toInt() and 0xE0) == 0xE0
    return tagged || frame
}
