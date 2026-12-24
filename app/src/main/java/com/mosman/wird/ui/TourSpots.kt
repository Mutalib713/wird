package com.mosman.wird.ui

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize

/*
 * Where the tour points, and where its words go.
 */

/** The things on screen the tour points at. */
enum class TourSpot { PORTION, FINISH, TRACK, QURAN, JOURNEY, COMPANION }

/**
 * Where each [TourSpot] is right now, reported by the thing itself whenever it is drawn.
 *
 * ⚠ These were numbers typed in once from one phone. When Home was redesigned every highlight
 * landed on the wrong thing, and on other screen sizes they had never been right.
 */
class TourSpots {
    private val places = mutableStateMapOf<TourSpot, Rect>()

    operator fun get(spot: TourSpot): Rect? = places[spot]

    internal fun report(spot: TourSpot, place: Rect) {
        places[spot] = place
    }
}

/** Marks this as the [spot] the tour points at. */
fun Modifier.tourSpot(spots: TourSpots, spot: TourSpot): Modifier = onGloballyPositioned {
    // Not boundsInRoot(): that cuts off whatever is scrolled out of view, and the tour needs the
    // whole of it to know how far to scroll.
    spots.report(spot, Rect(it.positionInRoot(), it.size.toSize()))
}

/** [top] of the words in pixels, and whether they sit under the thing they describe. */
data class CalloutPlace(val top: Float, val below: Boolean)

/**
 * Puts words of [height] under the highlight, or over it when there is no room under it.
 *
 * On a screen too small for either, they take the roomier side and may cover part of the
 * highlight. They never leave [safeTop]..[safeBottom], because the Next button is in them.
 */
fun placeCallout(
    highlightTop: Float,
    highlightBottom: Float,
    height: Float,
    safeTop: Float,
    safeBottom: Float,
    gap: Float,
): CalloutPlace {
    val roomBelow = safeBottom - highlightBottom - gap
    val roomAbove = highlightTop - gap - safeTop
    val below = roomBelow >= height || roomBelow >= roomAbove
    val wanted = if (below) highlightBottom + gap else highlightTop - gap - height
    return CalloutPlace(wanted.coerceIn(safeTop, maxOf(safeTop, safeBottom - height)), below)
}
