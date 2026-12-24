package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.data.ArabicText
import com.mosman.wird.data.AskGemini
import com.mosman.wird.ui.CardShape
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.hairlineCard
import com.mosman.wird.ui.theme.LocalWirdColors

/*
 * The five screens that say what Wird does, each with a small piece of the real app as its picture.
 * Every claim here has to be true of the app today. What isn't built yet says "Coming next".
 */

@Composable
internal fun TracksIntro(onNext: () -> Unit, onSkip: () -> Unit) = IntroPage(1, onNext, onSkip) {
    Heading("Create a routine that fits you.")
    BodyText("A reading track is one routine: what you read, on which days, where you start and how much each day.")
    OverLine("For example")
    ExampleCard(WirdIcons.Bookmark, "Hifz", "Memorize · Mon–Thu\n10 verses a day")
    ExampleCard(WirdIcons.Quran, "Daily Qur'an", "Read · Every day\n1 page a day")
    ExampleCard(WirdIcons.Repeat, "Weekend Review", "Review · Sat–Sun\n1 page a day")
}

@Composable
internal fun SeveralTracksIntro(onNext: () -> Unit, onSkip: () -> Unit) = IntroPage(2, onNext, onSkip) {
    Heading("One Qur'an. Different journeys.")
    BodyText("Keep more than one track. Each has its own place in the Qur'an, its own days and its own record.")
    OverLine("A week with three tracks")
    WeekOfTracks()
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LegendLine("Hifz", ", ten new verses, Monday to Thursday")
        LegendLine("Al-Kahf", " on Fridays")
        LegendLine("Review", " of what you've learnt, at the weekend")
    }
    NoteRow(WirdIcons.Info, "Turn on \"Automatic schedule\" and Home opens on whichever track is due.")
}

/** Seven tall blocks, one a day. Hidden from TalkBack: the lines under it say the same. */
@Composable
private fun WeekOfTracks() {
    val colors = LocalWirdColors.current
    val hifz = Triple("Hifz", colors.action, colors.onAction)
    val kahf = Triple("Al-Kahf", colors.tile, colors.goldText)
    val review = Triple("Review", colors.chip, colors.ink)
    val week = listOf("M" to hifz, "T" to hifz, "W" to hifz, "T" to hifz, "F" to kahf, "S" to review, "S" to review)
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        week.forEach { (day, track) ->
            val (name, ground, ink) = track
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(104.dp).background(ground, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    // Measured without the narrow column's limit, or the name would break before it turns.
                    Text(
                        text = name,
                        modifier = Modifier.wrapContentSize(unbounded = true).rotate(-90f),
                        color = ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
                SmallText(day, Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun LegendLine(name: String, rest: String) {
    val colors = LocalWirdColors.current
    Row {
        Text(name, color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(rest, color = colors.ink2, fontSize = 14.sp)
    }
}

@Composable
internal fun WholeQuranIntro(onNext: () -> Unit, onSkip: () -> Unit) = IntroPage(3, onNext, onSkip) {
    Heading("The whole Qur'an is always yours to explore.")
    BodyText("Your tracks set today's portion. You can still open any page, listen, search and bookmark.")
    PageSample(Modifier.padding(top = 20.dp))
    NoteRow(WirdIcons.Info, "Reading here doesn't move your place in a track.")
}

/** The top of page 3 with the page's own buttons under it. A picture, so nothing in it can be pressed. */
@Composable
private fun PageSample(modifier: Modifier) {
    val colors = LocalWirdColors.current
    val context = LocalContext.current
    // From the bundled Uthmani text, never typed here (Sacred Rule 2).
    val words by produceState("") {
        value = ArabicText(context).wordsOn(SAMPLE_PAGE).filter { it.first in SAMPLE_VERSES }.joinToString(" ") { it.second }
    }
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.fillMaxWidth().clip(shape).hairlineCard(shape)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Al-Baqarah", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            SmallText("Page $SAMPLE_PAGE · Juz' 1")
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.rule))
        Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(0.dp))) {
            Text(
                text = words,
                style = TextStyle(fontSize = 20.sp, lineHeight = 40.sp, textAlign = TextAlign.Right, textDirection = TextDirection.Rtl),
                color = colors.ink,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
            )
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp)
                    .background(Brush.verticalGradient(listOf(colors.card.copy(alpha = 0f), colors.card))),
            )
        }
        Row(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp, top = 6.dp), Arrangement.spacedBy(6.dp)) {
            listOf(WirdIcons.Play, WirdIcons.Bookmark, WirdIcons.Search).forEach {
                Box(Modifier.size(40.dp).background(colors.field, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(it, contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private const val SAMPLE_PAGE = 3
private val SAMPLE_VERSES = setOf("2:6", "2:7", "2:8")

@Composable
internal fun ConsistencyIntro(onNext: () -> Unit, onSkip: () -> Unit) = IntroPage(4, onNext, onSkip) {
    Heading("Stay consistent, your way.")
    BodyText("Finish today's portion by reciting it aloud, or by marking it done. Both count as a day read.")
    Spacer(Modifier.height(20.dp))
    ExampleCard(WirdIcons.Mic, "Recite & Review", "Recite aloud. Wird listens on your phone and points to verses worth another look.")
    ExampleCard(WirdIcons.Check, "Mark Done", "Read it already? Mark it done.")
    NoteRow(WirdIcons.Leaf, "Missed a day? Your place in the Qur'an waits for you.")
}

@Composable
internal fun CompanionIntro(onNext: () -> Unit, onSkip: () -> Unit) = IntroPage(5, onNext, onSkip) {
    Heading("Ask. Explore. Understand.")
    BodyText("Ask the Companion what a verse means, or change your plan in plain words. This part works offline.")
    Column(Modifier.fillMaxWidth().padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Bubble("Half a page on Fridays", mine = true)
        Bubble("Fridays are half a page now.")
        Bubble("What does Ayat al-Kursi mean?", mine = true)
        Bubble("Ayat al-Kursi is verse 255 of Al-Baqarah.", source = "Shown from the app's own text, with Saheeh International's translation")
    }
    if (AskGemini.isBuiltIn) {
        NoteRow(WirdIcons.Cloud, "Open questions go to Google's Gemini. That needs the internet, and your yes the first time.")
    } else {
        ComingNext("Open questions about the Qur'an, answered with the verses behind them. These will need the internet.")
    }
}

@Composable
private fun Bubble(text: String, mine: Boolean = false, source: String? = null) {
    val colors = LocalWirdColors.current
    val shape = if (mine) RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp) else RoundedCornerShape(6.dp, 18.dp, 18.dp, 18.dp)
    val ground = if (mine) Modifier.background(colors.action, shape) else Modifier.hairlineCard(shape)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Column(Modifier.widthIn(max = 290.dp).then(ground).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(text, color = if (mine) colors.onAction else colors.ink, fontSize = 14.sp, lineHeight = 20.sp)
            source?.let { SmallText(it, Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
private fun ComingNext(text: String) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp).background(colors.tile, CardShape).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(WirdIcons.Cloud, contentDescription = null, tint = colors.goldText, modifier = Modifier.size(20.dp))
        Column {
            Text("COMING NEXT", color = colors.goldText, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
            Text(text, color = colors.ink, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}
