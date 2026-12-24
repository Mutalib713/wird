package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.hairlineCard
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * The small pieces every first-time screen is made of: headings, notes, cards and dots.
 */

@Composable
internal fun Heading(text: String, size: TextUnit = 30.sp, color: Color = LocalWirdColors.current.ink, align: TextAlign? = null) {
    Text(
        text = text,
        fontFamily = FontFamily.Serif,
        fontSize = size,
        lineHeight = size * 1.22f,
        fontWeight = FontWeight.SemiBold,
        color = color,
        textAlign = align,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
}

@Composable
internal fun BodyText(text: String, modifier: Modifier = Modifier, color: Color = LocalWirdColors.current.ink2, align: TextAlign? = null) {
    Text(text, modifier.fillMaxWidth().padding(top = 12.dp), color, fontSize = 16.sp, lineHeight = 25.sp, textAlign = align)
}

@Composable
internal fun SmallText(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) {
    Text(text, modifier, LocalWirdColors.current.ink2, fontSize = 13.sp, lineHeight = 18.sp, textAlign = align)
}

/** The small capitals over a group of things. */
@Composable
internal fun OverLine(text: String, top: Dp = 24.dp, bottom: Dp = 10.dp) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(top = top, bottom = bottom),
        color = LocalWirdColors.current.ink2,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
    )
}

@Composable
internal fun DiscIcon(icon: ImageVector) {
    val colors = LocalWirdColors.current
    Box(Modifier.size(44.dp).background(colors.disc, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = colors.icon, modifier = Modifier.size(22.dp))
    }
}

/** An icon in a circle beside a title and a line or two about it. */
@Composable
internal fun ExampleCard(icon: ImageVector, title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).hairlineCard().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiscIcon(icon)
        Column {
            Text(title, color = LocalWirdColors.current.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            SmallText(detail, Modifier.padding(top = 2.dp))
        }
    }
}

/** A remark with a small icon in front. */
@Composable
internal fun NoteRow(icon: ImageVector, text: String, top: Dp = 14.dp) {
    val colors = LocalWirdColors.current
    Row(Modifier.padding(top = top).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = colors.icon, modifier = Modifier.padding(top = 1.dp).size(18.dp))
        Text(text, color = colors.ink2, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

/** What is wrong with the answer. TalkBack reads it out as soon as it appears. */
@Composable
internal fun ProblemRow(text: String) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier.padding(top = 10.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(WirdIcons.Info, contentDescription = null, tint = colors.goldText, modifier = Modifier.size(18.dp))
        Text(text, color = colors.ink, fontSize = 14.sp, lineHeight = 19.sp)
    }
}

/** Which intro screen this is, out of how many. */
@Composable
internal fun Dots(at: Int, count: Int, on: Color, off: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics { contentDescription = "Screen ${at + 1} of $count" },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(count) { i ->
            Box(Modifier.size(width = if (i == at) 20.dp else 6.dp, height = 6.dp).background(if (i == at) on else off, CircleShape))
        }
    }
}

/** One answer said back: an icon, what it is, and what they chose. */
@Composable
internal fun AnswerRow(icon: ImageVector, label: String, answer: String, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiscIcon(icon)
        Column(Modifier.weight(1f)) {
            SmallText(label)
            Text(answer, color = LocalWirdColors.current.ink, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium)
        }
        trailing()
    }
}
