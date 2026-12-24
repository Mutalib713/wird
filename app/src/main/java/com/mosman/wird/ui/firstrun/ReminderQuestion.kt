package com.mosman.wird.ui.firstrun

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mosman.wird.domain.FirstTrack
import com.mosman.wird.domain.Prayer
import com.mosman.wird.domain.Question
import com.mosman.wird.domain.RemindBy
import com.mosman.wird.ui.QuietButton
import com.mosman.wird.ui.WirdIcons
import com.mosman.wird.ui.theme.LocalWirdColors
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** When to be reminded: after a prayer, at a set time, or never. */
@Composable
internal fun ReminderQuestion(asking: Asking) {
    val answers = asking.answers
    val said = answers.reminder().takeIf { answers.problemWith(Question.REMINDER) == null }?.let { answers.reminderLabel() }
    fun choose(by: RemindBy) = asking.onAnswer(answers.copy(remindBy = by))

    QuestionPage(
        Question.REMINDER, asking,
        title = "When should Wird remind you?",
        hint = "One gentle reminder on the days this track is due.",
    ) {
        val byPrayer = answers.remindBy == RemindBy.PRAYER
        OptionCard("After a prayer", byPrayer, { choose(RemindBy.PRAYER) }, if (byPrayer) said else "Moves with the prayer times each day")
        if (byPrayer) PrayerChoices(answers, asking.onAnswer)

        val byClock = answers.remindBy == RemindBy.CLOCK
        OptionCard("At a set time", byClock, { choose(RemindBy.CLOCK) }, if (byClock) said else "The same time every day")
        if (byClock) TimeChoices(answers, asking.onAnswer)

        OptionCard("No reminder", answers.remindBy == RemindBy.OFF, { choose(RemindBy.OFF) }, "You can turn one on later in Settings")
        NoteRow(WirdIcons.Bell, "Android asks permission to show notifications after your first finished day, not now.")
    }
}

@Composable
private fun PrayerChoices(answers: FirstTrack, onAnswer: (FirstTrack) -> Unit) = UnderOption {
    ChipRow {
        Prayer.entries.forEach { prayer ->
            val on = prayer in answers.prayers
            PickChip(prayer.label, on) {
                onAnswer(answers.copy(prayers = if (on) answers.prayers - prayer else answers.prayers + prayer))
            }
        }
    }
    OverLine("How long after", Modifier.padding(top = 14.dp, bottom = 8.dp))
    ChipRow {
        listOf(10, 20, 30, 60).forEach { minutes ->
            PickChip("$minutes min", answers.minutesAfter == minutes) { onAnswer(answers.copy(minutesAfter = minutes)) }
        }
    }
}

@Composable
private fun TimeChoices(answers: FirstTrack, onAnswer: (FirstTrack) -> Unit) = UnderOption {
    val context = LocalContext.current
    // Kept apart from the number, or typing "30" on the way to "300" would jump to the ready-made one.
    var typing by rememberSaveable { mutableStateOf(answers.repeat !in REPEATS.map { it.first }) }

    QuietButton(answers.time.asRead(DateFormat.is24HourFormat(context)), onClick = {
        TimePickerDialog(
            context,
            { _, hour, minute -> onAnswer(answers.copy(time = LocalTime.of(hour, minute))) },
            answers.time.hour,
            answers.time.minute,
            DateFormat.is24HourFormat(context),
        ).show()
    })
    OverLine("If you haven't read yet", Modifier.padding(top = 14.dp, bottom = 8.dp))
    ChipRow {
        REPEATS.forEach { (minutes, label) ->
            PickChip(label, !typing && answers.repeat == minutes) {
                typing = false
                onAnswer(answers.copy(repeat = minutes))
            }
        }
        PickChip("Other", typing) {
            typing = true
            onAnswer(answers.copy(repeat = 45))
        }
    }
    if (typing) {
        FieldRow {
            Text("Every", color = LocalWirdColors.current.ink2, fontSize = 15.sp)
            NumberField(answers.repeat, { onAnswer(answers.copy(repeat = it)) }, "Minutes between reminders", maxDigits = 3)
            Text("minutes", color = LocalWirdColors.current.ink2, fontSize = 15.sp)
        }
    }
}

private val REPEATS = listOf(0 to "Remind once", 30 to "Every 30 min", 60 to "Every hour")

private fun LocalTime.asRead(in24Hours: Boolean): String =
    if (in24Hours) format(DateTimeFormatter.ofPattern("HH:mm")) else format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}
