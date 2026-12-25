package com.mosman.wird.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.R
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * The lake at the top of Home and of the name screen, and the greeting in its sky. Sunrise in light mode, the
 * same place under a full moon in dark mode. The pictures are made by design-source/lake/paint_lake.py.
 */

/**
 * The lake, behind everything else in the box. It is taller than the box on purpose, so it fades out behind
 * the first card and not above it.
 */
@Composable
internal fun BoxScope.LakePicture() {
    Image(
        painter = painterResource(if (LocalWirdColors.current.isDark) R.drawable.lake_night else R.drawable.lake_day),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        // Narrow phones lose some empty sky on the left, never the palms. On wide screens this keeps the shoreline
        // at the height it has on a phone.
        alignment = BiasAlignment(horizontalBias = 1f, verticalBias = 0.18f),
        modifier = Modifier.matchParentSize().wrapContentHeight(Alignment.Top, unbounded = true).height(360.dp),
    )
}

/** "Assalamu Alaikum" and the name, with the date under it on Home. With no name, the greeting stands alone. */
@Composable
internal fun LakeGreeting(readerName: String?, modifier: Modifier = Modifier, date: String? = null) {
    val ink = LocalWirdColors.current.ink
    val name = readerName?.trim()?.takeIf { it.isNotEmpty() }
    Column(modifier.statusBarsPadding().padding(start = 22.dp, top = 14.dp, end = 96.dp)) {
        if (name != null) Text("Assalamu Alaikum,", color = ink, fontSize = 15.sp)
        Text(
            text = name ?: "Assalamu Alaikum",
            color = ink,
            fontFamily = FontFamily.Serif,
            // Shrinks to fit one line: a long name, or the greeting alone, is too wide at full size.
            autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 34.sp, stepSize = 1.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        // Long dates and large text wrap before they reach the moon, where light letters would vanish.
        if (date != null) Text(date, Modifier.padding(end = 92.dp), color = ink, fontSize = 14.sp)
    }
}
