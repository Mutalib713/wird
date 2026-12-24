package com.mosman.wird

import com.mosman.wird.domain.ReadingDirection.TOWARDS_FATIHAH
import com.mosman.wird.domain.ReadingDirection.TOWARDS_NAS
import com.mosman.wird.domain.VerseIndex.next
import com.mosman.wird.domain.VerseIndex.partBehind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The percentage on a track's overview: how much of the road is behind the reader. */
class PartBehindTest {

    @Test
    fun nothing_is_behind_someone_who_has_not_started() {
        assertEquals(0f, partBehind(1 to 1, TOWARDS_NAS), 0f)
        assertEquals(0f, partBehind(114 to 1, TOWARDS_FATIHAH), 0f)
    }

    @Test
    fun it_rises_with_every_ayah_in_both_directions() {
        listOf((1 to 1) to TOWARDS_NAS, (114 to 1) to TOWARDS_FATIHAH).forEach { (start, direction) ->
            var here = start
            repeat(6235) {
                val after = next(here, direction)
                assertTrue("$here to $after, $direction", partBehind(after, direction) > partBehind(here, direction))
                here = after
            }
            // One ayah left, whichever way round.
            assertEquals(6235f / 6236f, partBehind(here, direction), 0f)
        }
    }

    @Test
    fun an_naba_is_near_the_start_of_the_road_back_and_the_end_of_the_road_forward() {
        assertEquals(0.084f, partBehind(78 to 1, TOWARDS_FATIHAH), 0.01f)
        assertEquals(0.91f, partBehind(78 to 1, TOWARDS_NAS), 0.01f)
    }
}
