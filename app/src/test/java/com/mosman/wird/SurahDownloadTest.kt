package com.mosman.wird

import com.mosman.wird.audio.AudioQuality
import com.mosman.wird.audio.DownloadEnd
import com.mosman.wird.audio.RecitationSizes
import com.mosman.wird.audio.SavedRecitations
import com.mosman.wird.audio.SurahDownload
import com.mosman.wird.audio.SurahJob
import com.mosman.wird.audio.ayahFileName
import com.mosman.wird.audio.looksLikeMp3
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Collections
import java.util.Locale

/** Saving a whole sūrah for listening without internet, with the internet faked. */
class SurahDownloadTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val voice = "Abu Bakr al-Shatri"
    private val kawthar = SurahJob(voice, 108, AudioQuality.LIGHT)
    private val audio = ByteArray(5_000).also { it[0] = 0xFF.toByte(); it[1] = 0xF3.toByte() }

    private lateinit var saved: SavedRecitations
    private val asked = Collections.synchronizedList(mutableListOf<String>())
    private var online: (String) -> ByteArray? = { audio }
    private var mayUseNetwork = true
    private var freeBytes = Long.MAX_VALUE
    private var played: File? = null
    private val pagesHere = Collections.synchronizedSet(mutableSetOf<Int>())
    private val pagesAsked = Collections.synchronizedList(mutableListOf<Int>())
    private var pagesOnline = true

    @Before
    fun setUp() {
        saved = SavedRecitations(folder.newFolder("saved"))
    }

    private fun download(job: SurahJob = kawthar, stillWanted: () -> Boolean = { true }, onVerses: (Int) -> Unit = {}) =
        runBlocking {
            SurahDownload(
                saved = saved,
                playedFolder = { played },
                pageIsHere = { it in pagesHere },
                fetchPage = { pagesAsked += it; if (pagesOnline) pagesHere += it; pagesOnline },
                mayUseNetwork = { mayUseNetwork },
                freeBytes = { freeBytes },
                fetch = { url, _ -> asked += url; online(url) },
                wait = {},
            ).run(job, stillWanted, onVerses)
        }

    private fun versesHere(surah: Int = 108) = saved.overview(voice)[surah]?.verses ?: 0

    @Test
    fun `every verse is fetched and the sūrah counts as saved`() {
        val counts = Collections.synchronizedList(mutableListOf<Int>())
        assertEquals(DownloadEnd.SAVED, download { counts += it })
        assertEquals(3, versesHere())
        assertEquals(setOf(0, 1, 2, 3), counts.toSet())
        assertEquals(3, asked.size)
        assertTrue(asked.any { it.endsWith("/108003.mp3") })
    }

    @Test
    fun `a dropped connection keeps what arrived, and carrying on fetches only the rest`() {
        online = { url -> audio.takeUnless { url.endsWith("108003.mp3") } }
        assertEquals(DownloadEnd.FAILED, download())
        assertEquals(2, versesHere())

        asked.clear()
        online = { audio }
        assertEquals(DownloadEnd.SAVED, download())
        assertEquals(listOf("108003.mp3"), asked.map { it.substringAfterLast('/') })
    }

    @Test
    fun `the pages come too, each of them once`() {
        assertEquals(DownloadEnd.SAVED, download(SurahJob(voice, 67, AudioQuality.LIGHT)))
        assertEquals(listOf(562, 563, 564), pagesAsked.sorted())
    }

    @Test
    fun `a verse whose page won't come doesn't count as saved`() {
        pagesOnline = false
        assertEquals(DownloadEnd.FAILED, download())
        assertEquals(0, versesHere())
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `one bad try is not the end`() {
        var tries = 0
        online = { url -> if (url.endsWith("108001.mp3") && tries++ == 0) null else audio }
        assertEquals(DownloadEnd.SAVED, download())
    }

    @Test
    fun `leaving Wi-Fi pauses without fetching anything`() {
        mayUseNetwork = false
        assertEquals(DownloadEnd.NEEDS_WIFI, download())
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `a nearly full phone is left alone`() {
        freeBytes = SurahDownload.KEEP_FREE_BYTES - 1
        assertEquals(DownloadEnd.PHONE_FULL, download())
        assertEquals(0, versesHere())
    }

    @Test
    fun `stopping keeps the verses already here`() {
        var wanted = true
        val baqarah = SurahJob(voice, 2, AudioQuality.LIGHT)
        assertEquals(DownloadEnd.STOPPED, download(baqarah, { wanted }) { if (it >= 20) wanted = false })
        assertTrue(versesHere(2) in 20..25)
    }

    @Test
    fun `verses already fetched by playing are moved, not fetched again`() {
        played = folder.newFolder("played").also { File(it, "108002.mp3").writeBytes(audio) }
        assertEquals(DownloadEnd.SAVED, download())
        assertFalse(asked.any { it.endsWith("108002.mp3") })
        assertFalse(File(played, "108002.mp3").exists())
        assertEquals(3, versesHere())
    }

    @Test
    fun `a sūrah saved in one quality still plays after the setting changes`() {
        download()
        assertEquals(AudioQuality.LIGHT, saved.overview(voice).getValue(108).quality)
        assertEquals("108001.mp3", saved.find(voice, 108, 1)?.name)
        // Asking for it again in the other quality has nothing left to fetch.
        asked.clear()
        assertEquals(DownloadEnd.SAVED, download(kawthar.copy(quality = AudioQuality.BETTER)))
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `removing one sūrah leaves the others, and other voices, alone`() {
        val other = SurahJob("Mishary Rashid Alafasy", 108, AudioQuality.LIGHT)
        listOf(kawthar, kawthar.copy(surah = 112), other).forEach { download(it) }
        saved.delete(voice, 108)
        assertEquals(setOf(112), saved.overview(voice).keys)
        assertEquals(3, saved.overview(other.reciter)[108]?.verses)
        saved.deleteAll(voice)
        assertTrue(saved.overview(voice).isEmpty())
        assertEquals(setOf("mishary_rashid_alafasy"), saved.bytesByVoice().keys)
    }

    @Test
    fun `half-written files never count as saved`() {
        saved.folder(voice, AudioQuality.LIGHT).apply { mkdirs() }.resolve("108001.mp3.part").writeBytes(audio)
        assertEquals(0, versesHere())
        assertNull(saved.find(voice, 108, 1))
    }

    @Test
    fun `an error page is not audio, whatever the server said`() {
        assertTrue(looksLikeMp3(audio))
        assertTrue(looksLikeMp3("ID3".toByteArray() + ByteArray(5_000)))
        assertFalse(looksLikeMp3("<html>".toByteArray() + ByteArray(5_000)))
        assertFalse(looksLikeMp3(audio.copyOf(678)))
    }

    @Test
    fun `file names use Western digits on a phone set to Arabic`() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"))
            assertEquals("002005.mp3", ayahFileName(2, 5))
            assertTrue(AudioQuality.LIGHT.urlFor(2, 5).endsWith("/002005.mp3"))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun `sizes match what the voices really weigh`() {
        val mb = 1024L * 1024
        fun whole(name: String, q: AudioQuality) = RecitationSizes.wholeQuran(name, q) / mb
        // The totals read from each voice's own file list on everyayah.com, 2026-12-24.
        assertEquals(713L, whole(voice, AudioQuality.LIGHT))
        assertEquals(818L, whole("Mishary Rashid Alafasy", AudioQuality.LIGHT))
        assertEquals(1172L, whole("Mahmoud Khalil Al-Husary", AudioQuality.LIGHT))
        assertEquals(861L, whole("Abdul Basit Abdul Samad", AudioQuality.LIGHT))
        // A choice between qualities has to say what each costs, and better must cost more.
        (1..114).forEach {
            val light = RecitationSizes.surah(voice, AudioQuality.LIGHT, it)
            assertTrue(light > 0 && RecitationSizes.surah(voice, AudioQuality.BETTER, it) > light)
        }
    }
}
