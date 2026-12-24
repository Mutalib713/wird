package com.mosman.wird.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.domain.FirstTrack
import com.mosman.wird.ui.PlainButton
import com.mosman.wird.ui.PrimaryButton
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.hairlineCard
import com.mosman.wird.ui.theme.LocalWirdColors
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/*
 * After the questions: why the app wants the microphone, asked before Android asks, and the finished
 * track said back.
 */

@Composable
internal fun MicrophoneScreen(onAllow: () -> Unit, onLater: () -> Unit) = FirstRunPage(
    buttons = {
        PrimaryButton("Allow the microphone", onAllow, Modifier.fillMaxWidth())
        PlainButton("Not now", onLater, Modifier.fillMaxWidth())
    },
) {
    val colors = LocalWirdColors.current
    BigDisc(WirdIcons.Mic, colors.disc, colors.icon)
    Heading("Recite aloud, and Wird listens", align = TextAlign.Center)
    BodyText(
        "Recite & Review records you reciting today's portion and checks it on this phone. To do that, it needs the microphone.",
        align = TextAlign.Center,
    )
    NoteRow(WirdIcons.Shield, "The recording never leaves your phone.", Modifier.padding(top = 24.dp))
    // True and worth knowing before the data is spent: the check runs on a model the app doesn't ship with.
    NoteRow(WirdIcons.Download, "Checking needs a one-time 42 MB download. Wird asks before it starts.")
    NoteRow(WirdIcons.Check, "Mark Done works without it. You can allow it later, the first time you tap Recite & Review.")
}

/** [micAllowed] is null when they put the question off. */
@Composable
internal fun ReadyToStartScreen(answers: FirstTrack, micAllowed: Boolean?, onHome: () -> Unit, onWird: () -> Unit) {
    val colors = LocalWirdColors.current
    val today = LocalDate.now()
    val firstDay = answers.firstDay(today)
    FirstRunPage(
        buttons = {
            PrimaryButton("Go to Home", onHome, Modifier.fillMaxWidth())
            PlainButton("See it in the Wird tab", onWird, Modifier.fillMaxWidth())
        },
    ) {
        BigDisc(WirdIcons.Check, colors.mark, colors.card)
        Heading("Your Wird is ready", align = TextAlign.Center)
        BodyText(
            if (firstDay == today) "Today's portion is waiting on Home."
            else "Your first day is ${firstDay.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}.",
            align = TextAlign.Center,
        )
        answers.intention?.let {
            Text(
                text = "“$it”",
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                color = colors.ink,
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                textAlign = TextAlign.Center,
            )
        }
        Column(Modifier.padding(top = 20.dp).hairlineCard(RoundedCornerShape(18.dp))) {
            AnswerRow(WirdIcons.Quran, "Track", "${answers.trackName} · ${answers.type.label}")
            RowRule()
            AnswerRow(WirdIcons.Calendar, "Days", answers.daysLabel())
            RowRule()
            AnswerRow(WirdIcons.Bookmark, "First portion", answers.firstPortion(today))
            RowRule()
            AnswerRow(WirdIcons.Sheet, "Each day", answers.amountLabel())
            RowRule()
            AnswerRow(WirdIcons.Bell, "Reminder", answers.reminderLabel())
        }
        NoteRow(
            WirdIcons.Mic,
            when (micAllowed) {
                true -> "Microphone allowed. You can record from your first portion."
                false -> "Microphone not allowed. Mark Done still works, and you can allow it in Android's settings."
                null -> "Microphone not asked yet. Wird asks the first time you tap Recite & Review."
            },
        )
    }
}

@Composable
private fun ColumnScope.BigDisc(icon: ImageVector, ground: Color, ink: Color) {
    Box(
        modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(top = 32.dp, bottom = 24.dp)
            .size(96.dp)
            .background(ground, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(46.dp))
    }
}
