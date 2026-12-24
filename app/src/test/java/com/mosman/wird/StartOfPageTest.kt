package com.mosman.wird

import com.mosman.wird.domain.Mushaf
import com.mosman.wird.domain.VerseIndex
import com.mosman.wird.domain.startOfPage
import org.junit.Assert.assertEquals
import org.junit.Test

/** Moving the starting point a page at a time in the track editor. */
class StartOfPageTest {

    @Test
    fun every_page_starts_at_an_ayah_that_is_on_it() {
        (1..Mushaf.PAGES).forEach { page ->
            val start = startOfPage(page)
            assertEquals(page, Mushaf.pageOf(start.unit))
            assertEquals("page $page", page, VerseIndex.pageOf(start.verse!!))
        }
    }

    @Test
    fun a_page_in_the_middle_of_a_surah_does_not_start_at_ayah_one() {
        assertEquals(36, startOfPage(441).verse?.first)
        assertEquals(false, startOfPage(441).verse?.second == 1)
    }
}
