package com.mosman.wird.data

import android.util.Log
import com.mosman.wird.domain.AskReply
import com.mosman.wird.domain.Sources
import com.mosman.wird.domain.Speaker
import com.mosman.wird.domain.Turn
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDateTime

/**
 * The conversation, on this phone.
 *
 * **Plain JSON, same as `days.json` and for the same reasons:** it can be read with your own
 * eyes, it needs no database, and task 19 (export everything) gets something it can hand you
 * without a migration. Sacred Rule 1 — it never leaves the device.
 *
 * **Capped at [MAX_TURNS].** A chat that grows forever is a file that grows forever, on an
 * app whose whole discipline is that size is measured rather than assumed. The oldest turns
 * are dropped, which is the right end to lose: this is a running check-in, not an archive,
 * and § 5m's design note is explicit that the companion *"only speaks twice"* a day.
 */
class ConversationStore(private val filesDir: File, val trackId: String? = null) {

    private val file: File
        get() = if (trackId.isNullOrBlank() || trackId == "default") {
            File(filesDir, "chat.json")
        } else {
            File(filesDir, "chat_$trackId.json")
        }

    fun all(): List<Turn> = read()

    /** Append a line and trim the front. Returns the conversation as it now stands. */
    fun say(
        who: Speaker,
        text: String,
        at: LocalDateTime = LocalDateTime.now(),
        sources: Sources? = null,
    ): List<Turn> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return read()
        val next = (read() + Turn(who, trimmed, at, sources)).takeLast(MAX_TURNS)
        write(next)
        return next
    }

    /** For the moment someone wants a clean slate. Nothing else in the app depends on it. */
    fun clear() {
        file.delete()
    }

    // ---- persistence -------------------------------------------------------

    private fun read(): List<Turn> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        Turn(
                            who = Speaker.valueOf(o.getString("who")),
                            text = o.getString("text"),
                            at = LocalDateTime.parse(o.getString("at")),
                            sources = o.optJSONObject("sources")?.let(::readSources),
                        )
                    )
                }
            }
        }.getOrElse {
            // Same rule the day log follows: a corrupt file must not take the app down, and
            // must not silently look like "you never spoke to it". Keep it aside and say so.
            runCatching { Log.w(TAG, "chat.json unreadable, keeping it aside", it) }
            SafeFile.quarantineCorrupt(file, file.nameWithoutExtension)
            emptyList()
        }
    }

    private fun write(turns: List<Turn>) {
        val arr = JSONArray()
        turns.forEach { t ->
            arr.put(
                JSONObject()
                    .put("who", t.who.name)
                    .put("text", t.text)
                    .put("at", t.at.toString())
                    .putOpt("sources", t.sources?.let(::writeSources))
            )
        }
        runCatching { SafeFile.writeText(file, arr.toString(2)) }
            .onFailure { Log.w(TAG, "couldn't write chat.json", it) }
    }

    private fun writeSources(sources: Sources) = JSONObject()
        .put("verses", JSONArray(sources.verses.map { (surah, ayah) -> "$surah:$ayah" }))
        .put("hadith", JSONArray(sources.hadith.map { JSONObject().put("name", it.name).put("url", it.url) }))

    private fun readSources(o: JSONObject): Sources {
        val verses = o.getJSONArray("verses")
        val hadith = o.getJSONArray("hadith")
        return Sources(
            verses = (0 until verses.length()).map {
                val (surah, ayah) = verses.getString(it).split(":")
                surah.toInt() to ayah.toInt()
            },
            hadith = (0 until hadith.length()).map {
                val one = hadith.getJSONObject(it)
                AskReply.Hadith(one.getString("name"), one.getString("url"))
            },
        )
    }

    private companion object {
        const val TAG = "WirdChat"

        /** Roughly a month of a companion that speaks twice a day, plus your replies. */
        const val MAX_TURNS = 120
    }
}
