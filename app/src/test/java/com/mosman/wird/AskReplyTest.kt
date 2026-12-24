package com.mosman.wird

import com.mosman.wird.data.ConversationStore
import com.mosman.wird.domain.AskReply
import com.mosman.wird.domain.CompanionBrain
import com.mosman.wird.domain.Sources
import com.mosman.wird.domain.Speaker
import com.mosman.wird.domain.SurahIndex
import com.mosman.wird.domain.hasPersonalDetails
import com.mosman.wird.domain.isForGemini
import java.io.File
import java.time.LocalTime
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The app's half of open questions. The server's half is api/_lib/ask.test.mjs. */
class AskReplyTest {

    @get:Rule val folder = TemporaryFolder()

    /** Tests run in app/, and the server lives beside it. */
    private val server = File("../api/_lib")

    @Test
    fun `every reply the server can send is understood`() {
        val examples = JSONObject(File(server, "examples.json").readText())
        examples.keys().forEach { name ->
            val reply = AskReply.parse(examples.getJSONObject(name).toString())
            if (name == "answered") {
                reply as AskReply.Answered
                assertEquals(listOf(2 to 255), reply.verses)
                assertEquals("https://sunnah.com/bukhari:1", reply.hadith.single().url)
            } else {
                assertEquals(name, (reply as AskReply.Problem).name.lowercase())
            }
        }
    }

    @Test
    fun `the server and the app agree on how many verses each surah has`() {
        val table = File(server, "verses.mjs").readText().substringAfter("[").substringBefore("]")
        assertEquals(SurahIndex.all.map { it.verses }, Regex("\\d+").findAll(table).map { it.value.toInt() }.toList())
    }

    @Test
    fun `an answer that can't be checked is never shown`() {
        listOf("", "<html>", "{}", """{"answer":"a"}""", """{"answer":"","verses":[],"hadith":[]}""", """{"problem":"new_word"}""")
            .forEach { assertEquals(it, AskReply.Problem.BUSY, AskReply.parse(it)) }
        val reply = AskReply.parse(
            """{"answer":"a","verses":["2:300","115:1","x","1:7"],"hadith":[{"name":"b","url":"https://example.com"}]}""",
        ) as AskReply.Answered
        assertEquals(listOf(1 to 7), reply.verses)
        assertTrue(reply.hadith.isEmpty())
    }

    @Test
    fun `only real questions about the Qur'an leave the phone`() {
        fun goes(said: String) = isForGemini(said, CompanionBrain.understandAll(said, LocalTime.NOON, defaultSurah = 18, defaultAyah = 10))
        listOf("What does the Qur'an say about patience?", "Why is Al-Kahf read on Fridays?", "Who was Maryam?")
            .forEach { assertTrue(it, goes(it)) }
        listOf(
            "Half a page on Fridays", "remind me after isha", "I'm travelling till Sunday", "How am I doing?", "Where am I?",
            "what does 2:255 mean", "What does Ayat al-Kursi mean?", "Not today", "hmm ok",
            "Can you do something about my reminders?", "Why didn't my alarm ring?", "What happened to my streak?",
        ).forEach { assertFalse(it, goes(it)) }
    }

    @Test
    fun `a phone number or an email address is stopped, and verse numbers aren't`() {
        listOf("call me on 024 123 4567", "+233 24 123 4567 what should I read?", "I'm ama@example.com, who was Musa?")
            .forEach { assertTrue(it, hasPersonalDetails(it)) }
        listOf("What do 2:255 and 2:256 mean?", "Compare 18:10 with 18:110", "What happened in 1444?", "verses 1-10 of surah 18?")
            .forEach { assertFalse(it, hasPersonalDetails(it)) }
    }

    @Test
    fun `an answer keeps its sources in the conversation, and old lines still open`() {
        val sources = Sources(listOf(2 to 255), listOf(AskReply.Hadith("Sahih al-Bukhari 1", "https://sunnah.com/bukhari:1")))
        val chat = ConversationStore(folder.root)
        chat.say(Speaker.YOU, "What is it about?")
        chat.say(Speaker.WIRD, "God's care.", sources = sources)
        val (question, answer) = ConversationStore(folder.root).all()
        assertNull(question.sources)
        assertEquals(sources, answer.sources)
    }
}
