package com.mosman.wird.ui

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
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
