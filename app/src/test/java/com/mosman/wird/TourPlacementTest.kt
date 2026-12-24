package com.mosman.wird

import com.mosman.wird.ui.CalloutPlace
import com.mosman.wird.ui.placeCallout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where the tour's words go. The Next button is in them, so they must always be reachable. */
class TourPlacementTest {

    private fun place(top: Float, bottom: Float, height: Float = 200f, screen: Float = 800f) =
        placeCallout(top, bottom, height, safeTop = 40f, safeBottom = screen - 40f, gap = 60f)

    @Test
    fun words_go_under_what_they_describe() {
        assertEquals(CalloutPlace(330f, below = true), place(top = 220f, bottom = 270f))
    }

    @Test
    fun words_go_over_the_tabs_at_the_bottom() {
        assertEquals(CalloutPlace(440f, below = false), place(top = 700f, bottom = 760f))
    }

    @Test
    fun words_stay_on_the_screen_when_neither_side_has_room() {
        listOf(50f to 500f, 300f to 590f, 10f to 630f).forEach { (top, bottom) ->
            val at = place(top, bottom, height = 260f, screen = 640f).top
            assertTrue("$top..$bottom put them at $at", at >= 40f && at + 260f <= 600f)
        }
    }

    @Test
    fun words_taller_than_the_screen_start_at_the_top() {
        assertEquals(40f, place(top = 100f, bottom = 200f, height = 900f).top)
    }
}
