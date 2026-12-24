package com.mosman.wird

import com.mosman.wird.audio.AudioState
import com.mosman.wird.audio.ListenPress
import com.mosman.wird.audio.listenPress
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the play buttons do while something else is going on. */
class ListenPressTest {

    private val loaded = listOf("36:1", "36:2", "36:3")
    private val playing = AudioState.Playing("36:1", index = 0, total = 3)
    private val paused = AudioState.Paused("36:1", index = 0, total = 3)
    private val fetching = AudioState.Fetching(0, 3)

    @Test
    fun a_chosen_range_starts_even_while_something_is_playing() {
        listOf(AudioState.Idle, playing, paused, fetching).forEach {
            assertEquals(ListenPress.START, listenPress(it, loaded, startAt = "2:1", range = listOf("2:1", "2:2")))
        }
    }

    @Test
    fun a_loaded_ayah_is_jumped_to_and_any_other_is_started() {
        assertEquals(ListenPress.JUMP, listenPress(playing, loaded, "36:3", null))
        assertEquals(ListenPress.JUMP, listenPress(paused, loaded, "36:3", null))
        assertEquals(ListenPress.START, listenPress(playing, loaded, "2:255", null))
    }

    @Test
    fun the_plain_button_starts_stops_a_download_and_leaves_playback_alone() {
        assertEquals(ListenPress.START, listenPress(AudioState.Idle, loaded, null, null))
        assertEquals(ListenPress.STOP, listenPress(fetching, loaded, null, null))
        assertEquals(ListenPress.NOTHING, listenPress(playing, loaded, null, null))
    }

    @Test
    fun after_a_failure_one_press_tries_again() {
        assertEquals(ListenPress.START, listenPress(AudioState.Failed("no network"), loaded, null, null))
    }
}
