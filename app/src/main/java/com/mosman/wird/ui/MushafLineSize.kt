package com.mosman.wird.ui

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit

/**
 * How large to draw one line of the mushaf so that no word of it leaves the screen.
 *
 * [natural] is how wide the line is at [size], in pixels. It is shrunk to [target] if it is wider, then
 * made larger by [enlarge], the reader's own ayah size. Whatever that asks for, it never gets wider
 * than [widest].
 *
 * Worked out in pixels, not in sp. Android enlarges small type more than large type, so at big text
 * sizes 60% of the sp is more than 60% of the width, and the last words of the line were cut off.
 */
internal fun Density.mushafLineSize(
    size: TextUnit,
    natural: Float,
    target: Float,
    widest: Float,
    enlarge: Float = 1f,
): TextUnit {
    if (natural <= 0f) return size
    val share = minOf(1f, target / natural) * enlarge
    return (size.toPx() * minOf(share, widest / natural)).toSp()
}
