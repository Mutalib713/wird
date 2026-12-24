package com.mosman.wird.ui

import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.theme.LocalWirdColors
import com.mosman.wird.ui.theme.PaletteTokens
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/*
 * The first-run tour: six steps around Home, one thing lit at a time and a card saying what it is.
 *
 * From Mutalib's images of 7 October 2026 (design-source/new-look, "Run the tour"). It replaced the
 * curly arrows of September, which are in Git at 5057ef9.
 */

private class TourStep(
    val spot: TourSpot,
    val title: String,
    val text: String,
    /** What Home scrolls to first. Null keeps Home at the top. */
    val scrollTo: TourSpot? = null,
)

private val STEPS = listOf(
    TourStep(
        TourSpot.PORTION, "Today's Wird",
        "This is today's portion. Finish it, and tomorrow's is ready in the morning.",
        scrollTo = TourSpot.PORTION,
    ),
    TourStep(
        TourSpot.FINISH, "Two ways to finish",
        "Recite it aloud with Recite & Review, or tap Mark Done if you've already read it.",
        scrollTo = TourSpot.PORTION,
    ),
    TourStep(TourSpot.TRACK, "Your tracks", "Switch between tracks here, or make a new one."),
    TourStep(
        TourSpot.QURAN, "The whole Qur'an",
        "Open any page, listen, search and bookmark. Reading here won't move your track.",
    ),
    TourStep(
        TourSpot.JOURNEY, "Your record",
        "Days you read and days you recited add up here. The Wird tab has the full list.",
        scrollTo = TourSpot.JOURNEY,
    ),
    TourStep(
        TourSpot.COMPANION, "The Companion",
        "Ask what a verse means, or change your plan in plain words.",
    ),
)

/** Space between the thing being shown and the edge of the hole around it. */
private val HOLE_MARGIN = 6.dp

/** Space between the hole and the card. */
private val CARD_GAP = 12.dp

/**
 * [spots] must be the ones Home and the tab bar report to, and [homeScroll] the one Home scrolls by.
 * [onEnd] hears whether the reader got to the end or skipped.
 */
@Composable
fun HomeTour(
    spots: TourSpots,
    homeScroll: ScrollState,
    onEnd: (finished: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var at by remember { mutableIntStateOf(0) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var cardHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val edge = with(density) { CARD_GAP.toPx() }
    val safeTop = WindowInsets.systemBars.getTop(density) + edge
    val step = STEPS[at]

    LaunchedEffect(at) {
        val top = step.scrollTo?.let { snapshotFlow { spots[it] }.filterNotNull().first().top }
        homeScroll.animateScrollTo(if (top == null) 0 else (homeScroll.value + top - safeTop).roundToInt())
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            // Taps must not reach the screen underneath.
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
    ) {
        val hole = spots[step.spot]?.translate(-origin)?.inflate(with(density) { HOLE_MARGIN.toPx() })
        val safeBottom = constraints.maxHeight - WindowInsets.systemBars.getBottom(density) - edge
        val cardTop = hole?.let { placeCallout(it.top, it.bottom, cardHeight.toFloat(), safeTop, safeBottom, edge).top }

        TourScrim(hole)
        TourCard(
            step = step,
            number = at + 1,
            onBack = if (at > 0) ({ at-- }) else null,
            onNext = { if (at < STEPS.lastIndex) at++ else onEnd(true) },
            onSkip = { onEnd(false) },
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .offset { IntOffset(0, (cardTop ?: safeTop).roundToInt()) }
                .onSizeChanged { cardHeight = it.height },
        )
    }
}

/** The dimmed layer, with a hole over the thing being shown and a line around the hole. */
@Composable
private fun TourScrim(hole: Rect?) {
    val scrim = if (LocalWirdColors.current.isDark) Color.Black.copy(alpha = 0.66f) else PaletteTokens.deep.copy(alpha = 0.62f)
    val place by animateRectAsState(hole ?: Rect.Zero, tween(280), label = "tour_hole")
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            // Without its own layer, clearing the hole would clear the app underneath too.
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
    ) {
        drawRect(scrim)
        if (hole == null) return@Canvas
        val ring = place.inflate(3.dp.toPx())
        drawRoundRect(Color.Black, place.topLeft, place.size, CornerRadius(20.dp.toPx()), blendMode = BlendMode.Clear)
        drawRoundRect(PaletteTokens.cream, ring.topLeft, ring.size, CornerRadius(23.dp.toPx()), style = Stroke(2.dp.toPx()))
    }
}

@Composable
private fun TourCard(
    step: TourStep,
    number: Int,
    onBack: (() -> Unit)?,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier,
) {
    val colors = LocalWirdColors.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, shape)
            .background(colors.card, shape)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$number of ${STEPS.size}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.ink2)
            PlainButton("Skip tour", onSkip)
        }
        // Read out on every step, because the card changes without the reader touching it.
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Text(
                text = step.title,
                fontFamily = FontFamily.Serif,
                fontSize = 20.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = step.text,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = colors.ink2,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onBack != null) QuietButton("Back", onBack, Modifier.weight(1f))
            PrimaryButton(if (number == STEPS.size) "Done" else "Next", onNext, Modifier.weight(1f))
        }
    }
}
