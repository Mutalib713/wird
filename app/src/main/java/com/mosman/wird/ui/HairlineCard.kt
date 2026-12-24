package com.mosman.wird.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.mosman.wird.ui.theme.LocalWirdColors

internal val CardShape = RoundedCornerShape(16.dp)

/** The new look's card: cream or deep green with a hairline. */
@Composable
internal fun Modifier.hairlineCard(shape: Shape = CardShape): Modifier {
    val colors = LocalWirdColors.current
    return background(colors.card, shape).border(BorderStroke(1.dp, colors.rule), shape)
}
