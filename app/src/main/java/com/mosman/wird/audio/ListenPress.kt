package com.mosman.wird.audio

/** What pressing play does, given what is going on already. */
enum class ListenPress { START, JUMP, STOP, NOTHING }

/**
 * [range] is a chosen run of ayahs, [startAt] one chosen ayah; with neither, it is the plain
 * play button.
 *
 * ⚠ Choosing something always wins over what is playing. It used to only stop the sound: "play
 * range" during playback went quiet and never started the range, and an ayah that was not loaded
 * did nothing at all.
 */
fun listenPress(audio: AudioState, loaded: List<String>, startAt: String?, range: List<String>?): ListenPress {
    val going = audio is AudioState.Playing || audio is AudioState.Paused
    return when {
        range != null -> ListenPress.START
        startAt != null -> if (going && startAt in loaded) ListenPress.JUMP else ListenPress.START
        going -> ListenPress.NOTHING
        audio is AudioState.Fetching -> ListenPress.STOP
        else -> ListenPress.START
    }
}
