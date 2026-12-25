package com.mosman.wird.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * For Android's text size setting, which goes up to twice the normal size.
 */

/** True when things that normally sit side by side should go under each other instead. */
@Composable
internal fun isBigText(): Boolean = LocalDensity.current.fontScale > 1.3f

/**
 * For words that must stay on one line at Android's biggest text sizes: as large as fits, up to [size].
 * [smallest] is in dp, which Android's text size setting doesn't change. So by default the words
 * never get smaller than they are for someone who left that setting alone.
 */
@Composable
internal fun shrinkToFit(size: TextUnit, smallest: Dp = size.value.dp): TextAutoSize {
    val floor = with(LocalDensity.current) { smallest.toSp() }
    return TextAutoSize.StepBased(minFontSize = minOf(floor.value, size.value).sp, maxFontSize = size, stepSize = 0.5.sp)
}

/**
 * Two things at either end of one line. When large text leaves no room for both, the second goes
 * under the first. A plain Row squeezes it instead, until its words are a column of single letters
 * or it is gone from the screen.
 */
@Composable
internal fun EndsRow(modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = EndsWithGap,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** SpaceBetween, but the two never touch: with less than this between them, the second goes down. */
private object EndsWithGap : Arrangement.Horizontal {
    override val spacing = 8.dp

    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) =
        with(Arrangement.SpaceBetween) { arrange(totalSize, sizes, layoutDirection, outPositions) }
}

/** Choices on one line that slides sideways. Large text puts them on several lines, so none is cut off at the edge. */
@Composable
internal fun ChipRow(content: @Composable () -> Unit) {
    val line = Modifier.fillMaxWidth()
    FlowRow(
        modifier = if (isBigText()) line else line.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}
