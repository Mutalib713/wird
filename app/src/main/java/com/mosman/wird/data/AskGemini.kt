package com.mosman.wird.data

import android.util.Log
import com.mosman.wird.BuildConfig
import com.mosman.wird.domain.AskReply
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Sends one question to Wird's own small server, which asks Gemini. PLAN task 27.
 *
 * Only a question the reader typed is ever sent, and only after they turned this on. Reading history,
 * recordings and the rest of the chat never are.
 */
object AskGemini {
    private const val TAG = "AskGemini"

    /** False in builds made without a server address, so nothing on screen offers what can't work. */
    val isBuiltIn: Boolean get() = BuildConfig.ASK_URL.isNotEmpty()

    /** A random name for this phone, so the server can count to 20. Made when the reader turns this on. */
    fun newInstallId(): String = UUID.randomUUID().toString()

    suspend fun ask(question: String, installId: String): AskReply = withContext(Dispatchers.IO) {
        if (question.length > AskReply.MAX_QUESTION) return@withContext AskReply.Problem.BAD_QUESTION
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(BuildConfig.ASK_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                // Longer than the server waits for Gemini, so its own answer arrives before this gives up.
                readTimeout = 30_000
                setRequestProperty("Content-Type", "application/json")
            }
            val body = JSONObject().put("installId", installId).put("question", question)
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            AskReply.parse(stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } catch (e: SocketTimeoutException) {
            Log.w(TAG, "Too slow: ${e.message}")
            AskReply.Problem.BUSY
        } catch (e: IOException) {
            Log.w(TAG, "No answer: ${e.javaClass.simpleName}")
            AskReply.Problem.OFFLINE
        } finally {
            connection?.disconnect()
        }
    }
}
