package com.mosman.wird

import com.mosman.wird.domain.VerseIndex
import com.mosman.wird.ui.versesToHear
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the play button reads. None of it may need the internet, or a saved sūrah can't play offline. */
class VersesToHearTest {

    private val today = listOf(293, 294)
    private val portion = setOf("18:1", "18:2", "18:5")

    private fun keysOn(page: Int) = VerseIndex.versesOn(page).map { "${it.first}:${it.second}" }

    @Test
    fun `today's page plays only today's verses, in order`() {
        assertEquals(listOf("18:1", "18:2"), versesToHear("Page", 293, today, portion))
        assertEquals(listOf("18:1", "18:2", "18:5"), versesToHear("Portion", 293, today, portion))
    }

    @Test
    fun `any other page plays what is on it`() {
        assertEquals((1..7).map { "1:$it" }, versesToHear("Page", 1, today, portion))
        assertEquals(keysOn(50), versesToHear("Portion", 50, today, portion))
    }

    @Test
    fun `a surah is the one the page opens with, whole`() {
        assertEquals((1..286).map { "2:$it" }, versesToHear("Surah", 3, today, portion))
    }

    @Test
    fun `the first and last juz are whole`() {
        val first = versesToHear("Juz", 5, today, portion)
        assertEquals("1:1", first.first())
        assertEquals("2:141", first.last())
        val last = versesToHear("Juz", 600, today, portion)
        assertEquals("78:1", last.first())
        assertEquals("114:6", last.last())
    }
}
