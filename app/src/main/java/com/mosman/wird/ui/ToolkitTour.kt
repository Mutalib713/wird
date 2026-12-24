package com.mosman.wird.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/*
 * The first-run tour of Home: one thing lit at a time, with a curly arrow and a few words beside it
 * (Mutalib's reference picture). No card behind the words, and no emoji (Sacred Rule 6).
 */

private class TourStep(
    val spot: TourSpot,
    val title: String,
    val description: String,
    val cornerRadius: Dp,
    /** What Home scrolls to first. Null keeps Home at the top. */
    val scrollTo: TourSpot? = null,
)

private val STEPS = listOf(
    TourStep(
        spot = TourSpot.PORTION,
        title = "Your Daily Portion",
        description = "Today's verses from your track. Read them, then tap Mark Done, or recite them out loud.",
        cornerRadius = 24.dp,
        scrollTo = TourSpot.PORTION,
    ),
    TourStep(
        spot = TourSpot.RECITE,
        title = "Recite & Verify",
        description = "Read aloud from the page or from memory. Wird listens on your phone and marks any verse that may need another look. It works offline after a one-time download.",
        cornerRadius = 30.dp,
        scrollTo = TourSpot.PORTION,
    ),
    TourStep(
        spot = TourSpot.TRACK,
        title = "Reading Tracks",
        description = "Keep more than one goal, each with its own days, amount and reminder. Tap here to switch tracks.",
        cornerRadius = 30.dp,
    ),
    TourStep(
        spot = TourSpot.COMPANION,
        title = "The Companion",
        description = "Ask what an ayah means, change your plan in plain words, or pause while you travel. Tafsir needs internet.",
        cornerRadius = 22.dp,
    ),
    TourStep(
        spot = TourSpot.TABS,
        title = "Home, Qur'an, Companion and Wird",
        description = "Home has today's portion. Qur'an opens the whole Qur'an to read freely. Wird shows your tracks, past days and recordings.",
        cornerRadius = 38.dp,
    ),
)

private val CORAL = Color(0xFFFB7185)
private val SOFT_ROSE = Color(0xFFFECDD3)
private val SCRIM = Color(0xD907140D)

/** Space between the highlight and the thing inside it. */
private val HIGHLIGHT_MARGIN = 6.dp

/** Room for the arrow, between the highlight and the words. */
private val ARROW_GAP = 62.dp

/** [spots] must be the ones Home and the tab bar report to, and [homeScroll] the one Home scrolls by. */
@Composable
fun ToolkitSpotlightOverlay(
    spots: TourSpots,
    homeScroll: ScrollState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var calloutHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val safeTop = WindowInsets.systemBars.getTop(density) + with(density) { 12.dp.toPx() }
    val safeInset = WindowInsets.systemBars.getBottom(density) + with(density) { 12.dp.toPx() }

    LaunchedEffect(stepIndex) {
        val target = STEPS[stepIndex].scrollTo
        val top = target?.let { snapshotFlow { spots[it] }.filterNotNull().first().top }
        homeScroll.animateScrollTo(if (top == null) 0 else (homeScroll.value + top - safeTop).roundToInt())
    }

    val pulseAlpha by rememberInfiniteTransition(label = "spotlight_pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "pulse_alpha",
    )

    fun highlightOf(step: TourStep): Rect? =
        spots[step.spot]?.translate(-origin)?.inflate(with(density) { HIGHLIGHT_MARGIN.toPx() })

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            // Taps must not reach the screen underneath.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        val safeBottom = constraints.maxHeight - safeInset
        fun placeFor(highlight: Rect, height: Int) = placeCallout(
            highlight.top, highlight.bottom, height.toFloat(), safeTop, safeBottom,
            gap = with(density) { ARROW_GAP.toPx() },
        )

        val step = STEPS[stepIndex]
        val highlight = highlightOf(step)
        Spotlight(
            highlight = highlight,
            cornerRadius = step.cornerRadius,
            callout = highlight?.let { placeFor(it, calloutHeight) },
            calloutHeight = calloutHeight,
            pulseAlpha = pulseAlpha,
        )

        AnimatedContent(
            targetState = stepIndex,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "tour_step",
            modifier = Modifier.fillMaxSize(),
        ) { index ->
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                TourCallout(
                    index = index,
                    onBack = { stepIndex-- },
                    onNext = { if (stepIndex < STEPS.lastIndex) stepIndex++ else onDismiss() },
                    onSkip = onDismiss,
                    modifier = Modifier
                        .offset {
                            val top = highlightOf(STEPS[index])?.let { placeFor(it, calloutHeight).top }
                            IntOffset(0, (top ?: safeTop).roundToInt())
                        }
                        .onSizeChanged { if (index == stepIndex) calloutHeight = it.height },
                )
            }
        }
    }
}

/** The dark layer with a hole over the thing being described, and the arrow from the words to it. */
@Composable
private fun Spotlight(
    highlight: Rect?,
    cornerRadius: Dp,
    callout: CalloutPlace?,
    calloutHeight: Int,
    pulseAlpha: Float,
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            // Without its own layer, clearing the hole would clear the app underneath too.
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
    ) {
        drawRect(color = SCRIM)
        if (highlight == null || callout == null) return@Canvas

        val corners = CornerRadius(cornerRadius.toPx())
        drawRoundRect(Color.Black, highlight.topLeft, highlight.size, corners, blendMode = BlendMode.Clear)
        drawRoundRect(
            color = CORAL.copy(alpha = 0.85f * pulseAlpha),
            topLeft = highlight.topLeft,
            size = highlight.size,
            cornerRadius = corners,
            style = Stroke(width = 2.dp.toPx()),
        )

        // From the middle of the words, leaning towards what they describe.
        val from = Offset(
            x = highlight.center.x + (size.width / 2 - highlight.center.x) * 0.4f,
            y = if (callout.below) callout.top - 4.dp.toPx() else callout.top + calloutHeight + 4.dp.toPx(),
        )
        val to = Offset(highlight.center.x, if (callout.below) highlight.bottom else highlight.top)
        // On a small screen the words may overlap the highlight, and there is nothing to bridge.
        val room = if (callout.below) from.y - to.y else to.y - from.y
        if (room < 24.dp.toPx()) return@Canvas
        drawCurlyArrow(
            start = from,
            target = to,
            pointingUp = callout.below,
            color = CORAL,
            strokeWidth = 2.8.dp.toPx(),
            pulseAlpha = pulseAlpha,
        )
    }
}

@Composable
private fun TourCallout(
    index: Int,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = STEPS[index].title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = STEPS[index].description,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Normal,
            color = SOFT_ROSE,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (index > 0) {
                OutlinedButton(
                    onClick = onBack,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFCBD5E1)),
                    border = BorderStroke(1.dp, Color(0xFF475569)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(44.dp),
                ) {
                    Text(text = "Back", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                Spacer(Modifier.width(10.dp))
            }
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = CORAL, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(44.dp),
            ) {
                Text(
                    text = if (index == STEPS.lastIndex) "Okay, I got it" else "Next",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        TourProgress(index, onSkip)
    }
}

@Composable
private fun TourProgress(index: Int, onSkip: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in STEPS.indices) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (i == index) 7.dp else 4.5.dp)
                    .background(
                        color = if (i == index) Color.White else Color.White.copy(alpha = 0.35f),
                        shape = CircleShape,
                    ),
            )
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = "Skip tour",
            color = Color(0xFFA1B8AB),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clickable { onSkip() },
        )
    }
}
