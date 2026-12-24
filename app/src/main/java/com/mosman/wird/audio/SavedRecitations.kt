package com.mosman.wird.audio

import android.annotation.SuppressLint
import android.content.Context
import java.io.File
import java.util.Locale

/**
 * How much of one sūrah is on the phone, in one voice.
 *
 * [quality] is the one it was begun in: finishing it in another would change the sound partway.
 */
data class SavedSurah(val verses: Int, val bytes: Long, val quality: AudioQuality)

/**
 * The sūrahs the reader chose to keep for listening without internet.
 *
 * **The files are the record.** "Saved" means every verse is on disk, counted each time, so the app
 * can't say a sūrah is saved when it isn't. Verses that playing happened to fetch live elsewhere
 * ([PortionAudio]'s cache, which empties itself); nothing here is ever deleted except by the reader.
 */
class SavedRecitations(private val root: File) {

    /** One verse in this voice, or null. Either quality counts: both play without internet. */
    fun find(reciter: String, surah: Int, ayah: Int): File? =
        AudioQuality.entries.map { File(folder(reciter, it), ayahFileName(surah, ayah)) }.firstOrNull { it.exists() }

    fun folder(reciter: String, quality: AudioQuality) = File(File(root, voiceFolder(reciter)), quality.name)

    /** Every sūrah with at least one verse saved. */
    fun overview(reciter: String): Map<Int, SavedSurah> =
        AudioQuality.entries
            .flatMap { quality -> audioIn(folder(reciter, quality)).map { it to quality } }
            .distinctBy { (file, _) -> file.name }
            .groupBy { (file, _) -> surahOf(file) }
            .mapValues { (_, found) ->
                SavedSurah(found.size, found.sumOf { (file, _) -> file.length() }, found.first().second)
            }

    /** Bytes per voice, for voices that have any. The name is the folder's: see [voiceFolder]. */
    fun bytesByVoice(): Map<String, Long> =
        root.listFiles().orEmpty()
            .associate { voice -> voice.name to voice.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
            .filterValues { it > 0 }

    fun delete(reciter: String, surah: Int) {
        AudioQuality.entries
            .flatMap { audioIn(folder(reciter, it)) }
            .filter { surahOf(it) == surah }
            .forEach { it.delete() }
    }

    fun deleteAll(reciter: String) {
        File(root, voiceFolder(reciter)).deleteRecursively()
    }

    private fun surahOf(file: File): Int = file.name.take(3).toInt()

    // Half-written files end in ".part", so they never count.
    private fun audioIn(folder: File): List<File> =
        folder.listFiles { f -> f.name.endsWith(".mp3") }.orEmpty().toList()

    companion object {
        fun on(context: Context) = SavedRecitations(File(context.filesDir, "recitation-saved"))
    }
}

/** "Abu Bakr al-Shatri" as a folder name. */
fun voiceFolder(reciter: String): String = reciter.lowercase().replace("[^a-z0-9]".toRegex(), "_")

/**
 * The name everyayah.com and Quran.com both use: three digits of each.
 *
 * ⚠ Without [Locale.ROOT], a phone set to Arabic writes the digits as ٠٠٢٠٠٥ and the file doesn't exist.
 */
fun ayahFileName(surah: Int, ayah: Int): String = "%03d%03d.mp3".format(Locale.ROOT, surah, ayah)

/**
 * What is empty on the phone right now.
 *
 * ⚠ Lint prefers Android's "allocatable" figure, which adds other apps' caches. Android only clears those for
 * an app that reserves the space first, so it would promise room that isn't there while a sūrah is saved.
 */
@SuppressLint("UsableSpace")
fun freeBytes(context: Context): Long = context.filesDir.usableSpace
