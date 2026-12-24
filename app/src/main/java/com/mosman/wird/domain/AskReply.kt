package com.mosman.wird.domain

import org.json.JSONObject

/*
 * An answer from the Companion's Gemini server, or the reason there isn't one. The server is api/ask.mjs
 * in this repo, and api/_lib/examples.json holds one of each reply for the tests on both sides.
 */
sealed interface AskReply {

    /** [verses] are keys like "2:255". The app shows them from its own Qur'an, never Gemini's words. */
    data class Answered(
        val answer: String,
        val verses: List<Pair<Int, Int>>,
        val hadith: List<Hadith>,
    ) : AskReply

    data class Hadith(val name: String, val url: String)

    /** Why there is no answer, in the words the reader sees. */
    enum class Problem(val said: String) : AskReply {
        OFFLINE("This needs the internet. Check your connection and ask me again."),
        LIMIT("That's today's limit of 20 questions. Ask me again tomorrow. Verse meanings and plan changes still work."),
        FULL("Wird has used up today's questions for everyone. Ask me again tomorrow."),
        BUSY("I couldn't get an answer just now. Try again in a minute."),
        REGION("Open questions aren't available in the country you're in."),
        OFF("Open questions aren't switched on yet."),
        BAD_QUESTION("That question is too long. Keep it under $MAX_QUESTION characters."),
    }

    companion object {
        const val MAX_QUESTION = 500

        /** Anything unreadable is [Problem.BUSY]: an answer the app can't check must never be shown. */
        fun parse(json: String): AskReply = runCatching {
            val said = JSONObject(json)
            val problem = said.optString("problem")
            if (problem.isNotEmpty()) {
                return Problem.entries.firstOrNull { it.name.equals(problem, ignoreCase = true) } ?: Problem.BUSY
            }
            val verses = said.getJSONArray("verses")
            val hadith = said.getJSONArray("hadith")
            Answered(
                answer = said.getString("answer").trim().ifEmpty { return Problem.BUSY },
                verses = (0 until verses.length()).mapNotNull { realVerse(verses.optString(it)) },
                hadith = (0 until hadith.length()).map {
                    val one = hadith.getJSONObject(it)
                    Hadith(one.getString("name"), one.getString("url"))
                }.filter { it.url.startsWith("https://sunnah.com/") },
            )
        }.getOrDefault(Problem.BUSY)

        /** The server checks this too. Checked again here, because this is the app that shows it. */
        private fun realVerse(key: String): Pair<Int, Int>? {
            val surah = key.substringBefore(':').toIntOrNull() ?: return null
            val ayah = key.substringAfter(':').toIntOrNull() ?: return null
            return (surah to ayah).takeIf { ayah in 1..VerseIndex.versesIn(surah) }
        }
    }
}

/** What an answer rests on, kept with it in the conversation. Keys and links only, never the verse's words. */
data class Sources(val verses: List<Pair<Int, Int>>, val hadith: List<AskReply.Hadith>)

/** A phone number or an email address in [question]. Google keeps what it is sent, so these are stopped here. */
fun hasPersonalDetails(question: String): Boolean =
    Regex("""\S@\S+\.\S""").containsMatchIn(question) ||
        Regex("""\+?\d[\d ()-]{7,}\d""").findAll(question).any { found -> found.value.count(Char::isDigit) >= 9 }
